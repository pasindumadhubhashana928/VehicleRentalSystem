package Project;
import java.sql.*;
import java.math.BigInteger;
import java.util.Locale;
public final class BookingIds {
 private BookingIds(){}
 public static String next(Iterable<String> ids){
  BigInteger max=BigInteger.ZERO;
  for(String id:ids)if(id!=null&&id.matches("(?i)B[0-9]+"))max=max.max(new BigInteger(id.substring(1)));
  return String.format(Locale.ROOT,"B%03d",max.add(BigInteger.ONE));
 }
 public static String peek(Connection c)throws SQLException{
  if(c==null)throw new SQLException("Database unavailable");
  java.util.List<String> ids=new java.util.ArrayList<>();
  try(PreparedStatement p=c.prepareStatement("SELECT BookingID FROM rentals");ResultSet r=p.executeQuery()){while(r.next())ids.add(r.getString(1));}
  return next(ids);
 }
 public static void lock(Connection c)throws SQLException{
  try(PreparedStatement p=c.prepareStatement("SELECT GET_LOCK(CONCAT(DATABASE(), ':booking-id'),10)");ResultSet r=p.executeQuery()){if(!r.next()||r.getInt(1)!=1)throw new SQLException("Booking ID allocation busy");}
 }
 public static void unlock(Connection c)throws SQLException{
  try(PreparedStatement p=c.prepareStatement("SELECT RELEASE_LOCK(CONCAT(DATABASE(), ':booking-id'))")){p.executeQuery().close();}
 }
}
