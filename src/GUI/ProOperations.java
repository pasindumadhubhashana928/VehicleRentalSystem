package GUI;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.sql.*;

/** Desktop business operations; privileged deployment requires a backend boundary. */
final class ProOperations {
    private ProOperations(){}
    static void open(JFrame owner,String email,boolean admin){
        JTabbedPane tabs=new JTabbedPane();
        if(admin){tabs.addTab("Customer verification",customers(email));tabs.addTab("Service appointments",MaintenanceSchedule.panel());tabs.addTab("Licence reminders",licenceReminders());}
        tabs.addTab("Waiting list",waitlist(email,admin));
        tabs.addTab("Extensions",extensions(email,admin));
        tabs.addTab("Help & system",help());
        JPanel p=new JPanel(new BorderLayout());p.add(tabs);
        ProfessionalTools.open(owner,"Luxe Rent | Operations Center",p);
    }
    private static String selected(ProfessionalTools.DataPanel d){int i=d.table.getSelectedRow();return i<0?null:String.valueOf(d.table.getValueAt(i,0));}
    static JPanel customers(String actor){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Account","Identity checked","Licence checked","Licence expiry","Suspended"},()->ProfessionalTools.rows("SELECT u.Email,COALESCE(c.identity_checked,0),COALESCE(c.licence_checked,0),c.licence_expiry,COALESCE(a.suspended,0) FROM users u LEFT JOIN luxe_customer_checks c ON c.email=u.Email LEFT JOIN luxe_account_controls a ON a.email=u.Email WHERE u.Type=0 ORDER BY u.Email"));
        JButton verify=ProfessionalTools.button("Record verification"),suspend=ProfessionalTools.button("Suspend / activate");
        d.actions.add(verify);d.actions.add(suspend);
        verify.addActionListener(e->{String id=selected(d);if(id==null)return;String[] v=ProfessionalTools.form(d,"Manual document check","Identity checked (yes/no)","Licence checked (yes/no)","Licence expiry (YYYY-MM-DD)");if(v==null)return;
            ProfessionalTools.task(d,verify,()->{if(!v[0].matches("(?i)yes|no")||!v[1].matches("(?i)yes|no"))throw new IllegalArgumentException();ProfessionalTools.write("INSERT INTO luxe_customer_checks(email,identity_checked,licence_checked,licence_expiry,checked_by) VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE identity_checked=VALUES(identity_checked),licence_checked=VALUES(licence_checked),licence_expiry=VALUES(licence_expiry),checked_by=VALUES(checked_by)",id,v[0].equalsIgnoreCase("yes"),v[1].equalsIgnoreCase("yes"),LocalDate.parse(v[2]),actor);ProfessionalTools.audit(actor,"Updated customer verification");return true;},ok->d.reload());});
        suspend.addActionListener(e->{String id=selected(d);if(id==null)return;Object choice=JOptionPane.showInputDialog(d,"Account action","Account controls",JOptionPane.QUESTION_MESSAGE,null,new String[]{"Suspend","Activate"},"Suspend");if(choice==null)return;
            if(JOptionPane.showConfirmDialog(d,"Apply "+choice+" to the selected customer?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            ProfessionalTools.task(d,suspend,()->{ProfessionalTools.write("INSERT INTO luxe_account_controls(email,suspended) SELECT Email,? FROM users WHERE Email=? AND Type=0 ON DUPLICATE KEY UPDATE suspended=VALUES(suspended)",choice.equals("Suspend"),id);ProfessionalTools.audit(actor,"Changed customer account status");return true;},ok->d.reload());});
        return wrap("Customer verification & account controls",d);
    }
    static JPanel waitlist(String email,boolean admin){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"ID","Customer","Vehicle","Start","End","Status"},()->ProfessionalTools.rows("SELECT id,email,car_id,start_date,end_date,status FROM luxe_waitlist "+(admin?"":"WHERE email=? ")+"ORDER BY id DESC",admin?new Object[0]:new Object[]{email}));
        JButton action=ProfessionalTools.button(admin?"Mark contacted":"Join waiting list");d.actions.add(action);
        action.addActionListener(e->{if(admin){String id=selected(d);if(id==null)return;ProfessionalTools.task(d,action,()->{ProfessionalTools.write("UPDATE luxe_waitlist SET status='Contacted' WHERE id=? AND status='Waiting'",Long.parseLong(id));return true;},ok->d.reload());}else{String[] v=ProfessionalTools.form(d,"Waiting list","Car ID","Start (YYYY-MM-DD)","End (YYYY-MM-DD)");if(v==null)return;ProfessionalTools.task(d,action,()->{LocalDate a=LocalDate.parse(v[1]),b=LocalDate.parse(v[2]);if(a.isBefore(LocalDate.now())||b.isBefore(a)||ProfessionalTools.rows("SELECT ID FROM cars WHERE ID=?",v[0]).length!=1)throw new IllegalArgumentException();ProfessionalTools.write("INSERT INTO luxe_waitlist(email,car_id,start_date,end_date) VALUES(?,?,?,?)",email,v[0],a,b);return true;},ok->d.reload());}});
        return wrap("Waiting list — does not reserve a vehicle",d);
    }
    static JPanel extensions(String email,boolean admin){
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"ID","Booking","Customer","Requested end","Status"},()->ProfessionalTools.rows("SELECT id,booking_id,email,requested_end,status FROM luxe_extensions "+(admin?"":"WHERE email=? ")+"ORDER BY id DESC",admin?new Object[0]:new Object[]{email}));
        JButton action=ProfessionalTools.button(admin?"Approve / decline":"Request extension");d.actions.add(action);
        action.addActionListener(e->{if(admin){String id=selected(d);if(id==null)return;Object choice=JOptionPane.showInputDialog(d,"Approve extension at current daily rate, or decline?","Review",JOptionPane.PLAIN_MESSAGE,null,new String[]{"Approved","Declined"},"Declined");if(choice==null)return;ProfessionalTools.task(d,action,()->{if("Approved".equals(choice))BusinessOperations.approveExtension(Long.parseLong(id));else ProfessionalTools.write("UPDATE luxe_extensions SET status=? WHERE id=? AND status='Pending'",choice,Long.parseLong(id));return true;},ok->d.reload());}else{String[] v=ProfessionalTools.form(d,"Extension request","Booking ID","Requested end (YYYY-MM-DD)");if(v==null)return;ProfessionalTools.task(d,action,()->{LocalDate end=LocalDate.parse(v[1]);if(ProfessionalTools.rows("SELECT BookingID FROM rentals WHERE BookingID=? AND Username=? AND Status IN ('Approved','Active') AND EndDate<?",v[0],email,end).length!=1)throw new IllegalArgumentException();ProfessionalTools.write("INSERT INTO luxe_extensions(booking_id,email,requested_end) VALUES(?,?,?)",v[0],email,end);return true;},ok->d.reload());}});
        return wrap("Extension requests — approved extensions update rental dates and cost",d);
    }
    private static JPanel wrap(String title,ProfessionalTools.DataPanel d){JPanel p=ProfessionalTools.panel(title);p.add(d,BorderLayout.CENTER);return p;}
    static JPanel licenceReminders(){
        return wrap("Driving licence expiry — next 30 days",new ProfessionalTools.DataPanel(new String[]{"Account","Expiry","Status"},()->ProfessionalTools.rows("SELECT email,licence_expiry,CASE WHEN licence_expiry<CURRENT_DATE THEN 'Expired' ELSE 'Due soon' END FROM luxe_customer_checks WHERE licence_expiry<=CURRENT_DATE+INTERVAL 30 DAY ORDER BY licence_expiry")));
    }
    static JPanel help(){JPanel p=ProfessionalTools.panel("Enterprise Pro / Help & diagnostics");JPanel inner=new JPanel(new GridLayout(0,1,8,8));inner.add(new JLabel("Java desktop edition • LKR • Ctrl+K quick navigation"));inner.add(new JLabel("Local data access — public deployment requires a secure API."));JLabel status=new JLabel("Database: not checked");JButton test=ProfessionalTools.button("Check database");test.addActionListener(e->ProfessionalTools.task(p,test,()->{try(Connection c=ProfessionalTools.connection()){return c.isValid(3);}},ok->status.setText(ok?"Database: connected":"Database: unavailable")));inner.add(status);inner.add(test);p.add(inner,BorderLayout.CENTER);return p;}
}
