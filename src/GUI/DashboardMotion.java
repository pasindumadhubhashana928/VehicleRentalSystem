package GUI;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.border.EmptyBorder;

/** Short, event-driven transitions; no idle animation or database polling. */
final class DashboardMotion {
    private DashboardMotion() {}
    private static Color blend(Color a, Color b, float t) {
        return new Color((int)(a.getRed()+(b.getRed()-a.getRed())*t), (int)(a.getGreen()+(b.getGreen()-a.getGreen())*t), (int)(a.getBlue()+(b.getBlue()-a.getBlue())*t));
    }
    static void button(JButton b, Color base, boolean nav) {
        b.putClientProperty("luxe.button.base",base);
        b.putClientProperty("luxe.button.nav",nav);
        b.setUI(new BasicButtonUI() {
            float hover=0, from=0, target=0; long started;
            final Timer timer=new Timer(15,e->{float t=Math.min(1f,(System.nanoTime()-started)/180_000_000f); hover=from+(target-from)*(1-(1-t)*(1-t)*(1-t)); b.repaint(); if(t>=1 || !b.isShowing()) ((Timer)e.getSource()).stop();});
            void move(float to){from=hover;target=to;started=System.nanoTime();timer.start();}
            final MouseAdapter listener=new MouseAdapter(){public void mouseEntered(MouseEvent e){move(1);}public void mouseExited(MouseEvent e){move(0);}};
            @Override public void installUI(JComponent c){super.installUI(c);b.addMouseListener(listener);}
            @Override public void uninstallUI(JComponent c){timer.stop();b.removeMouseListener(listener);super.uninstallUI(c);}
            @Override public void paint(Graphics g,JComponent c){
                Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int w=c.getWidth(),h=c.getHeight(); boolean active=Boolean.TRUE.equals(b.getClientProperty("luxe.active"));
                Color low=nav?(active?new Color(20, 61, 91):base):base;
                Color high=nav?new Color(28, 75, 110):blend(base,LuxeTheme.CYAN,.24f);
                Color fill=blend(low,high,hover); if(!Boolean.TRUE.equals(b.getClientProperty("luxe.theme.fixed")) && (nav || !base.equals(LuxeTheme.BLUE)))fill=nav&&ThemeMode.isLight()?(active?new Color(207, 232, 250):blend(new Color(241, 247, 253),new Color(220, 237, 251),hover)):ThemeMode.bg(fill);if(b.getModel().isPressed())fill=blend(fill,Color.BLACK,.2f);
                if(!b.isEnabled())fill=blend(fill,new Color(15, 23, 42),.65f);
                p.setPaint(new GradientPaint(0,0,blend(fill,Color.WHITE,nav?.015f:.045f),w,h,fill));p.fillRoundRect(1,1,w-3,h-3,10,10);
                p.setColor(blend(new Color(47, 72, 99),LuxeTheme.CYAN,active?.75f:hover*.65f));if(!nav || active || hover>.02f) p.drawRoundRect(1,1,w-3,h-3,10,10);
                if(nav && active){p.setColor(ThemeMode.fg(LuxeTheme.CYAN));p.fillRoundRect(4,8,3,Math.max(1,h-16),3,3);}
                if(b.hasFocus()){p.setColor(LuxeTheme.CYAN);p.drawRoundRect(4,4,w-9,h-9,9,9);}
                p.dispose();super.paint(g,c);
            }
        });
        b.setOpaque(false);b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);b.setRolloverEnabled(true);
        b.setBorder(new EmptyBorder(8,16,8,16));
    }
    static void selected(JButton b,boolean active){b.putClientProperty("luxe.active",active);b.setForeground(active?LuxeTheme.CYAN:LuxeTheme.TEXT); if(ThemeMode.isLight() && b.isShowing())b.setForeground(ThemeMode.fg(b.getForeground()));b.repaint();}
    /** Fit long KPI labels to their allocated width without painting outside it. */
    static JLabel fitLabel(String text, int minSize) {
        return new JLabel(text) {
            @Override protected void paintComponent(Graphics g) {
                Font original = getFont();
                if (original == null) { super.paintComponent(g); return; }
                Graphics copy = g.create();
                try {
                    Insets in = getInsets();
                    int available = Math.max(0, getWidth()-in.left-in.right);
                    Font chosen = original;
                    while (chosen.getSize() > minSize && getFontMetrics(chosen).stringWidth(getText()) > available)
                        chosen = chosen.deriveFont((float)(chosen.getSize()-1));
                    copy.setFont(chosen);
                    copy.setColor(getForeground());
                    FontMetrics fm = copy.getFontMetrics();
                    String value = getText();
                    if (fm.stringWidth(value) > available) {
                        while (!value.isEmpty() && fm.stringWidth(value + "…") > available) value = value.substring(0,value.length()-1);
                        value += "…";
                    }
                    copy.clipRect(in.left, in.top, available, Math.max(0,getHeight()-in.top-in.bottom));
                    copy.drawString(value,in.left,(getHeight()-fm.getHeight())/2+fm.getAscent());
                } finally { copy.dispose(); }
            }
            @Override public String getToolTipText() { return getText(); }
        };
    }
    static JPanel metric(Color accent){
        return new JPanel(new BorderLayout(5,5)){
            { setOpaque(true); setBackground(LuxeTheme.NAVY); }
            float glow=0,from=0,target=0;long start;
            final Timer timer=new Timer(15,e->{float t=Math.min(1f,(System.nanoTime()-start)/200_000_000f);glow=from+(target-from)*(1-(1-t)*(1-t));repaint();if(t>=1||!isShowing())((Timer)e.getSource()).stop();});
            final MouseAdapter listener=new MouseAdapter(){public void mouseEntered(MouseEvent e){move(1);}public void mouseExited(MouseEvent e){Point p=SwingUtilities.convertPoint(e.getComponent(),e.getPoint(),DashboardMotionPanel());if(!contains(p))move(0);}private JPanel DashboardMotionPanel(){return panel();}};
            JPanel panel(){return this;}
            void move(float v){if(target==v)return;from=glow;target=v;start=System.nanoTime();timer.start();}
            void watch(Component c){c.addMouseListener(listener);if(c instanceof Container)for(Component child:((Container)c).getComponents())watch(child);}
            @Override public void addNotify(){super.addNotify();watch(this);}
            @Override public void removeNotify(){timer.stop();unwatch(this);super.removeNotify();}
            void unwatch(Component c){c.removeMouseListener(listener);if(c instanceof Container)for(Component child:((Container)c).getComponents())unwatch(child);}
            @Override protected void paintComponent(Graphics g){super.paintComponent(g);Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int w=getWidth(),h=getHeight();p.setPaint(new GradientPaint(0,0,ThemeMode.bg(blend(LuxeTheme.PANEL,accent,glow*.17f)),w,h,ThemeMode.bg(new Color(15, 25, 43))));p.fillRoundRect(1,1,w-3,h-3,12,12);p.setColor(blend(ThemeMode.line(LuxeTheme.BORDER),accent,glow));p.drawRoundRect(1,1,w-3,h-3,12,12);p.dispose();}
        };
    }
}
