package GUI;

import java.awt.*;
import java.awt.event.*;
import java.util.function.Supplier;
import javax.swing.*;

public final class LoadingScreen extends JWindow {
    private static final Color NAVY = new Color(9, 16, 30);
    private static final Color CYAN = new Color(103, 232, 249);
    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final Timer animation;
    private int angle;

    public LoadingScreen(Window owner, String message) {
        super(owner);
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(NAVY);
        root.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(45, 65, 89)),
            BorderFactory.createEmptyBorder(30, 38, 30, 38)));
        JLabel brand = new JLabel("LUXE RENT", SwingConstants.CENTER);
        brand.setFont(LuxeFonts.font("Dialog", Font.BOLD, 32));
        brand.setForeground(CYAN);
        root.add(brand, BorderLayout.NORTH);
        JPanel spinner = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int d = 62, x = (getWidth()-d)/2, y = (getHeight()-d)/2;
                p.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                p.setColor(LuxeTheme.PANEL); p.drawOval(x,y,d,d);
                p.setColor(CYAN); p.drawArc(x,y,d,d,angle,105);
                p.dispose();
            }
        };
        spinner.setOpaque(false);
        spinner.setPreferredSize(new Dimension(300, 100));
        root.add(spinner, BorderLayout.CENTER);
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        status.setText(message);
        status.setForeground(new Color(204, 218, 237));
        status.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 14));
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setForeground(CYAN);
        bar.setBackground(LuxeTheme.PANEL);
        bar.setBorderPainted(false);
        bar.setMaximumSize(new Dimension(340, 6));
        bar.setPreferredSize(new Dimension(340, 6));
        JLabel footer = new JLabel("Drive Your Dream");
        footer.setForeground(new Color(147, 165, 188));
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        bottom.add(status); bottom.add(Box.createVerticalStrut(18));
        bottom.add(bar); bottom.add(Box.createVerticalStrut(18)); bottom.add(footer);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root); setSize(460, 310); setLocationRelativeTo(owner);
        animation = new Timer(25, e -> { angle = (angle - 8) % 360; spinner.repaint(); });
        animation.start();
    }
    public void setMessage(String message) { status.setText(message); }
    @Override public void dispose() { if (animation != null) animation.stop(); super.dispose(); }

    // Swing frames are constructed on the EDT, not on a worker thread.
    public static void open(Window previous, String message, Supplier<? extends JFrame> factory) {
        LoadingScreen splash = new LoadingScreen(previous, message);
        splash.setVisible(true);
        if (previous != null) previous.setEnabled(false);
        Timer transition = new Timer(150, e -> {
            try {
                JFrame next = factory.get();
                next.setVisible(true);
                if (previous != null) previous.dispose();
            } catch (Exception ex) {
                if (previous != null) previous.setEnabled(true);
                JOptionPane.showMessageDialog(previous, "Unable to open page: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            } finally { splash.dispose(); }
        });
        transition.setRepeats(false); transition.start();
    }
}
