package Project;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.sql.*;

public final class PasswordSecurity {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PREFIX = "pbkdf2$";
    private PasswordSecurity() {}
    public static boolean strong(String value) { return value != null && value.length() >= 12 && value.length() <= 128; }
    public static String hash(String value) {
        byte[] salt = new byte[16]; RANDOM.nextBytes(salt);
        return PREFIX + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(derive(value,salt));
    }
    private static byte[] derive(String value, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(value.toCharArray(),salt,600000,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    public static boolean verify(String value,String stored) {
        if (stored == null || value == null) return false;
        if (!stored.startsWith(PREFIX)) return MessageDigest.isEqual(value.getBytes(StandardCharsets.UTF_8),stored.getBytes(StandardCharsets.UTF_8));
        try { String[] p=stored.split("\\$"); return p.length==3 && MessageDigest.isEqual(derive(value,Base64.getDecoder().decode(p[1])),Base64.getDecoder().decode(p[2])); }
        catch (IllegalArgumentException ex) { return false; }
    }
    public static Integer login(Connection c,String email,String password) throws SQLException {
        if(email==null||email.isBlank()||email.length()>254||password==null||password.length()>128)return null;
        return AuthGuard.run(c,"login",email,()->loginUnchecked(c,email,password),java.util.Objects::nonNull,null);
    }
    private static Integer loginUnchecked(Connection c,String email,String password) throws SQLException {
        String stored; int type; String id;
        try (PreparedStatement p=c.prepareStatement("SELECT ID, Password, Type FROM users WHERE Email=?")) {
            p.setString(1,email); try(ResultSet r=p.executeQuery()) { if(!r.next()){derive(password,new byte[16]);return null;} stored=r.getString("Password"); type=r.getInt("Type"); id=r.getString("ID"); if(r.next()) return null; }
        }
        if(type!=0&&type!=1)return null;
        try(PreparedStatement p=c.prepareStatement("SELECT suspended FROM luxe_account_controls WHERE email=?")){p.setString(1,email);try(ResultSet r=p.executeQuery()){if(r.next()&&r.getBoolean(1))return null;}}
        if("true".equalsIgnoreCase(System.getenv("LUXE_PRODUCTION")) && (stored==null||!stored.startsWith(PREFIX)))return null;
        if(!verify(password,stored)) return null;
        if(!stored.startsWith(PREFIX)) {
            try(PreparedStatement p=c.prepareStatement("UPDATE users SET Password=? WHERE ID=? AND BINARY Password=?")) {p.setString(1,hash(password));p.setString(2,id);p.setString(3,stored);if(p.executeUpdate()!=1)return null;}
        }
        return type;
    }
    public static String recoveryCode() { byte[] b=new byte[24]; RANDOM.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
    public static String enroll(Connection c,String email) throws SQLException {
        String code=recoveryCode();
        try(PreparedStatement p=c.prepareStatement("UPDATE users SET RecoveryHash=? WHERE Email=? AND RecoveryHash IS NULL")) {p.setString(1,hash(code));p.setString(2,email);return p.executeUpdate()==1?code:null;}
    }
    public static boolean reset(Connection c,String email,String code,String password) throws SQLException {
        if(email==null||email.isBlank()||email.length()>254||code==null||code.length()!=32||!strong(password))return false;
        return AuthGuard.run(c,"recovery",email,()->resetUnchecked(c,email,code,password),Boolean.TRUE::equals,false);
    }
    private static boolean resetUnchecked(Connection c,String email,String code,String password) throws SQLException {
        if(!strong(password)) return false;
        String stored,id;
        try(PreparedStatement p=c.prepareStatement("SELECT ID, RecoveryHash FROM users WHERE Email=?")) {p.setString(1,email);try(ResultSet r=p.executeQuery()){if(!r.next())return false;id=r.getString(1);stored=r.getString(2);if(r.next())return false;}}
        if(stored==null || !stored.startsWith(PREFIX) || !verify(code,stored)) return false;
        try(PreparedStatement p=c.prepareStatement("UPDATE users SET Password=?, RecoveryHash=NULL WHERE ID=? AND BINARY RecoveryHash=?")){p.setString(1,hash(password));p.setString(2,id);p.setString(3,stored);return p.executeUpdate()==1;}
    }
    public static boolean change(Connection c,String email,String old,String next) throws SQLException {
        if(!strong(next))return false;
        String stored,id;
        try(PreparedStatement p=c.prepareStatement("SELECT ID, Password FROM users WHERE Email=?")){p.setString(1,email);try(ResultSet r=p.executeQuery()){if(!r.next())return false;id=r.getString(1);stored=r.getString(2);if(r.next())return false;}}
        if(!verify(old,stored))return false;
        try(PreparedStatement p=c.prepareStatement("UPDATE users SET Password=? WHERE ID=? AND BINARY Password=?")){p.setString(1,hash(next));p.setString(2,id);p.setString(3,stored);return p.executeUpdate()==1;}
    }
}
