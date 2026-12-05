package GUI;

import java.awt.*;
import java.awt.print.*;
import javax.swing.*;

public class BillPrinter {

    public static void showAndPrintBill(JFrame parent, String bookingId, String customerName, String carDetails, String startDate, String endDate, double totalAmount) {
        // Bill එකේ පෙනුම (Receipt format)
        String billContent = 
            "========================================\n" +
            "         VEHICLE RENTAL SYSTEM          \n" +
            "            OFFICIAL RECEIPT            \n" +
            "========================================\n\n" +
            " Booking ID   : " + bookingId + "\n" +
            " Customer     : " + customerName + "\n" +
            " Vehicle      : " + carDetails + "\n" +
            " Start Date   : " + startDate + "\n" +
            " End Date     : " + endDate + "\n" +
            "----------------------------------------\n" +
            " TOTAL AMOUNT : Rs. " + String.format("%.2f", totalAmount) + "\n" +
            "========================================\n" +
            "        Thank you Come Again!    \n" +
            "========================================\n";

        // JTextArea එකක් මඟින් Bill එක පෙන්වීම
        JTextArea textArea = new JTextArea(billContent, 15, 30);
        textArea.setFont(new Font("Dialog", Font.PLAIN, 12));
        textArea.setEditable(false);
        
        JScrollPane scrollPane = new JScrollPane(textArea);

        // Print කිරීමට බටන් එකක් සෑදීම
        JButton printButton = new JButton("▤ Print Bill");
        printButton.setFont(new Font("Dialog", Font.BOLD, 12));
        printButton.addActionListener(e -> {
            try {
                boolean complete = textArea.print();
                if (complete) {
                    JOptionPane.showMessageDialog(parent, "Printed successfully!");
                } else {
                    JOptionPane.showMessageDialog(parent, "Printing cancelled.");
                }
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Print Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Dialog එකක් ලෙස Display කිරීම
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(printButton, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(parent, "Rental Bill / Invoice", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.add(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true); // ← Dialog එක UI එකේ පෙන්වීම සඳහා අත්‍යවශ්‍යයි
    }
}