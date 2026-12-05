package GUI;
import java.sql.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import Project.database;

/** Read-only background snapshot; all Swing model updates happen in done() on EDT. */
final class LiveRefresh {
    final java.util.List<Object[]> cars=new ArrayList<>(), bookings=new ArrayList<>(), users=new ArrayList<>();
    static LiveRefresh read(String email) throws SQLException {
        LiveRefresh snap=new LiveRefresh();
        try(Connection c=new database().openConnection()) {
            if(c==null)throw new SQLException("Database unavailable");
            try(PreparedStatement p=c.prepareStatement("SELECT ID,Brand,Model,PricePerDay,Status FROM cars ORDER BY ID");ResultSet r=p.executeQuery()){
                while(r.next())snap.cars.add(new Object[]{VehicleThumbnails.get(r.getString(2),r.getString(3)),r.getString(1),r.getString(2),r.getString(3),r.getDouble(4),r.getString(5)});
            }
            try(PreparedStatement p=c.prepareStatement("SELECT BookingID,CarID,Username,StartDate,EndDate,TotalPrice,Status FROM rentals"+(email==null?"":" WHERE Username=?")+" ORDER BY BookingID")){
                if(email!=null)p.setString(1,email);try(ResultSet r=p.executeQuery()){while(r.next()) {String st=r.getString(7);double price=r.getDouble(6);if("Cancelled".equalsIgnoreCase(st)||"Rejected".equalsIgnoreCase(st))price=0;snap.bookings.add(new Object[]{r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),price,st});}}
            }
            if(email==null)try(PreparedStatement p=c.prepareStatement("SELECT Email,Type FROM users ORDER BY Email");ResultSet r=p.executeQuery()){while(r.next())snap.users.add(new Object[]{r.getString(1),r.getInt(2)==1?"Administrator":"Client","Active"});}
        }
        return snap;
    }
    static void apply(DefaultTableModel m,java.util.List<Object[]> rows){
        if(m==null)return;
        boolean same=m.getRowCount()==rows.size();
        if(same) outer: for(int r=0;r<rows.size();r++)for(int c=0;c<m.getColumnCount();c++)if(!Objects.equals(m.getValueAt(r,c),rows.get(r)[c])){same=false;break outer;}
        if(same)return;
        if(m.getRowCount()==rows.size()) {
            for(int r=0;r<rows.size();r++)for(int c=0;c<m.getColumnCount();c++)if(!Objects.equals(m.getValueAt(r,c),rows.get(r)[c]))m.setValueAt(rows.get(r)[c],r,c);
        } else {m.setRowCount(0);for(Object[] row:rows)m.addRow(row);}
    }
    static java.util.List<Object[]> history(java.util.List<Object[]> rows,boolean admin){
        java.util.List<Object[]> out=new ArrayList<>();for(Object[] r:rows)out.add(admin?new Object[]{r[0],r[1],r[2],r[3],r[4],r[6]}:new Object[]{r[0],r[1],r[3],r[4],r[6]});return out;
    }
}
