package GUI;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Keep window manager integration native; retain a dark in-app command bar. */
final class WindowChrome {
    private WindowChrome(){}
    static void install(JFrame frame) {
        Container content=frame.getContentPane();
        JPanel shell=new JPanel(new BorderLayout());
        JPanel bar=new JPanel(new BorderLayout());
        bar.setBackground(new Color(13, 23, 38));
        bar.setBorder(new EmptyBorder(3,14,3,8));
        bar.setPreferredSize(new Dimension(0,38));
        JLabel title=new JLabel(frame instanceof LoginFrame?"MEMBER ACCESS":
                frame instanceof RegisterFrame?"CREATE MEMBERSHIP":"LUXE RENT  /  ENTERPRISE PRO   •   Ctrl+K  Quick navigation");
        title.setForeground(new Color(240, 247, 255));
        title.setFont(LuxeFonts.font("Dialog", Font.BOLD, 11));
        bar.add(title,BorderLayout.CENTER);
        JButton theme=new JButton(ThemeMode.isLight()?"Dark mode":"Light mode");
        theme.setForeground(Color.WHITE);
        theme.setFont(LuxeFonts.font("Dialog", Font.BOLD, 12));
        theme.setPreferredSize(new Dimension(144,32));
        theme.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        DashboardMotion.button(theme,new Color(13, 23, 38),false);
        theme.addActionListener(e->{ThemeMode.toggle();theme.setText(ThemeMode.isLight()?"Dark mode":"Light mode");});
        bar.add(theme,BorderLayout.EAST);
        bar.putClientProperty("luxe.theme.fixed",Boolean.TRUE);
        frame.setContentPane(shell);
        shell.add(bar,BorderLayout.NORTH);
        shell.add(content,BorderLayout.CENTER);
        frame.setMinimumSize(new Dimension(frame instanceof RegisterFrame?440:780,frame instanceof RegisterFrame?560:520));
        Rectangle usable=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension old=frame.getSize();
        frame.setSize(Math.min(old.width,usable.width),Math.min(old.height,usable.height));
        frame.setLocationRelativeTo(null);
        frame.addWindowStateListener(e->{
            if((e.getNewState()&Frame.ICONIFIED)==0) SwingUtilities.invokeLater(()->{frame.revalidate();frame.repaint();});
        });
        frame.addWindowListener(new WindowAdapter(){
            @Override public void windowActivated(WindowEvent e){theme.setText(ThemeMode.isLight()?"Dark mode":"Light mode");}
        });
        ThemeMode.apply(shell);
    }
    static JScrollPane workspaceScroll(JPanel workspace){
        class WorkspaceViewport extends JPanel implements Scrollable {
            WorkspaceViewport(){super(new BorderLayout());}
            @Override public Dimension getPreferredSize(){return new Dimension(940,560);}
            public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
            public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction){return 16;}
            public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction){return Math.max(16,(orientation==SwingConstants.HORIZONTAL?r.width:r.height)-16);}
            public boolean getScrollableTracksViewportWidth(){return getParent()!=null&&getParent().getWidth()>=940;}
            public boolean getScrollableTracksViewportHeight(){return getParent()!=null&&getParent().getHeight()>=560;}
        }
        JPanel viewport=new WorkspaceViewport();
        viewport.setBackground(LuxeTheme.NAVY);
        viewport.add(workspace,BorderLayout.CENTER);
        JScrollPane scroll=new JScrollPane(viewport,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(null);
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        return scroll;
    }
}
