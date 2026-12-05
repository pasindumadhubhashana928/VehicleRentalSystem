package GUI;

import Project.database;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;

/** Shared tools for the desktop edition. Database authorization still requires a server for public deployment. */
final class ProfessionalTools {
    private ProfessionalTools() {}
    interface Work<T> { T run() throws Exception; }
    static <T> void task(Component parent, JButton button, Work<T> work, java.util.function.Consumer<T> done) {
        if(button!=null)button.setEnabled(false);
        new SwingWorker<T,Void>() {
            protected T doInBackground() throws Exception { return work.run(); }
            protected void done(){ try{done.accept(get());}catch(Exception e){error(parent,e.getCause()==null?e:e.getCause());}finally{if(button!=null)button.setEnabled(true);} }
        }.execute();
    }
    static void error(Component p, Throwable e){Project.ReleaseLog.failure("Operation failure",e);String message=e instanceof IllegalArgumentException && e.getMessage()!=null?e.getMessage():"Operation failed. Check the database connection, migration and input values.";JOptionPane.showMessageDialog(p,message,"Luxe Rent",JOptionPane.ERROR_MESSAGE);}
    static Connection connection() throws SQLException { Connection c=new database().openConnection();if(c==null)throw new SQLException("Database unavailable");return c; }
    static Object[][] rows(String sql,Object... args) throws SQLException {
        try(Connection c=connection(); PreparedStatement p=c.prepareStatement(sql)){
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(ResultSet r=p.executeQuery()){int n=r.getMetaData().getColumnCount();java.util.List<Object[]> list=new ArrayList<>();while(r.next()){Object[] a=new Object[n];for(int i=0;i<n;i++)a[i]=r.getObject(i+1);list.add(a);}return list.toArray(new Object[0][]);}
        }
    }
    static void write(String sql,Object... args) throws SQLException {try(Connection c=connection();PreparedStatement p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.executeUpdate();}}
    static JPanel panel(String title){JPanel p=new JPanel(new BorderLayout(12,12));p.setBackground(LuxeTheme.NAVY);p.setBorder(BorderFactory.createEmptyBorder(22,22,22,22));JLabel l=new JLabel(title);l.setFont(LuxeFonts.font("Dialog", Font.BOLD, 23));l.setForeground(LuxeTheme.CYAN);p.add(l,BorderLayout.NORTH);return p;}
    static JButton button(String name){JButton b=new JButton(name);b.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;}
    static final class DataPanel extends JPanel {
        final String[] columns; final DefaultTableModel model; final JTable table; final JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT)); final JButton refresh=button("Refresh"); final Work<Object[][]> query; Runnable beforeReload=()->{};
        DataPanel(String[] cols,Work<Object[][]> q){super(new BorderLayout(8,8));columns=cols;query=q;model=new DefaultTableModel(cols,0){public boolean isCellEditable(int r,int c){return false;}};table=new CenteredTable(model);table.setRowHeight(35);table.setAutoCreateRowSorter(true);add(new JScrollPane(table),BorderLayout.CENTER);actions.add(refresh);add(actions,BorderLayout.NORTH);refresh.addActionListener(e->reload());addHierarchyListener(e->{if((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0 && isShowing() && refresh.isEnabled())reload();});}
        void reload(){beforeReload.run();task(this,refresh,query,data->model.setDataVector(data,columns));}
    }
    static String[] form(Component p,String title,String... labels){
        JPanel f=new JPanel(new GridLayout(0,2,8,8));JTextField[] fields=new JTextField[labels.length];
        for(int i=0;i<labels.length;i++){f.add(new JLabel(labels[i]));fields[i]=new JTextField(18);f.add(fields[i]);}
        while(JOptionPane.showConfirmDialog(p,f,title,JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){
            String[] values=new String[labels.length];
            try{for(int i=0;i<values.length;i++){values[i]=fields[i].getText().trim();if(labels[i].contains("YYYY-MM-DD"))values[i]=InputValidation.date(values[i]).toString();if(labels[i].toLowerCase(java.util.Locale.ROOT).contains("mileage")||labels[i].toLowerCase(java.util.Locale.ROOT).contains("odometer"))values[i]=String.valueOf(InputValidation.mileage(values[i]));}return values;}
            catch(IllegalArgumentException ex){JOptionPane.showMessageDialog(p,ex.getMessage(),"Check your input",JOptionPane.WARNING_MESSAGE);}
        }return null;
    }

    static JPanel promotions(){JPanel p=panel("Promotions & discounts");DataPanel d=new DataPanel(new String[]{"Code","Discount %","Valid until","Status"},()->rows("SELECT code,discount,valid_until,CASE WHEN enabled=1 AND valid_until>=CURRENT_DATE THEN 'Active' ELSE 'Inactive' END FROM luxe_promotions ORDER BY code"));p.add(d);JButton add=button("Create / update"),disable=button("Disable selected");d.actions.add(add);d.actions.add(disable);add.addActionListener(e->{String[] v=form(p,"Promotion","Code","Discount %","Valid until (YYYY-MM-DD)");if(v==null)return;task(p,add,()->{String code=v[0].toUpperCase(Locale.ROOT);BigDecimal discount=new BigDecimal(v[1]);LocalDate date=LocalDate.parse(v[2]);if(!code.matches("[A-Z0-9_-]{1,40}")||discount.signum()<=0||discount.compareTo(BigDecimal.valueOf(100))>0||date.isBefore(LocalDate.now()))throw new IllegalArgumentException();write("INSERT INTO luxe_promotions(code,discount,valid_until,enabled) VALUES(?,?,?,1) ON DUPLICATE KEY UPDATE discount=VALUES(discount),valid_until=VALUES(valid_until),enabled=1",code,discount,date);return true;},ok->d.reload());});disable.addActionListener(e->{int r=d.table.getSelectedRow();if(r<0)return;String code=d.table.getValueAt(r,0).toString();task(p,disable,()->{write("UPDATE luxe_promotions SET enabled=0 WHERE code=?",code);return true;},ok->d.reload());});return p;}
    static JPanel maintenance(){JPanel p=panel("Maintenance & service history");DataPanel d=new DataPanel(new String[]{"Vehicle","Service date","Next due","Mileage","Cost (Rs.)","Notes","Status"},()->rows("SELECT car_id,service_date,next_due,mileage,cost,notes,CASE WHEN next_due<CURRENT_DATE THEN 'Overdue' ELSE 'Scheduled' END FROM luxe_service ORDER BY service_date DESC,id DESC"));p.add(d);JButton add=button("Log completed service");d.actions.add(add);add.addActionListener(e->{String[] v=form(p,"Service record","Car ID","Service date (YYYY-MM-DD)","Next due (YYYY-MM-DD)","Mileage km","Cost Rs.","Notes");if(v==null)return;task(p,add,()->{LocalDate a=LocalDate.parse(v[1]),b=LocalDate.parse(v[2]);int km=InputValidation.mileage(v[3]);BigDecimal cost=InputValidation.cost(v[4]);if(a.isAfter(LocalDate.now()))throw new IllegalArgumentException("Completed service cannot be in the future. Use Schedule future service.");if(b.isBefore(a))throw new IllegalArgumentException("Next due date cannot precede service date.");if(v[5].length()>500)throw new IllegalArgumentException("Notes must be 500 characters or fewer.");if(rows("SELECT ID FROM cars WHERE ID=?",v[0]).length!=1)throw new IllegalArgumentException("Vehicle ID not found.");write("INSERT INTO luxe_service(car_id,service_date,next_due,mileage,cost,notes) VALUES(?,?,?,?,?,?)",v[0],a,b,km,cost,v[5]);return true;},ok->d.reload());});return p;}
    static JPanel calendar(){JPanel p=panel("Fleet availability by date range");JTextField start=new JTextField(LocalDate.now().toString(),10),end=new JTextField(LocalDate.now().plusDays(1).toString(),10);final String[] dates={start.getText(),end.getText()};DataPanel d=new DataPanel(new String[]{"Car ID","Brand","Model","Current status","Date availability"},()->{LocalDate a=LocalDate.parse(dates[0]),b=LocalDate.parse(dates[1]);if(b.isBefore(a))throw new IllegalArgumentException();Object[][] fleet=rows("SELECT ID,Brand,Model,Status FROM cars ORDER BY ID");
        Object[][] result=new Object[fleet.length][5];
        for(int i=0;i<fleet.length;i++){Object[] car=fleet[i];Object[][] bookings=rows("SELECT StartDate,EndDate,Status FROM rentals WHERE CarID=? AND Status IN ('Pending','Approved','Active')",car[0]);result[i]=new Object[]{car[0],car[1],car[2],car[3],Project.AvailabilityRules.free(String.valueOf(car[3]),bookings,a,b,LocalDate.now())?"Available":"Unavailable"};}return result;});d.beforeReload=()->{dates[0]=start.getText();dates[1]=end.getText();};d.actions.add(new JLabel("From"));d.actions.add(start);d.actions.add(new JLabel("To (inclusive)"));d.actions.add(end);p.add(d);return p;}
    static JPanel notifications(String email){JPanel p=panel("Notifications & booking updates");DataPanel d=new DataPanel(new String[]{"Booking","Vehicle","End date","Message"},()->email==null?rows("SELECT BookingID,CarID,EndDate,CASE WHEN EndDate<CURRENT_DATE AND Status IN ('Approved','Active') THEN 'Overdue return' ELSE Status END FROM rentals ORDER BY EndDate DESC"):rows("SELECT BookingID,CarID,EndDate,CASE WHEN EndDate<CURRENT_DATE AND Status IN ('Approved','Active') THEN 'Overdue return' ELSE Status END FROM rentals WHERE Username=? ORDER BY EndDate DESC",email));p.add(d);return p;}
    static void open(JFrame owner,String title,JPanel content){JDialog dialog=new JDialog(owner,title,false);dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);dialog.setContentPane(content);dialog.setSize(900,560);dialog.setLocationRelativeTo(owner);dialog.setVisible(true);}
    static void audit(String actor,String action){task(null,null,()->{write("INSERT INTO luxe_audit(actor,action) VALUES(?,?)",actor,action);return true;},ok->{});}
    static JPanel auditPanel(){JPanel p=panel("Persistent audit history");p.add(new DataPanel(new String[]{"Time","Administrator","Action"},()->rows("SELECT created_at,actor,action FROM luxe_audit ORDER BY id DESC LIMIT 1000")));return p;}
    static BigDecimal discount(Connection c,String code)throws SQLException {if(code==null||code.trim().isEmpty())return BigDecimal.ZERO;try(PreparedStatement p=c.prepareStatement("SELECT discount FROM luxe_promotions WHERE code=? AND enabled=1 AND valid_until>=CURRENT_DATE")){p.setString(1,code.trim().toUpperCase(Locale.ROOT));try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Invalid or expired coupon");return r.getBigDecimal(1);}}}
    record Reservation(String id,BigDecimal total){}
    static Reservation reserve(String car,String email,String from,String to,String coupon)throws SQLException {
        LocalDate start=LocalDate.parse(from),end=LocalDate.parse(to);long days=Project.RentalRules.days(start,end,LocalDate.now());
        try(Connection c=connection()){Project.BookingIds.lock(c);try{String booking=Project.BookingIds.peek(c);c.setAutoCommit(false);try{BigDecimal daily;String vehicleStatus;try(PreparedStatement p=c.prepareStatement("SELECT PricePerDay,Status FROM cars WHERE ID=? FOR UPDATE")){p.setString(1,car);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Vehicle unavailable");daily=r.getBigDecimal(1);vehicleStatus=r.getString(2);}}
        if(!Project.AvailabilityRules.free(vehicleStatus,availabilityRows(c,car,null),start,end,LocalDate.now()))throw new IllegalArgumentException("Vehicle unavailable for selected dates.");
        BigDecimal total=Project.RentalRules.price(daily,days,discount(c,coupon));
        try(PreparedStatement p=c.prepareStatement("INSERT INTO rentals(BookingID,CarID,Username,StartDate,EndDate,TotalPrice,Status) VALUES(?,?,?,?,?,?,'Pending')")){p.setString(1,booking);p.setString(2,car);p.setString(3,email);p.setString(4,from);p.setString(5,to);p.setBigDecimal(6,total);p.executeUpdate();}c.commit();return new Reservation(booking,total);}catch(SQLException|RuntimeException e){c.rollback();throw e;}}finally{Project.BookingIds.unlock(c);}}
    }
    static Object[][] availabilityRows(Connection c,String car,String exclude)throws SQLException{
        java.util.List<Object[]> result=new java.util.ArrayList<>();
        try(PreparedStatement p=c.prepareStatement("SELECT StartDate,EndDate,Status FROM rentals WHERE CarID=? AND Status IN ('Pending','Approved','Active')"+(exclude==null?"":" AND BookingID<>?")+" FOR UPDATE")){
            p.setString(1,car);if(exclude!=null)p.setString(2,exclude);
            try(ResultSet r=p.executeQuery()){while(r.next())result.add(new Object[]{r.getString(1),r.getString(2),r.getString(3)});}
        }return result.toArray(new Object[0][]);
    }
    static void menu(JFrame owner,String email){
        String[] options=email==null?new String[]{"Availability","Notifications","Settings / backup"}:new String[]{"Availability","Notifications","Contact details"};
        Object selected=JOptionPane.showInputDialog(owner,"Choose a tool","Luxe Rent | Tools",JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(selected==null)return;
        switch(selected.toString()){
            case "Availability": open(owner,"Availability Calendar",new AvailabilityCalendar(email));break;
            case "Notifications": open(owner,"Notifications",notifications(email));break;
            case "Contact details": profile(owner,email);break;
            case "Settings / backup": settings(owner);break;
        }
    }
    static void profile(JFrame owner,String email){
        task(owner,null,()->rows("SELECT FirstName,LastName,PhoneNumber FROM users WHERE Email=?",email),data->{
            if(data.length!=1)return;
            JTextField first=new JTextField(Objects.toString(data[0][0],"")),last=new JTextField(Objects.toString(data[0][1],"")),phone=new JTextField(Objects.toString(data[0][2],""));
            JPanel p=new JPanel(new GridLayout(0,2,8,8));p.add(new JLabel("Email"));p.add(new JLabel(email));p.add(new JLabel("First name"));p.add(first);p.add(new JLabel("Last name"));p.add(last);p.add(new JLabel("Phone"));p.add(phone);
            if(JOptionPane.showConfirmDialog(owner,p,"Contact details",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            String a=first.getText().trim(),b=last.getText().trim(),c=phone.getText().trim();
            if(a.isEmpty()||b.isEmpty()||a.length()>100||b.length()>100||!c.matches("[+0-9 ()-]{5,25}")){JOptionPane.showMessageDialog(owner,"Check contact details.");return;}
            task(owner,null,()->{write("UPDATE users SET FirstName=?,LastName=?,PhoneNumber=? WHERE Email=?",a,b,c,email);return true;},ok->JOptionPane.showMessageDialog(owner,"Contact details saved."));
        });
    }
    static void settings(JFrame owner){
        JPanel p=panel("System settings & database backup");JPanel content=new JPanel(new GridLayout(0,1,8,8));content.add(new JLabel("Desktop edition | LKR | Midnight Navy"));content.add(new JLabel("Database configuration: LUXE_DB_URL, LUXE_DB_USER, LUXE_DB_PASSWORD"));
        JButton backup=button("Create database SQL backup (local MySQL)");content.add(backup);p.add(content,BorderLayout.CENTER);
        backup.addActionListener(e->{JFileChooser chooser=new JFileChooser(new java.io.File(System.getProperty("user.home")));chooser.setSelectedFile(new java.io.File("LuxeRent_"+LocalDate.now()+".sql"));if(chooser.showSaveDialog(owner)!=JFileChooser.APPROVE_OPTION)return;java.io.File file=chooser.getSelectedFile();if(file.exists()&&JOptionPane.showConfirmDialog(owner,"Replace existing file?","Backup",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            task(owner,backup,()->{String url=System.getenv().getOrDefault("LUXE_DB_URL","jdbc:mysql://localhost:3306/vehiclerentalsystem");if(!url.matches("jdbc:mysql://(localhost|127\\.0\\.1):3306/vehiclerentalsystem(\\?.*)?"))throw new IllegalArgumentException("Local database only");java.nio.file.Path target=file.toPath().toAbsolutePath();java.nio.file.Path temp=java.nio.file.Files.createTempFile(target.getParent(),"luxe-backup-",".tmp");try{ProcessBuilder pb=new ProcessBuilder(System.getenv().getOrDefault("LUXE_MYSQLDUMP","mysqldump"),"--host=localhost","--port=3306","--user="+System.getenv().getOrDefault("LUXE_DB_USER","root"),"--single-transaction","--no-tablespaces","--databases","vehiclerentalsystem");pb.environment().put("MYSQL_PWD",System.getenv().getOrDefault("LUXE_DB_PASSWORD",""));pb.redirectOutput(temp.toFile());pb.redirectError(ProcessBuilder.Redirect.INHERIT);Process process=pb.start();if(!process.waitFor(120,java.util.concurrent.TimeUnit.SECONDS)){process.destroyForcibly();throw new java.io.IOException("Backup timeout");}if(process.exitValue()!=0||java.nio.file.Files.size(temp)==0)throw new java.io.IOException("Backup failed");java.nio.file.Files.move(temp,target,java.nio.file.StandardCopyOption.REPLACE_EXISTING);return target.toString();}finally{java.nio.file.Files.deleteIfExists(temp);}},path->JOptionPane.showMessageDialog(owner,"Backup saved: "+path+"\nKeep it private; it contains customer information."));});open(owner,"Settings",p);
    }
}
