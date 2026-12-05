package GUI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import Controller.CarController;

public class EditCarDialog extends JDialog {
    private JTextField brandField, modelField, priceField;
    private JComboBox<String> statusComboBox;
    private CarController carController;
    private Runnable onUpdateCallback;
    private String carId;

    private final Color COLOR_BG_DARK = LuxeTheme.NAVY;
    private final Color COLOR_SIDEBAR = LuxeTheme.NAVY;
    private final Color COLOR_CARD_BORDER = LuxeTheme.BORDER;
    private final Color COLOR_TEXT_LIGHT = new Color(240, 247, 255);
    private final Color COLOR_ACCENT_CYAN = LuxeTheme.CYAN;

    public EditCarDialog(JFrame parent, CarController carController, String carId, String currentBrand, String currentModel, double currentPrice, String currentStatus, Runnable onUpdateCallback) {
        super(parent, "Edit Vehicle - ID: " + carId, true);
        this.carController = carController;
        this.carId = carId;
        this.onUpdateCallback = onUpdateCallback;

        setSize(420, 380);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        getContentPane().setBackground(COLOR_BG_DARK);

        JPanel mainPanel = new JPanel(new GridLayout(5, 2, 10, 15));
        mainPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        mainPanel.setOpaque(false);

        mainPanel.add(createLabel("Car ID:"));
        JLabel idLabel = new JLabel(carId);
        idLabel.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        idLabel.setForeground(COLOR_ACCENT_CYAN);
        mainPanel.add(idLabel);

        mainPanel.add(createLabel("Brand:"));
        brandField = createStyledTextField(currentBrand);
        mainPanel.add(brandField);

        mainPanel.add(createLabel("Model:"));
        modelField = createStyledTextField(currentModel);
        mainPanel.add(modelField);

        mainPanel.add(createLabel("Price/Day (Rs.):"));
        priceField = createStyledTextField(String.valueOf(currentPrice));
        mainPanel.add(priceField);

        mainPanel.add(createLabel("Status:"));
        statusComboBox = new JComboBox<>(new String[]{"Available", "Rented", "Unavailable"});
        statusComboBox.setSelectedItem(currentStatus);
        statusComboBox.setBackground(COLOR_SIDEBAR);
        statusComboBox.setForeground(COLOR_TEXT_LIGHT);
        statusComboBox.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        mainPanel.add(statusComboBox);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(new EmptyBorder(0, 20, 20, 20));

        JButton saveBtn = new JButton("Save Changes");
        saveBtn.setBackground(COLOR_ACCENT_CYAN);
        saveBtn.setForeground(COLOR_BG_DARK);
        saveBtn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        saveBtn.setFocusPainted(false);
        saveBtn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.setBackground(COLOR_SIDEBAR);
        cancelBtn.setForeground(COLOR_TEXT_LIGHT);
        cancelBtn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        cancelBtn.setFocusPainted(false);
        cancelBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        saveBtn.addActionListener(e -> saveCarChanges());
        cancelBtn.addActionListener(e -> dispose());

        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);

        add(mainPanel, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(COLOR_TEXT_LIGHT);
        l.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        return l;
    }

    private JTextField createStyledTextField(String val) {
        JTextField tf = new JTextField(val);
        tf.setBackground(COLOR_SIDEBAR);
        tf.setForeground(COLOR_TEXT_LIGHT);
        tf.setCaretColor(COLOR_TEXT_LIGHT);
        tf.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        return tf;
    }

    private void saveCarChanges() {
        try {
            String brand = brandField.getText().trim();
            String model = modelField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            String status = statusComboBox.getSelectedItem().toString();

            if (brand.isEmpty() || model.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Brand and Model cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            boolean success = carController.updateCar(carId, brand, model, price, status);
            if (success) {
                JOptionPane.showMessageDialog(this, "Vehicle updated successfully!");
                if (onUpdateCallback != null) {
                    onUpdateCallback.run();
                }
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update vehicle in database.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid price number!", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}