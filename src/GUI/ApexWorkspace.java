package GUI;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Live dashboard widgets and searchable shortcuts; no extra database polling. */
final class ApexWorkspace {
    private ApexWorkspace(){}
    static JPanel fleetGauge(JLabel total,JLabel available) {
        JPanel p=new JPanel(new BorderLayout()){
            @Override protected void paintComponent(Graphics g){
                super.paintComponent(g);
                Graphics2D d=(Graphics2D)g.create();
                d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=getWidth(),h=getHeight();
                d.setColor(ThemeMode.bg(LuxeTheme.PANEL));d.fillRoundRect(0,0,w,h,20,20);
                d.setColor(ThemeMode.line(LuxeTheme.BORDER));d.drawRoundRect(0,0,w-1,h-1,20,20);
                int t=Math.max(0,number(total)),a=Math.max(0,Math.min(t,number(available)));
                double fraction=t==0?0:(double)a/t;
                String pct=t==0?"—":Math.round(100*fraction)+"%";
                d.setFont(LuxeFonts.font("Dialog",Font.BOLD,13));d.setColor(ThemeMode.fg(LuxeTheme.TEXT));
                d.drawString("Fleet availability",18,25);
                d.setFont(LuxeFonts.font("Dialog",Font.BOLD,17));
                d.drawString(pct,w-18-d.getFontMetrics().stringWidth(pct),26);
                d.setFont(LuxeFonts.font("Dialog",Font.PLAIN,11));d.setColor(ThemeMode.fg(LuxeTheme.MUTED));
                d.drawString(a+" of "+t+" vehicles available",18,46);
                int track=Math.max(0,w-36);
                d.setColor(ThemeMode.line(LuxeTheme.BORDER));d.fillRoundRect(18,55,track,8,8,8);
                int filled=(int)Math.round(track*fraction);
                if(filled>0){d.setColor(new Color(16,185,129));d.fillRoundRect(18,55,filled,8,8,8);}
                d.dispose();
            }
        };
        p.setBackground(LuxeTheme.NAVY);p.setPreferredSize(new Dimension(0,78));
        java.beans.PropertyChangeListener listener=e->p.repaint();
        total.addPropertyChangeListener("text",listener);available.addPropertyChangeListener("text",listener);
        return p;
    }
    private static int number(JLabel l){try{return Integer.parseInt(l.getText().replaceAll("[^0-9]",""));}catch(Exception e){return 0;}}
    static void shortcuts(JFrame frame,JButton... actions){
        Runnable open=()->{
            JDialog dialog=new JDialog(frame,"Quick navigation",true);
            JPanel panel=new JPanel(new BorderLayout(0,10));panel.setBorder(new EmptyBorder(15,15,15,15));
            JTextField query=new JTextField();query.setToolTipText("Search features");
            DefaultListModel<JButton> model=new DefaultListModel<>();
            JList<JButton> list=new JList<>(model);
            list.setCellRenderer(new DefaultListCellRenderer(){
                @Override public Component getListCellRendererComponent(JList<?> l,Object v,int i,boolean sel,boolean focus){
                    return super.getListCellRendererComponent(l,v instanceof JButton?((JButton)v).getText():v,i,sel,focus);
                }
            });
            Runnable filter=()->{model.clear();String q=query.getText().trim().toLowerCase(java.util.Locale.ROOT);for(JButton b:actions)if(b.getText().toLowerCase(java.util.Locale.ROOT).contains(q))model.addElement(b);if(!model.isEmpty())list.setSelectedIndex(0);};
            query.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){filter.run();}public void removeUpdate(DocumentEvent e){filter.run();}public void changedUpdate(DocumentEvent e){filter.run();}});
            Runnable launch=()->{JButton chosen=list.getSelectedValue();if(chosen!=null){dialog.dispose();chosen.doClick();}};
            JButton go=new JButton("Open selected feature");go.addActionListener(e->launch.run());query.addActionListener(e->launch.run());
            list.addMouseListener(new MouseAdapter(){public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)launch.run();}});
            panel.add(query,BorderLayout.NORTH);panel.add(new JScrollPane(list),BorderLayout.CENTER);panel.add(go,BorderLayout.SOUTH);
            filter.run();dialog.setContentPane(panel);dialog.setSize(460,430);dialog.setLocationRelativeTo(frame);ThemeMode.apply(panel);dialog.setVisible(true);
        };
        JRootPane root=frame.getRootPane();root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_K,InputEvent.CTRL_DOWN_MASK),"luxe.shortcuts");
        root.getActionMap().put("luxe.shortcuts",new AbstractAction(){public void actionPerformed(ActionEvent e){open.run();}});
    }
}
