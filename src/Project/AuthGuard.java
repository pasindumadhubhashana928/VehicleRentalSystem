package Project;

import java.sql.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.HexFormat;

/** Database-backed throttling across restarts and application instances. */
public final class AuthGuard {
    private AuthGuard(){}
    @FunctionalInterface public interface Attempt<T>{T run() throws SQLException;}
    public static <T> T run(Connection c,String operation,String identity,Attempt<T> work,java.util.function.Predicate<T> success,T denied) throws SQLException {
        if(c==null)throw new SQLException("Database unavailable");
        String key;
        try{key=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((operation+"\n"+identity.trim().toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.GeneralSecurityException ex){throw new IllegalStateException(ex);}
        boolean auto=c.getAutoCommit();
        if(!auto)throw new SQLException("Authentication requires its own transaction");
        c.setAutoCommit(false);
        try {
            try(PreparedStatement p=c.prepareStatement("INSERT INTO auth_attempts (AttemptKey,Failures,LockedUntil) VALUES (?,0,NULL) ON DUPLICATE KEY UPDATE AttemptKey=AttemptKey")){p.setString(1,key);p.executeUpdate();}
            int fails;boolean locked;
            try(PreparedStatement p=c.prepareStatement("SELECT Failures, COALESCE(LockedUntil > CURRENT_TIMESTAMP,0), COALESCE(LockedUntil <= CURRENT_TIMESTAMP,0) FROM auth_attempts WHERE AttemptKey=? FOR UPDATE")){
                p.setString(1,key);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Attempt state missing");fails=r.getBoolean(3)?0:r.getInt(1);locked=r.getBoolean(2);}
            }
            if(locked){c.commit();return denied;}
            T result=work.run();
            if(success.test(result)) {
                try(PreparedStatement p=c.prepareStatement("DELETE FROM auth_attempts WHERE AttemptKey=?")){p.setString(1,key);p.executeUpdate();}
            }else{
                int next=fails+1;
                try(PreparedStatement p=c.prepareStatement("UPDATE auth_attempts SET Failures=?,LockedUntil=CASE WHEN ?>=5 THEN DATE_ADD(CURRENT_TIMESTAMP,INTERVAL 60 SECOND) ELSE NULL END WHERE AttemptKey=?")){
                    p.setInt(1,next);p.setInt(2,next);p.setString(3,key);p.executeUpdate();
                }
            }
            c.commit();return result;
        }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}finally{c.setAutoCommit(auto);}
    }
}
