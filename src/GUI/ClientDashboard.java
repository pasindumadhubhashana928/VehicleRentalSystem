package GUI;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.PreparedStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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

public class ClientDashboard extends JFrame {
    private final CarController carController;
    private final RentController rentController;
    private final database db;
    private final String currentUsername;
    
    private boolean polling;
    private long refreshVersion;
    private DefaultTableModel historyModel; 
    private DefaultTableModel dashboardClientModel; 

    private JPanel contentPanel;
    private CardLayout cardLayout;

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

    private String selectedCarId = "";
    private double selectedPricePerDay = 0.0;
    private double currentFinalTotal = 0.0;
    private JTextField bookingIdTxt; 
    private javax.swing.JTable browseTable;
    private javax.swing.JTabbedPane browseTabs;
    private DefaultTableModel carTableModel; 
    private TableRowSorter<DefaultTableModel> carSorter;
    private JComboBox<String> brandFilterCombo;

    private JLabel totalCarsLbl, availableCarsLbl, myActiveBookingsLbl, myLoyaltyPointsLbl;
    private int backgroundAnimationOffset = 0;
    private Point dragMousePoint = null;
    private boolean isMaximized = false;
    private Rectangle normalBounds = new Rectangle(100, 100, 1440, 880);

    public ClientDashboard(String username) {
        super("LUXE RENT  //  CLIENT PORTAL — " + (username != null ? username.toUpperCase() : "CUSTOMER") );
        setUndecorated(false); // Native Windows frame supports snap and taskbar restore.
        this.currentUsername = username != null ? username : "Customer";
        db = new database();
        this.carController = new CarController(db);
        this.rentController = new RentController(db);

        setSize(1440, 880);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        initFadeInAnimation();
        initBackgroundMotionTimer();

        setLayout(new BorderLayout());

        try {
            java.net.URL imgUrl = getClass().getResource("/images/audi.png");
            if (imgUrl != null) {
                Image icon = Toolkit.getDefaultToolkit().getImage(imgUrl);
                setIconImage(icon);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // --- VEHICLE RENTAL IMAGE BACKGROUND ---
        // Put vehicle_background.png inside src/images/ (classpath: /images/vehicle_background.png).
        java.net.URL backgroundUrl = getClass().getResource("/images/8.jpg");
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
        
        JLabel brandSub = new JLabel("CLIENT PORTAL");
        brandSub.setForeground(COLOR_TEXT_MUTED);
        brandSub.setFont(LuxeFonts.font("Dialog", Font.BOLD, 9));
        brandSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(Box.createVerticalStrut(6));
        sidebar.add(brandSub);
        
        sidebar.add(Box.createRigidArea(new Dimension(0, 30)));

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setOpaque(true);
        contentPanel.setBackground(COLOR_BG_DARK);

        JPanel dashboardPanel = createDashboardOverviewPanel();
        JPanel browseAndRentPanel = createBrowseAndRentPanel();
        JPanel historyPanel = createHistoryPanel();
        JPanel profilePanel = createProfilePanel();

        contentPanel.add(dashboardPanel, "DASHBOARD");
        contentPanel.add(workspace("Browse & rent",browseAndRentPanel,"Explore & favourites",ClientPortal.explore(currentUsername,this::selectVehicleForReservation),"Waiting list",ProOperations.waitlist(currentUsername,false)), "BROWSE_RENT");
        contentPanel.add(workspace("Booking history",historyPanel,"Return requests",ReturnWorkflow.queue(currentUsername,null),"Extensions",ProOperations.extensions(currentUsername,false),"Agreements",EnterpriseTools.agreements(currentUsername,false),"Payments",EnterpriseTools.payments(currentUsername,false),"Journey & reminders",ClientPortal.journey(currentUsername),"Reviews",ClientPortal.reviews(currentUsername,false)), "HISTORY");
        contentPanel.add(workspace("Account",profilePanel,"Security",ClientPortal.security(currentUsername),"Support",ClientPortal.support(currentUsername,false)), "PROFILE");

        JButton navDashboard = createSidebarNavButton("▥   Dashboard", true);
        JButton navBrowse = createSidebarNavButton("◆   Browse & Rent", false);
        
        JButton navHistory = createSidebarNavButton("My rentals", false);
        JButton navProfile = createSidebarNavButton("●   My Profile", false);

        sidebar.add(ModernChrome.section("WORKSPACE"));
        sidebar.add(Box.createVerticalStrut(5));
        sidebar.add(navDashboard); sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        sidebar.add(navBrowse); sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        
        sidebar.add(navHistory); sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        sidebar.add(navProfile);
        JLabel syncLabel = new JLabel("Live data • Waiting for refresh");
        syncLabel.setForeground(COLOR_TEXT_MUTED);
        syncLabel.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 11));
        this.syncLabel = syncLabel;
        
        JButton logoutBtn = createSidebarNavButton("↪   Logout", false);
        logoutBtn.setForeground(COLOR_ACCENT_RED);
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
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

        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setOpaque(false);

        // Premium vehicle hero banner above the client dashboard content.
        JPanel heroBanner = createClientHeroBanner();
        rightContainer.add(heroBanner, BorderLayout.NORTH);
        rightContainer.addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){
                boolean show=Boolean.TRUE.equals(navDashboard.getClientProperty("luxe.active"))&&rightContainer.getHeight()>=610;
                if(heroBanner.isVisible()!=show){heroBanner.setVisible(show);rightContainer.revalidate();rightContainer.repaint();}
            }
        });
        rightContainer.add(contentPanel, BorderLayout.CENTER);
        bodyPanel.add(WindowChrome.workspaceScroll(rightContainer), BorderLayout.CENTER);

        mainWrapper.add(bodyPanel, BorderLayout.CENTER);
        add(mainWrapper, BorderLayout.CENTER);
        WindowChrome.install(this);
        SessionTimeout.install(this);
        ApexWorkspace.shortcuts(this,navDashboard,navBrowse,navHistory,navProfile);

        JButton[] navBtns = {navDashboard, navBrowse, navHistory, navProfile};

        navDashboard.addActionListener(e -> {
            switchTab(navBtns, navDashboard);
            heroBanner.setVisible(true && rightContainer.getHeight()>=610);rightContainer.revalidate();
            cardLayout.show(contentPanel, "DASHBOARD");
            refreshDashboardStats();
            refreshDashboardTable();
        });
        navBrowse.addActionListener(e -> {
            switchTab(navBtns, navBrowse);
            heroBanner.setVisible(false && rightContainer.getHeight()>=610);rightContainer.revalidate();
            cardLayout.show(contentPanel, "BROWSE_RENT");
            refreshBookingId(); 
            refreshCarTable();
        });
        navHistory.addActionListener(e -> {
            switchTab(navBtns, navHistory);
            heroBanner.setVisible(false && rightContainer.getHeight()>=610);rightContainer.revalidate();
            cardLayout.show(contentPanel, "HISTORY");
            refreshHistory(); 
        });
        navProfile.addActionListener(e -> {
            switchTab(navBtns, navProfile);
            heroBanner.setVisible(false && rightContainer.getHeight()>=610);rightContainer.revalidate();
            cardLayout.show(contentPanel, "PROFILE");
        });

        cardLayout.show(contentPanel, "DASHBOARD");
        refreshDashboardStats();
        refreshBookingId();
        refreshCarTable();
        refreshDashboardTable();

        Timer realTimePollTimer = new Timer(1500, e -> pollLive());
        realTimePollTimer.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { realTimePollTimer.stop(); }
        });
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


    private JPanel createClientHeroBanner() {
        return ModernChrome.hero("MEMBER / WORKSPACE",
                "Your rental overview",
                "Explore the fleet and manage your rentals.");
    }

    private JPanel workspace(Object... tabs){
        javax.swing.JTabbedPane pane=new javax.swing.JTabbedPane();
        pane.setTabLayoutPolicy(javax.swing.JTabbedPane.SCROLL_TAB_LAYOUT);
        pane.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));
        if("Browse & rent".equals(tabs[0]))browseTabs=pane;
        for(int i=0;i<tabs.length;i+=2)pane.addTab((String)tabs[i],(Component)tabs[i+1]);
        JPanel outer=new JPanel(new BorderLayout());outer.setBackground(COLOR_BG_DARK);
        outer.setBorder(new EmptyBorder(12,16,16,16));outer.add(pane,BorderLayout.CENTER);
        return outer;
    }

    private void switchTab(JButton[] allBtns, JButton activeBtn) {
        for (JButton btn : allBtns) DashboardMotion.selected(btn, btn == activeBtn);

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

    private JLabel syncLabel;

    private void pollLive() {
        if(polling||!isDisplayable()||!isEnabled())return;
        polling=true;final long version=refreshVersion;
        new javax.swing.SwingWorker<LiveRefresh,Void>(){
            protected LiveRefresh doInBackground() throws Exception{return LiveRefresh.read(currentUsername);}
            protected void done(){try{LiveRefresh x=get();if(!isDisplayable()||version!=refreshVersion)return;
                LiveRefresh.apply(carTableModel,x.cars);LiveRefresh.apply(historyModel,LiveRefresh.history(x.bookings,false));LiveRefresh.apply(dashboardClientModel,LiveRefresh.history(x.bookings,false));
                int available=0,active=0;double spent=0;for(Object[] r:x.cars)if("Available".equalsIgnoreCase(String.valueOf(r[5])))available++;
                for(Object[] r:x.bookings){String st=String.valueOf(r[6]);if("Approved".equalsIgnoreCase(st)||"Pending".equalsIgnoreCase(st)||"Active".equalsIgnoreCase(st))active++;if("Approved".equalsIgnoreCase(st)||"Completed".equalsIgnoreCase(st))spent+=((Number)r[5]).doubleValue();}
                totalCarsLbl.setText(String.valueOf(x.cars.size()));availableCarsLbl.setText(String.valueOf(available));myActiveBookingsLbl.setText(String.valueOf(active));myLoyaltyPointsLbl.setText(((int)(spent/1000)*10)+" pts");
            if(syncLabel!=null){syncLabel.setText("Synced " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));syncLabel.setForeground(ThemeMode.fg(COLOR_ACCENT_GREEN));}
            }catch(Exception ex){if(syncLabel!=null){syncLabel.setText("Refresh unavailable");syncLabel.setForeground(ThemeMode.fg(COLOR_ACCENT_AMBER));}System.err.println("Live refresh unavailable");}finally{polling=false;}}
        }.execute();
    }

    private void refreshBookingId() {
        if (bookingIdTxt != null) {
            try {
                bookingIdTxt.setText(rentController.generateBookingId());
            } catch (Exception ex) {
                bookingIdTxt.setText("Unavailable");
            }
        }
    }

    private void refreshCarTable() {
        refreshVersion++;
        if (carTableModel != null) {
            carTableModel.setRowCount(0);
            loadCarsToTable(carTableModel);
        }
    }

    private void refreshHistory() {
        refreshVersion++;
        if (historyModel != null) {
            historyModel.setRowCount(0);
            loadHistoryToTable(historyModel);
        }
    }

    private void refreshDashboardTable() {
        if (dashboardClientModel != null) {
            dashboardClientModel.setRowCount(0);
            loadHistoryToTable(dashboardClientModel);
        }
    }

    private JPanel createDashboardOverviewPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel kpiPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiPanel.setPreferredSize(new Dimension(0, 71));
        kpiPanel.setOpaque(false);
        
        totalCarsLbl = createCyberMetricCard(kpiPanel, "TOTAL FLEET", "0", COLOR_ACCENT_BLUE);
        availableCarsLbl = createCyberMetricCard(kpiPanel, "AVAILABLE CARS", "0", COLOR_ACCENT_GREEN);
        myActiveBookingsLbl = createCyberMetricCard(kpiPanel, "MY ACTIVE BOOKINGS", "0", COLOR_ACCENT_AMBER);
        myLoyaltyPointsLbl = createCyberMetricCard(kpiPanel, "LOYALTY POINTS", "0 pts", COLOR_ACCENT_CYAN);

        JPanel recentCard = createSolidCardPanel("My recent bookings");
        
        dashboardClientModel = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Start Date", "End Date", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable dashboardClientTable = new CenteredTable(dashboardClientModel);
        styleDarkTable(dashboardClientTable);
        loadHistoryToTable(dashboardClientModel);

        JScrollPane scrollPane = new JScrollPane(dashboardClientTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);
        recentCard.add(scrollPane, BorderLayout.CENTER);

        panel.add(kpiPanel, BorderLayout.NORTH);
        JPanel activity = new JPanel(new BorderLayout(0,10));
        activity.setOpaque(false);
        activity.add(recentCard,BorderLayout.CENTER);
        activity.add(ApexWorkspace.fleetGauge(totalCarsLbl,availableCarsLbl),BorderLayout.NORTH);
        panel.add(activity, BorderLayout.CENTER);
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

    private void refreshDashboardStats() {
        int totalCars = 0, availableCars = 0, activeBookings = 0;
        double totalSpent = 0.0;

        try {
            ResultSet rsCars = carController.getAllCars();
            if (rsCars != null) {
                while (rsCars.next()) {
                    totalCars++;
                    if ("Available".equalsIgnoreCase(rsCars.getString("Status"))) {
                        availableCars++;
                    }
                }
            }

            PreparedStatement pstRent = db.getConnection().prepareStatement("SELECT Status, TotalPrice FROM rentals WHERE Username = ?");
            pstRent.setString(1, currentUsername);
            ResultSet rsRent = pstRent.executeQuery();
            while (rsRent.next()) {
                String status = rsRent.getString("Status");
                double price = rsRent.getDouble("TotalPrice");
                
                if ("Approved".equalsIgnoreCase(status) || "Pending".equalsIgnoreCase(status)) {
                    activeBookings++;
                }
                if ("Completed".equalsIgnoreCase(status) || "Approved".equalsIgnoreCase(status)) {
                    totalSpent += price;
                }
            }

            int loyaltyPoints = (int)(totalSpent / 1000) * 10;

            if (totalCarsLbl != null) totalCarsLbl.setText(String.valueOf(totalCars));
            if (availableCarsLbl != null) availableCarsLbl.setText(String.valueOf(availableCars));
            if (myActiveBookingsLbl != null) myActiveBookingsLbl.setText(String.valueOf(activeBookings));
            if (myLoyaltyPointsLbl != null) myLoyaltyPointsLbl.setText(loyaltyPoints + " pts");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private JPanel createBrowseAndRentPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardWrapper = createSolidCardPanel("Reserve a vehicle");

        JPanel filterToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterToolbar.setOpaque(false);
        filterToolbar.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel filterLbl = new JLabel("Filter Brand:");
        filterLbl.setForeground(COLOR_TEXT_LIGHT);
        filterLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));

        brandFilterCombo = new JComboBox<>(new String[]{"All Brands", "Audi", "BMW", "Mercedes", "Toyota", "Honda", "Porsche", "Lexus", "Range Rover", "Tesla"});
        brandFilterCombo.setBackground(COLOR_SIDEBAR);
        brandFilterCombo.setForeground(COLOR_TEXT_LIGHT);
        brandFilterCombo.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 12));
        brandFilterCombo.addActionListener(e -> filterCarsByBrand());

        filterToolbar.add(filterLbl);
        filterToolbar.add(brandFilterCombo);

        carTableModel = new DefaultTableModel(new String[]{"Vehicle Image", "ID", "Brand", "Model", "Price/Day (Rs.)", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return ImageIcon.class;
                if (columnIndex == 4) return Double.class;
                return Object.class;
            }
        };
        JTable table = new CenteredTable(carTableModel);browseTable=table;
        styleDarkTable(table);
        table.setRowHeight(56); 
        table.getColumnModel().getColumn(0).setCellRenderer(new ImageCellRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(85);

        carSorter = new TableRowSorter<>(carTableModel);
        table.setRowSorter(carSorter);
        
        loadCarsToTable(carTableModel);

        JPanel bottomActionCard = new JPanel(new GridBagLayout());
        bottomActionCard.setOpaque(false);
        bottomActionCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_CARD_BORDER),
            new EmptyBorder(12, 0, 0, 0)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.25;

        bookingIdTxt = createStyledDarkTextField(10);
        bookingIdTxt.setEditable(false);
        refreshBookingId();

        JTextField selectedCarIdTxt = createStyledDarkTextField(10);
        selectedCarIdTxt.setEditable(false);

        JTextField pricePerDayTxt = createStyledDarkTextField(10);
        pricePerDayTxt.setText("0.00");
        pricePerDayTxt.setEditable(false);

        JTextField startDateTxt = createStyledDarkTextField(10);
        startDateTxt.setText(LocalDate.now().toString());

        JTextField endDateTxt = createStyledDarkTextField(10);
        endDateTxt.setText(LocalDate.now().plusDays(3).toString());

        startDateTxt.setText("");endDateTxt.setText("");
        startDateTxt.setEditable(false);endDateTxt.setEditable(false);
        BookingCalendar bookingCalendar=new BookingCalendar((start,end)->{
            startDateTxt.setText(start==null?"":start.toString());
            endDateTxt.setText(end==null?"":end.toString());
        });

        JTextField promoCodeTxt = createStyledDarkTextField(10);

        JLabel calculatedPriceLbl = new JLabel("Total Estimated Price: Rs. 0.00 | Days: 0");
        calculatedPriceLbl.setForeground(COLOR_ACCENT_GREEN);
        calculatedPriceLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 13));

        JButton calcBtn = new JButton("Apply coupon");
        JButton submitRentBtn = new JButton("Reserve vehicle");
        styleSecondaryDarkButton(calcBtn);
        stylePrimaryDarkButton(submitRentBtn, COLOR_ACCENT_BLUE);

        table.getSelectionModel().addListSelectionListener(e -> {
            if(!e.getValueIsAdjusting() && table.getSelectedRow()==-1){selectedCarId="";selectedPricePerDay=0;selectedCarIdTxt.setText("");pricePerDayTxt.setText("0.00");}
            if (!e.getValueIsAdjusting() && table.getSelectedRow() != -1) {
                int viewRow = table.getSelectedRow();
                int modelRow = table.convertRowIndexToModel(viewRow);
                
                Object idObj = carTableModel.getValueAt(modelRow, 1);
                selectedCarId = idObj != null ? idObj.toString().trim() : "";
                
                Object rawPriceObj = carTableModel.getValueAt(modelRow, 4);
                if (rawPriceObj instanceof Number) {
                    selectedPricePerDay = ((Number) rawPriceObj).doubleValue();
                } else {
                    String clean = rawPriceObj != null ? rawPriceObj.toString().replaceAll("[^\\d.]", "") : "0";
                    try { selectedPricePerDay = Double.parseDouble(clean); } catch (Exception ex) { selectedPricePerDay = 0.0; }
                }

                selectedCarIdTxt.setText(selectedCarId);
                pricePerDayTxt.setText(String.format("%.2f", selectedPricePerDay));
            }
        });

        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())bookingCalendar.selectVehicle(table.getSelectedRow()<0?"":String.valueOf(table.getValueAt(table.getSelectedRow(),1)).trim());});

        Runnable doCalculate = () -> {
            try {
                if (selectedCarId == null || selectedCarId.trim().isEmpty()) {
                    calculatedPriceLbl.setText("! Select a car from table first!");
                    return;
                }

                double priceToUse = selectedPricePerDay;
                if (priceToUse <= 0) {
                    try {
                        priceToUse = Double.parseDouble(pricePerDayTxt.getText().trim().replaceAll("[^\\d.]", ""));
                    } catch (Exception ignored) {}
                }

                if (priceToUse <= 0) {
                    calculatedPriceLbl.setText("! Price/Day is 0!");
                    return;
                }

                LocalDate start = LocalDate.parse(startDateTxt.getText().trim());
                LocalDate end = LocalDate.parse(endDateTxt.getText().trim());
                long days = Project.RentalRules.days(start,end,LocalDate.now());
                if (days <= 0) {
                    calculatedPriceLbl.setText("! End Date must be after Start Date!");
                    return;
                }

                double baseTotal = days * priceToUse;
                double discountPercent = 0.0;

                String coupon = promoCodeTxt.getText().trim().toUpperCase();
                try (Connection c = ProfessionalTools.connection()) {
                    discountPercent = ProfessionalTools.discount(c, coupon).doubleValue();
                }
                if (start.isBefore(LocalDate.now())) throw new IllegalArgumentException("Past date");

                double discountAmount = (baseTotal * discountPercent) / 100.0;
                currentFinalTotal = baseTotal - discountAmount;

                if (discountPercent > 0) {
                    calculatedPriceLbl.setText(String.format("✓ Discount Applied (%s)! Final Price: Rs. %.2f (Saved Rs. %.2f)", coupon, currentFinalTotal, discountAmount));
                } else {
                    calculatedPriceLbl.setText(String.format("Total Price: Rs. %.2f | Days: %d", currentFinalTotal, days));
                }

            } catch (Exception ex) {
                calculatedPriceLbl.setText("× Check dates (YYYY-MM-DD) or price!");
            }
        };

        Runnable liveEstimate=()->{
            try {
                if(selectedCarId==null||selectedCarId.isBlank()){calculatedPriceLbl.setText("Select a vehicle");return;}
                LocalDate start=LocalDate.parse(startDateTxt.getText().trim()),end=LocalDate.parse(endDateTxt.getText().trim());
                long days=Project.RentalRules.days(start,end,LocalDate.now());
                if(days<=0||start.isBefore(LocalDate.now()))throw new IllegalArgumentException();
                calculatedPriceLbl.setText(String.format("Rs. %,.2f / %d days%s",days*selectedPricePerDay,days,promoCodeTxt.getText().isBlank()?"":" (before coupon)"));
            }catch(Exception ex){calculatedPriceLbl.setText("Choose valid rental dates");}
        };
        ClientPortal.listen(startDateTxt,liveEstimate);ClientPortal.listen(endDateTxt,liveEstimate);ClientPortal.listen(promoCodeTxt,liveEstimate);
        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())javax.swing.SwingUtilities.invokeLater(liveEstimate);});
        calcBtn.addActionListener(e -> doCalculate.run());

        submitRentBtn.addActionListener(e -> {
            if (selectedCarId == null || selectedCarId.trim().isEmpty()) {
                showCyberMessageDialog("Warning", "Please select a car from the table first!");
                return;
            }
            if(startDateTxt.getText().isBlank()||endDateTxt.getText().isBlank()){showCyberMessageDialog("Choose dates","Select pickup and return dates in the calendar.");return;}
            final String id = bookingIdTxt.getText().trim(), car = selectedCarId;
            final String from = startDateTxt.getText().trim(), to = endDateTxt.getText().trim(), coupon = promoCodeTxt.getText().trim();
            ProfessionalTools.task(this, submitRentBtn, () -> ProfessionalTools.reserve(car, currentUsername, from, to, coupon), result -> {
                showCyberMessageDialog("Success", "Reservation submitted!<br>Booking ID: " + result.id() + "<br>Total Fare: Rs. " + result.total());
                refreshCarTable(); refreshBookingId(); refreshHistory(); refreshDashboardTable(); refreshDashboardStats();
                selectedCarIdTxt.setText(""); pricePerDayTxt.setText("0.00"); promoCodeTxt.setText(""); selectedCarId = ""; bookingCalendar.selectVehicle(""); table.clearSelection();
                calculatedPriceLbl.setText("Total Estimated Price: Rs. 0.00 | Days: 0");
            });
        });

        int r = 0;
        addFormRow(bottomActionCard, gbc, r++, "Booking ID:", bookingIdTxt, "Selected Car ID:", selectedCarIdTxt);
        addFormRow(bottomActionCard, gbc, r++, "Price/Day (Rs.):", pricePerDayTxt, "Start Date (YYYY-MM-DD):", startDateTxt);
        addFormRow(bottomActionCard, gbc, r++, "End Date (YYYY-MM-DD):", endDateTxt, "Promo Code (Optional):", promoCodeTxt);
        
        gbc.gridx = 0; gbc.gridy = r; bottomActionCard.add(calcBtn, gbc);
        gbc.gridx = 1; gbc.gridy = r; gbc.gridwidth = 2; bottomActionCard.add(calculatedPriceLbl, gbc);
        gbc.gridx = 3; gbc.gridy = r; gbc.gridwidth = 1; bottomActionCard.add(submitRentBtn, gbc);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setOpaque(false);
        centerContainer.add(filterToolbar, BorderLayout.NORTH);
        centerContainer.add(scrollPane, BorderLayout.CENTER);
        centerContainer.add(bookingCalendar,BorderLayout.EAST);

        cardWrapper.add(centerContainer, BorderLayout.CENTER);
        cardWrapper.add(bottomActionCard, BorderLayout.SOUTH);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private void selectVehicleForReservation(String id){
        if(browseTable==null||browseTabs==null)return;
        browseTabs.setSelectedIndex(0);
        brandFilterCombo.setSelectedIndex(0);
        for(int i=0;i<carTableModel.getRowCount();i++)if(id.equals(String.valueOf(carTableModel.getValueAt(i,1)))){
            int view=browseTable.convertRowIndexToView(i);if(view>=0){browseTable.setRowSelectionInterval(view,view);browseTable.scrollRectToVisible(browseTable.getCellRect(view,0,true));return;}
        }
        showCyberMessageDialog("Vehicle unavailable","Refresh the vehicle list and try again.");
    }

    private void filterCarsByBrand() {
        if (carSorter == null || brandFilterCombo == null) return;
        String selected = (String) brandFilterCombo.getSelectedItem();
        if (selected == null || "All Brands".equalsIgnoreCase(selected)) {
            carSorter.setRowFilter(null);
        } else {
            carSorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(selected), 2));
        }
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardWrapper = createSolidCardPanel("My bookings and receipts");

        historyModel = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Start Date", "End Date", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new CenteredTable(historyModel);
        styleDarkTable(table);
        refreshHistory();

        JPanel bottomBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBtnPanel.setOpaque(false);
        
        JButton refreshBtn = new JButton("↻ Refresh");
        JButton viewDetailsBtn = new JButton("▤ View Digital Receipt");
        JButton cancelBtn = new JButton("× Cancel Reservation");
        
        styleSecondaryDarkButton(refreshBtn);
        stylePrimaryDarkButton(viewDetailsBtn, COLOR_ACCENT_BLUE);
        stylePrimaryDarkButton(cancelBtn, COLOR_ACCENT_RED);

        refreshBtn.addActionListener(e -> {
            refreshHistory();
            refreshDashboardTable();
            refreshDashboardStats();
        });

        viewDetailsBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                showCyberMessageDialog("Warning", "Please select a booking from the table to view receipt!");
                return;
            }
            String bId = table.getValueAt(selectedRow, 0).toString();
            showReceiptDialog(bId);
        });

        cancelBtn.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                showCyberMessageDialog("Warning", "Please select a booking from the table to cancel!");
                return;
            }
            String bId = table.getValueAt(selectedRow, 0).toString();
            String status = table.getValueAt(selectedRow, 4).toString();
            if (!"Pending".equalsIgnoreCase(status)) {
                showCyberMessageDialog("Warning", "Only pending reservations can be cancelled here. Contact the rental office for approved bookings.");
                return;
            }
            try {
                boolean ok = DailyOperations.cancelPending(bId,currentUsername);
                if (ok) {
                    showCyberMessageDialog("Success", "Booking cancelled successfully!");
                    refreshHistory();
                    refreshDashboardTable();
                    refreshDashboardStats();
                } else {
                    showCyberMessageDialog("Error", "Cancellation failed!");
                }
            } catch (Exception ex) {
                showCyberMessageDialog("Error", "Error: " + ex.getMessage());
            }
        });

        JButton requestReturn=new JButton("Request Vehicle Return");
        stylePrimaryDarkButton(requestReturn,COLOR_ACCENT_GREEN);
        requestReturn.addActionListener(e->{
            int row=table.getSelectedRow();
            if(row<0||!"Active".equalsIgnoreCase(String.valueOf(table.getValueAt(row,4)))){showCyberMessageDialog("Return","Select an active rental. Staff must confirm pickup first.");return;}
            String id=String.valueOf(table.getValueAt(row,0));
            if(!showCyberConfirmDialog("Request return","Send return request? Bring the vehicle and keys to the rental office. Rental remains active until staff confirms receipt."))return;
            ProfessionalTools.task(this,requestReturn,()->{ReturnWorkflow.request(id,currentUsername);return true;},ok->showCyberMessageDialog("Return requested","Request sent. Staff will inspect and confirm the return."));
        });
        bottomBtnPanel.add(requestReturn);
        bottomBtnPanel.add(refreshBtn);
        bottomBtnPanel.add(viewDetailsBtn);
        bottomBtnPanel.add(cancelBtn);

        JScrollPane historyScrollPane = new JScrollPane(table);
        historyScrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        historyScrollPane.getViewport().setOpaque(true);
        historyScrollPane.getViewport().setBackground(COLOR_CARD_BG);
        historyScrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        historyScrollPane.setOpaque(false);

        JLabel returnNote=new JLabel("Returns are confirmed by staff after vehicle inspection.");returnNote.setForeground(COLOR_TEXT_MUTED);
        JPanel footer=new JPanel(new BorderLayout());footer.setOpaque(false);footer.add(returnNote,BorderLayout.NORTH);footer.add(bottomBtnPanel,BorderLayout.SOUTH);
        cardWrapper.add(historyScrollPane, BorderLayout.CENTER);
        cardWrapper.add(footer, BorderLayout.SOUTH);
        panel.add(cardWrapper, BorderLayout.CENTER);
        return panel;
    }

    private void showAllNotificationsDialog() {
        JDialog dialog = new JDialog(this, "Notifications & All Invoices - " + currentUsername, true);
        dialog.setSize(680, 460);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel panel = new JPanel(new BorderLayout(10, 15));
        panel.setBackground(COLOR_BG_DARK);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLbl = new JLabel("Your Rental Notifications & All Invoices");
        titleLbl.setFont(LuxeFonts.font("Dialog", Font.BOLD, 16));
        titleLbl.setForeground(COLOR_ACCENT_CYAN);
        panel.add(titleLbl, BorderLayout.NORTH);

        DefaultTableModel notifModel = new DefaultTableModel(new String[]{"Booking ID", "Car ID", "Start Date", "End Date", "Status", "Total Price (Rs.)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 5) return Double.class;
                return Object.class;
            }
        };
        JTable notifTable = new CenteredTable(notifModel);
        styleDarkTable(notifTable);

        try {
            PreparedStatement pst = db.getConnection().prepareStatement("SELECT BookingID, CarID, StartDate, EndDate, Status, TotalPrice FROM rentals WHERE Username = ? ORDER BY BookingID DESC");
            pst.setString(1, currentUsername);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                String statusVal = rs.getString("Status");
                double priceVal = rs.getDouble("TotalPrice");
                if ("Rejected".equalsIgnoreCase(statusVal) || "Cancelled".equalsIgnoreCase(statusVal)) {
                    priceVal = 0.0;
                }
                notifModel.addRow(new Object[]{
                    rs.getString("BookingID"),
                    rs.getString("CarID"),
                    rs.getString("StartDate"),
                    rs.getString("EndDate"),
                    statusVal,
                    priceVal
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        JScrollPane scrollPane = new JScrollPane(notifTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(COLOR_CARD_BORDER));
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(COLOR_CARD_BG);
        scrollPane.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.setOpaque(false);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomPanel.setOpaque(false);

        JButton viewInvoiceBtn = new JButton("▤ View Digital Invoice");
        stylePrimaryDarkButton(viewInvoiceBtn, COLOR_ACCENT_BLUE);

        JButton closeBtn = new JButton("Close");
        styleSecondaryDarkButton(closeBtn);

        viewInvoiceBtn.addActionListener(e -> {
            int selectedRow = notifTable.getSelectedRow();
            if (selectedRow == -1) {
                showCyberMessageDialog("Warning", "Please select an invoice from the list first!");
                return;
            }
            String bId = notifTable.getValueAt(selectedRow, 0).toString();
            showReceiptDialog(bId);
        });

        closeBtn.addActionListener(e -> dialog.dispose());

        bottomPanel.add(viewInvoiceBtn);
        bottomPanel.add(closeBtn);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        dialog.add(panel, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void showReceiptDialog(String bookingId) {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            showCyberMessageDialog("Error", "Invalid Booking ID!");
            return;
        }

        JDialog dialog = new JDialog(this, "Digital Invoice - " + bookingId, true);
        dialog.setSize(480, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        String carId = "", startDate = "", endDate = "", status = "", bookingUsername = currentUsername;
        double totalPrice = 0.0;
        String brand = "", model = "";

        try {
            String query = "SELECT r.*, c.Brand, c.Model FROM rentals r LEFT JOIN cars c ON r.CarID = c.ID WHERE r.BookingID = ?";
            PreparedStatement pst = db.getConnection().prepareStatement(query);
            pst.setString(1, bookingId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                carId = rs.getString("CarID");
                startDate = rs.getString("StartDate");
                endDate = rs.getString("EndDate");
                status = rs.getString("Status");
                totalPrice = rs.getDouble("TotalPrice");
                brand = rs.getString("Brand");
                model = rs.getString("Model");
                if (rs.getString("Username") != null) {
                    bookingUsername = rs.getString("Username");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        if ("Rejected".equalsIgnoreCase(status) || "Cancelled".equalsIgnoreCase(status)) {
            totalPrice = 0.0;
        }

        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><body style='font-family: Dialog; padding: 20px; background-color: #060b19; color: #f0f4ff;'>")
                   .append("<div style='background: #121b30; padding: 20px; border-radius: 12px; border: 1px solid #38bdf8;'>")
                   .append("<h2 style='text-align: center; color: #06b6d4; margin-bottom: 5px;'>LUXE RENT INVOICE</h2>")
                   .append("<p style='text-align: center; font-size: 11px; color: #94a3b8; margin-top: 0;'>OFFICIAL DIGITAL RECEIPT</p><hr style='border-color: #334155;'>")
                   .append("<p><b>Booking ID:</b> ").append(bookingId).append("</p>")
                   .append("<p><b>Customer:</b> ").append(bookingUsername).append("</p>")
                   .append("<p><b>Car ID:</b> ").append(carId).append("</p>")
                   .append("<p><b>Vehicle Model:</b> ").append((brand != null ? brand : "") + " " + (model != null ? model : "")).append("</p>")
                   .append("<p><b>Rental Period:</b> ").append(startDate).append(" to ").append(endDate).append("</p>")
                   .append("<p><b>Status:</b> ").append(status).append("</p><hr style='border-color: #334155;'>")
                   .append("<h3 style='text-align: right; color: #10b981;'>Total Amount: Rs. ").append(String.format("%,.2f", totalPrice)).append("</h3>")
                   .append("</div></body></html>");

        JEditorPane editorPane = new JEditorPane("text/html", htmlContent.toString());
        editorPane.setEditable(false);
        editorPane.setBackground(COLOR_BG_DARK);
        dialog.add(new JScrollPane(editorPane), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBackground(COLOR_BG_DARK);
        JButton closeBtn = new JButton("Close Invoice");
        stylePrimaryDarkButton(closeBtn, COLOR_ACCENT_BLUE);
        closeBtn.addActionListener(e -> dialog.dispose());
        buttonPanel.add(closeBtn);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private JPanel createProfilePanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel cardWrapper = createSolidCardPanel("Client Profile & Credentials Settings");

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JTextField userTxt = createStyledDarkTextField(15);
        userTxt.setText(currentUsername);
        userTxt.setEditable(false);

        JTextField passTxt = new JPasswordField(15);
        ((JPasswordField) passTxt).setFont(LuxeFonts.font("Dialog", Font.PLAIN, 13));
        passTxt.setOpaque(true);
        passTxt.setBackground(COLOR_SIDEBAR);
        passTxt.setForeground(COLOR_TEXT_LIGHT);
        passTxt.setCaretColor(COLOR_TEXT_LIGHT);
        passTxt.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));

        JButton updateBtn = new JButton("Update Password");
        stylePrimaryDarkButton(updateBtn, COLOR_ACCENT_BLUE);
        updateBtn.addActionListener(e -> {
            String next = new String(((JPasswordField)passTxt).getPassword());
            if (!Project.PasswordSecurity.strong(next)) { showCyberMessageDialog("Warning","Use 12–128 characters."); return; }
            JPasswordField old = new JPasswordField();
            if (javax.swing.JOptionPane.showConfirmDialog(this,old,"Current password",javax.swing.JOptionPane.OK_CANCEL_OPTION)!=javax.swing.JOptionPane.OK_OPTION) return;
            try { boolean ok=Project.PasswordSecurity.change(db.getConnection(),currentUsername,new String(old.getPassword()),next); passTxt.setText(""); showCyberMessageDialog(ok?"Success":"Error",ok?"Password updated.":"Password update failed."); } catch(Exception ex) { showCyberMessageDialog("Error","Password update unavailable."); }
        });

        JLabel l1 = new JLabel("Username:"); 
        l1.setForeground(COLOR_TEXT_LIGHT);
        l1.setFont(LuxeFonts.font("Dialog", Font.BOLD, 14));

        JLabel l2 = new JLabel("New Password:"); 
        l2.setForeground(COLOR_TEXT_LIGHT);
        l2.setFont(LuxeFonts.font("Dialog", Font.BOLD, 14));

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(l1, gbc);
        gbc.gridx = 1; formPanel.add(userTxt, gbc);
        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(l2, gbc);
        gbc.gridx = 1; formPanel.add(passTxt, gbc);
        gbc.gridx = 1; gbc.gridy = 2; formPanel.add(updateBtn, gbc);

        JButton contact = new JButton("Edit contact details");
        stylePrimaryDarkButton(contact,COLOR_ACCENT_BLUE);
        contact.addActionListener(e->ProfessionalTools.profile(this,currentUsername));
        gbc.gridy=3;formPanel.add(contact,gbc);
        cardWrapper.add(formPanel, BorderLayout.CENTER);
        panel.add(cardWrapper, BorderLayout.CENTER);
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

    private void addFormRow(JPanel p, GridBagConstraints gbc, int row, String lbl1, JComponent c1, String lbl2, JComponent c2) {
        gbc.gridy = row;
        gbc.gridx = 0; gbc.weightx = 0.1;
        JLabel l1 = new JLabel(lbl1); l1.setForeground(COLOR_TEXT_LIGHT); l1.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12)); p.add(l1, gbc);
        gbc.gridx = 1; gbc.weightx = 0.4; p.add(c1, gbc);
        gbc.gridx = 2; gbc.weightx = 0.1;
        JLabel l2 = new JLabel(lbl2); l2.setForeground(COLOR_TEXT_LIGHT); l2.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12)); p.add(l2, gbc);
        gbc.gridx = 3; gbc.weightx = 0.4; p.add(c2, gbc);
    }

    private void loadCarsToTable(DefaultTableModel model) {
        try {
            ResultSet rs = carController.getAllCars();
            if (rs != null) {
                while (rs.next()) {
                    String brand = rs.getString("Brand");
                    double priceVal = rs.getDouble("PricePerDay");
                    ImageIcon thumb = getCarThumbnail(brand, rs.getString("Model"));
                    model.addRow(new Object[]{
                        thumb,
                        rs.getString("ID"),
                        brand,
                        rs.getString("Model"),
                        priceVal,
                        rs.getString("Status")
                    });
                }
            }
        } catch (SQLException ignored) {}
    }

    private void loadHistoryToTable(DefaultTableModel model) {
        try {
            PreparedStatement pst = db.getConnection().prepareStatement("SELECT BookingID, CarID, StartDate, EndDate, Status FROM rentals WHERE Username = ?");
            pst.setString(1, currentUsername);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getString("BookingID"),
                    rs.getString("CarID"),
                    rs.getString("StartDate"),
                    rs.getString("EndDate"),
                    rs.getString("Status")
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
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
        for (int i = 0; i < statusColumnIndex; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }
        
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
}