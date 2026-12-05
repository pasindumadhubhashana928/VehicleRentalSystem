package GUI;
import java.awt.*;
import java.awt.event.*;
import java.util.WeakHashMap;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.JTextComponent;

/** Live palette conversion; original component colors are retained for reversal. */
final class ThemeMode {
    private static boolean light=java.util.prefs.Preferences.userNodeForPackage(ThemeMode.class).getBoolean("light",false);
    private static final WeakHashMap<Component,Color[]> originals=new WeakHashMap<>();
    private ThemeMode(){}
    static boolean isLight(){return light;}
    static Color bg(Color c){
        if(!light||c==null||c.getAlpha()==0)return c;
        int r=c.getRed(),g=c.getGreen(),b=c.getBlue(),max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b));
        if(max<115 && max-min<75){
            int v=max<38?244:max<60?255: max<80?237: max<100?226:218;
            return new Color(v,Math.min(255,v+3),Math.min(255,v+8),c.getAlpha());
        }
        return c;
    }
    static Color fg(Color c){
        if(!light||c==null)return c;
        int r=c.getRed(),g=c.getGreen(),b=c.getBlue(),max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b));
        if(c.equals(LuxeTheme.CYAN))return new Color(12, 87, 133);
        if(min>115 && max-min<65)return new Color(37,48,66,c.getAlpha());
        if(g>130 && (g>r*1.15 || b>r*1.15))return new Color(r*45/100,g*45/100,b*45/100,c.getAlpha());
        if(r>170 && g<160)return new Color(r*65/100,g*55/100,b*55/100,c.getAlpha());
        return c;
    }
    static String htmlText(){return light?"#222225":"#f5f5f3";}
    static Color line(Color c){return light?new Color(204, 219, 234):c;}
    static void toggle(){
        light=!light;java.util.prefs.Preferences.userNodeForPackage(ThemeMode.class).putBoolean("light",light);
        for(Window w:Window.getWindows())if(w.isDisplayable()){apply(w);w.repaint();}
    }
    static void apply(Component comp){
        if(comp instanceof JComponent && Boolean.TRUE.equals(((JComponent)comp).getClientProperty("luxe.theme.fixed")))return;
        Color[] old=originals.computeIfAbsent(comp,k->new Color[]{k.getBackground(),k.getForeground()});
        comp.setBackground(bg(old[0]));
        Color foreground=fg(old[1]);
        if(comp instanceof JButton){
            JButton b=(JButton)comp;
            if(b.getClientProperty("luxe.button.base") instanceof Color){
                Color base=(Color)b.getClientProperty("luxe.button.base");
                if(!Boolean.TRUE.equals(b.getClientProperty("luxe.button.nav")) && (base.equals(LuxeTheme.BLUE)||base.equals(bg(base))))foreground=old[1];
                if(Boolean.TRUE.equals(b.getClientProperty("luxe.button.nav")) && !b.getText().contains("Logout"))foreground=fg(Boolean.TRUE.equals(b.getClientProperty("luxe.active"))?LuxeTheme.CYAN:LuxeTheme.TEXT);
            } else if(old[0]!=null && bg(old[0]).equals(old[0]) && Color.WHITE.equals(old[1]))foreground=old[1];
        }
        comp.setForeground(foreground);
        if(comp instanceof JTextComponent){JTextComponent t=(JTextComponent)comp;t.setCaretColor(fg(old[1]));}
        if(comp instanceof JTable){JTable table=(JTable)comp;table.setSelectionBackground(light?new Color(213, 231, 247):new Color(45, 65, 89));table.setSelectionForeground(light?new Color(34, 34, 37):LuxeTheme.TEXT);table.setGridColor(line(LuxeTheme.BORDER));}
        if(comp instanceof Container)for(Component c:((Container)comp).getComponents())apply(c);
    }
    static void watchWindows(){Toolkit.getDefaultToolkit().addAWTEventListener(e->{if(e instanceof WindowEvent && e.getID()==WindowEvent.WINDOW_OPENED){Window w=((WindowEvent)e).getWindow();apply(w);LuxeFonts.symbols(w);}},AWTEvent.WINDOW_EVENT_MASK);}
}
