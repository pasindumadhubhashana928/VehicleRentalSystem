package GUI;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.print.PrinterException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import Controller.CarController;
import Controller.RentController;
import Project.database;

public class AdminDashboard extends JFrame {
    private final CarController carController;
    private final RentController rentController;
    private final database db;
    
    private JPanel contentContainer;
    private CardLayout cardLayout;
    
    private DefaultTableModel carModel;
    private JTable carTable;
    private TableRowSorter<DefaultTableModel> carSorter;
    private JTextField carSearchField;
    
    private DefaultTableModel bookingModel;
    private JTable bookingTable;
    private TableRowSorter<DefaultTableModel> bookingSorter;
    private JTextField bookingSearchField;

    private DefaultTableModel userModel;
    private DefaultTableModel dashboardBookingModel, approvalModel;
    private boolean polling;
    private long refreshVersion;
    private DefaultTableModel promoModel;
    private DefaultTableModel maintenanceModel;
    private DefaultTableModel auditModel;
    
    private JLabel totalCountLbl, availableCountLbl, rentedCountLbl, monthlyRevenueLbl;

    // --- DEEP CYBER DARK & MIDNIGHT NAVY THEME ---
    private final Color COLOR_BG_DARK = LuxeTheme.NAVY;           
    private final Color COLOR_SIDEBAR = new Color(13, 23, 38);      
    private final Color COLOR_CARD_BG = LuxeTheme.PANEL;      
    private final Color COLOR_CARD_BORDER = LuxeTheme.BORDER;   
    private final Color COLOR_TEXT_LIGHT = new Color(240, 247, 255);    
    private final Color COLOR_TEXT_MUTED = new Color(147, 165, 188);    
    
    private final Color COLOR_ACCENT_BLUE = LuxeTheme.BLUE;     
    private final Color COLOR_ACCENT_CYAN = LuxeTheme.CYAN;      
    private final Color COLOR_ACCENT_GREEN = new Color(16, 185, 129);    
    private final Color COLOR_ACCENT_AMBER = new Color(245, 158, 11);    
    private final Color COLOR_ACCENT_RED = new Color(239, 68, 68);       

    private String currentUsername = "ADMIN";
    private int backgroundAnimationOffset = 0;

    public AdminDashboard() { this("ADMIN"); }

