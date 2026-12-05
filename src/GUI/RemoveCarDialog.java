package GUI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.lang.reflect.Method;
import java.sql.ResultSet;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import Controller.CarController;
import Project.database;

public class RemoveCarDialog extends JDialog {
    private final CarController db;
    private final Runnable onSuccessCallback;
    private JTable carTable;
    private DefaultTableModel carModel;

    private final Color COLOR_BG_DARK = LuxeTheme.NAVY;
    private final Color COLOR_SIDEBAR = LuxeTheme.NAVY;
    private final Color COLOR_CARD_BG = new Color(21, 32, 54);
    private final Color COLOR_CARD_BORDER = LuxeTheme.BORDER;
    private final Color COLOR_TEXT_LIGHT = new Color(240, 247, 255);
    private final Color COLOR_ACCENT_RED = new Color(244, 63, 94);

    public RemoveCarDialog(Frame owner, CarController carController, Runnable onSuccessCallback) {
        super(owner, "Remove / Delete Vehicle", true);
        this.db = carController;
        this.onSuccessCallback = onSuccessCallback;

        setSize(680, 420);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(COLOR_BG_DARK);

        JPanel topBanner = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBanner.setBorder(new EmptyBorder(12, 18, 12, 18));
        topBanner.setBackground(new Color(45, 20, 30));
        JLabel warningLbl = new JLabel("! Select a vehicle below and click 'Delete Selected Car' to remove from database.");
        warningLbl.setForeground(COLOR_ACCENT_RED);
        warningLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        topBanner.add(warningLbl);

        carModel = new DefaultTableModel(new String[]{"ID", "Brand", "Model", "Price/Day (Rs.)", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        carTable = new CenteredTable(carModel);
        carTable.setBackground(COLOR_CARD_BG);
        carTable.setForeground(COLOR_TEXT_LIGHT);
        carTable.setGridColor(COLOR_CARD_BORDER);
        carTable.setRowHeight(38);
        carTable.getTableHeader().setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        carTable.getTableHeader().setBackground(COLOR_SIDEBAR);
        carTable.getTableHeader().setForeground(COLOR_TEXT_LIGHT);
        carTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadCarsForRemoval();

        JScrollPane scrollPane = new JScrollPane(carTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(12, 18, 12, 18));

        JButton deleteBtn = new JButton("Delete Selected Car");
        deleteBtn.setBackground(COLOR_ACCENT_RED);
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        deleteBtn.setFocusPainted(false);
        deleteBtn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        deleteBtn.addActionListener(e -> deleteSelectedCar());

        JButton closeBtn = new JButton("Close");
        closeBtn.setBackground(COLOR_SIDEBAR);
        closeBtn.setForeground(COLOR_TEXT_LIGHT);
        closeBtn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        closeBtn.setFocusPainted(false);
        closeBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());

        bottomPanel.add(deleteBtn);
        bottomPanel.add(closeBtn);

        add(topBanner, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public RemoveCarDialog(AdminDashboard owner, database db2, Runnable onSuccessCallback2) {
        this((Frame) owner, null, onSuccessCallback2);
    }

    private void loadCarsForRemoval() {
        carModel.setRowCount(0);
        if (db == null) return;
        try {
            Object rawCars = db.getAllCars();
            if (rawCars instanceof ResultSet rs) {
                try (rs) {
                    while (rs.next()) {
                        carModel.addRow(new Object[]{
                            rs.getString(1),
                            rs.getString(2),
                            rs.getString(3),
                            "Rs. " + String.format("%.2f", Double.parseDouble(rs.getString(4))),
                            rs.getString(5)
                        });
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void deleteSelectedCar() {
        if (db == null) return;
        int selectedRow = carTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a car to delete!", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String carId = carModel.getValueAt(selectedRow, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(this, "Permanently delete car ID: " + carId + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean deleted = deleteCarByReflection(carId);
                if (deleted) {
                    JOptionPane.showMessageDialog(this, "Car deleted successfully!");
                    loadCarsForRemoval();
                    if (onSuccessCallback != null) onSuccessCallback.run();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to delete car.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private boolean deleteCarByReflection(String carId) throws Exception {
        Method method = findDeleteMethod();
        if (method == null) throw new IllegalStateException("Delete method not found.");
        Object[] args = method.getParameterTypes()[0] == int.class ? new Object[]{Integer.parseInt(carId)} : new Object[]{carId};
        Object res = method.invoke(db, args);
        return res instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(res));
    }

    private Method findDeleteMethod() {
        for (String mName : new String[]{"deleteCar", "removeCar", "deleteVehicle", "removeVehicle"}) {
            for (Method m : CarController.class.getDeclaredMethods()) {
                if (m.getName().equals(mName) && m.getParameterCount() == 1) return m;
            }
        }
        return null;
    }
}