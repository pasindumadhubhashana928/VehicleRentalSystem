package Controller;

import Project.database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class RentController {
    private final database db;

    public RentController(database db) {
        this.db = db;
    }

    private Connection getConnection() throws SQLException {
        if (db == null) return null;
        return db.getConnection();
    }

    // DB එකේ already තියෙනවාද බලලා, නැති ඊළඟ ID එක auto generate කරයි
    public String generateBookingId() throws SQLException {
        return Project.BookingIds.peek(getConnection());
    }

    public ResultSet getAllRentals() throws SQLException {
        Connection connection = getConnection();
        if (connection == null) return null;
        String sql = "SELECT * FROM `rentals`";
        PreparedStatement pst = connection.prepareStatement(sql);
        return pst.executeQuery();
    }
    
   public boolean updateRentalStatus(String bookingId, String status) {
    try {
        String query = "UPDATE rentals SET Status = ? WHERE BookingID = ?";
        PreparedStatement pst = db.getConnection().prepareStatement(query);
        pst.setString(1, status);
        pst.setString(2, bookingId);
        int rows = pst.executeUpdate();
        return rows > 0;
    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

    public boolean rentCar(String bookingId, String carId, String username, String startDateStr, String endDateStr) throws SQLException {
        Connection connection = getConnection();
        if (connection == null) return false;
        
        // 1. Car එකේ PricePerDay එක ලබා ගැනීම
        double pricePerDay = 0.0;
        String priceSql = "SELECT PricePerDay FROM `cars` WHERE ID = ?";
        try (PreparedStatement ps = connection.prepareStatement(priceSql)) {
            ps.setString(1, carId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    pricePerDay = rs.getDouble("PricePerDay");
                }
            }
        }

        // 2. දින ගණන සහ Total Price ගණනය කිරීම
        LocalDate start = LocalDate.parse(startDateStr);
        LocalDate end = LocalDate.parse(endDateStr);
        long days = Project.RentalRules.days(start,end,LocalDate.now());
        double totalPrice = days * pricePerDay;

        // 3. Database එකට save කිරීම
        String insertSql = "INSERT INTO `rentals` (BookingID, CarID, Username, StartDate, EndDate, TotalPrice, Status) VALUES (?, ?, ?, ?, ?, ?, 'Active')";
        try (PreparedStatement pstmt = connection.prepareStatement(insertSql)) {
            pstmt.setString(1, bookingId);
            pstmt.setString(2, carId);
            pstmt.setString(3, username);
            pstmt.setString(4, startDateStr);
            pstmt.setString(5, endDateStr);
            pstmt.setDouble(6, totalPrice);
            return pstmt.executeUpdate() > 0;
        }
    }
}