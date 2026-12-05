package GUI;

import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Monthly availability, using the same inclusive end date as reservation validation. */
final class AvailabilityCalendar extends JPanel {
    private final String email;
    private final JComboBox<String> vehicles = new JComboBox<>();
    private final JPanel days = new JPanel(new GridLayout(7,7,5,5));
    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel status = new JLabel("Loading vehicles...");
    private final JButton book = ProfessionalTools.button("Request booking");
    private final JButton refresh = ProfessionalTools.button("Refresh");
    private final java.util.List<String> ids = new ArrayList<>();
    private YearMonth month = YearMonth.now();
    private LocalDate selected;
    private String carStatus = "";
    private Object[][] records = new Object[0][];
    private boolean busy, ready, calendarLoading;
    private long requestVersion;
    private final javax.swing.Timer autoRefresh = new javax.swing.Timer(5000,e -> reload(true));
    private final Color navy = new Color(9, 16, 30), green = new Color(15, 100, 77), red = new Color(126, 40, 52), amber = new Color(119, 79, 23), gray = new Color(45, 55, 73);
    AvailabilityCalendar(String email) {
        super(new BorderLayout(12,12)); this.email=email;
        setBackground(navy); setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        JPanel top=new JPanel(new BorderLayout(8,8)); top.setOpaque(false);
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT)); tools.setOpaque(false);
        tools.add(new JLabel("Vehicle:")); tools.add(vehicles); tools.add(refresh);
        top.add(tools,BorderLayout.NORTH);
        JPanel navigation=new JPanel(new BorderLayout());navigation.setOpaque(false);
        JButton prev=ProfessionalTools.button("< Previous"), next=ProfessionalTools.button("Next >");
        monthLabel.setFont(LuxeFonts.font("Dialog", Font.BOLD, 22));monthLabel.setForeground(LuxeTheme.CYAN);
        navigation.add(prev,BorderLayout.WEST);navigation.add(monthLabel,BorderLayout.CENTER);navigation.add(next,BorderLayout.EAST);
        top.add(navigation,BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
        days.setOpaque(false);add(days,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout(5,5));bottom.setOpaque(false);
        JLabel legend=new JLabel("Green: Available   |   Red: Booked   |   Amber: Pending   |   Gray: Unavailable / past");legend.setForeground(Color.LIGHT_GRAY);
        status.setForeground(Color.WHITE);bottom.add(legend,BorderLayout.NORTH);bottom.add(status,BorderLayout.CENTER);
        if(email!=null)bottom.add(book,BorderLayout.EAST);add(bottom,BorderLayout.SOUTH);book.setEnabled(false);
        prev.addActionListener(e->{month=month.minusMonths(1);reload();});next.addActionListener(e->{month=month.plusMonths(1);reload();});
        vehicles.addActionListener(e->{if(ready)reload();});refresh.addActionListener(e->loadVehicles());book.addActionListener(e->request());
        render();loadVehicles();
        addHierarchyListener(e->{if((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0){if(isShowing())autoRefresh.start();else autoRefresh.stop();}});
    }
    private void loadVehicles(){
        if(busy)return; busy=true;ready=false;book.setEnabled(false);status.setText("Loading vehicles...");
        new SwingWorker<Object[][],Void>(){protected Object[][] doInBackground() throws Exception{return ProfessionalTools.rows("SELECT ID,Brand,Model FROM cars ORDER BY ID");}
            protected void done(){busy=false;try{Object[][] rows=get();String old=vehicles.getSelectedIndex()<0?null:ids.get(vehicles.getSelectedIndex());ids.clear();vehicles.removeAllItems();for(Object[] r:rows){ids.add(String.valueOf(r[0]));vehicles.addItem(r[0]+" | "+r[1]+" "+r[2]);}if(old!=null&&ids.contains(old))vehicles.setSelectedIndex(ids.indexOf(old));ready=true;reload();}catch(Exception ex){status.setText("Could not load vehicles. Click Refresh.");}}}.execute();
    }
    private void reload(){reload(false);}
    private void reload(boolean automatic){
        if(automatic && (busy || calendarLoading || !isShowing()))return;
        if(!automatic){selected=null;book.setEnabled(false);records=new Object[0][];carStatus="";render();}
        final long version=++requestVersion;
        if(!ready||vehicles.getSelectedIndex()<0){status.setText("No vehicle selected.");return;}
        final String id=ids.get(vehicles.getSelectedIndex());final YearMonth target=month;calendarLoading=true;if(!automatic)status.setText("Loading availability...");
        new SwingWorker<Object[][][],Void>(){protected Object[][][] doInBackground()throws Exception{return new Object[][][]{ProfessionalTools.rows("SELECT Status FROM cars WHERE ID=?",id),ProfessionalTools.rows("SELECT BookingID,StartDate,EndDate,Status FROM rentals WHERE CarID=? AND Status IN ('Pending','Approved','Active')",id)};}
            protected void done(){if(version!=requestVersion)return;calendarLoading=false;if(!ready||vehicles.getSelectedIndex()<0||!id.equals(ids.get(vehicles.getSelectedIndex()))||!target.equals(month))return;try{Object[][][] data=get();String next=data[0].length==0?"":String.valueOf(data[0][0][0]);boolean changed=!next.equals(carStatus)||!Arrays.deepEquals(records,data[1]);carStatus=next;records=data[1];if(selected!=null){book.setEnabled(email!=null&&AvailabilityCalendar.this.state(selected)==0);status.setText(selected+" | "+new String[]{"Available","Pending","Booked","Unavailable"}[AvailabilityCalendar.this.state(selected)]);}else status.setText("Select a date. Return date is inclusive. Auto-refresh enabled.");if(changed||!automatic)render();}catch(Exception ex){book.setEnabled(false);carStatus="";records=new Object[0][];render();status.setText("Could not load availability. Click Refresh.");}}}.execute();
    }
    private int state(LocalDate date){
        if(date.isBefore(LocalDate.now())||!Project.AvailabilityRules.eligible(carStatus))return 3;
        Object[][] ranges=new Object[records.length][3];
        for(int i=0;i<records.length;i++)ranges[i]=new Object[]{records[i][1],records[i][2],records[i][3]};
        if(Project.AvailabilityRules.free(carStatus,ranges,date,date,LocalDate.now()))return 0;
        int result=3;
        for(Object[] r:records){try{LocalDate a=LocalDate.parse(r[1].toString().substring(0,10)),b=LocalDate.parse(r[2].toString().substring(0,10));if(!date.isBefore(a)&&!date.isAfter(b)){if(!"Pending".equalsIgnoreCase(String.valueOf(r[3])))return 2;result=1;}}catch(Exception ignored){return 3;}}
        return result;
    }
    private void render(){days.removeAll();monthLabel.setText(month.format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH)));for(String s:new String[]{"Mon","Tue","Wed","Thu","Fri","Sat","Sun"}){JLabel l=new JLabel(s,SwingConstants.CENTER);l.setForeground(Color.LIGHT_GRAY);days.add(l);}int offset=month.atDay(1).getDayOfWeek().getValue()-1;for(int i=0;i<42;i++){int n=i-offset+1;if(n<1||n>month.lengthOfMonth()){days.add(new JLabel());continue;}LocalDate d=month.atDay(n);int state=state(d);String label=new String[]{"Available","Pending","Booked","Unavailable"}[state];JButton b=new JButton("<html><center>"+n+"<br><small>"+label+"</small></center></html>");b.setBackground(new Color[]{green,amber,red,gray}[state]);b.setForeground(Color.WHITE);b.setOpaque(true);b.setContentAreaFilled(false);b.setUI(new javax.swing.plaf.basic.BasicButtonUI());b.setContentAreaFilled(true);b.setFocusPainted(false);b.addActionListener(e->{selected=d;String detail=""; if(email==null){for(Object[] r:records){try{LocalDate a=LocalDate.parse(r[1].toString().substring(0,10)),z=LocalDate.parse(r[2].toString().substring(0,10));if(!d.isBefore(a)&&!d.isAfter(z))detail+=" | "+r[0]+" ("+r[3]+")";}catch(Exception ignored){}}} status.setText(d+" | "+label+detail);book.setEnabled(email!=null&&state==0);});days.add(b);}days.revalidate();days.repaint();}
    private void request(){if(selected==null||vehicles.getSelectedIndex()<0||AvailabilityCalendar.this.state(selected)!=0)return;String id=ids.get(vehicles.getSelectedIndex());String start=selected.toString();String end=JOptionPane.showInputDialog(this,"Return date (YYYY-MM-DD, inclusive)",selected.toString());if(end==null)return;String coupon=JOptionPane.showInputDialog(this,"Optional coupon code","");if(coupon==null)return;String booking="B"+UUID.randomUUID().toString().replace("-","").substring(0,8);if(JOptionPane.showConfirmDialog(this,"Request vehicle "+id+" from "+start+" to "+end+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;ProfessionalTools.task(this,book,()->ProfessionalTools.reserve(id,email,start,end,coupon),total->{JOptionPane.showMessageDialog(this,"Booking submitted: "+total.id()+" | Rs. "+total.total());reload();});}
}
