package GUI;
import java.time.*;
import java.time.format.*;
import java.math.*;
import java.util.Locale;

final class InputValidation {
    private InputValidation(){}
    static LocalDate date(String text){
        if(text==null||text.isBlank())throw new IllegalArgumentException("A date is required.");
        try{return LocalDate.parse(text.trim(),DateTimeFormatter.ofPattern("uuuu-M-d",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT));}
        catch(DateTimeParseException ex){throw new IllegalArgumentException("Enter a valid date (YYYY-MM-DD).");}
    }
    static int mileage(String text){
        try{int n=Integer.parseInt(text.trim().replaceFirst("(?i)\\s*km$","").trim());if(n<0)throw new NumberFormatException();return n;}
        catch(RuntimeException ex){throw new IllegalArgumentException("Mileage must be a non-negative whole number.");}
    }
    static BigDecimal cost(String text){
        try{BigDecimal n=new BigDecimal(text.trim()).setScale(2,RoundingMode.UNNECESSARY);if(n.signum()<0||n.precision()>14)throw new NumberFormatException();return n;}
        catch(RuntimeException ex){throw new IllegalArgumentException("Enter a valid non-negative amount with up to two decimal places.");}
    }
}
