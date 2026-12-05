package GUI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import Project.database;

public class LoginFrame extends JFrame {
    private JTextField emailField;
    private JPasswordField passField;
    private database db;
    private boolean signingIn;

    private static final String FONT = "Dialog";
    private static final Color NAVY = LuxeTheme.NAVY;
    private static final Color PANEL = LuxeTheme.PANEL;
    private static final Color CYAN = LuxeTheme.CYAN;
    private static final Color BLUE = LuxeTheme.BLUE;
    private static final Color WHITE = new Color(240, 247, 255);
    private static final Color MUTED = new Color(147, 165, 188);
    private static final Color BORDER = LuxeTheme.BORDER;

    public LoginFrame() {
        super("Luxe Rent | Sign In");
        setUndecorated(false);
        db = new database();

        // Custom window chrome is installed after the content is built.
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 800);
        setMinimumSize(new Dimension(860, 650));
        setLocationRelativeTo(null);
        // Open as a centered compact sign-in window.
        setExtendedState(JFrame.NORMAL);

        try {
            java.net.URL iconUrl = getClass().getResource("/images/audi.png");
            if (iconUrl != null) setIconImage(new ImageIcon(iconUrl).getImage());
        } catch (Exception ignored) {}

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(NAVY);
        setContentPane(root);

