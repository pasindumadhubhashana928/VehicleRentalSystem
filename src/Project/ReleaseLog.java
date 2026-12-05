package Project;
import java.nio.file.*;
import java.util.logging.*;
public final class ReleaseLog {
    private static final Logger LOG=Logger.getLogger("LuxeRent");
    private ReleaseLog(){}
    public static void install(){
        try{Path dir=Path.of(System.getProperty("user.home"),".luxerent","logs");Files.createDirectories(dir);FileHandler h=new FileHandler(dir.resolve("application-%g.log").toString(),512000,4,true);h.setFormatter(new SimpleFormatter());LOG.addHandler(h);LOG.setUseParentHandlers(false);}catch(Exception e){System.err.println("Log setup unavailable");}
        Thread.setDefaultUncaughtExceptionHandler((t,e)->failure("Unhandled error",e));
    }
    public static void failure(String operation,Throwable e){LOG.warning(operation+" | "+e.getClass().getSimpleName()+(e instanceof java.sql.SQLException s?" | SQL state "+s.getSQLState():""));}
}
