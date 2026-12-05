package GUI;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import Project.database;

public class RegisterFrame extends JFrame {

    private JTextField fnameField;
    private JTextField lnameField;
    private JTextField emailField;
    private JTextField phoneField;
    private JPasswordField passField;
    private JComboBox<String> typeCombo;
    private database db;

    // --- TYPOGRAPHY CONSTANTS ---
    private final String FONT_FAMILY = "Dialog";

    // --- MATCHED MIDNIGHT DARK BLUE PALETTE ---
    private final Color COLOR_BG_DARK = LuxeTheme.NAVY;            // Deep Slate Navy (#0F172A)
    private final Color COLOR_INPUT_BG = LuxeTheme.NAVY;           // Input Field Background
    private final Color COLOR_CARD_BG = LuxeTheme.PANEL;            // Midnight Blue Card (#1E293B)
    private final Color COLOR_CARD_BORDER = LuxeTheme.BORDER;        // Soft Blue Slate Border (#334155)
    private final Color COLOR_TEXT_PRIMARY = new Color(240, 247, 255);
    private final Color COLOR_TEXT_MUTED = new Color(147, 165, 188);
    private final Color COLOR_FOCUS_BORDER = LuxeTheme.CYAN;      // Bright Cyan Accent (#06B6D4)
    private final Color COLOR_ACCENT = LuxeTheme.BLUE;           // Solid Royal Blue (#3B82F6)
    private final Color COLOR_ACCENT_HOVER = LuxeTheme.BLUE;      // Button Hover State

    public RegisterFrame() {
        db = new database();

        setUndecorated(false);
        setTitle("Register New Account");
        setSize(860, 720);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel rootPanel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2d.setColor(ThemeMode.bg(COLOR_BG_DARK));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };

