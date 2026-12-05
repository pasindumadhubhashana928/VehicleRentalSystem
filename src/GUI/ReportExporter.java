package GUI;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterJob;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

public class ReportExporter {

    // ==========================================
    // EXPORT FINANCIAL PDF
    // ==========================================

    public static boolean exportPDF(
            Component parent, JPanel reportPanel) {

        try {

            PrinterJob printerJob = PrinterJob.getPrinterJob();

            printerJob.setJobName(
                    "Luxe Rent Financial Report");

            PageFormat pageFormat = printerJob.defaultPage();

            pageFormat.setOrientation(PageFormat.LANDSCAPE);

            printerJob.setPrintable(
                    (graphics, format, pageIndex) -> {

                if (pageIndex > 0) {
                    return Printable.NO_SUCH_PAGE;
                }

                Graphics2D g2d =
                        (Graphics2D) graphics.create();

                try {

                    g2d.translate(
                            format.getImageableX(),
                            format.getImageableY());

                    double pageWidth =
                            format.getImageableWidth();

                    double pageHeight =
                            format.getImageableHeight();

                    // White background
                    g2d.setColor(Color.WHITE);

                    g2d.fillRect(
                            0, 0,
                            (int) pageWidth,
                            (int) pageHeight);

                    // Company title
                    g2d.setColor(new Color(6, 182, 212));

                    g2d.setFont(
                            new Font("Dialog",
                                    Font.BOLD, 24));

                    g2d.drawString("LUXE RENT", 10, 28);

                    // Report title
                    g2d.setColor(Color.BLACK);

                    g2d.setFont(
                            new Font("Dialog",
                                    Font.BOLD, 15));

                    g2d.drawString(
                            "Analytics & Financial Report",
                            10, 50);

                    // Generated date
                    g2d.setFont(
                            new Font("Dialog",
                                    Font.PLAIN, 10));

                    String date = LocalDateTime.now().format(
                            DateTimeFormatter.ofPattern(
                                    "yyyy-MM-dd HH:mm:ss"));

                    g2d.drawString(
                            "Generated on: " + date,
                            10, 68);

                    g2d.drawString(
                            "Dashboard snapshot: booking and fleet records",
                            10, 83);

                    // Separator
                    g2d.setColor(new Color(6, 182, 212));

                    g2d.drawLine(
                            10, 92,
                            (int) pageWidth - 10, 92);

                    // Resize report to fit PDF page
                    double availableWidth = pageWidth - 20;
                    double availableHeight = pageHeight - 125;

                    double scaleX =
                            availableWidth /
                            Math.max(1, reportPanel.getWidth());

                    double scaleY =
                            availableHeight /
                            Math.max(1, reportPanel.getHeight());

                    double scale =
                            Math.min(scaleX, scaleY);

                    Graphics2D reportGraphics =
                            (Graphics2D) g2d.create();

                    try {

                        reportGraphics.translate(10, 100);

                        reportGraphics.scale(scale, scale);

                        reportPanel.printAll(reportGraphics);

                    } finally {

                        reportGraphics.dispose();
                    }

                    // Footer
                    g2d.setColor(Color.DARK_GRAY);

                    g2d.setFont(
                            new Font("Dialog",
                                    Font.PLAIN, 9));

                    g2d.drawString(
                            "Luxe Rent Vehicle Rental Management System",
                            10, (int) pageHeight - 8);

                    return Printable.PAGE_EXISTS;

                } finally {

                    g2d.dispose();
                }

            }, pageFormat);

            // Open print dialog
            if (!printerJob.printDialog()) {
                return false;
            }

            printerJob.print();

            JOptionPane.showMessageDialog(
                    parent,
                    "Report sent to the selected printer.",
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE);

            return true;

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    parent,
                    "PDF export failed:\n" + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);

            return false;
        }
    }


    // ==========================================
    // EXPORT CSV DATA
    // ==========================================

    public static boolean exportCSV(
            Component parent,
            DefaultTableModel bookingModel) {

        if (bookingModel == null ||
                bookingModel.getRowCount() == 0) {

            JOptionPane.showMessageDialog(
                    parent,
                    "No booking data available to export!",
                    "Warning",
                    JOptionPane.WARNING_MESSAGE);

            return false;
        }

        JFileChooser fileChooser = new JFileChooser();

        fileChooser.setDialogTitle(
                "Save Rental CSV Report");

        fileChooser.setFileFilter(
                new FileNameExtensionFilter(
                        "CSV Files (*.csv)", "csv"));

        fileChooser.setAcceptAllFileFilterUsed(false);

        File defaultFolder = new File(
        System.getProperty("user.home"), "Documents");

if (!defaultFolder.isDirectory()) {
    defaultFolder = new File(
            System.getProperty("user.home"));
}

fileChooser.setCurrentDirectory(defaultFolder);

fileChooser.setSelectedFile(
        new File(defaultFolder,
                "LuxeRent_Report_"
                + LocalDate.now() + ".csv"));

        int result = fileChooser.showSaveDialog(parent);

        if (result != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        File file = fileChooser.getSelectedFile();

        // Automatically add CSV extension
        if (!file.getName().toLowerCase().endsWith(".csv")) {

            file = new File(
                    file.getAbsolutePath() + ".csv");
        }

        // Confirm before overwriting
        if (file.exists()) {

            int confirm = JOptionPane.showConfirmDialog(
                    parent,
                    "File already exists. Replace it?",
                    "Confirm Overwrite",
                    JOptionPane.YES_NO_OPTION);

            if (confirm != JOptionPane.YES_OPTION) {
                return false;
            }
        }

        try (BufferedWriter writer =
                new BufferedWriter(
                        new OutputStreamWriter(
                                new FileOutputStream(file),
                                StandardCharsets.UTF_8))) {

            // UTF-8 BOM for Microsoft Excel
            writer.write('\uFEFF');

            // Write column names
            for (int col = 0;
                    col < bookingModel.getColumnCount();
                    col++) {

                writer.write(csvEscape(
                        bookingModel.getColumnName(col)));

                if (col < bookingModel.getColumnCount() - 1) {
                    writer.write(",");
                }
            }

            writer.newLine();

            // Write all booking records
            for (int row = 0;
                    row < bookingModel.getRowCount();
                    row++) {

                for (int col = 0;
                        col < bookingModel.getColumnCount();
                        col++) {

                    Object value =
                            bookingModel.getValueAt(row, col);

                    writer.write(csvEscape(value));

                    if (col < bookingModel.getColumnCount() - 1) {
                        writer.write(",");
                    }
                }

                writer.newLine();
            }

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    parent,
                    "CSV export failed:\n" + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);

            return false;
        }

        JOptionPane.showMessageDialog(
                parent,
                "CSV report exported successfully!\n\n"
                        + "Total Records: "
                        + bookingModel.getRowCount()
                        + "\n\nSaved Location:\n"
                        + file.getAbsolutePath(),
                "Export Successful",
                JOptionPane.INFORMATION_MESSAGE);

        return true;
    }


    // ==========================================
    // FORMAT CSV VALUES SAFELY
    // ==========================================

    private static String csvEscape(Object value) {

        if (value == null) {
            return "\"\"";
        }

        String text = value.toString();

        // Prevent spreadsheet formula injection
        if (!(value instanceof Number)) {

            String trimmed = text.trim();

            if (trimmed.startsWith("=")
                    || trimmed.startsWith("+")
                    || trimmed.startsWith("-")
                    || trimmed.startsWith("@")) {

                text = "'" + text;
            }
        }

        text = text.replace("\"", "\"\"");

        return "\"" + text + "\"";
    }
}
