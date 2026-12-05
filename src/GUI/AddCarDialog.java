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

public class AddCarDialog extends JDialog {
    private final CarController controller;
    private final Runnable onSuccessCallback;
    private final JTextField brandField = createStyledTextField();
    private final JTextField modelField = createStyledTextField();
    private final JTextField priceField = createStyledTextField();
    private final JComboBox<String> statusCombo = new JComboBox<>(new String[] {"Available", "Rented"});

    private final Color COLOR_BG_DARK = LuxeTheme.NAVY;
    private final Color COLOR_SIDEBAR = LuxeTheme.NAVY;
    private final Color COLOR_CARD_BORDER = LuxeTheme.BORDER;
    private final Color COLOR_TEXT_LIGHT = new Color(240, 247, 255);
    private final Color COLOR_ACCENT_GREEN = new Color(16, 185, 129);

    public AddCarDialog(JFrame owner, CarController controller, Runnable onSuccessCallback) {
        super(owner, "Add New Vehicle", true);
        this.controller = controller;
        this.onSuccessCallback = onSuccessCallback;

        setSize(420, 360);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(COLOR_BG_DARK);

        JPanel mainPanel = new JPanel(new GridLayout(4, 2, 12, 15));
        mainPanel.setOpaque(false);
        mainPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        mainPanel.add(createLabel("Brand:"));
        mainPanel.add(brandField);
        mainPanel.add(createLabel("Model:"));
        mainPanel.add(modelField);
        mainPanel.add(createLabel("Price/Day (Rs.):"));
        mainPanel.add(priceField);
        mainPanel.add(createLabel("Status:"));
        
        statusCombo.setBackground(COLOR_SIDEBAR);
        statusCombo.setForeground(COLOR_TEXT_LIGHT);
        statusCombo.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        mainPanel.add(statusCombo);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btnPanel.setOpaque(false);
        btnPanel.setBorder(new EmptyBorder(0, 20, 20, 20));

        JButton saveButton = new JButton("Save Vehicle");
        saveButton.setBackground(COLOR_ACCENT_GREEN);
        saveButton.setForeground(Color.WHITE);
        saveButton.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        saveButton.setFocusPainted(false);
        saveButton.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        saveButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveButton.addActionListener(event -> saveCar());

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
        cancelBtn.addActionListener(e -> dispose());

        btnPanel.add(cancelBtn);
        btnPanel.add(saveButton);

        add(mainPanel, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(COLOR_TEXT_LIGHT);
        l.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        return l;
    }

    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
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

    private void saveCar() {
        String brand = brandField.getText().trim();
        String model = modelField.getText().trim();
        String priceStr = priceField.getText().trim();
        String status = (String) statusCombo.getSelectedItem();

        if (brand.isEmpty() || model.isEmpty() || priceStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            double price = Double.parseDouble(priceStr);
            String id = controller.generateCarId(); 
            boolean success = controller.addCar(id, brand, model, price, status);
            if (success) {
                JOptionPane.showMessageDialog(this, "Car added successfully! ID: " + id);
                if (onSuccessCallback != null) onSuccessCallback.run();
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to add car!", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Price must be a valid number!", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public CarController getController() {
        return controller;
    }
}