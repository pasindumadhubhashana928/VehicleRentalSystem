package GUI;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.*;
import java.math.*;
import java.util.UUID;
final class BusinessOperations {
 private BusinessOperations(){}
 static JPanel walkin(String actor){
  ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Booking","Customer","Vehicle","Start","End","Status"},()->ProfessionalTools.rows("SELECT BookingID,Username,CarID,StartDate,EndDate,Status FROM rentals ORDER BY StartDate DESC"));
  JPanel p=ClientPortal.wrap("Office reservations — existing customer account required",d);
  JButton add=ProfessionalTools.button("New walk-in booking");d.actions.add(add);
  add.addActionListener(e->{String[] v=ProfessionalTools.form(p,"New office reservation","Customer email","Vehicle ID","Start (YYYY-MM-DD)","End (YYYY-MM-DD)","Coupon (optional)");if(v==null)return;ProfessionalTools.task(p,add,()->{if(ProfessionalTools.rows("SELECT u.Email FROM users u LEFT JOIN luxe_account_controls a ON a.email=u.Email WHERE u.Email=? AND u.Type=0 AND COALESCE(a.suspended,0)=0",v[0]).length!=1)throw new IllegalArgumentException("Select an existing active customer.");var result=ProfessionalTools.reserve(v[1],v[0],v[2],v[3],v[4]);ProfessionalTools.audit(actor,"Created office booking "+result.id());return result;},total->{d.reload();JOptionPane.showMessageDialog(p,"Pending reservation created. Booking "+total.id()+" | Estimated LKR "+total.total());});});return p;
 }
 static JPanel handover(String actor){
  ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Booking","Vehicle","Customer","Pickup","Return","Status","Pickup readiness"},()->ProfessionalTools.rows("SELECT r.BookingID,r.CarID,r.Username,r.StartDate,r.EndDate,r.Status,CASE WHEN r.EndDate<CURRENT_DATE THEN 'Expired' WHEN r.StartDate>CURRENT_DATE THEN 'Upcoming' WHEN c.ID IS NULL OR c.Status NOT IN ('Available','Rented') THEN 'Unavailable' WHEN EXISTS(SELECT 1 FROM rentals a WHERE a.CarID=r.CarID AND a.Status='Active') THEN 'Awaiting Return' WHEN c.Status='Rented' THEN 'Verify Vehicle' ELSE 'Ready for Pickup' END FROM rentals r LEFT JOIN cars c ON c.ID=r.CarID WHERE r.Status='Approved' ORDER BY r.StartDate"));
  JPanel p=ClientPortal.wrap("Vehicle pickup — approved bookings awaiting handover",d);
  JButton b=ProfessionalTools.button("Confirm handover");d.actions.add(b);
  JLabel hint=new JLabel("Select a booking to see pickup readiness.");p.add(hint,BorderLayout.SOUTH);
  final boolean[] busy={false};
  Runnable sync=()->{int row=d.table.getSelectedRow();String state=row<0?"":String.valueOf(d.table.getValueAt(row,6));b.setEnabled(!busy[0]&&"Ready for Pickup".equals(state));hint.setText(switch(state){case "Upcoming"->"Pickup opens on "+d.table.getValueAt(row,3)+".";case "Expired"->"Booking dates have expired. Review or cancel the reservation.";case "Awaiting Return"->"Previous rental is still active. Complete its return first.";case "Verify Vehicle"->"Vehicle is marked rented. Verify physical return and fleet status.";case "Unavailable"->"Vehicle unavailable. Check Vehicle Gallery.";case "Ready for Pickup"->"Ready: verify documents, vehicle condition and keys.";default->"Select a booking to see pickup readiness.";});};
  d.table.getColumnModel().getColumn(6).setCellRenderer(new StatusBadge());
  d.table.getSelectionModel().addListSelectionListener(e->sync.run());
  d.model.addTableModelListener(e->SwingUtilities.invokeLater(()->{if(d.table.getColumnCount()>6)d.table.getColumnModel().getColumn(6).setCellRenderer(new StatusBadge());sync.run();}));
  sync.run();
  Timer timer=new Timer(5000,e->{if(p.isShowing()&&!busy[0]&&d.refresh.isEnabled()&&d.table.getSelectedRow()<0)d.reload();});
  p.addHierarchyListener(e->{if(p.isShowing())timer.start();else timer.stop();});
  b.addActionListener(e->{String id=ClientPortal.selected(d);if(id==null||!b.isEnabled())return;String[] v=ProfessionalTools.form(p,"Confirm pickup","Odometer km","Fuel percent","Condition notes","Documents and keys verified (yes)");if(v==null)return;busy[0]=true;sync.run();new SwingWorker<Boolean,Void>(){protected Boolean doInBackground() throws Exception {int km=Integer.parseInt(v[0]),fuel=Integer.parseInt(v[1]);if(km<0||fuel<0||fuel>100||v[2].isBlank()||v[2].length()>1000||!v[3].equalsIgnoreCase("yes"))throw new IllegalArgumentException("Complete all checks.");try(Connection c=ProfessionalTools.connection()){c.setAutoCommit(false);try{
 String carId;try(PreparedStatement q=c.prepareStatement("SELECT CarID FROM rentals WHERE BookingID=?")){q.setString(1,id);try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Booking missing");carId=r.getString(1);}}
 try(PreparedStatement q=c.prepareStatement("SELECT Status FROM cars WHERE ID=? FOR UPDATE")){q.setString(1,carId);try(ResultSet r=q.executeQuery()){if(!r.next()||!"Available".equalsIgnoreCase(r.getString(1)))throw new IllegalArgumentException("Vehicle unavailable. Check Vehicle Gallery.");}}
 try(PreparedStatement q=c.prepareStatement("SELECT BookingID FROM rentals WHERE CarID=? AND Status='Active' FOR UPDATE")){q.setString(1,carId);try(ResultSet r=q.executeQuery()){if(r.next())throw new IllegalArgumentException("Previous rental must be returned first.");}}
 try(PreparedStatement u=c.prepareStatement("UPDATE rentals SET Status='Active' WHERE BookingID=? AND Status='Approved' AND StartDate<=CURRENT_DATE AND EndDate>=CURRENT_DATE");PreparedStatement h=c.prepareStatement("INSERT INTO luxe_handover(booking_id,staff_email,mileage,fuel,condition_notes) VALUES(?,?,?,?,?)")){u.setString(1,id);if(u.executeUpdate()!=1)throw new IllegalArgumentException("Booking dates or approval changed. Refresh pickup list.");h.setString(1,id);h.setString(2,actor);h.setInt(3,km);h.setInt(4,fuel);h.setString(5,v[2]);h.executeUpdate();try(PreparedStatement q=c.prepareStatement("UPDATE cars SET Status='Rented' WHERE ID=?")){q.setString(1,carId);q.executeUpdate();}c.commit();}}catch(Exception ex){c.rollback();throw ex;}}ProfessionalTools.audit(actor,"Handover "+id);return true;} protected void done(){try{get();JOptionPane.showMessageDialog(p,"Handover confirmed. Rental is now Active.");}catch(Exception ex){ProfessionalTools.error(p,ex.getCause()==null?ex:ex.getCause());}finally{busy[0]=false;d.table.clearSelection();d.reload();sync.run();}}}.execute();});return p;
 }
 static JPanel damage(String actor){
  ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"ID","Booking","Description","Repair LKR","Status","Recorded by"},()->ProfessionalTools.rows("SELECT id,booking_id,description,repair_cost,status,recorded_by FROM luxe_damage ORDER BY id DESC"));
  JPanel p=ClientPortal.wrap("Damage and repair register — costs are estimates, not automatic charges",d);JButton add=ProfessionalTools.button("Record damage"),close=ProfessionalTools.button("Mark resolved");d.actions.add(add);d.actions.add(close);
  add.addActionListener(e->{String[] v=ProfessionalTools.form(p,"Damage record","Booking ID","Description","Estimated repair cost");if(v==null)return;ProfessionalTools.task(p,add,()->{BigDecimal cost=new BigDecimal(v[2]);if(cost.signum()<0||cost.compareTo(new BigDecimal("999999999999.99"))>0||v[1].isBlank()||v[1].length()>1000||ProfessionalTools.rows("SELECT BookingID FROM rentals WHERE BookingID=? AND Status IN ('Active','Completed')",v[0]).length!=1)throw new IllegalArgumentException("Valid booking, description and nonnegative cost required.");ProfessionalTools.write("INSERT INTO luxe_damage(booking_id,description,repair_cost,recorded_by) VALUES(?,?,?,?)",v[0],v[1],cost,actor);return true;},ok->d.reload());});
  close.addActionListener(e->{String id=ClientPortal.selected(d);if(id!=null)ProfessionalTools.task(p,close,()->{ProfessionalTools.write("UPDATE luxe_damage SET status='Resolved' WHERE id=? AND status='Open'",Long.parseLong(id));return true;},ok->d.reload());});return p;
 }
 static JPanel staff(String actor){
  ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(new String[]{"Email","Role","Suspended"},()->ProfessionalTools.rows("SELECT u.Email,CASE WHEN u.Type=1 THEN 'Administrator' ELSE 'Client' END,COALESCE(a.suspended,0) FROM users u LEFT JOIN luxe_account_controls a ON a.email=u.Email ORDER BY u.Type DESC,u.Email"));
  JPanel p=ClientPortal.wrap("Account roles — existing administrators and clients",d);
  JLabel note=new JLabel("Role changes require a separate secured deployment process. No client can self-promote.");p.add(note,BorderLayout.SOUTH);return p;
 }
 static void approveExtension(long request)throws SQLException{
  try(Connection c=ProfessionalTools.connection()){c.setAutoCommit(false);try{
   String bid;LocalDate end;
   try(PreparedStatement p=c.prepareStatement("SELECT booking_id,requested_end FROM luxe_extensions WHERE id=? AND status='Pending'")){p.setLong(1,request);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Request no longer pending");bid=r.getString(1);end=r.getDate(2).toLocalDate();}}
   String car;try(PreparedStatement p=c.prepareStatement("SELECT CarID FROM rentals WHERE BookingID=?")){p.setString(1,bid);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Booking missing");car=r.getString(1);}}
   BigDecimal daily;try(PreparedStatement p=c.prepareStatement("SELECT PricePerDay FROM cars WHERE ID=? FOR UPDATE")){p.setString(1,car);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Vehicle missing");daily=r.getBigDecimal(1);}}
   LocalDate old;try(PreparedStatement p=c.prepareStatement("SELECT EndDate FROM rentals WHERE BookingID=? AND CarID=? AND Status IN ('Approved','Active') FOR UPDATE")){p.setString(1,bid);p.setString(2,car);try(ResultSet r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Rental is not open");old=r.getDate(1).toLocalDate();}}
   if(!end.isAfter(old))throw new IllegalArgumentException("New end date must be later");
   try(PreparedStatement p=c.prepareStatement("SELECT BookingID FROM rentals WHERE CarID=? AND BookingID<>? AND Status IN ('Pending','Approved','Active') AND StartDate<=? AND EndDate>=? FOR UPDATE")){p.setString(1,car);p.setString(2,bid);p.setObject(3,end);p.setObject(4,old.plusDays(1));try(ResultSet r=p.executeQuery()){if(r.next())throw new IllegalArgumentException("Conflicting reservation");}}
   BigDecimal extra=Project.RentalRules.price(daily,java.time.temporal.ChronoUnit.DAYS.between(old,end),BigDecimal.ZERO);
   try(PreparedStatement p=c.prepareStatement("UPDATE luxe_extensions SET status='Approved' WHERE id=? AND status='Pending'")){p.setLong(1,request);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Request changed");}
   try(PreparedStatement p=c.prepareStatement("UPDATE rentals SET EndDate=?,TotalPrice=TotalPrice+? WHERE BookingID=?")){p.setObject(1,end);p.setBigDecimal(2,extra);p.setString(3,bid);p.executeUpdate();}c.commit();
  }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}}
 }
}