        rootPanel.setOpaque(false);
        setContentPane(rootPanel);

        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2d.setColor(ThemeMode.bg(COLOR_CARD_BG));
                g2d.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);

                g2d.setColor(ThemeMode.line(COLOR_CARD_BORDER));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2d.dispose();
            }
        };

        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(25, 42, 25, 42));
        card.setPreferredSize(new Dimension(740, 610));

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        headerPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel iconLabel = new JLabel("⚡");
        iconLabel.setFont(new Font(FONT_FAMILY, Font.PLAIN, 24));
        iconLabel.setForeground(COLOR_FOCUS_BORDER);
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Create Account");
        title.setFont(new Font(FONT_FAMILY, Font.BOLD, 24));
        title.setForeground(COLOR_TEXT_PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Join the vehicle rental portal");
        subtitle.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        subtitle.setForeground(COLOR_TEXT_MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        headerPanel.add(iconLabel);
        headerPanel.add(Box.createRigidArea(new Dimension(0, 6)));
        headerPanel.add(title);
        headerPanel.add(Box.createRigidArea(new Dimension(0, 4)));
        headerPanel.add(subtitle);

        card.add(headerPanel);
        card.add(Box.createRigidArea(new Dimension(0, 16)));

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setOpaque(false);
        formPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel identity=new JPanel(new GridLayout(1,2,16,0)); identity.setOpaque(false);
        JPanel first=new JPanel();first.setOpaque(false);first.setLayout(new BoxLayout(first,BoxLayout.Y_AXIS));
        JPanel last=new JPanel();last.setOpaque(false);last.setLayout(new BoxLayout(last,BoxLayout.Y_AXIS));
        fnameField=addFormField(first,"FIRST NAME");lnameField=addFormField(last,"LAST NAME");
        identity.add(first);identity.add(last);formPanel.add(identity);
        JPanel contact=new JPanel(new GridLayout(1,2,16,0));contact.setOpaque(false);
        JPanel emailGroup=new JPanel();emailGroup.setOpaque(false);emailGroup.setLayout(new BoxLayout(emailGroup,BoxLayout.Y_AXIS));
        JPanel phoneGroup=new JPanel();phoneGroup.setOpaque(false);phoneGroup.setLayout(new BoxLayout(phoneGroup,BoxLayout.Y_AXIS));
        emailField=addFormField(emailGroup,"EMAIL OR USERNAME");phoneField=addFormField(phoneGroup,"PHONE");
        contact.add(emailGroup);contact.add(phoneGroup);formPanel.add(contact);
        JPanel credentials=new JPanel(new GridLayout(1,2,16,0));credentials.setOpaque(false);
        JPanel pw=new JPanel();pw.setOpaque(false);pw.setLayout(new BoxLayout(pw,BoxLayout.Y_AXIS));
        JPanel cf=new JPanel();cf.setOpaque(false);cf.setLayout(new BoxLayout(cf,BoxLayout.Y_AXIS));
        pw.add(createFieldLabel("PASSWORD"));passField=createStyledPasswordField();pw.add(passField);
        cf.add(createFieldLabel("CONFIRM PASSWORD"));confirmationField=createStyledPasswordField();cf.add(confirmationField);
        credentials.add(pw);credentials.add(cf);formPanel.add(credentials);
        JLabel strength=new JLabel("Use 12–128 characters");
        strength.setForeground(COLOR_TEXT_MUTED);strength.setAlignmentX(Component.CENTER_ALIGNMENT);
        passField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            void update(){int n=passField.getPassword().length;strength.setText(n<12?"Password length: "+n+" / 12 minimum":n<=128?"Minimum length met — use a unique passphrase":"Maximum length exceeded");}
            public void insertUpdate(javax.swing.event.DocumentEvent e){update();}public void removeUpdate(javax.swing.event.DocumentEvent e){update();}public void changedUpdate(javax.swing.event.DocumentEvent e){update();}
        });
        formPanel.add(Box.createVerticalStrut(8));formPanel.add(strength);
        formPanel.add(Box.createVerticalStrut(10));
        JLabel role=new JLabel("CUSTOMER MEMBERSHIP  •  Admin accounts are not available through registration");
        role.setFont(new Font(FONT_FAMILY,Font.PLAIN,11));role.setForeground(COLOR_FOCUS_BORDER);role.setAlignmentX(Component.CENTER_ALIGNMENT);formPanel.add(role);

        card.add(formPanel);
        card.add(Box.createRigidArea(new Dimension(0, 16)));

        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
        buttonPanel.setOpaque(false);
        buttonPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton registerButton = new JButton("Register Account") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isRollover()) {
                    g2d.setColor(COLOR_ACCENT_HOVER);
                } else {
                    g2d.setColor(COLOR_ACCENT);
                }
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2d.dispose();
                super.paintComponent(g);
            }
        };

        registerButton.setForeground(Color.WHITE);
        registerButton.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
        registerButton.setFocusPainted(false);
        registerButton.setContentAreaFilled(false);
        registerButton.setBorderPainted(false);
        registerButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        registerButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerButton.addActionListener(e -> registerUser());

        JButton backButton = new JButton("← Back to Login");
        backButton.setForeground(COLOR_TEXT_MUTED);
        backButton.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        backButton.setFocusPainted(false);
        backButton.setContentAreaFilled(false);
        backButton.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backButton.addActionListener(e -> {
            LoadingScreen.open(this, "Opening sign in...", LoginFrame::new);
        });

        buttonPanel.add(registerButton);
        buttonPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        buttonPanel.add(backButton);

        card.add(buttonPanel);
        rootPanel.add(card);
        javax.swing.JScrollPane scroll=new javax.swing.JScrollPane(rootPanel);scroll.setBorder(null);setContentPane(scroll);
        WindowChrome.install(this);
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
        label.setForeground(COLOR_TEXT_MUTED);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private JTextField addFormField(JPanel parent, String labelText) {
        parent.add(createFieldLabel(labelText));
        parent.add(Box.createRigidArea(new Dimension(0, 4)));
        JTextField textField = createStyledTextField();
        parent.add(textField);
        parent.add(Box.createRigidArea(new Dimension(0, 10)));
        return textField;
    }

    private JTextField createStyledTextField() {
        JTextField textField = new JTextField();
        textField.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        textField.setBackground(COLOR_INPUT_BG);
        textField.setForeground(COLOR_TEXT_PRIMARY);
        textField.setCaretColor(Color.WHITE);
        textField.setAlignmentX(Component.CENTER_ALIGNMENT);
        textField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        updateFieldBorder(textField, false);
        textField.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) { updateFieldBorder(textField, true); }
            @Override
            public void focusLost(FocusEvent e) { updateFieldBorder(textField, false); }
        });
        return textField;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField passwordField = new JPasswordField();
        passwordField.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        passwordField.setBackground(COLOR_INPUT_BG);
        passwordField.setForeground(COLOR_TEXT_PRIMARY);
        passwordField.setCaretColor(Color.WHITE);
        passwordField.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        updateFieldBorder(passwordField, false);
        passwordField.addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) { updateFieldBorder(passwordField, true); }
            @Override
            public void focusLost(FocusEvent e) { updateFieldBorder(passwordField, false); }
        });
        return passwordField;
    }

    private void styleComboBox(JComboBox<String> comboBox) {
        comboBox.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        comboBox.setBackground(COLOR_INPUT_BG);
        comboBox.setForeground(COLOR_TEXT_PRIMARY);
        comboBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        comboBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        comboBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_CARD_BORDER, 1),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
    }

    private void updateFieldBorder(JComponent component, boolean focused) {
        component.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    focused ? COLOR_FOCUS_BORDER : COLOR_CARD_BORDER,
                    focused ? 2 : 1
                ),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
            )
        );
    }

    private JPasswordField confirmationField;
    private boolean registering;
    private void registerUser() {
        if(registering)return;
        String fname = fnameField.getText().trim();
        String lname = lnameField.getText().trim();
        String username = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String password = new String(passField.getPassword());

        if (fname.isEmpty() || lname.isEmpty() || username.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all fields!", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if(!password.equals(new String(confirmationField.getPassword()))){JOptionPane.showMessageDialog(this,"Passwords do not match.");return;}
        if(username.length()>254||fname.length()>100||lname.length()>100||!phone.matches("[+0-9 ()-]{7,25}")){JOptionPane.showMessageDialog(this,"Check name, username and phone number.");return;}
        if (!Project.PasswordSecurity.strong(password)) {
            JOptionPane.showMessageDialog(this,"Use a password with 12–128 characters."); return;
        }
        registering=true;setEnabled(false);
        new javax.swing.SwingWorker<Boolean,Void>(){
            protected Boolean doInBackground() throws Exception {
                try(java.sql.Connection c=db.openConnection()){
                    if(c==null)throw new SQLException("Database unavailable");
                    try(java.sql.PreparedStatement p=c.prepareStatement("SELECT 1 FROM users WHERE Email=?")){
                        p.setString(1,username);try(ResultSet r=p.executeQuery()){if(r.next())return false;}
                    }
                    try(java.sql.PreparedStatement p=c.prepareStatement("INSERT INTO users (ID,FirstName,LastName,Email,PhoneNumber,Password,Type) VALUES (?,?,?,?,?,?,0)")){
                        p.setString(1,UUID.randomUUID().toString().substring(0,8));p.setString(2,fname);p.setString(3,lname);p.setString(4,username);p.setString(5,phone);p.setString(6,Project.PasswordSecurity.hash(password));return p.executeUpdate()==1;
                    }
                }
            }
            protected void done(){registering=false;setEnabled(true);passField.setText("");confirmationField.setText("");
                try{if(get()){JOptionPane.showMessageDialog(RegisterFrame.this,"Account registered. Sign in to receive your recovery code.");LoadingScreen.open(RegisterFrame.this,"Opening sign in...",LoginFrame::new);}
                    else JOptionPane.showMessageDialog(RegisterFrame.this,"Registration unavailable for those details.");
                }catch(Exception ex){JOptionPane.showMessageDialog(RegisterFrame.this,"Registration unavailable. Check database setup.");}
            }
        }.execute();
    }
}
