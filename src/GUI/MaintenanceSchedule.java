package GUI;
import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
final class MaintenanceSchedule {
    private MaintenanceSchedule(){}
    static JPanel panel(){
        JPanel p=ProfessionalTools.panel("Service appointments");
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"ID","Vehicle","Scheduled date","Notes","Status"},()->ProfessionalTools.rows("SELECT id,car_id,scheduled_date,notes,status FROM luxe_service_schedule ORDER BY scheduled_date,id"));
        JButton add=ProfessionalTools.button("Schedule service"),cancel=ProfessionalTools.button("Cancel appointment");
        d.actions.add(add);d.actions.add(cancel);p.add(d,BorderLayout.CENTER);
        add.addActionListener(e->{String[] v=ProfessionalTools.form(p,"Future service appointment","Car ID","Scheduled date (YYYY-MM-DD)","Notes");if(v==null)return;
            ProfessionalTools.task(p,add,()->{LocalDate day=InputValidation.date(v[1]);if(day.isBefore(LocalDate.now()))throw new IllegalArgumentException("Choose today or a future date.");if(v[2].length()>500)throw new IllegalArgumentException("Notes must be 500 characters or fewer.");if(ProfessionalTools.rows("SELECT ID FROM cars WHERE ID=?",v[0]).length!=1)throw new IllegalArgumentException("Vehicle ID not found.");ProfessionalTools.write("INSERT INTO luxe_service_schedule(car_id,scheduled_date,notes) VALUES(?,?,?)",v[0],day,v[2]);return true;},ok->d.reload());});
        cancel.addActionListener(e->{int r=d.table.getSelectedRow();if(r<0)return;long id=Long.parseLong(d.table.getValueAt(r,0).toString());if(JOptionPane.showConfirmDialog(p,"Cancel selected service appointment?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;ProfessionalTools.task(p,cancel,()->{ProfessionalTools.write("UPDATE luxe_service_schedule SET status='Cancelled' WHERE id=? AND status='Scheduled'",id);return true;},ok->d.reload());});
        return p;
    }
}
