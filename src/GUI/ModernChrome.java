package GUI;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Shared, opaque workspace chrome. No idle repaint timers. */
final class ModernChrome {
    private ModernChrome() {}
    static JLabel section(String name) {
        JLabel label = new JLabel(name);
        label.setFont(LuxeFonts.font("Dialog", Font.BOLD, 10));
        label.setForeground(LuxeTheme.MUTED);
        label.setBorder(new EmptyBorder(0, 12, 0, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
    static JPanel brand() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        JLabel mark = new JLabel("LX", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D)g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                p.setPaint(new GradientPaint(0,0,new Color(147, 240, 255),getWidth(),getHeight(),new Color(48, 128, 245)));
                p.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                p.dispose();
                super.paintComponent(g);
            }
        };
        mark.setForeground(new Color(15, 25, 43));
        mark.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        mark.setFont(LuxeFonts.font("Dialog", Font.BOLD, 23));
        mark.setPreferredSize(new Dimension(54, 54));
        JLabel title = new JLabel("LUXE RENT");
        title.setFont(LuxeFonts.font("Dialog", Font.BOLD, 16));
        title.setForeground(LuxeTheme.TEXT);
        panel.add(mark); panel.add(title);
        return panel;
    }
    /** Width is controlled by the drag handle, without changing the main content layout. */
    static JPanel resizableSidebar(JPanel navigation,JPanel host) {
        JPanel wrapper=new JPanel(new BorderLayout());
        wrapper.setBackground(LuxeTheme.NAVY);
        wrapper.setPreferredSize(new Dimension(260,0));
        wrapper.add(navigation,BorderLayout.CENTER);
        JPanel grip=new JPanel(){
            @Override protected void paintComponent(Graphics g){
                super.paintComponent(g);
                g.setColor(LuxeTheme.MUTED);
                for(int y=getHeight()/2-8;y<=getHeight()/2+8;y+=4)g.fillOval(3,y,2,2);
            }
        };
        grip.setPreferredSize(new Dimension(8,0));
        grip.setBackground(LuxeTheme.PANEL);
        grip.setCursor(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR));
        grip.setToolTipText("Drag to resize sidebar. Double-click to reset.");
        java.awt.event.MouseAdapter drag=new java.awt.event.MouseAdapter(){
            int startX,startWidth;
            @Override public void mousePressed(java.awt.event.MouseEvent e){startX=e.getXOnScreen();startWidth=wrapper.getWidth();}
            @Override public void mouseDragged(java.awt.event.MouseEvent e){
                int max=Math.max(235,Math.min(400,host.getWidth()-550));
                int width=Math.max(235,Math.min(max,startWidth+e.getXOnScreen()-startX));
                wrapper.setPreferredSize(new Dimension(width,0));host.revalidate();host.repaint();
            }
            @Override public void mouseClicked(java.awt.event.MouseEvent e){if(e.getClickCount()==2){wrapper.setPreferredSize(new Dimension(260,0));host.revalidate();host.repaint();}}
        };
        grip.addMouseListener(drag);grip.addMouseMotionListener(drag);
        wrapper.add(grip,BorderLayout.EAST);
        return wrapper;
    }
    static JPanel hero(String tag, String heading, String description) {
        java.net.URL url = ModernChrome.class.getResource("/images/8.jpg");
        Image image = url == null ? null : new ImageIcon(url).getImage();
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(LuxeTheme.NAVY);
        outer.setBorder(new EmptyBorder(8,20,0,20));
        JPanel inner = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w=getWidth(), h=getHeight();
                if(w<=0 || h<=0) return;
                Graphics2D p=(Graphics2D)g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                p.clip(new java.awt.geom.RoundRectangle2D.Float(0,0,w,h,12,12));
                p.setColor(LuxeTheme.PANEL); p.fillRect(0,0,w,h);
                if(image!=null && image.getWidth(this)>0 && image.getHeight(this)>0) {
                    double scale=Math.max(w*.62/image.getWidth(this),(double)h/image.getHeight(this));
                    int iw=(int)(image.getWidth(this)*scale), ih=(int)(image.getHeight(this)*scale);
                    p.drawImage(image,w-iw,(h-ih)/2,iw,ih,this);
                }
                p.setPaint(new LinearGradientPaint(0,0,w,0,new float[]{0f,.48f,1f},
                    new Color[]{LuxeTheme.PANEL,new Color(16, 36, 60,245),new Color(9, 20, 36,100)}));
                p.fillRect(0,0,w,h);
                p.setColor(LuxeTheme.CYAN); p.fillRect(0,22,2,Math.max(1,h-44));
                p.setColor(LuxeTheme.BORDER); p.drawRoundRect(0,0,w-1,h-1,12,12);
                p.dispose();
            }
        };
        inner.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        inner.setOpaque(true); inner.setBackground(LuxeTheme.NAVY);
        inner.setBorder(new EmptyBorder(8,20,8,20));
        JPanel copy = new JPanel(new GridLayout(3,1,0,0));
        copy.setOpaque(false);
        JLabel eyebrow=DashboardMotion.fitLabel(tag,9);
        eyebrow.setFont(LuxeFonts.font("Dialog", Font.BOLD, 11)); eyebrow.setForeground(LuxeTheme.CYAN);
        JLabel title=DashboardMotion.fitLabel(heading,18);
        title.setFont(LuxeFonts.font("Dialog", Font.BOLD, 22)); title.setForeground(LuxeTheme.TEXT);
        JLabel subtitle=DashboardMotion.fitLabel(description,10);
        subtitle.setFont(LuxeFonts.font("Dialog", Font.PLAIN, 12)); subtitle.setForeground(LuxeTheme.MUTED);
        copy.add(eyebrow); copy.add(title); copy.add(subtitle);
        inner.add(copy, BorderLayout.CENTER);
        outer.add(inner);
        outer.setPreferredSize(new Dimension(0,115));
        return outer;
    }
}
