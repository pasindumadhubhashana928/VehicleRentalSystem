package Project;
import java.time.LocalDate;
public final class AvailabilityRules {
 private AvailabilityRules(){}
 public static boolean eligible(String status){return "Available".equalsIgnoreCase(status)||"Rented".equalsIgnoreCase(status);}
 public static boolean free(String status,Object[][] rows,LocalDate start,LocalDate end,LocalDate today){
  if(!eligible(status)||start.isBefore(today)||end.isBefore(start))return false;
  boolean hasLiveRental=false;
  boolean rented="Rented".equalsIgnoreCase(status);
  for(Object[] r:rows){
   try{
    LocalDate a=LocalDate.parse(r[0].toString().substring(0,10)),b=LocalDate.parse(r[1].toString().substring(0,10));
    String state=String.valueOf(r[2]);
    if("Active".equalsIgnoreCase(state)||"Approved".equalsIgnoreCase(state)){
     hasLiveRental=true;
     // Overdue rentals require return confirmation before same-day pickup.
     // Future reservations remain possible; handover separately checks actual return.
     if((rented||"Active".equalsIgnoreCase(state))&&b.isBefore(today)&&!start.isAfter(today))return false;
    }
    if(b.isBefore(a))return false;
    if(!start.isAfter(b)&&!end.isBefore(a))return false;
   }catch(RuntimeException e){return false;}
  }
  return !"Rented".equalsIgnoreCase(status)||hasLiveRental;
 }
}
