package GUI;
import java.sql.*;
import java.math.BigDecimal;
import javax.swing.*;
final class ReturnWorkflow {
 private ReturnWorkflow(){}
 static void request(String id,String email)throws SQLException{
  try(Connection c=ProfessionalTools.connection()){
   c.setAutoCommit(false);
   try{
    try(PreparedStatement p=c.prepareStatement("SELECT BookingID FROM rentals WHERE BookingID=? AND Username=? AND Status='Active' FOR UPDATE")){
     p.setString(1,id);p.setString(2,email);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Only your active rentals can be returned.");}
    }
    try(PreparedStatement p=c.prepareStatement("INSERT IGNORE INTO luxe_return_requests(booking_id,requested_at,status) VALUES (?,CURRENT_TIMESTAMP,'Requested')")){
     p.setString(1,id);if(p.executeUpdate()!=1)throw new IllegalArgumentException("A return request already exists.");
    }
    c.commit();
   }catch(SQLException|RuntimeException e){c.rollback();throw e;}
  }
 }
 static void complete(String id,String actor,int km,int fuel,String notes,BigDecimal penalty)throws SQLException{
  if(km<0||fuel<0||fuel>100||notes.isBlank()||notes.length()>1000||penalty.signum()<0||penalty.compareTo(new BigDecimal("999999999999.99"))>0)throw new IllegalArgumentException("Enter valid inspection details and penalty.");
  try(Connection c=ProfessionalTools.connection()){
   c.setAutoCommit(false);
   try{
    String car;
    try(PreparedStatement p=c.prepareStatement("SELECT CarID FROM rentals WHERE BookingID=?")){p.setString(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Booking missing.");car=r.getString(1);}}
    try(PreparedStatement p=c.prepareStatement("SELECT ID FROM cars WHERE ID=? FOR UPDATE")){p.setString(1,car);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Vehicle missing.");}}
    try(PreparedStatement p=c.prepareStatement("SELECT BookingID FROM rentals WHERE BookingID=? AND CarID=? AND Status='Active' FOR UPDATE")){p.setString(1,id);p.setString(2,car);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Only active rentals can be completed. Confirm pickup first.");}}
    try(PreparedStatement p=c.prepareStatement("SELECT mileage FROM luxe_handover WHERE booking_id=?")){p.setString(1,id);try(ResultSet r=p.executeQuery()){if(r.next()&&km<r.getInt(1))throw new IllegalArgumentException("Return mileage cannot be below pickup mileage.");}}
    try(PreparedStatement p=c.prepareStatement("INSERT INTO luxe_return_requests(booking_id,completed_at,status,staff_email,mileage,fuel_percent,inspection_notes,penalty) VALUES (?,CURRENT_TIMESTAMP,'Completed',?,?,?,?,?) ON DUPLICATE KEY UPDATE completed_at=CURRENT_TIMESTAMP,status='Completed',staff_email=VALUES(staff_email),mileage=VALUES(mileage),fuel_percent=VALUES(fuel_percent),inspection_notes=VALUES(inspection_notes),penalty=VALUES(penalty)")){
     p.setString(1,id);p.setString(2,actor);p.setInt(3,km);p.setInt(4,fuel);p.setString(5,notes);p.setBigDecimal(6,penalty);p.executeUpdate();
    }
    try(PreparedStatement p=c.prepareStatement("UPDATE rentals SET Status='Completed',TotalPrice=TotalPrice+? WHERE BookingID=? AND Status='Active'")){p.setBigDecimal(1,penalty);p.setString(2,id);if(p.executeUpdate()!=1)throw new SQLException("Rental no longer active");}
    try(PreparedStatement p=c.prepareStatement("UPDATE cars SET Status='Available' WHERE ID=? AND Status='Rented' AND NOT EXISTS(SELECT 1 FROM rentals WHERE CarID=cars.ID AND Status='Active')")){p.setString(1,car);p.executeUpdate();}
    c.commit();
   }catch(SQLException|RuntimeException e){c.rollback();throw e;}
  }
  ProfessionalTools.audit(actor,"Confirmed physical vehicle return "+id);
 }
 static JPanel queue(String email,java.util.function.Consumer<String> confirm){
  boolean admin=email==null;
  ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Booking","Vehicle","Customer","Due","Requested","Return status"},()->admin?
   ProfessionalTools.rows("SELECT r.BookingID,r.CarID,r.Username,r.EndDate,q.requested_at,q.status FROM luxe_return_requests q JOIN rentals r ON r.BookingID=q.booking_id WHERE q.status='Requested' AND r.Status='Active' ORDER BY q.requested_at"):
   ProfessionalTools.rows("SELECT r.BookingID,r.CarID,r.Username,r.EndDate,q.requested_at,q.status FROM luxe_return_requests q JOIN rentals r ON r.BookingID=q.booking_id WHERE r.Username=? ORDER BY q.requested_at DESC",email));
  JPanel p=ClientPortal.wrap(admin?"Return requests — inspect vehicle before closing":"My return requests — staff confirmation required",d);
  if(admin){JButton b=ProfessionalTools.button("Inspect & confirm selected return");d.actions.add(b);b.addActionListener(e->{String id=ClientPortal.selected(d);if(id==null){JOptionPane.showMessageDialog(p,"Select a return request first.");return;}confirm.accept(id);});}
  return p;
 }
}
