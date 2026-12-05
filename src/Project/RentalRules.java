package Project;
import java.math.*;
import java.time.*;
public final class RentalRules {
    private RentalRules(){}
    public static long days(LocalDate start,LocalDate end,LocalDate today){
        if(start.isBefore(today)||end.isBefore(start))throw new IllegalArgumentException("Invalid rental dates");
        return java.time.temporal.ChronoUnit.DAYS.between(start,end)+1;
    }
    public static BigDecimal price(BigDecimal daily,long days,BigDecimal discount){
        if(daily.signum()<=0||days<=0||discount.signum()<0||discount.compareTo(BigDecimal.valueOf(100))>0)throw new IllegalArgumentException("Invalid rental price");
        return daily.multiply(BigDecimal.valueOf(days)).multiply(BigDecimal.ONE.subtract(discount.movePointLeft(2))).setScale(2,RoundingMode.HALF_UP);
    }
}
