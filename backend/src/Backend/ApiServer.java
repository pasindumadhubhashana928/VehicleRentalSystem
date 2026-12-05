package Backend;

import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import Project.PasswordSecurity;

/** Loopback-only migration pilot. Explicit, parameterized endpoints; never accepts SQL. */
public final class ApiServer {
    record Session(String email,int role,Instant expiry){}
    private static final ConcurrentMap<String,Session> sessions=new ConcurrentHashMap<>();
    private static final SecureRandom random=new SecureRandom();
    private static Connection db()throws SQLException{
        return DriverManager.getConnection(System.getenv("LUXE_DB_URL"),System.getenv("LUXE_DB_USER"),System.getenv("LUXE_DB_PASSWORD"));
    }
    public static void main(String[] args)throws Exception{
        for(String name:List.of("LUXE_DB_URL","LUXE_DB_USER","LUXE_DB_PASSWORD"))if(System.getenv(name)==null||System.getenv(name).isBlank())throw new IllegalStateException("Set "+name);
        if("root".equalsIgnoreCase(System.getenv("LUXE_DB_USER")))throw new IllegalStateException("Use a dedicated DB account");
        Project.ReleaseLog.install();
        HttpServer server=HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(),8787),32);
        server.setExecutor(new ThreadPoolExecutor(4,8,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(64)));
        server.createContext("/api/",ApiServer::handle);server.start();
        System.out.println("LuxeRent API pilot listening locally on port 8787");
    }
    static void handle(HttpExchange x)throws java.io.IOException{
        try{
            String path=x.getRequestURI().getPath(),method=x.getRequestMethod();
            if(path.equals("/api/health")&&method.equals("GET")){reply(x,200,"{\"status\":\"ok\"}");return;}
            if(path.equals("/api/login")&&method.equals("POST")){
                byte[] bytes=x.getRequestBody().readNBytes(4097);
                if(bytes.length>4096){reply(x,413,"{}");return;}
                String[] values=new String(bytes,StandardCharsets.UTF_8).split("\n",-1);
                if(values.length!=2){reply(x,400,"{}");return;}
                Integer role;try(Connection c=db()){role=PasswordSecurity.login(c,values[0],values[1]);}
                if(role==null){reply(x,401,"{}");return;}
                sessions.entrySet().removeIf(e->e.getValue().expiry().isBefore(Instant.now()));
                if(sessions.size()>=1000){reply(x,503,"{}");return;}
                byte[] token=new byte[32];random.nextBytes(token);String key=Base64.getUrlEncoder().withoutPadding().encodeToString(token);
                sessions.put(key,new Session(values[0],role,Instant.now().plusSeconds(1800)));
                reply(x,200,"{\"token\":"+json(key)+",\"role\":"+role+"}");return;
            }
            String auth=x.getRequestHeaders().getFirst("Authorization");
            Session s=auth!=null&&auth.startsWith("Bearer ")?sessions.get(auth.substring(7)):null;
            if(s==null||!s.expiry().isAfter(Instant.now())){reply(x,401,"{}");return;}
            if(path.equals("/api/logout")&&method.equals("POST")){sessions.remove(auth.substring(7));reply(x,200,"{}");return;}
            if(!method.equals("GET")){reply(x,405,"{}");return;}
            try(Connection c=db()){
                try(PreparedStatement p=c.prepareStatement("SELECT u.Type,COALESCE(a.suspended,0) FROM users u LEFT JOIN luxe_account_controls a ON a.email=u.Email WHERE u.Email=?")){p.setString(1,s.email());try(ResultSet r=p.executeQuery()){if(!r.next()||r.getInt(1)!=s.role()||r.getBoolean(2)||r.next()){reply(x,403,"{}");return;}}}
                if(path.equals("/api/vehicles")){query(x,c,"SELECT ID,Brand,Model,PricePerDay,Status FROM cars ORDER BY ID LIMIT 500",null);return;}
                if(path.equals("/api/my-rentals")){query(x,c,"SELECT BookingID,CarID,StartDate,EndDate,TotalPrice,Status FROM rentals WHERE Username=? ORDER BY StartDate DESC LIMIT 500",s.email());return;}
                if(path.equals("/api/admin/rentals")){if(s.role()!=1){reply(x,403,"{}");return;}query(x,c,"SELECT BookingID,CarID,Username,StartDate,EndDate,TotalPrice,Status FROM rentals ORDER BY StartDate DESC LIMIT 500",null);return;}
            }
            reply(x,404,"{}");
        }catch(Exception e){Project.ReleaseLog.failure("API request",e);reply(x,500,"{\"error\":\"Operation unavailable\"}");}finally{x.close();}
    }
    private static void query(HttpExchange x,Connection c,String sql,String param)throws Exception{
        StringJoiner rows=new StringJoiner(",","[","]");
        try(PreparedStatement p=c.prepareStatement(sql)){if(param!=null)p.setString(1,param);try(ResultSet r=p.executeQuery()){while(r.next()){StringJoiner row=new StringJoiner(",","{","}");for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.add(json(r.getMetaData().getColumnLabel(i))+":"+json(r.getString(i)));rows.add(row.toString());}}}reply(x,200,rows.toString());
    }
    static String json(String s){if(s==null)return "null";StringBuilder b=new StringBuilder("\"");for(char ch:s.toCharArray()){if(ch=='"'||ch=='\\')b.append('\\').append(ch);else if(ch<32)b.append(String.format("\\u%04x",(int)ch));else b.append(ch);}return b.append('"').toString();}
    static void reply(HttpExchange x,int status,String message)throws java.io.IOException{byte[] b=message.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");x.getResponseHeaders().set("Cache-Control","no-store");x.sendResponseHeaders(status,b.length);x.getResponseBody().write(b);}
}