    public AdminDashboard(String email) {
        super("LUXE RENT ");
        currentUsername = email;
        setUndecorated(false); // Native Windows frame supports snap and taskbar restore.
    
        db = new database();
        if (db == null || db.getConnection() == null) {
            showCyberMessageDialog("Error", "Database connection failed!");
        }
        this.carController = new CarController(db);
        this.rentController = new RentController(db);
        
        setSize(1440, 880);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        initFadeInAnimation();
        initBackgroundMotionTimer();

        try {
            java.net.URL imgUrl = getClass().getResource("/images/audi.png");
            if (imgUrl != null) {
                Image icon = Toolkit.getDefaultToolkit().getImage(imgUrl);
                setIconImage(icon);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        setLayout(new BorderLayout());
        
        
        // --- VEHICLE RENTAL IMAGE BACKGROUND ---
        // Put vehicle_background.png inside src/images/ (classpath: /images/vehicle_background.png).
        java.net.URL backgroundUrl = getClass().getResource("/images/8.jpg" );
    
        final Image dashboardBackground = backgroundUrl != null
                ? new ImageIcon(backgroundUrl).getImage()
                : null;

        JPanel mainWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);

                // Image background; keep a clean navy fallback if the image is missing.
                if (dashboardBackground != null) {
                    g2d.drawImage(dashboardBackground, 0, 0,
                            getWidth(), getHeight(), this);
                } else {
                    g2d.setColor(ThemeMode.bg(COLOR_BG_DARK));
                    g2d.fillRect(0, 0, getWidth(), getHeight());
                }

                // Dark blue overlay gives labels, tables and controls better contrast.
                g2d.setColor(new Color(5, 10, 24, 158));
                g2d.fillRect(0, 0, getWidth(), getHeight());

                // Subtle blue glow at the bottom for a premium look.
                g2d.setPaint(new java.awt.GradientPaint(
                        0, getHeight() * 0.55f, new Color(8, 20, 48, 0),
                        0, getHeight(), new Color(20, 80, 160, 48)));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        mainWrapper.setOpaque(true);
        mainWrapper.setBackground(COLOR_BG_DARK);

        JPanel bodyPanel = new JPanel(new BorderLayout());
        bodyPanel.setOpaque(false);

        // --- TRANSLUCENT SIDEBAR ---
        JPanel sidebar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(ThemeMode.bg(COLOR_SIDEBAR));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.setColor(ThemeMode.line(COLOR_CARD_BORDER));
                g2d.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2d.dispose();
            }
        };
        sidebar.setOpaque(true);
        sidebar.setBackground(COLOR_SIDEBAR);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(260, getHeight()));
        sidebar.setBorder(new EmptyBorder(18, 12, 18, 12));

        JLabel brandLbl = new JLabel("Luxe Rent");
        brandLbl.setForeground(COLOR_ACCENT_CYAN);
        brandLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 24));
        brandLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(ModernChrome.brand());
        
        JLabel brandSub = new JLabel("ENTERPRISE COMMAND");
        brandSub.setForeground(COLOR_TEXT_MUTED);
        brandSub.setFont(LuxeFonts.font("Dialog", Font.BOLD, 9));
        brandSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(brandSub);
        
        sidebar.add(Box.createRigidArea(new Dimension(0, 25)));

        JButton navDashboard=createSidebarNavButton("Dashboard",true);
        JButton navVehicles=createSidebarNavButton("Vehicle Gallery",false);
        JButton navBookings=createSidebarNavButton("Other Reservations",false);
        JButton navPickup=createSidebarNavButton("Pickup / Handover",false);
        JButton navRequests=createSidebarNavButton("Return Requests",false);
        JButton navDaily=createSidebarNavButton("Daily Work Queue",false);
        JButton navApprovals=createSidebarNavButton("Approvals",false);
        JButton navReturns=createSidebarNavButton("Bookings & Returns",false);
        JButton navUsers=createSidebarNavButton("Customers",false);
        JButton navFinance=createSidebarNavButton("Finance",false);
        JButton navMaintenance=createSidebarNavButton("Maintenance",false);
        JButton navAudit=createSidebarNavButton("Administration",false);
        addNavigationGroup(sidebar,"WORKSPACE",navDashboard,navVehicles);
        addNavigationGroup(sidebar,"RENTAL OPERATIONS",navApprovals,navPickup,navRequests,navReturns,navDaily,navBookings);
        addNavigationGroup(sidebar,"CUSTOMER SERVICE",navUsers);
        addNavigationGroup(sidebar,"BUSINESS",navFinance,navMaintenance);
        addNavigationGroup(sidebar,"SYSTEM",navAudit);

        JLabel syncLabel = new JLabel("Live data • Waiting for refresh");
        syncLabel.setForeground(COLOR_TEXT_MUTED);
        syncLabel.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 11));
        this.syncLabel = syncLabel;
        
        JButton logoutBtn = createSidebarNavButton("↪   Logout", false);
        logoutBtn.setForeground(COLOR_ACCENT_RED);
        logoutBtn.addActionListener(e -> {
            boolean confirm = showCyberConfirmDialog("Logout", "Are you sure you want to logout?");
            if (confirm) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });


        JScrollPane navScroll = new JScrollPane(sidebar, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.setBorder(null);
        navScroll.setOpaque(true);
        navScroll.setBackground(COLOR_SIDEBAR);
        navScroll.getViewport().setOpaque(true);
        navScroll.getViewport().setBackground(COLOR_SIDEBAR);
        navScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        navScroll.setPreferredSize(new Dimension(250, 0));
        sidebar.setPreferredSize(null);
        navScroll.getVerticalScrollBar().setUnitIncrement(16);
        // Account actions must stay visible even when the menu is taller than the window.
        JPanel sidebarFooter = new JPanel(new BorderLayout(0,8));
        sidebarFooter.setBackground(COLOR_SIDEBAR);
        sidebarFooter.setBorder(new EmptyBorder(12,18,14,18));
        sidebarFooter.add(syncLabel, BorderLayout.NORTH);
        sidebarFooter.add(logoutBtn, BorderLayout.CENTER);
        JPanel navigationShell = new JPanel(new BorderLayout());
        navigationShell.setBackground(COLOR_SIDEBAR);
        navigationShell.setPreferredSize(new Dimension(250,0));
        navigationShell.add(navScroll, BorderLayout.CENTER);
        navigationShell.add(sidebarFooter, BorderLayout.SOUTH);
        bodyPanel.add(ModernChrome.resizableSidebar(navigationShell, bodyPanel), BorderLayout.WEST);

        // Custom header toolbar removed; use the standard operating-system title bar.
        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setOpaque(false);

        cardLayout = new CardLayout();
        contentContainer = new JPanel(cardLayout);
        contentContainer.setOpaque(true);
        contentContainer.setBackground(COLOR_BG_DARK);

        contentContainer.add(createDashboardOverviewPanel(),"DASHBOARD");
        contentContainer.add(createAdminRentalsPanel(),"APPROVALS");
        JPanel returnsPage=createBookingsTab();
        JPanel requestsPage=ReturnWorkflow.queue(null,id->{
            navReturns.doClick();
            bookingSearchField.setText(id);
            bookingTable.clearSelection();
            for(int i=0;i<bookingTable.getRowCount();i++)if(id.equals(String.valueOf(bookingTable.getValueAt(i,0)))){bookingTable.setRowSelectionInterval(i,i);break;}
            try{updateSelectedBookingWithPenalty();}catch(SQLException ex){showCyberMessageDialog("Error",ex.getMessage());}
        });
        contentContainer.add(returnsPage,"RETURNS");
        contentContainer.add(requestsPage,"REQUESTS");
        contentContainer.add(BusinessOperations.handover(currentUsername),"PICKUP");
        contentContainer.add(DailyOperations.today(),"DAILY");
        contentContainer.add(workspace("Vehicles",createVehiclesTab(),
            "Specifications",EnterpriseTools.vehicles(true),
            "Readiness",DailyOperations.readiness(),
            "Availability",new AvailabilityCalendar(null),
            "Inspections",EnterpriseTools.inspections(),"Damage",BusinessOperations.damage(currentUsername)),"VEHICLES");
        contentContainer.add(workspace("Walk-in",BusinessOperations.walkin(currentUsername),
            "Waiting list",ProOperations.waitlist(currentUsername,true),
            "Extensions",ProOperations.extensions(currentUsername,true),
            "Agreements",EnterpriseTools.agreements(currentUsername,true)),"BOOKINGS");
        contentContainer.add(workspace("Directory",createUsersPanel(),
            "Verification",ProOperations.customers(currentUsername),
            "Licence reminders",ProOperations.licenceReminders(),
            "Support inbox",ClientPortal.support(currentUsername,true),
            "Reviews",ClientPortal.reviews(currentUsername,true)),"USERS");
        contentContainer.add(workspace("Payments & deposits",EnterpriseTools.payments(currentUsername,true),
            "Outstanding balances",DailyOperations.balances(),
            "Expenses",EnterpriseTools.expenses(),
            "Promotions",ProfessionalTools.promotions()),"FINANCE");
        contentContainer.add(workspace("Service history",ProfessionalTools.maintenance(),
            "Appointments",MaintenanceSchedule.panel(),
            "Alerts",EnterpriseTools.alerts()),"MAINTENANCE");
        JPanel adminSettings=ProfessionalTools.panel("Settings & backup");
        JButton backup=new JButton("Open backup settings");
        backup.addActionListener(e->ProfessionalTools.settings(this));
        JPanel settingsBody=new JPanel(new FlowLayout(FlowLayout.LEFT));settingsBody.add(backup);
        adminSettings.add(settingsBody,BorderLayout.CENTER);
        contentContainer.add(workspace("Audit trail",ProfessionalTools.auditPanel(),
            "Diagnostics",ProOperations.help(),
            "Account roles",BusinessOperations.staff(currentUsername),
            "Settings & backup",adminSettings),"AUDIT");

        // Premium image banner with a clear title and supporting typography.
        JPanel heroBanner = createAdminHeroBanner();
        rightContainer.add(heroBanner, BorderLayout.NORTH);
        rightContainer.addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){
                boolean show=Boolean.TRUE.equals(navDashboard.getClientProperty("luxe.active")) && rightContainer.getHeight()>=610;
                if(heroBanner.isVisible()!=show){heroBanner.setVisible(show);rightContainer.revalidate();rightContainer.repaint();}
            }
        });
        rightContainer.add(contentContainer, BorderLayout.CENTER);
        bodyPanel.add(WindowChrome.workspaceScroll(rightContainer), BorderLayout.CENTER);

        mainWrapper.add(bodyPanel, BorderLayout.CENTER);
        add(mainWrapper, BorderLayout.CENTER);
        WindowChrome.install(this);
        SessionTimeout.install(this);
        JButton[] navBtns={navDashboard,navVehicles,navApprovals,navPickup,navRequests,navReturns,navDaily,navBookings,navUsers,navFinance,navMaintenance,navAudit};
        String[] keys={"DASHBOARD","VEHICLES","APPROVALS","PICKUP","REQUESTS","RETURNS","DAILY","BOOKINGS","USERS","FINANCE","MAINTENANCE","AUDIT"};
        for(int i=0;i<navBtns.length;i++){
            final JButton button=navBtns[i];final String key=keys[i];
            button.addActionListener(e->{switchTab(navBtns,button,key);heroBanner.setVisible("DASHBOARD".equals(key)&&rightContainer.getHeight()>=610);rightContainer.revalidate();});
        }
        quickApprovals.addActionListener(e->navApprovals.doClick());
        quickPickup.addActionListener(e->navPickup.doClick());
        quickRequests.addActionListener(e->navRequests.doClick());
        quickReturns.addActionListener(e->navReturns.doClick());
        ApexWorkspace.shortcuts(this,navBtns);

        logAuditAction("Admin Portal Launched Successfully");
        loadAllData();

        Timer realTimePollTimer = new Timer(1500, e -> pollLive());
        realTimePollTimer.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { realTimePollTimer.stop(); }
        });
    }

    private JPanel createAdminHeroBanner() {
        return ModernChrome.hero("MANAGEMENT / WORKSPACE",
                "Fleet overview",
                "Fleet, bookings and performance in one workspace.");
    }

    private void initBackgroundMotionTimer() { /* Static background: no continuous repaint. */ }

    private void initFadeInAnimation() {
        // Disabled for decorated frames: Window.setOpacity requires an undecorated window on many platforms.
    }

    private void showCyberMessageDialog(String title, String message) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(440, 200);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel panel = new JPanel(new BorderLayout(10, 15));
        panel.setBackground(COLOR_BG_DARK);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel msgLbl = new JLabel("<html><body style='font-family: Dialog; color: " + ThemeMode.htmlText() + "; font-size: 13px;'>" + message + "</body></html>");
        panel.add(msgLbl, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);

        JButton okBtn = new JButton("OK");
        stylePrimaryDarkButton(okBtn, COLOR_ACCENT_BLUE);
        okBtn.addActionListener(e -> dialog.dispose());

        btnPanel.add(okBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panel, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private String showCyberInputDialog(String title, String prompt, String initialValue) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(440, 220);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel panel = new JPanel(new BorderLayout(10, 15));
        panel.setBackground(COLOR_BG_DARK);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel promptLbl = new JLabel("<html><body style='font-family: Dialog; color: " + ThemeMode.htmlText() + "; font-size: 13px;'>" + prompt + "</body></html>");
        panel.add(promptLbl, BorderLayout.NORTH);

        JTextField textField = createStyledDarkTextField(20);
        if (initialValue != null) textField.setText(initialValue);
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        centerPanel.add(textField, BorderLayout.CENTER);
        panel.add(centerPanel, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);

        JButton okBtn = new JButton("OK");
        stylePrimaryDarkButton(okBtn, COLOR_ACCENT_BLUE);
        
        JButton cancelBtn = new JButton("Cancel");
        styleSecondaryDarkButton(cancelBtn);

        final String[] result = {null};

        okBtn.addActionListener(e -> {
            result[0] = textField.getText().trim();
            dialog.dispose();
        });

        cancelBtn.addActionListener(e -> {
            result[0] = null;
            dialog.dispose();
        });

        btnPanel.add(okBtn);
        btnPanel.add(cancelBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panel, BorderLayout.CENTER);
        dialog.setVisible(true);
        return result[0];
    }

    private boolean showCyberConfirmDialog(String title, String message) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(420, 180);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel panel = new JPanel(new BorderLayout(10, 15));
        panel.setBackground(COLOR_BG_DARK);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel msgLbl = new JLabel("<html><body style='font-family: Dialog; color: " + ThemeMode.htmlText() + "; font-size: 13px;'>" + message + "</body></html>");
        panel.add(msgLbl, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);

        JButton yesBtn = new JButton("Yes");
        stylePrimaryDarkButton(yesBtn, COLOR_ACCENT_BLUE);
        
        JButton noBtn = new JButton("No");
        styleSecondaryDarkButton(noBtn);

        final boolean[] confirmed = {false};

        yesBtn.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });

        noBtn.addActionListener(e -> {
            confirmed[0] = false;
            dialog.dispose();
        });

        btnPanel.add(yesBtn);
        btnPanel.add(noBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);

        dialog.add(panel, BorderLayout.CENTER);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private void logAuditAction(String action) {
        ProfessionalTools.audit(currentUsername, action);
        if (auditModel != null) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            auditModel.insertRow(0, new Object[]{timestamp, currentUsername, action});
        }
    }

    private void switchTab(JButton[] allBtns, JButton activeBtn, String cardName) {
        for (JButton btn : allBtns) DashboardMotion.selected(btn, btn == activeBtn);
        cardLayout.show(contentContainer, cardName);
    }

    private JPanel workspace(Object... tabs){
        javax.swing.JTabbedPane pane=new javax.swing.JTabbedPane();
        pane.setTabLayoutPolicy(javax.swing.JTabbedPane.SCROLL_TAB_LAYOUT);
        pane.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        for(int i=0;i<tabs.length;i+=2) pane.addTab((String)tabs[i],(Component)tabs[i+1]);
        JPanel outer=new JPanel(new BorderLayout());outer.setBackground(COLOR_BG_DARK);
        outer.setBorder(new EmptyBorder(12,16,16,16));outer.add(pane,BorderLayout.CENTER);
        return outer;
    }

    private void addNavigationGroup(JPanel sidebar,String title,JButton... buttons){
        sidebar.add(ModernChrome.section(title));sidebar.add(Box.createVerticalStrut(5));
        for(JButton button:buttons){sidebar.add(button);sidebar.add(Box.createVerticalStrut(3));}
        sidebar.add(Box.createVerticalStrut(12));
    }

    private JButton createSidebarNavButton(String text, boolean active) {
        JButton btn = new JButton(text.replaceFirst("^[^A-Za-z]+", ""));
        btn.setIcon(new NavIcon(text));btn.setIconTextGap(9);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btn.setPreferredSize(new Dimension(200, 34));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        DashboardMotion.button(btn, COLOR_SIDEBAR, true);
        DashboardMotion.selected(btn, active);
        return btn;
    }

    private JPanel createSolidCardPanel(String titleText) {
        JPanel card = new JPanel(new BorderLayout(15, 15)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(ThemeMode.bg(COLOR_CARD_BG));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2d.setColor(ThemeMode.line(COLOR_CARD_BORDER));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2d.dispose();
            }
        };
        card.setOpaque(true);
        card.setBackground(COLOR_BG_DARK);
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        if (titleText != null && !titleText.isEmpty()) {
            JLabel title = new JLabel(titleText);
            title.setFont(LuxeFonts.font("Dialog", Font.BOLD, 15));
            title.setForeground(COLOR_ACCENT_CYAN);
            card.add(title, BorderLayout.NORTH);
        }
        return card;
    }

    private JButton quickApprovals, quickPickup, quickRequests, quickReturns;

    private JPanel createDashboardOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel kpiPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiPanel.setPreferredSize(new Dimension(0, 71));
        kpiPanel.setOpaque(false);
        totalCountLbl = createCyberMetricCard(kpiPanel, "TOTAL VEHICLES", "0", COLOR_ACCENT_BLUE);
        availableCountLbl = createCyberMetricCard(kpiPanel, "AVAILABLE CARS", "0", COLOR_ACCENT_GREEN);
        rentedCountLbl = createCyberMetricCard(kpiPanel, "RENTED CARS", "0", COLOR_ACCENT_AMBER);
        monthlyRevenueLbl = createCyberMetricCard(kpiPanel, "MONTHLY REVENUE", "Rs. 0.00", COLOR_ACCENT_CYAN);

        JPanel recentCard = createSolidCardPanel("Live Bookings & Activity Monitor ");
        dashboardBookingModel = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Customer", "Start Date", "End Date", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable dashboardBookingTable = new CenteredTable(dashboardBookingModel);
        styleDarkTable(dashboardBookingTable);
        loadAllRentalsToTable(dashboardBookingModel);

        JScrollPane scrollPane = new JScrollPane(dashboardBookingTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        recentCard.add(scrollPane, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(0,8));
        header.setOpaque(false);
        header.add(kpiPanel, BorderLayout.NORTH);
        JPanel quickActions = new JPanel(new GridLayout(1,4,8,0));
        quickActions.setOpaque(false);
        quickApprovals = new JButton("1. Approvals");
        quickPickup = new JButton("2. Pickup");
        quickRequests = new JButton("3. Return Requests");
        quickReturns = new JButton("4. Bookings & Returns");
        styleSecondaryDarkButton(quickPickup);
        styleSecondaryDarkButton(quickRequests);
        stylePrimaryDarkButton(quickApprovals,COLOR_ACCENT_BLUE);
        styleSecondaryDarkButton(quickReturns);
        quickActions.add(quickApprovals);
        quickActions.add(quickPickup);
        quickActions.add(quickRequests);
        quickActions.add(quickReturns);
        header.add(quickActions,BorderLayout.SOUTH);
        panel.add(header, BorderLayout.NORTH);
        JPanel activity = new JPanel(new BorderLayout(12,0));
        activity.setOpaque(false);
        activity.add(recentCard,BorderLayout.CENTER);
        
        // Keep the KPI header and expose the full analytics workspace above recent bookings.
        class OverviewFeed extends JPanel implements javax.swing.Scrollable {
            public Dimension getPreferredScrollableViewportSize(){return new Dimension(800,500);}
            public int getScrollableUnitIncrement(java.awt.Rectangle r,int orientation,int direction){return 18;}
            public int getScrollableBlockIncrement(java.awt.Rectangle r,int orientation,int direction){return Math.max(18,r.height-18);}
            public boolean getScrollableTracksViewportWidth(){return true;}
            public boolean getScrollableTracksViewportHeight(){return false;}
        }
        JPanel feed = new OverviewFeed();
        feed.setLayout(new BoxLayout(feed,BoxLayout.Y_AXIS));
        feed.setOpaque(true);feed.setBackground(COLOR_BG_DARK);
        JPanel analytics=createReportsPanel(true);
        analytics.setPreferredSize(new Dimension(0,410));
        analytics.setMaximumSize(new Dimension(Integer.MAX_VALUE,410));
        activity.setPreferredSize(new Dimension(0,340));
        activity.setMaximumSize(new Dimension(Integer.MAX_VALUE,340));
        feed.add(analytics);feed.add(Box.createVerticalStrut(14));feed.add(activity);
        JScrollPane overviewScroll=new JScrollPane(feed);
        overviewScroll.setBorder(null);
        overviewScroll.getViewport().setBackground(COLOR_BG_DARK);
        overviewScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        overviewScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        overviewScroll.getVerticalScrollBar().setUnitIncrement(18);
        panel.add(overviewScroll, BorderLayout.CENTER);
        return panel;
    }

    private JLabel createCyberMetricCard(JPanel parent, String title, String initVal, Color accentColor) {
        JPanel card = DashboardMotion.metric(accentColor);
        card.setOpaque(true);
        card.setBackground(COLOR_BG_DARK);
        card.setBorder(new EmptyBorder(8, 12, 8, 12));

        JPanel accentBar = new JPanel();
        accentBar.setBackground(accentColor);
        accentBar.setPreferredSize(new Dimension(3, 0));
        card.add(accentBar, BorderLayout.WEST);

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 0));
        textPanel.setOpaque(false);
        textPanel.setBorder(new EmptyBorder(0, 10, 0, 0));

        JLabel titleLbl = DashboardMotion.fitLabel(title, 9);
        titleLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 10));
        titleLbl.setForeground(COLOR_TEXT_MUTED);

        JLabel valLbl = DashboardMotion.fitLabel(initVal, 11);
        valLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 19));
        valLbl.setForeground(COLOR_TEXT_LIGHT);

        textPanel.add(titleLbl);
        textPanel.add(valLbl);
        card.add(textPanel, BorderLayout.CENTER);

        parent.add(card);
        return valLbl;
    }

    private JPanel createUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardWrapper = createSolidCardPanel("Customer Directory & Account Inspection");

        userModel = new DefaultTableModel(new String[]{"Username / Email", "User Type", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable userTable = new CenteredTable(userModel);
        styleDarkTable(userTable);
        loadUsersData();

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toolbar.setOpaque(false);
        
        JButton inspectUserBtn = new JButton("⌕ View Customer Profile");
        JButton refreshUserBtn = new JButton("↻ Refresh");
        
        stylePrimaryDarkButton(inspectUserBtn, COLOR_ACCENT_BLUE);
        styleSecondaryDarkButton(refreshUserBtn);

        inspectUserBtn.addActionListener(e -> {
            int selectedRow = userTable.getSelectedRow();
            if (selectedRow == -1) {
                showCyberMessageDialog("Warning", "Please select a customer from the table!");
                return;
            }
            String email = userModel.getValueAt(selectedRow, 0).toString();
            String type = userModel.getValueAt(selectedRow, 1).toString();
            showCyberMessageDialog("Customer Inspector", "Customer Profile:<br><br>Email: " + email + "<br>Role: " + type + "<br>Status: Active");
        });

        refreshUserBtn.addActionListener(e -> loadUsersData());

        JScrollPane scrollPane = new JScrollPane(userTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        cardWrapper.add(toolbar, BorderLayout.NORTH);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private void loadUsersData() {
        if (userModel == null) return;
        userModel.setRowCount(0);
        try (Connection conn = db.openConnection();
             PreparedStatement pst = conn.prepareStatement("SELECT Email, Type FROM users");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                int type = rs.getInt("Type");
                String role = (type == 1) ? "Administrator" : "Client";
                userModel.addRow(new Object[]{rs.getString("Email"), role, "Active"});
            }
        } catch (Exception e) {
            System.err.println("Customer directory unavailable");
        }
    }

    private JPanel createAuditLogsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardWrapper = createSolidCardPanel("System Audit Trail & Admin Activity Log");

        auditModel = new DefaultTableModel(new String[]{"Timestamp", "Admin User", "Performed Action"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable auditTable = new CenteredTable(auditModel);
        styleDarkTable(auditTable);

        JScrollPane scrollPane = new JScrollPane(auditTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createPromosPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Active Promo Codes & Offers");

        promoModel = new DefaultTableModel(new String[]{"Coupon Code", "Discount (%)", "Valid Until", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable promoTable = new CenteredTable(promoModel);
        styleDarkTable(promoTable);
        promoModel.addRow(new Object[]{"LUXE2026", "20%", "2026-12-31", "Active"});
        promoModel.addRow(new Object[]{"VIPDRIVE", "15%", "2026-09-30", "Active"});

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toolbar.setOpaque(false);
        JButton addPromoBtn = new JButton("➕ Create Promo Code");
        stylePrimaryDarkButton(addPromoBtn, COLOR_ACCENT_BLUE);
        addPromoBtn.addActionListener(e -> {
            String code = showCyberInputDialog("Create Promo Code", "Enter Promo Code:", "");
            if (code != null && !code.trim().isEmpty()) {
                promoModel.addRow(new Object[]{code.toUpperCase(), "15%", "2026-11-30", "Active"});
                logAuditAction("Created new promo code: " + code.toUpperCase());
            }
        });
        toolbar.add(addPromoBtn);

        JScrollPane scrollPane = new JScrollPane(promoTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);
        cardWrapper.add(toolbar, BorderLayout.NORTH);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMaintenancePanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Vehicle Maintenance Schedule");

        maintenanceModel = new DefaultTableModel(new String[]{"Car ID", "Vehicle Model", "Last Service", "Next Due", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable maintenanceTable = new CenteredTable(maintenanceModel);
        styleDarkTable(maintenanceTable);
        maintenanceModel.addRow(new Object[]{"C001", "Audi A6 Sedan", "2026-06-10", "2026-10-10", "Good"});
        maintenanceModel.addRow(new Object[]{"C002", "BMW 5 Series", "2026-05-15", "2026-09-15", "Due for Service"});

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toolbar.setOpaque(false);
        JButton logServiceBtn = new JButton("⚙ Log Service");
        stylePrimaryDarkButton(logServiceBtn, COLOR_ACCENT_BLUE);
        logServiceBtn.addActionListener(e -> logAuditAction("Logged new vehicle service record"));
        toolbar.add(logServiceBtn);

        JScrollPane scrollPane = new JScrollPane(maintenanceTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);
        cardWrapper.add(toolbar, BorderLayout.NORTH);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private Runnable reportRefresh;

    private JPanel createReportsPanel() { return createReportsPanel(false); }

    private JPanel createReportsPanel(boolean embedded) {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(embedded ? new EmptyBorder(0,0,0,0) : new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Analytics & Financial Reports");

        JPanel reportContent = new JPanel(new BorderLayout(15, 15));
        reportContent.setOpaque(false);

        JPanel chartsContainer = new JPanel(new GridLayout(1, 2, 15, 0));
        chartsContainer.setPreferredSize(new Dimension(0, 235));
        chartsContainer.setOpaque(false);

        JPanel barChartPanel = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D d=(Graphics2D)g.create();
                d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=getWidth(), h=getHeight();
                d.setColor(ThemeMode.bg(COLOR_CARD_BG));d.fillRoundRect(0,0,w,h,16,16);
                d.setColor(ThemeMode.fg(COLOR_TEXT_LIGHT));d.setFont(LuxeFonts.font("Dialog", Font.BOLD, 14));d.drawString("Monthly bookings • last 5 months",16,26);
                int[] counts=new int[5];java.time.YearMonth now=java.time.YearMonth.now();
                for(int r=0;bookingModel!=null && r<bookingModel.getRowCount();r++){
                    try{java.time.YearMonth m=java.time.YearMonth.from(LocalDate.parse(String.valueOf(bookingModel.getValueAt(r,3)).substring(0,10)));
                    long i=java.time.temporal.ChronoUnit.MONTHS.between(now.minusMonths(4),m);if(i>=0&&i<5)counts[(int)i]++;}catch(Exception ignored){}
                }
                int max=1;for(int n:counts)max=Math.max(max,n);
                int base=h-35, area=Math.max(0,h-90), slot=Math.max(1,(w-44)/5), bw=Math.min(45,Math.max(1,slot-12));
                d.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 11));
                for(int i=0;i<5;i++){int x=22+i*slot+(slot-bw)/2, bh=counts[i]*area/max;
                    d.setColor(COLOR_ACCENT_BLUE);d.fillRoundRect(x,base-bh,bw,bh,6,6);
                    d.setColor(ThemeMode.fg(COLOR_TEXT_LIGHT));d.drawString(String.valueOf(counts[i]),x+4,base-bh-5);
                    d.setColor(ThemeMode.fg(COLOR_TEXT_MUTED));d.drawString(now.minusMonths(4-i).format(DateTimeFormatter.ofPattern("MMM")),x,base+18);}
                d.dispose();
            }
        };barChartPanel.setOpaque(true);barChartPanel.setBackground(COLOR_CARD_BG);
        JPanel pieChartPanel = new JPanel(){
            protected void paintComponent(Graphics g){super.paintComponent(g);Graphics2D d=(Graphics2D)g.create();
                d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=getWidth(),h=getHeight();d.setColor(ThemeMode.bg(COLOR_CARD_BG));d.fillRoundRect(0,0,w,h,16,16);
                d.setColor(ThemeMode.fg(COLOR_TEXT_LIGHT));d.setFont(LuxeFonts.font("Dialog", Font.BOLD, 14));d.drawString("Fleet availability",16,26);
                int[] counts=new int[3];for(int r=0;carModel!=null&&r<carModel.getRowCount();r++){String st=String.valueOf(carModel.getValueAt(r,5));counts["Available".equalsIgnoreCase(st)?0:"Rented".equalsIgnoreCase(st)?1:2]++;}
                int total=counts[0]+counts[1]+counts[2];int diameter=Math.max(0,Math.min(170,Math.min(h-85,w/2-20))),x=20,y=Math.max(45,(h-diameter)/2);
                Color[] colors={COLOR_ACCENT_GREEN,COLOR_ACCENT_BLUE,COLOR_ACCENT_AMBER};String[] names={"Available","Rented","Other"};
                int angle=0,cumulative=0;
                if(total==0){d.setColor(ThemeMode.line(COLOR_CARD_BORDER));d.fillOval(x,y,diameter,diameter);}
                for(int i=0;i<3;i++){cumulative+=counts[i];int end=total==0?0:(int)Math.round(360.0*cumulative/total);d.setColor(colors[i]);d.fillArc(x,y,diameter,diameter,angle,end-angle);angle=end;
                    int lx=x+diameter+15,ly=y+15+i*27;d.fillRoundRect(lx,ly,10,10,3,3);d.setColor(ThemeMode.fg(COLOR_TEXT_LIGHT));d.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 11));d.drawString(names[i]+": "+counts[i],lx+16,ly+10);}
                d.dispose();}
        };pieChartPanel.setOpaque(true);pieChartPanel.setBackground(COLOR_CARD_BG);
        chartsContainer.add(barChartPanel);chartsContainer.add(pieChartPanel);
        JPanel statsCard=new JPanel(new GridLayout(1,3,15,0));statsCard.setOpaque(false);statsCard.setPreferredSize(new Dimension(0,80));
        statsCard.add(createReportMetricBox("Total Bookings","--",COLOR_ACCENT_BLUE));
        statsCard.add(createReportMetricBox("Fleet Utilization","--",COLOR_ACCENT_GREEN));
        statsCard.add(createReportMetricBox("Avg. Planned Rental Duration","--",COLOR_ACCENT_CYAN));
        Runnable updateReports=()->{int bookings=bookingModel.getRowCount(), fleet=carModel.getRowCount(), rented=0, valid=0;long days=0;
            for(int r=0;r<fleet;r++)if("Rented".equalsIgnoreCase(String.valueOf(carModel.getValueAt(r,5))))rented++;
            for(int r=0;r<bookings;r++){String st=String.valueOf(bookingModel.getValueAt(r,6));if(!"Approved".equalsIgnoreCase(st)&&!"Completed".equalsIgnoreCase(st))continue;
                try{long n=java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(String.valueOf(bookingModel.getValueAt(r,3)).substring(0,10)),LocalDate.parse(String.valueOf(bookingModel.getValueAt(r,4)).substring(0,10)));if(n>=0){days+=n+1;valid++;}}catch(Exception ignored){}}
            ((JLabel)((JPanel)statsCard.getComponent(0)).getComponent(1)).setText(String.valueOf(bookings));
            ((JLabel)((JPanel)statsCard.getComponent(1)).getComponent(1)).setText(fleet==0?"N/A":String.format("%.1f%%",100.0*rented/fleet));
            ((JLabel)((JPanel)statsCard.getComponent(2)).getComponent(1)).setText(valid==0?"N/A":String.format("%.1f days",(double)days/valid));
            chartsContainer.repaint();};
        Runnable previousRefresh=reportRefresh;
        reportRefresh=()->{if(previousRefresh!=null)previousRefresh.run();updateReports.run();};

        JPanel exportPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 5));
        exportPanel.setOpaque(false);
        JButton exportPdfBtn = new JButton("↓ Export Financial PDF");
        JButton exportExcelBtn = new JButton("▥ Export CSV Data");
        
        stylePrimaryDarkButton(exportPdfBtn, COLOR_ACCENT_BLUE);
        styleSecondaryDarkButton(exportExcelBtn);

        exportPdfBtn.addActionListener(e -> {

    boolean success = ReportExporter.exportPDF(
            this, reportContent);

    if (success) {
        logAuditAction("Submitted financial report print job");
    }
});

exportExcelBtn.addActionListener(e -> {

    boolean success = ReportExporter.exportCSV(
            this, bookingModel);

    if (success) {
        logAuditAction("Exported rental booking data CSV");
    }
});

        exportPanel.add(exportPdfBtn);
        exportPanel.add(exportExcelBtn);

        JPanel bottomContainer = new JPanel(new BorderLayout(0, 10));
        bottomContainer.setOpaque(false);
        bottomContainer.add(statsCard, BorderLayout.NORTH);
        bottomContainer.add(exportPanel, BorderLayout.CENTER);

        reportContent.add(chartsContainer, BorderLayout.CENTER);
        reportContent.add(bottomContainer, BorderLayout.SOUTH);

        cardWrapper.add(reportContent, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createReportMetricBox(String title, String value, Color accentColor) {
        JPanel box = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(ThemeMode.bg(COLOR_CARD_BG));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2d.setColor(ThemeMode.line(COLOR_CARD_BORDER));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2d.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(12, 15, 12, 15));
        JLabel titleLbl = DashboardMotion.fitLabel(title, 9);
        titleLbl.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 11));
        titleLbl.setForeground(COLOR_TEXT_MUTED);
        JLabel valLbl = new JLabel(value);
        valLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 16));
        valLbl.setForeground(accentColor);
        box.add(titleLbl, BorderLayout.NORTH);
        box.add(valLbl, BorderLayout.CENTER);
        return box;
    }

    private JPanel createAdminRentalsPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Rental Request Approvals");

        DefaultTableModel model = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Username", "Start Date", "End Date", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        approvalModel = model;
        JTable table = new CenteredTable(model);
        styleDarkTable(table);
        TableRowSorter<DefaultTableModel> pendingSorter=new TableRowSorter<>(model);
        pendingSorter.setRowFilter(RowFilter.regexFilter("(?i)^Pending$",5));
        table.setRowSorter(pendingSorter);
        loadAllRentalsToTable(model);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        btnPanel.setOpaque(false);

        JButton approveBtn = new JButton("✓ Approve Request");
        JButton rejectBtn = new JButton("× Reject Request");
        JButton refreshBtn = new JButton("↻ Refresh");

        stylePrimaryDarkButton(approveBtn, COLOR_ACCENT_GREEN);
        stylePrimaryDarkButton(rejectBtn, COLOR_ACCENT_RED);
        styleSecondaryDarkButton(refreshBtn);

        refreshBtn.addActionListener(e -> { model.setRowCount(0); loadAllRentalsToTable(model); });
        approveBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) { showCyberMessageDialog("Warning", "Please select a booking!"); return; }
            String bookingId = table.getValueAt(selectedRow, 0).toString();
            String carId = table.getValueAt(selectedRow, 1).toString();
            try (Connection conn = db.openConnection()) {
                conn.setAutoCommit(false);
                String checkCarSql = "SELECT Status FROM cars WHERE ID = ? FOR UPDATE";
                String carStatus = "";
                try (PreparedStatement pstCheck = conn.prepareStatement(checkCarSql)) {
                    pstCheck.setString(1, carId);
                    try (ResultSet rs = pstCheck.executeQuery()) { if (rs.next()) carStatus = rs.getString("Status"); }
                }
                try {
                    LocalDate start,end;
                    try(PreparedStatement q=conn.prepareStatement("SELECT StartDate,EndDate FROM rentals WHERE BookingID=? AND CarID=? AND Status='Pending' FOR UPDATE")){
                        q.setString(1,bookingId);q.setString(2,carId);
                        try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Booking no longer pending");start=r.getDate(1).toLocalDate();end=r.getDate(2).toLocalDate();}
                    }
                    if(!Project.AvailabilityRules.free(carStatus,ProfessionalTools.availabilityRows(conn,carId,bookingId),start,end,LocalDate.now()))throw new SQLException("Vehicle unavailable for requested dates.");
                    try(PreparedStatement q=conn.prepareStatement("UPDATE rentals SET Status='Approved' WHERE BookingID=? AND Status='Pending'")){q.setString(1,bookingId);if(q.executeUpdate()!=1)throw new SQLException("Booking no longer pending");}
                    conn.commit();
                }catch(Exception ex){conn.rollback();throw ex;}finally{conn.setAutoCommit(true);}
                showCyberMessageDialog("Success","Booking approved successfully!");
                logAuditAction("Approved Booking ID: "+bookingId+" for Car ID: "+carId);
                model.setRowCount(0); loadAllRentalsToTable(model); loadAllData();
            } catch (Exception ex) { showCyberMessageDialog("Error", "Error: " + ex.getMessage()); }
        });

        rejectBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) { showCyberMessageDialog("Warning", "Please select a booking!"); return; }
            String bookingId = table.getValueAt(selectedRow, 0).toString();
            try (Connection conn = db.openConnection(); PreparedStatement pst = conn.prepareStatement("UPDATE rentals SET Status = 'Rejected' WHERE BookingID = ? AND Status = 'Pending'")) {
                pst.setString(1, bookingId);
                if (pst.executeUpdate() > 0) { 
                    showCyberMessageDialog("Success", "Booking rejected."); 
                    logAuditAction("Rejected Booking ID: " + bookingId);
                    model.setRowCount(0); loadAllRentalsToTable(model); loadAllData(); 
                }
            } catch (Exception ex) { showCyberMessageDialog("Error", "Error: " + ex.getMessage()); }
        });

        btnPanel.add(refreshBtn); btnPanel.add(approveBtn); btnPanel.add(rejectBtn);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        cardWrapper.add(btnPanel, BorderLayout.SOUTH);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private void loadAllRentalsToTable(DefaultTableModel model) {
        String sql = "SELECT BookingID, CarID, Username, StartDate, EndDate, Status FROM rentals";
        try (Connection conn = db.openConnection(); PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                model.addRow(new Object[]{ rs.getString("BookingID"), rs.getString("CarID"), rs.getString("Username"), rs.getString("StartDate"), rs.getString("EndDate"), rs.getString("Status") });
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    private JPanel createVehiclesTab() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Vehicle Fleet Management (10+ Cars Supported) with Image Preview");

        JPanel topActionPanel = new JPanel(new BorderLayout(15, 0));
        topActionPanel.setOpaque(false);
        
        JPanel searchBoxPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBoxPanel.setOpaque(false);
        JLabel searchLbl = new JLabel("⌕ Search:");
        searchLbl.setForeground(COLOR_TEXT_LIGHT);
        searchLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        
        carSearchField = createStyledDarkTextField(18);
        carSearchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterCars(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterCars(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterCars(); }
        });
        searchBoxPanel.add(searchLbl); searchBoxPanel.add(carSearchField);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toolbar.setOpaque(false);
        
        JButton addCarBtn = new JButton("➕ Add Car");
        JButton editCarBtn = new JButton("✏ Edit");
        JButton removeCarBtn = new JButton("× Remove");
        JButton refreshBtn = new JButton("↻ Refresh");

        stylePrimaryDarkButton(addCarBtn, COLOR_ACCENT_RED);
        stylePrimaryDarkButton(editCarBtn, COLOR_BG_DARK);
        stylePrimaryDarkButton(removeCarBtn, new Color(185, 28, 28));
        styleSecondaryDarkButton(refreshBtn);

        toolbar.add(addCarBtn); toolbar.add(editCarBtn); toolbar.add(removeCarBtn); toolbar.add(refreshBtn);
        topActionPanel.add(searchBoxPanel, BorderLayout.NORTH);
        topActionPanel.add(toolbar, BorderLayout.CENTER);

        carModel = new DefaultTableModel(new String[]{"Vehicle Image", "ID", "Brand", "Model", "Price/Day (Rs.)", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
            @Override public Class<?> getColumnClass(int col) { 
                if (col == 0) return ImageIcon.class;
                if (col == 4) return Double.class;
                return Object.class; 
            }
        };
        carTable = new CenteredTable(carModel);
        styleDarkTable(carTable);
        carTable.setRowHeight(56);
        carTable.getColumnModel().getColumn(0).setCellRenderer(new ImageCellRenderer());
        carTable.getColumnModel().getColumn(0).setPreferredWidth(85);

        carSorter = new TableRowSorter<>(carModel);
        carTable.setRowSorter(carSorter);

        JScrollPane scrollPane = new JScrollPane(carTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        cardWrapper.add(topActionPanel, BorderLayout.NORTH);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);

        addCarBtn.addActionListener(e -> {
            new AddCarDialog(this, carController, this::loadAllData).setVisible(true);
            logAuditAction("Opened Add Vehicle Dialog");
        });
        editCarBtn.addActionListener(e -> editSelectedCar());
        removeCarBtn.addActionListener(e -> {
            new RemoveCarDialog(this, carController, this::loadAllData).setVisible(true);
            logAuditAction("Opened Remove Vehicle Dialog");
        });
        refreshBtn.addActionListener(e -> loadAllData());
        return panel;
    }

    private JPanel createBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JPanel cardWrapper = createSolidCardPanel("Bookings & Penalty/Return Management");

        JPanel topActionPanel = new JPanel(new BorderLayout(15, 0));
        topActionPanel.setOpaque(false);
        
        JPanel searchBoxPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBoxPanel.setOpaque(false);
        JLabel searchLbl = new JLabel("⌕ Search:");
        searchLbl.setForeground(COLOR_TEXT_LIGHT);
        searchLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        
        bookingSearchField = createStyledDarkTextField(18);
        bookingSearchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterBookings(); }
        });
        searchBoxPanel.add(searchLbl); searchBoxPanel.add(bookingSearchField);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        toolbar.setOpaque(false);
        
        JButton completeBtn = new JButton("✓ Car Returned & Penalty Calculator");
        JButton cancelBtn = new JButton("× Cancel Booking");
        JButton printBillBtn = new JButton("▤ View Invoice");
        JButton refreshBookingsBtn = new JButton("↻ Refresh");

        stylePrimaryDarkButton(completeBtn, COLOR_ACCENT_RED);
        stylePrimaryDarkButton(cancelBtn, new Color(185, 28, 28));
        stylePrimaryDarkButton(printBillBtn, COLOR_BG_DARK);
        styleSecondaryDarkButton(refreshBookingsBtn);

        toolbar.add(completeBtn); toolbar.add(cancelBtn); toolbar.add(printBillBtn); toolbar.add(refreshBookingsBtn);
        topActionPanel.add(searchBoxPanel, BorderLayout.NORTH);
        topActionPanel.add(toolbar, BorderLayout.CENTER);

        bookingModel = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Customer", "Start Date", "End Date", "Total Price (Rs.)", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
            @Override public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 5) return Double.class;
                return Object.class;
            }
        };
        bookingTable = new CenteredTable(bookingModel);
        styleDarkTable(bookingTable);
        bookingSorter = new TableRowSorter<>(bookingModel);
        bookingTable.setRowSorter(bookingSorter);

        JScrollPane scrollPane = new JScrollPane(bookingTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        cardWrapper.add(topActionPanel, BorderLayout.NORTH);
        cardWrapper.add(scrollPane, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);

        completeBtn.addActionListener(e -> {
            try { updateSelectedBookingWithPenalty(); } catch (SQLException ex) { ex.printStackTrace(); }
        });
        cancelBtn.addActionListener(e -> { try { updateSelectedBookingStatus("Cancelled"); } catch (SQLException ex) { ex.printStackTrace(); } });
        printBillBtn.addActionListener(e -> showBillPreview());
        refreshBookingsBtn.addActionListener(e -> loadBookingsData());
        return panel;
    }

    private static class ImageCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = new JLabel();
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setOpaque(true);
            lbl.setBackground(ThemeMode.bg(isSelected ? new Color(45, 65, 89) : LuxeTheme.PANEL));
            if (value instanceof ImageIcon) {
                lbl.setIcon((ImageIcon) value);
            }
            return lbl;
        }
    }

    private ImageIcon getCarThumbnail(String brand, String model) {
        return VehicleThumbnails.get(brand,model);
    }

    private void styleDarkTable(JTable table) {
        table.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        table.setBackground(LuxeTheme.PANEL);
        table.setForeground(COLOR_TEXT_LIGHT);
        table.setGridColor(COLOR_CARD_BORDER);
        if (table.getRowHeight() < 46) table.setRowHeight(46);
        table.setShowVerticalLines(false);
        table.setOpaque(true);
        
        int statusColumnIndex = table.getColumnCount() - 1;
        if ("Status".equalsIgnoreCase(table.getColumnName(statusColumnIndex))) table.getColumnModel().getColumn(statusColumnIndex).setCellRenderer(new StatusBadge());
        else statusColumnIndex=table.getColumnCount();
        
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel, boolean hasFocus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, r, c);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setBackground(ThemeMode.bg(isSel ? new Color(30, 60, 90) : (r % 2 == 0 ? LuxeTheme.PANEL : new Color(25, 40, 61))));
                lbl.setForeground(ThemeMode.fg(COLOR_TEXT_LIGHT));
                lbl.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
                lbl.setOpaque(true);
                return lbl;
            }
        };
        for (int i = 0; i < statusColumnIndex; i++) { table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer); }
        
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel, boolean hasFocus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, r, c);
                lbl.setBackground(ThemeMode.bg(new Color(13, 23, 38)));
                lbl.setForeground(ThemeMode.fg(COLOR_TEXT_MUTED));
                lbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_CARD_BORDER));
                lbl.setOpaque(true);
                return lbl;
            }
        };
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.getTableHeader().setOpaque(true);
        table.getTableHeader().setPreferredSize(new Dimension(0, 42));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(45, 65, 89));
        table.setSelectionForeground(COLOR_TEXT_LIGHT);
    }

    private JTextField createStyledDarkTextField(int columns) {
        JTextField textField = new JTextField(columns);
        textField.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        textField.setOpaque(true);
        textField.setBackground(new Color(13, 23, 38));
        textField.setForeground(COLOR_TEXT_LIGHT);
        textField.setCaretColor(COLOR_TEXT_LIGHT);
        textField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        return textField;
    }

    private void stylePrimaryDarkButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        DashboardMotion.button(btn, bg, false);
    }

    private void styleSecondaryDarkButton(JButton btn) {
        btn.setBackground(new Color(13, 23, 38));
        btn.setForeground(COLOR_TEXT_LIGHT);
        btn.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        DashboardMotion.button(btn, new Color(21, 34, 54), false);
    }

    private void filterCars() {
        String text = carSearchField.getText().trim();
        carSorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
    }

    private void filterBookings() {
        String text = bookingSearchField.getText().trim();
        bookingSorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
    }

    private void loadAllData() {
        refreshVersion++;
        loadAdminCars();
        loadBookingsData();
        loadUsersData();
        if(reportRefresh!=null)reportRefresh.run();
    }

    private JLabel syncLabel;

    private void pollLive() {
        if(polling || !isDisplayable() || !isEnabled()) return;
        polling=true; final long version=refreshVersion;
        new javax.swing.SwingWorker<LiveRefresh,Void>() {
            protected LiveRefresh doInBackground() throws Exception {return LiveRefresh.read(null);}
            protected void done(){try{
                LiveRefresh x=get();if(!isDisplayable()||version!=refreshVersion)return;
                LiveRefresh.apply(carModel,x.cars);LiveRefresh.apply(bookingModel,x.bookings);LiveRefresh.apply(userModel,x.users);
                LiveRefresh.apply(dashboardBookingModel,LiveRefresh.history(x.bookings,true));LiveRefresh.apply(approvalModel,LiveRefresh.history(x.bookings,true));
                int available=0,rented=0;for(Object[] r:x.cars){if("Available".equalsIgnoreCase(String.valueOf(r[5])))available++;if("Rented".equalsIgnoreCase(String.valueOf(r[5])))rented++;}
                double revenue=0;for(Object[] r:x.bookings){try{LocalDate d=LocalDate.parse(String.valueOf(r[3]).substring(0,10));if(java.time.YearMonth.from(d).equals(java.time.YearMonth.now()) && ("Approved".equalsIgnoreCase(String.valueOf(r[6]))||"Completed".equalsIgnoreCase(String.valueOf(r[6]))))revenue+=((Number)r[5]).doubleValue();}catch(Exception ignored){}}
                totalCountLbl.setText(String.valueOf(x.cars.size()));availableCountLbl.setText(String.valueOf(available));rentedCountLbl.setText(String.valueOf(rented));monthlyRevenueLbl.setText("Rs. "+String.format("%,.2f",revenue));
            if(reportRefresh!=null)reportRefresh.run();
                if(syncLabel!=null){syncLabel.setText("Synced " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));syncLabel.setForeground(ThemeMode.fg(COLOR_ACCENT_GREEN));}
            }catch(Exception ex){if(syncLabel!=null){syncLabel.setText("Refresh unavailable");syncLabel.setForeground(ThemeMode.fg(COLOR_ACCENT_AMBER));}System.err.println("Live refresh unavailable");}finally{polling=false;}}
        }.execute();
    }

    private void loadAdminCars() {
        carModel.setRowCount(0);
        int total = 0, available = 0, rented = 0;
        try {
            ResultSet rs = carController.getAllCars();
            if (rs != null) {
                while (rs.next()) {
                    String brand = rs.getString("Brand");
                    String status = rs.getString("Status");
                    total++;
                    if ("Available".equalsIgnoreCase(status)) available++;
                    else rented++;
                    
                    ImageIcon thumb = getCarThumbnail(brand, rs.getString("Model"));
                    carModel.addRow(new Object[]{ thumb, rs.getString("ID"), brand, rs.getString("Model"), rs.getDouble("PricePerDay"), status });
                }
            }
            if (totalCountLbl != null) totalCountLbl.setText(String.valueOf(total));
            if (availableCountLbl != null) availableCountLbl.setText(String.valueOf(available));
            if (rentedCountLbl != null) rentedCountLbl.setText(String.valueOf(rented));
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void loadBookingsData() {
        if (bookingModel == null) return;
        bookingModel.setRowCount(0);
        double monthlyRev = 0.0;
        int currentMonth = LocalDate.now().getMonthValue();
        int currentYear = LocalDate.now().getYear();

        try {
            if (rentController != null) {
                ResultSet rs = rentController.getAllRentals();
                if (rs != null) {
                    while (rs.next()) {
                        String bid = rs.getString("BookingID");
                        String cid = rs.getString("CarID");
                        String cname = rs.getString("Username");
                        String sDate = rs.getString("StartDate");
                        String eDate = rs.getString("EndDate");
                        double totalPrice = rs.getDouble("TotalPrice");
                        String status = rs.getString("Status");

                        if (sDate != null && !sDate.isEmpty()) {
                            try {
                                LocalDate startDateParsed = LocalDate.parse(sDate.substring(0, 10));
                                if (startDateParsed.getMonthValue() == currentMonth && startDateParsed.getYear() == currentYear) {
                                    if ("Completed".equalsIgnoreCase(status) || "Approved".equalsIgnoreCase(status)) {
                                        monthlyRev += totalPrice;
                                    }
                                }
                            } catch (Exception ignored) {}
                        }

                        double displayPrice = totalPrice;
                        if ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) {
                            displayPrice = 0.0;
                        }

                        bookingModel.addRow(new Object[]{ bid, cid, cname, sDate, eDate, displayPrice, status });
                    }
                }
            }
            if (monthlyRevenueLbl != null) monthlyRevenueLbl.setText("Rs. " + String.format("%,.2f", monthlyRev));
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void editSelectedCar() {
        int selectedRow = carTable.getSelectedRow();
        if (selectedRow == -1) { showCyberMessageDialog("Warning", "Please select a vehicle!"); return; }
        int modelRow = carTable.convertRowIndexToModel(selectedRow);
        String carId = carModel.getValueAt(modelRow, 1).toString();
        String brand = carModel.getValueAt(modelRow, 2).toString();
        String model = carModel.getValueAt(modelRow, 3).toString();
        double price = Double.parseDouble(carModel.getValueAt(modelRow, 4).toString());
        String status = carModel.getValueAt(modelRow, 5).toString();
        new EditCarDialog(this, carController, carId, brand, model, price, status, this::loadAllData).setVisible(true);
        logAuditAction("Edited vehicle ID: " + carId);
    }

    private void updateSelectedBookingWithPenalty() throws SQLException {
        int selectedRow = bookingTable.getSelectedRow();
        if (selectedRow == -1) {
            showCyberMessageDialog("Warning", "Please select a booking from the table!");
            return;
        }
        int modelRow = bookingTable.convertRowIndexToModel(selectedRow);
        String bookingId = bookingModel.getValueAt(modelRow, 0).toString();
        String carId = bookingModel.getValueAt(modelRow, 1).toString();
        if(!"Active".equalsIgnoreCase(String.valueOf(bookingModel.getValueAt(modelRow,6)))){showCyberMessageDialog("Return","Select an active rental.");return;}

        long lateDays=0;
        try{lateDays=Math.max(0,java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(bookingModel.getValueAt(modelRow,4).toString().substring(0,10)),LocalDate.now()));}catch(Exception ignored){}
        String suggested="0";
        if(lateDays>0){String rate=showCyberInputDialog("Late fee estimate","Enter agreed daily late fee (Rs.) for "+lateDays+" overdue days:","0");if(rate==null)return;try{java.math.BigDecimal amount=new java.math.BigDecimal(rate);if(amount.signum()<0)throw new NumberFormatException();suggested=amount.multiply(java.math.BigDecimal.valueOf(lateDays)).setScale(2,java.math.RoundingMode.HALF_UP).toPlainString();}catch(Exception ex){showCyberMessageDialog("Invalid rate","Enter a valid nonnegative daily fee.");return;}}
        String penaltyInput = showCyberInputDialog(
            "Car Return & Penalty Assessment", 
            "Overdue days: "+lateDays+"<br>Confirm total late fee / damage penalty (Rs.):", 
            suggested
        );
        
        if (penaltyInput == null) return;

        double penaltyAmount;
        try { penaltyAmount = Double.parseDouble(penaltyInput.trim()); if(!Double.isFinite(penaltyAmount)||penaltyAmount<0)throw new NumberFormatException(); } catch (NumberFormatException ex) { showCyberMessageDialog("Invalid amount","Enter a valid non-negative penalty.");return; }

        

        String[] inspection=ProfessionalTools.form(this,"Confirm physical return","Odometer km","Fuel percent","Condition notes","Vehicle and keys received (yes)");
        if(inspection==null)return;
        if(!"yes".equalsIgnoreCase(inspection[3])){showCyberMessageDialog("Return","Physical receipt and keys must be confirmed.");return;}
        final java.math.BigDecimal penalty=java.math.BigDecimal.valueOf(penaltyAmount).setScale(2,java.math.RoundingMode.HALF_UP);
        ProfessionalTools.task(this,null,()->{
            ReturnWorkflow.complete(bookingId,currentUsername,Integer.parseInt(inspection[0]),Integer.parseInt(inspection[1]),inspection[2],penalty);
            return true;
        },ok->{showCyberMessageDialog("Success","Vehicle return confirmed. Invoice updated.");loadAllData();});
    }

    private void updateSelectedBookingStatus(String newStatus) throws SQLException {
        int selectedRow = bookingTable.getSelectedRow();
        if (selectedRow == -1) { showCyberMessageDialog("Warning", "Please select a booking!"); return; }
        int modelRow = bookingTable.convertRowIndexToModel(selectedRow);
        String bookingId = bookingModel.getValueAt(modelRow, 0).toString();
        String carId = bookingModel.getValueAt(modelRow, 1).toString();
        
        try (Connection conn = db.openConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement pst1 = conn.prepareStatement("UPDATE rentals SET Status = ? WHERE BookingID = ? AND Status IN ('Pending','Approved')")) {
                    pst1.setString(1, newStatus); pst1.setString(2, bookingId); if(pst1.executeUpdate()!=1)throw new SQLException("Booking already closed or unavailable.");
                }
                if ("Completed".equalsIgnoreCase(newStatus) || "Cancelled".equalsIgnoreCase(newStatus) || "Rejected".equalsIgnoreCase(newStatus)) {
                    try (PreparedStatement pst2 = conn.prepareStatement("UPDATE cars SET Status = 'Available' WHERE ID = ? AND Status='Rented' AND NOT EXISTS (SELECT 1 FROM rentals WHERE CarID=cars.ID AND Status='Active')")) {
                        pst2.setString(1, carId); pst2.executeUpdate();
                    }
                }
                conn.commit();
                
            } catch (Exception ex) { conn.rollback(); throw ex; } finally { conn.setAutoCommit(true); }
            showCyberMessageDialog("Success", "Booking status updated to " + newStatus + "!");
            logAuditAction("Updated Booking " + bookingId + " status to " + newStatus);
            loadAllData();
        } catch (Exception ex) { showCyberMessageDialog("Error", "Error: " + ex.getMessage()); }
    }

    private void showBillPreview() {
        int selectedRow = bookingTable.getSelectedRow();
        if (selectedRow == -1) { showCyberMessageDialog("Warning", "Please select a booking!"); return; }
        int modelRow = bookingTable.convertRowIndexToModel(selectedRow);
        String bookingId = bookingModel.getValueAt(modelRow, 0).toString();
        String carId = bookingModel.getValueAt(modelRow, 1).toString();
        String customer = bookingModel.getValueAt(modelRow, 2).toString();
        String startDate = bookingModel.getValueAt(modelRow, 3).toString();
        String endDate = bookingModel.getValueAt(modelRow, 4).toString();
        String status = bookingModel.getValueAt(modelRow, 6).toString();
        
        double rawPrice = 0.0;
        try { rawPrice = Double.parseDouble(bookingModel.getValueAt(modelRow, 5).toString()); } catch (Exception e) { rawPrice = 0.0; }
        
        if ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) {
            rawPrice = 0.0;
        }

        String totalPriceFormatted = String.format("%,.2f", rawPrice);
        JDialog previewDialog = new JDialog(this, "Invoice Preview - " + bookingId, true);
        previewDialog.setSize(460, 560);
        previewDialog.setLocationRelativeTo(this);
        previewDialog.setLayout(new BorderLayout());

        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><body style='font-family: Dialog; padding: 20px; background-color: #060b19; color: #f0f4ff;'>")
                   .append("<div style='background: #121b30; padding: 20px; border-radius: 12px; border: 1px solid #38bdf8;'>")
                   .append("<h2 style='text-align: center; color: #06b6d4; margin-bottom: 5px;'>LUXE RENT PORTAL</h2>")
                   .append("<p style='text-align: center; font-size: 11px; color: #94a3b8; margin-top: 0;'>OFFICIAL TAX RECEIPT & INVOICE</p><hr style='border-color: #334155;'>")
                   .append("<p><b>Booking ID:</b> ").append(bookingId).append("</p>")
                   .append("<p><b>Customer Email:</b> ").append(customer).append("</p>")
                   .append("<p><b>Car ID:</b> ").append(carId).append("</p>")
                   .append("<p><b>Rental Period:</b> ").append(startDate).append(" to ").append(endDate).append("</p>")
                   .append("<p><b>Status:</b> ").append(status).append("</p><hr style='border-color: #334155;'>")
                   .append("<h3 style='text-align: right; color: #06b6d4;'>Total Amount: Rs. ").append(totalPriceFormatted).append("</h3>")
                   .append("</div></body></html>");

        JEditorPane editorPane = new JEditorPane("text/html", htmlContent.toString());
        editorPane.setEditable(false);
        editorPane.setBackground(COLOR_BG_DARK);
        previewDialog.add(new JScrollPane(editorPane), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(COLOR_BG_DARK);
        JButton printNowBtn = new JButton("Print Official Invoice");
        stylePrimaryDarkButton(printNowBtn, COLOR_ACCENT_BLUE);
        printNowBtn.addActionListener(e -> {
            try { 
                editorPane.print(); 
                logAuditAction("Printed invoice for Booking ID: " + bookingId);
            } catch (PrinterException pe) { 
                showCyberMessageDialog("Error", "Print failed"); 
            }
        });
        buttonPanel.add(printNowBtn);
        previewDialog.add(buttonPanel, BorderLayout.SOUTH);
        previewDialog.setVisible(true);
    }
}