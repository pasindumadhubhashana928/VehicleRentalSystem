package Project;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class database {
    private String user = System.getenv().getOrDefault("LUXE_DB_USER", "root"); 
    private String password = System.getenv().getOrDefault("LUXE_DB_PASSWORD", ""); 
    // URL එකට autoReconnect එකතු කර ඇත
    private String url = System.getenv().getOrDefault("LUXE_DB_URL", "jdbc:mysql://localhost:3306/vehiclerentalsystem?connectTimeout=5000&socketTimeout=15000&sslMode=PREFERRED");
    private Connection connection;
    private Statement statement;

    public database(){
        if("true".equalsIgnoreCase(System.getenv("LUXE_PRODUCTION"))){
            if(user.equalsIgnoreCase("root")||password.isBlank()||!url.matches("(?i).*([?&])sslMode=VERIFY_IDENTITY(&.*)?"))
                throw new IllegalStateException("Production requires a dedicated database user, password and verified TLS");
        }
    }

    // Owned connections are independent of the legacy shared connection.
    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url,user,password);
    }

    private synchronized void connect() {
        try {
            if (connection != null && !connection.isClosed() && connection.isValid(2)) return;
        } catch (SQLException ignored) {}
        try { if (statement != null) statement.close(); } catch (SQLException ignored) {}
        try { if (connection != null) connection.close(); } catch (SQLException ignored) {}
        statement = null;
        connection = null;
        try {
            connection = openConnection();
            statement = connection.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
        } catch (SQLException e) {
            try { if (connection != null) connection.close(); } catch (SQLException ignored) {}
            connection = null;
            System.err.println("Database connection unavailable (SQL state: "+e.getSQLState()+")");
        }
    }

    public synchronized Statement getStatement(){
        connect();
        try {
            if (connection != null && (statement == null || statement.isClosed()))
                statement = connection.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
        } catch (SQLException e) { statement = null; }
        return statement;
    }

    public synchronized Connection getConnection() {
        connect();
        return connection;
    }

    public Connection getConnection1() { return getConnection(); }
}