        // Single immersive canvas with a centered floating authentication dock.
        ImageBackgroundPanel backdrop = new ImageBackgroundPanel();
        backdrop.setLayout(new BorderLayout(0,12));
        backdrop.setBorder(new EmptyBorder(22,28,18,28));
        JPanel heading=new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel brand=new JLabel("LR   /   LUXE RENT");
        brand.setFont(new Font(FONT,Font.BOLD,23));brand.setForeground(WHITE);
        brand.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        JLabel edition=new JLabel("E N T E R P R I S E   /   M E M B E R   A C C E S S");
        edition.setFont(new Font(FONT,Font.BOLD,10));edition.setForeground(CYAN);
        edition.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        heading.add(brand,BorderLayout.WEST);heading.add(edition,BorderLayout.EAST);
        backdrop.add(heading,BorderLayout.NORTH);
        JPanel stage=new JPanel(new GridBagLayout());stage.setOpaque(false);
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D d=(Graphics2D)g.create();
                d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=getWidth(),h=getHeight();
                d.setColor(new Color(0,0,0,70));d.fillRoundRect(7,8,w-7,h-8,30,30);
                d.setPaint(new GradientPaint(0,0,ThemeMode.bg(PANEL),w,h,ThemeMode.bg(NAVY)));
                d.fillRoundRect(0,0,w-7,h-8,28,28);
                d.setColor(ThemeMode.line(BORDER));d.drawRoundRect(0,0,w-8,h-9,28,28);
                d.setColor(ThemeMode.fg(CYAN));d.fillRoundRect(w/2-28,12,56,3,3,3);
                d.dispose();
            }
        };
        card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));card.setOpaque(false);
        card.setBackground(PANEL);card.setBorder(new EmptyBorder(30,34,34,41));
        card.setPreferredSize(new Dimension(475,520));

        JLabel welcome = new JLabel("Welcome to Luxe Rent");
        welcome.setFont(new Font(FONT, Font.BOLD, 26));
        welcome.setForeground(WHITE);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in to manage your journeys.");
        subtitle.setFont(new Font(FONT, Font.PLAIN, 13));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel emailLabel = fieldLabel("EMAIL OR USERNAME");
        emailField = createTextField("Enter your email or username");

        JLabel passwordLabel = fieldLabel("PASSWORD");
        passField = createPasswordField();

        JButton login = new JButton("SIGN IN  →");
        stylePrimaryButton(login);
        DashboardMotion.button(login, BLUE, false);
        login.addActionListener(e -> authenticate());
        getRootPane().setDefaultButton(login);

        JLabel accountPrompt = new JLabel("New to Luxe Rent?");
        accountPrompt.setFont(new Font(FONT, Font.PLAIN, 12));
        accountPrompt.setForeground(MUTED);
        accountPrompt.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton register = new JButton("Create an account");
        register.setFont(new Font(FONT, Font.BOLD, 12));
        register.setForeground(CYAN);
        register.setContentAreaFilled(false);
        register.setBorderPainted(false);
        register.setFocusPainted(false);
        register.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        register.setAlignmentX(Component.LEFT_ALIGNMENT);
        register.setBorder(new EmptyBorder(7, 0, 0, 0));
        register.addActionListener(e -> {
            dispose();
            new RegisterFrame().setVisible(true);
        });

        card.add(welcome);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        JPanel securityInfo=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,0,0));
        securityInfo.setOpaque(false);securityInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel info=new JLabel("ACCOUNT ACCESS  •  Password protection  /  Recovery code");
        info.setFont(new Font(FONT,Font.BOLD,10));info.setForeground(CYAN);
        securityInfo.add(info);card.add(securityInfo);
        card.add(Box.createVerticalStrut(8));
        card.add(emailLabel);card.add(Box.createVerticalStrut(6));card.add(emailField);
        card.add(Box.createVerticalStrut(14));
        card.add(passwordLabel);card.add(Box.createVerticalStrut(6));card.add(passField);
        javax.swing.JCheckBox reveal = new javax.swing.JCheckBox("Show password");
        reveal.setOpaque(false);
        reveal.setAlignmentX(Component.LEFT_ALIGNMENT);
        reveal.setForeground(MUTED);
        reveal.setFont(new Font(FONT,Font.PLAIN,11));
        final char mask=passField.getEchoChar();
        reveal.addActionListener(e -> passField.setEchoChar(reveal.isSelected()?(char)0:mask));
        
        JButton forgot = new JButton("Forgot password?");
        forgot.setForeground(CYAN); forgot.setContentAreaFilled(false); forgot.setBorderPainted(false); forgot.setAlignmentX(Component.LEFT_ALIGNMENT); forgot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        forgot.addActionListener(e -> ForgotPasswordDialog.open(this, emailField.getText().trim()));
                JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.setAlignmentX(Component.LEFT_ALIGNMENT);
        options.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));
        forgot.setBorder(new EmptyBorder(3,0,3,0));
        options.add(reveal,BorderLayout.WEST); options.add(forgot,BorderLayout.EAST);
        card.add(options);
        card.add(Box.createVerticalStrut(6));
        card.add(login);
        card.add(Box.createVerticalStrut(6));
                JPanel signup = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT,5,0));
        signup.setOpaque(false); signup.setAlignmentX(Component.LEFT_ALIGNMENT);
        signup.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));
        register.setBorder(new EmptyBorder(0,0,0,0));
        signup.add(accountPrompt); signup.add(register); card.add(signup);
        card.add(Box.createVerticalGlue());

        stage.add(card);
        backdrop.add(stage,BorderLayout.CENTER);
        JPanel lower=new JPanel(new BorderLayout());lower.setOpaque(false);
        JLabel tagline=new JLabel("PREMIUM MOBILITY   /   YOUR JOURNEY, YOUR WAY");
        tagline.setFont(new Font(FONT,Font.BOLD,10));tagline.setForeground(WHITE);
        tagline.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        lower.add(tagline,BorderLayout.WEST);
        JPanel sceneSelector=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT,6,0));sceneSelector.setOpaque(false);
        sceneSelector.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        String[] names={"Fleet","SUV","Performance"};
        String[] paths={"/images/5.png","/images/8.jpg","/images/7.jpeg"};
        for(int i=0;i<names.length;i++){
            final String path=paths[i];JButton scene=new JButton(names[i]);scene.setForeground(Color.WHITE);
            scene.setFont(new Font(FONT,Font.BOLD,11));scene.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
            DashboardMotion.button(scene,new Color(24,48,79),false);
            scene.addActionListener(e->backdrop.changeScene(path));sceneSelector.add(scene);
        }
        lower.add(sceneSelector,BorderLayout.EAST);backdrop.add(lower,BorderLayout.SOUTH);
        backdrop.setPreferredSize(new Dimension(760,590));
        javax.swing.JScrollPane scroll=new javax.swing.JScrollPane(backdrop);scroll.setBorder(null);
        scroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        root.add(scroll,BorderLayout.CENTER);
        WindowChrome.install(this);
        animateCard(card);
    }

    private void heroScene(JPanel panel,String path){if(panel instanceof ImageBackgroundPanel)((ImageBackgroundPanel)panel).changeScene(path);}
    private void animateCard(JPanel card) {
        javax.swing.Timer timer = new javax.swing.Timer(16, null);
        final long[] start = {0};
        timer.addActionListener(e -> {
            if (!isShowing()) { timer.stop(); return; }
            if(start[0]==0)start[0]=System.nanoTime();
            float t=Math.min(1f,(System.nanoTime()-start[0])/350_000_000f);
            int offset=(int)(12*(1-t)*(1-t));
            card.setBorder(new EmptyBorder(30+offset,34,34-offset,41));
            if(t>=1)timer.stop();
        });
        addWindowListener(new java.awt.event.WindowAdapter(){public void windowOpened(java.awt.event.WindowEvent e){timer.start();}public void windowClosed(java.awt.event.WindowEvent e){timer.stop();}});
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, Font.BOLD, 10));
        label.setForeground(new Color(204, 218, 237));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JTextField createTextField(String placeholder) {
        JTextField field = new JTextField();
        field.setFont(new Font(FONT, Font.PLAIN, 14));
        field.setForeground(WHITE);
        field.setCaretColor(CYAN);
        field.setBackground(NAVY);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            new EmptyBorder(11, 13, 11, 13)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        field.setPreferredSize(new Dimension(300, 46));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.addFocusListener(new java.awt.event.FocusAdapter(){
            public void focusGained(java.awt.event.FocusEvent e){field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeMode.fg(CYAN)),new EmptyBorder(11,13,11,13)));}
            public void focusLost(java.awt.event.FocusEvent e){field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeMode.line(BORDER)),new EmptyBorder(11,13,11,13)));}
        });
        field.setToolTipText(placeholder);
        return field;
    }

    private JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(new Font(FONT, Font.PLAIN, 14));
        field.setForeground(WHITE);
        field.setCaretColor(CYAN);
        field.setBackground(NAVY);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            new EmptyBorder(11, 13, 11, 13)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        field.setPreferredSize(new Dimension(300, 46));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.addFocusListener(new java.awt.event.FocusAdapter(){
            public void focusGained(java.awt.event.FocusEvent e){field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeMode.fg(CYAN)),new EmptyBorder(11,13,11,13)));}
            public void focusLost(java.awt.event.FocusEvent e){field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ThemeMode.line(BORDER)),new EmptyBorder(11,13,11,13)));}
        });
        return field;
    }

    private void stylePrimaryButton(JButton button) {
        button.setFont(new Font(FONT, Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(BLUE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        button.setPreferredSize(new Dimension(300, 48));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                button.setBackground(new Color(59, 130, 246));
            }
            @Override public void mouseExited(MouseEvent e) {
                button.setBackground(BLUE);
            }
        });
    }

    private int failedAttempts;
    private long retryAt;
    private void authenticate() {
        if (System.currentTimeMillis() < retryAt) { JOptionPane.showMessageDialog(this, "Too many attempts. Try again in 60 seconds."); return; }
        if (signingIn) return;
        String email = emailField.getText().trim();
        String password = new String(passField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter email and password!",
                "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        signingIn = true;
        setEnabled(false);
        LoadingScreen loading = new LoadingScreen(this, "Authenticating user...");
        loading.setVisible(true);
        new SwingWorker<Integer, Void>() {
            @Override protected Integer doInBackground() throws Exception {
                try (Connection conn = db.openConnection()) {
                    Integer role = Project.PasswordSecurity.login(conn,email,password);
                    if(role != null) { recoveryCode = Project.PasswordSecurity.enroll(conn,email);
                        if(role==0)try(java.sql.PreparedStatement record=conn.prepareStatement("INSERT INTO luxe_login_history(email) VALUES(?)")){record.setString(1,email);record.executeUpdate();}catch(java.sql.SQLException ignored){}
                    }
                    return role;
                }
            }
            private String recoveryCode;
            @Override protected void done() {
                try {
                    Integer type = get();
                    if (type == null) {
                        if (++failedAttempts >= 5) { retryAt = System.currentTimeMillis() + 60000; failedAttempts = 0; }
                        loading.dispose();
                        JOptionPane.showMessageDialog(LoginFrame.this, "Unable to sign in. Check your details or wait 60 seconds.",
                            "Login Failed", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    loading.dispose();
                    passField.setText("");
                    failedAttempts = 0;
                    ForgotPasswordDialog.showCode(LoginFrame.this, recoveryCode);
                    dashboardTransition = true;
                    LoadingScreen.open(LoginFrame.this, "Preparing your dashboard...",
                        () -> type == 1 ? new AdminDashboard(email) : new ClientDashboard(email));
                    return;
                } catch (Exception ex) {
                    loading.dispose();
                    JOptionPane.showMessageDialog(LoginFrame.this, "Login unavailable. Check database setup.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    signingIn = false;
                    passField.setText("");
                    // Keep the frame disabled while the dashboard transition owns it.
                    if (!dashboardTransition) setEnabled(true);
                }
            }
            private boolean dashboardTransition;
        }.execute();
    }

    // Paint the vehicle photo across the entire main content area.
    private static class ImageBackgroundPanel extends JPanel {
        private Image carImage;
        private Image previous;
        private float blend=1f;
        private javax.swing.Timer transition;

        ImageBackgroundPanel() {
            setOpaque(true);
            setBackground(NAVY);
            java.net.URL imageUrl = LoginFrame.class.getResource("/images/5.png");
            carImage = imageUrl != null ? new ImageIcon(imageUrl).getImage() : null;
        }

        void changeScene(String path){
            java.net.URL url=LoginFrame.class.getResource(path);
            if(url==null)return;
            if(transition!=null)transition.stop();
            previous=carImage;carImage=new ImageIcon(url).getImage();blend=0f;
            long start=System.nanoTime();
            transition=new javax.swing.Timer(16,e->{blend=Math.min(1f,(System.nanoTime()-start)/280_000_000f);repaint();if(blend>=1f||!isShowing()){previous=null;((javax.swing.Timer)e.getSource()).stop();}});
            transition.start();
        }
        @Override public void removeNotify(){if(transition!=null)transition.stop();super.removeNotify();}
        private void drawVehicle(Graphics2D g,Image image,int w,int h){
            if(image==null||image.getWidth(this)<=0||image.getHeight(this)<=0)return;
            double scale=Math.max((double)w/image.getWidth(this),(double)h/image.getHeight(this));
            int iw=(int)(image.getWidth(this)*scale),ih=(int)(image.getHeight(this)*scale);
            g.drawImage(image,(w-iw)/2,(h-ih)/2,iw,ih,this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0,0,new Color(18,42,72),0,h,new Color(9,17,31)));
            g2.fillRect(0,0,w,h);
            if(previous!=null)drawVehicle(g2,previous,w,h);
            g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(blend));
            drawVehicle(g2,carImage,w,h);
            g2.setComposite(java.awt.AlphaComposite.SrcOver);
            g2.setPaint(new GradientPaint(0,0,new Color(6,13,25,175),0,h,new Color(6,13,25,215)));
            g2.fillRect(0,0,w,h);
            g2.setColor(new Color(103,232,249,55));
            g2.drawRoundRect(12,12,w-25,h-25,26,26);
            g2.dispose();
        }
    }

}
