package GUI;

import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.math.BigDecimal;

/** Read-only operational queues, based on actual booking and ledger records. */
final class DailyOperations {
    private DailyOperations() {}
    static JPanel today() {
        String sql="SELECT BookingID,CarID,Username,StartDate,EndDate,Status,CASE WHEN Status='Pending' THEN 'Review request' WHEN EndDate<CURRENT_DATE THEN 'Overdue return' WHEN EndDate=CURRENT_DATE THEN 'Return due today' ELSE 'Pickup due' END FROM rentals WHERE Status='Pending' OR (Status IN ('Approved','Active') AND EndDate<=CURRENT_DATE) OR (Status='Approved' AND StartDate<=CURRENT_DATE) ORDER BY CASE WHEN Status IN ('Approved','Active') AND EndDate<CURRENT_DATE THEN 0 WHEN Status IN ('Approved','Active') AND EndDate=CURRENT_DATE THEN 1 WHEN Status='Pending' THEN 2 ELSE 3 END,EndDate,BookingID";
        return panel("Daily work queue — pending requests, pickups and returns",new String[]{"Booking","Vehicle","Customer","Start","End","Status","Next action"},sql);
    }
    static JPanel balances() {
        String sql="SELECT r.BookingID,r.Username,r.Status,r.TotalPrice,COALESCE(p.paid,0),CASE WHEN r.Status IN ('Approved','Active','Completed') THEN GREATEST(r.TotalPrice-COALESCE(p.paid,0),0) ELSE 0 END,COALESCE(p.deposit,0) FROM rentals r LEFT JOIN (SELECT booking_id,SUM(CASE WHEN kind='Rental' THEN amount WHEN kind='Rental refund' THEN -amount ELSE 0 END) paid,SUM(CASE WHEN kind='Deposit' THEN amount WHEN kind='Deposit refund' THEN -amount ELSE 0 END) deposit FROM luxe_payments GROUP BY booking_id) p ON p.booking_id=r.BookingID WHERE (r.Status IN ('Approved','Active','Completed') AND r.TotalPrice>COALESCE(p.paid,0)) OR (r.Status IN ('Completed','Cancelled','Rejected') AND COALESCE(p.deposit,0)>0) ORDER BY r.EndDate,r.BookingID";
        return panel("Collections and deposits requiring settlement (LKR)",new String[]{"Booking","Customer","Status","Rental total","Net paid","Outstanding","Deposit held"},sql);
    }
    static JPanel readiness() {
        String sql="SELECT c.ID,c.Brand,c.Model,c.Status,v.insurance_due,s.next_due,CASE WHEN v.insurance_due<CURRENT_DATE THEN 'Insurance expired' WHEN s.next_due<CURRENT_DATE THEN 'Service overdue' WHEN v.car_id IS NULL OR s.car_id IS NULL THEN 'Records incomplete' WHEN v.insurance_due<=CURRENT_DATE+INTERVAL 30 DAY OR s.next_due<=CURRENT_DATE+INTERVAL 14 DAY THEN 'Due soon' ELSE 'Records current' END FROM cars c LEFT JOIN luxe_vehicle_details v ON v.car_id=c.ID LEFT JOIN luxe_service s ON s.car_id=c.ID AND s.id=(SELECT MAX(t.id) FROM luxe_service t WHERE t.car_id=c.ID) ORDER BY c.ID";
        return panel("Fleet document and service readiness — verify before handover",new String[]{"Vehicle","Brand","Model","Fleet status","Insurance expiry","Service due","Check result"},sql);
    }
    static JPanel panel(String title,String[] columns,String sql){
        JPanel p=ProfessionalTools.panel(title);
        ProfessionalTools.DataPanel d=new ProfessionalTools.DataPanel(columns,()->ProfessionalTools.rows(sql));
        JTextField search=new JTextField(16);
        d.actions.add(new JLabel("Search"));d.actions.add(search);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            void filter(){@SuppressWarnings("unchecked") javax.swing.table.TableRowSorter<javax.swing.table.DefaultTableModel> sorter=(javax.swing.table.TableRowSorter<javax.swing.table.DefaultTableModel>)d.table.getRowSorter();sorter.setRowFilter(RowFilter.regexFilter("(?i)"+java.util.regex.Pattern.quote(search.getText())));}
            public void insertUpdate(javax.swing.event.DocumentEvent e){filter();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){filter();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){filter();}
        });
        JButton print=ProfessionalTools.button("Print / PDF");
        d.actions.add(print);
        print.addActionListener(e->{try{d.table.print(JTable.PrintMode.FIT_WIDTH,new java.text.MessageFormat(title.replace("'", "''")),new java.text.MessageFormat("Page {0}"));}catch(java.awt.print.PrinterException ex){ProfessionalTools.error(p,ex);}});
        p.add(d,BorderLayout.CENTER);return p;
    }
    static boolean cancelPending(String id,String email)throws SQLException {
        try(Connection c=ProfessionalTools.connection();PreparedStatement p=c.prepareStatement("UPDATE rentals SET Status='Cancelled' WHERE BookingID=? AND Username=? AND Status='Pending'")){
            p.setString(1,id);p.setString(2,email);return p.executeUpdate()==1;
        }
    }
}
