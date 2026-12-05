package GUI;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** Local inactivity timeout, not a server-side session boundary. */
final class SessionTimeout {
    private SessionTimeout(){}
    static void install(JFrame frame){
        final long[] last={System.nanoTime()};
        AWTEventListener activity=e->{
            if(e.getSource() instanceof Component){
                Component c=(Component)e.getSource();
                Window w=c instanceof Window?(Window)c:SwingUtilities.getWindowAncestor(c);
                while(w!=null){if(w==frame){last[0]=System.nanoTime();break;}w=w.getOwner();}
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(activity,AWTEvent.KEY_EVENT_MASK|AWTEvent.MOUSE_EVENT_MASK|AWTEvent.MOUSE_WHEEL_EVENT_MASK);
        Timer timer=new Timer(15000,e->{
            if(!frame.isDisplayable())return;
            if(System.nanoTime()-last[0]>=15L*60*1_000_000_000L){
                ((Timer)e.getSource()).stop();
                for(Window w:frame.getOwnedWindows())w.dispose();
                frame.dispose();
                LoginFrame login=new LoginFrame();login.setVisible(true);
                JOptionPane.showMessageDialog(login,"Your session ended after 15 minutes of inactivity.");
            }
        });
        frame.addWindowListener(new WindowAdapter(){@Override public void windowClosed(WindowEvent e){timer.stop();Toolkit.getDefaultToolkit().removeAWTEventListener(activity);}});
        timer.start();
    }
}
