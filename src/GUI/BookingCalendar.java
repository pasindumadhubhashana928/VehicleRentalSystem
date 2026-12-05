package GUI;

import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.BiConsumer;

/** Embedded date picker; booking submission remains in the existing reservation form. */
final class BookingCalendar extends JPanel {
    private final JPanel days=new JPanel(new GridLayout(7,7,3,3));
    private final JLabel monthLabel=new JLabel("",SwingConstants.CENTER);
    private final JLabel hint=new JLabel("Select a vehicle first");
    private final BiConsumer<LocalDate,LocalDate> onRange;
    private YearMonth month=YearMonth.now();
    private LocalDate start,end;
    private String car="",status="";
    private Object[][] bookings=new Object[0][];
    private boolean loaded,loading;
    private long version;
    private final Timer refresh=new Timer(5000,e->{if(!loading&&!car.isEmpty())reload(false);});
    BookingCalendar(BiConsumer<LocalDate,LocalDate> onRange){
        super(new BorderLayout(5,5));this.onRange=onRange;
        setPreferredSize(new Dimension(330,300));
        setBorder(BorderFactory.createEmptyBorder(4,8,4,4));
        JPanel nav=new JPanel(new BorderLayout(4,0));nav.setOpaque(false);
        JButton prev=new JButton("<"),next=new JButton(">");nav.add(prev,BorderLayout.WEST);nav.add(next,BorderLayout.EAST);
        monthLabel.setFont(LuxeFonts.font("Dialog",Font.BOLD,13));nav.add(monthLabel);
        add(nav,BorderLayout.NORTH);days.setOpaque(false);add(days,BorderLayout.CENTER);
        JPanel footer=new JPanel(new GridLayout(2,1));footer.setOpaque(false);
        footer.add(new JLabel("Green: free  •  Red: occupied  •  Gray: closed"));JPanel actions=new JPanel(new BorderLayout());actions.setOpaque(false);actions.add(hint);JButton clear=new JButton("Clear");clear.addActionListener(e->{start=end=null;onRange.accept(null,null);render();});actions.add(clear,BorderLayout.EAST);footer.add(actions);add(footer,BorderLayout.SOUTH);
        prev.addActionListener(e->{month=month.minusMonths(1);render();});
        next.addActionListener(e->{month=month.plusMonths(1);render();});
        addHierarchyListener(e->{if((e.getChangeFlags()&java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0){if(isShowing()){refresh.start();if(!car.isEmpty())reload(false);}else refresh.stop();}});
        render();
    }
    void selectVehicle(String id){
        if(car.equals(id))return;car=id;start=end=null;onRange.accept(null,null);loaded=false;status="";bookings=new Object[0][];
        version++;loading=false;month=YearMonth.now();render();if(!car.isEmpty())reload(true);
    }
    private void reload(boolean initial){
        final String id=car;final long ticket=++version;loading=true;
        if(initial){hint.setText("Loading availability…");}
        new SwingWorker<Object[][][],Void>(){
            protected Object[][][] doInBackground() throws Exception{
                return new Object[][][]{ProfessionalTools.rows("SELECT Status FROM cars WHERE ID=?",id),ProfessionalTools.rows("SELECT StartDate,EndDate,Status FROM rentals WHERE CarID=? AND Status IN ('Pending','Approved','Active')",id)};
            }
            protected void done(){
                if(ticket!=version)return;loading=false;
                try{Object[][][] result=get();status=result[0].length==0?"":String.valueOf(result[0][0][0]);bookings=result[1];loaded=true;
                    if(start!=null&&(!free(start)||end!=null&&!rangeFree(start,end))){start=end=null;onRange.accept(null,null);}
                }catch(Exception ex){loaded=false;start=end=null;onRange.accept(null,null);}
                render();
            }
        }.execute();
    }
    private boolean free(LocalDate d){return rangeFree(d,d);}
    private boolean rangeFree(LocalDate a,LocalDate b){return loaded&&Project.AvailabilityRules.free(status,bookings,a,b,LocalDate.now());}
    private void pick(LocalDate d){
        if(start==null||end!=null||d.isBefore(start)){if(!free(d))return;start=d;end=null;}
        else {if(!rangeFree(start,d))return;end=d;}
        onRange.accept(start,end);render();
    }
    private void render(){
        monthLabel.setText(month.format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH)));
        days.removeAll();
        for(String s:new String[]{"Mo","Tu","We","Th","Fr","Sa","Su"})days.add(new JLabel(s,SwingConstants.CENTER));
        int offset=month.atDay(1).getDayOfWeek().getValue()-1;
        for(int i=0;i<42;i++){int n=i-offset+1;if(n<1||n>month.lengthOfMonth()){days.add(new JLabel());continue;}
            LocalDate d=month.atDay(n);boolean free=free(d),returnAllowed=start!=null&&end==null&&rangeFree(start,d);
            boolean chosen=start!=null&&(d.equals(start)||end!=null&&!d.isBefore(start)&&!d.isAfter(end));
            JButton b=new JButton(Integer.toString(n));b.setMargin(new Insets(0,0,0,0));b.setFont(LuxeFonts.font("Dialog",Font.BOLD,11));
            b.setUI(new javax.swing.plaf.basic.BasicButtonUI());b.setOpaque(true);b.setBorderPainted(false);
            Color bg=chosen?new Color(37,99,235):free?new Color(15,100,77):loaded&&Project.AvailabilityRules.eligible(status)&&!d.isBefore(LocalDate.now())?new Color(126,40,52):new Color(45,55,73);
            b.setBackground(bg);b.setForeground(Color.WHITE);b.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
            b.setEnabled(returnAllowed||free&&(start==null||end!=null||d.isBefore(start)));b.setToolTipText(d+(returnAllowed?" — valid return date":free?" — available":" — unavailable"));b.addActionListener(e->pick(d));days.add(b);
        }
        hint.setText(car.isEmpty()?"Select a vehicle first":!loaded?(loading?"Loading dates…":"Availability unavailable; retrying"):start==null?("Rented".equalsIgnoreCase(status)?"Choose a free future pickup date":"Choose pickup date"):end==null?"Choose return date (included)":"Dates selected — "+(java.time.temporal.ChronoUnit.DAYS.between(start,end)+1)+" days");
        days.revalidate();days.repaint();
    }
}
