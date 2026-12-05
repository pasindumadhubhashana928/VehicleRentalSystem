package GUI;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class App {
    public static void main(String[] args) {
        Project.ReleaseLog.install();
        LuxeTheme.install();
        SwingUtilities.invokeLater(() -> LoadingScreen.open(null, "Initializing Luxe Rent...", LoginFrame::new));
    }
}