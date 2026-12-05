package GUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import Project.database;
import Project.PasswordSecurity;

public final class ForgotPasswordDialog {
    private ForgotPasswordDialog(){}
    private static JLabel label(String text){JLabel l=new JLabel(text);l.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));l.setForeground(LuxeTheme.MUTED);return l;}
    public static void open(JFrame owner,String initialEmail) {
        JDialog dialog=new JDialog(owner,"Luxe Rent | Recovery Center",true);
        JPanel root=new JPanel(new BorderLayout(18,18));root.setBorder(new EmptyBorder(24,24,24,24));root.setBackground(LuxeTheme.NAVY);
        JPanel header=new JPanel(new GridLayout(3,1,0,5));header.setOpaque(false);
        JLabel tag=label("ACCOUNT SECURITY / RECOVERY");tag.setForeground(LuxeTheme.CYAN);
        JLabel title=new JLabel("Restore your access");title.setFont(LuxeFonts.font("Dialog", Font.BOLD, 27));title.setForeground(LuxeTheme.TEXT);
        header.add(tag);header.add(title);header.add(label("Use the recovery code saved when you signed in."));
        JTextField email=new JTextField(initialEmail,24);
        JPasswordField code=new JPasswordField(24), password=new JPasswordField(24), confirm=new JPasswordField(24);
        JPanel fields=new JPanel(new GridLayout(0,1,4,5));fields.setOpaque(false);
        fields.add(label("Email / username"));fields.add(email);
        fields.add(label("Saved recovery code"));fields.add(code);
        fields.add(label("New password (12–128 characters)"));fields.add(password);
        fields.add(label("Confirm new password"));fields.add(confirm);
        JLabel status=label("No recovery code? Contact an authorized administrator.");
        JButton reset=new JButton("RESET PASSWORD"),cancel=new JButton("Back");
        DashboardMotion.button(reset,LuxeTheme.BLUE,false);reset.setForeground(Color.WHITE);
        cancel.addActionListener(e->dialog.dispose());
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);actions.add(cancel);actions.add(reset);
        JPanel footer=new JPanel(new BorderLayout(0,10));footer.setOpaque(false);footer.add(status,BorderLayout.NORTH);footer.add(actions,BorderLayout.SOUTH);
        root.add(header,BorderLayout.NORTH);root.add(fields,BorderLayout.CENTER);root.add(footer,BorderLayout.SOUTH);
        reset.addActionListener(e->{
            String user=email.getText().trim(),token=new String(code.getPassword()).trim(),next=new String(password.getPassword());
            if(!PasswordSecurity.strong(next)||!next.equals(new String(confirm.getPassword()))){status.setText("Use 12–128 characters and matching passwords.");return;}
            if(user.isBlank()||token.length()!=32){status.setText("Enter your account and saved recovery code.");return;}
            reset.setEnabled(false);cancel.setEnabled(false);dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            status.setText("Verifying your recovery request...");
            new SwingWorker<Boolean,Void>(){
                protected Boolean doInBackground() throws Exception {try(Connection c=new database().openConnection()){return PasswordSecurity.reset(c,user,token,next);}}
                protected void done(){reset.setEnabled(true);cancel.setEnabled(true);dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);code.setText("");password.setText("");confirm.setText("");
                    try{if(get()){dialog.dispose();JOptionPane.showMessageDialog(owner,"Password changed. Sign in to receive a new recovery code.");}
                    else status.setText("Unable to reset. Check details or wait 60 seconds.");}catch(Exception ex){status.setText("Recovery unavailable. Check database setup.");}
                }
            }.execute();
        });
        dialog.setContentPane(root);dialog.setSize(590,570);dialog.setLocationRelativeTo(owner);dialog.getRootPane().setDefaultButton(reset);
        ThemeMode.apply(root);dialog.setVisible(true);
    }
    public static void showCode(JFrame owner,String code){
        if(code==null)return;
        JTextField text=new JTextField(code,32);text.setEditable(false);
        JPanel p=new JPanel(new GridLayout(0,1,4,6));p.add(new JLabel("Save this one-time recovery code in a safe place."));p.add(text);p.add(new JLabel("It is required if you forget your password."));
        JOptionPane.showMessageDialog(owner,p,"Account recovery code",JOptionPane.INFORMATION_MESSAGE);
    }
}
