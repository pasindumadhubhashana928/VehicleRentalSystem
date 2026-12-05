package GUI;
import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

/** Consistent dark Swing controls without Nimbus light gradient painters. */
public final class LuxeTheme {
    private LuxeTheme() {}
    public static final Color NAVY = new Color(9, 16, 30), PANEL = new Color(20, 32, 51),
        BORDER = new Color(45, 65, 89), TEXT = new Color(240, 247, 255),
        MUTED = new Color(147, 165, 188), CYAN = new Color(103, 232, 249), BLUE = new Color(37, 99, 235);
    private static final Color SELECTED = new Color(30, 60, 90);
    private static ColorUIResource c(Color color){return new ColorUIResource(color);}
    public static void install() {
        MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme(){
            protected ColorUIResource getPrimary1(){return c(BORDER);}
            protected ColorUIResource getPrimary2(){return c(SELECTED);}
            protected ColorUIResource getPrimary3(){return c(PANEL);}
            protected ColorUIResource getSecondary1(){return c(BORDER);}
            protected ColorUIResource getSecondary2(){return c(MUTED);}
            protected ColorUIResource getSecondary3(){return c(NAVY);}
            public ColorUIResource getWhite(){return c(PANEL);}
            public ColorUIResource getBlack(){return c(TEXT);}
            public ColorUIResource getFocusColor(){return c(CYAN);}
        });
        try { UIManager.setLookAndFeel(new MetalLookAndFeel()); }
        catch (UnsupportedLookAndFeelException ex) { throw new IllegalStateException(ex); }
        for(Object key: UIManager.getLookAndFeelDefaults().keySet().toArray()){
            Object val=UIManager.get(key);
            if(val instanceof Font){Font f=(Font)val;UIManager.put(key,new FontUIResource(LuxeFonts.font("Dialog",f.getStyle(),f.getSize())));}
        }
        UIManager.put("defaultFont",new FontUIResource(LuxeFonts.font("Dialog",Font.BOLD,13)));
        refreshDefaults();
        ThemeMode.watchWindows();
    }
    static void refreshDefaults(){
        String[] controls={"Panel","OptionPane","Viewport","ScrollPane","TextField","FormattedTextField","PasswordField","TextArea","TextPane","EditorPane","ComboBox","Table","TableHeader","List","Tree","Button","ToggleButton","CheckBox","RadioButton","Menu","MenuBar","MenuItem","CheckBoxMenuItem","RadioButtonMenuItem","PopupMenu","TabbedPane","ToolTip","ToolBar","Spinner","FileChooser","ProgressBar","Label","Separator","ScrollBar"};
        for(String k:controls){put(PANEL,k+".background");put(TEXT,k+".foreground");put(MUTED,k+".disabledForeground",k+".disabledText");}
        put(NAVY,"Panel.background","Viewport.background","OptionPane.background","ScrollPane.background","FileChooser.background","TabbedPane.contentAreaColor");
        put(TEXT,"textText","controlText","menuText","windowText","OptionPane.messageForeground","ComboBox.selectionForeground","Table.selectionForeground","List.selectionForeground","Tree.selectionForeground","TextField.selectionForeground","PasswordField.selectionForeground","TextArea.selectionForeground","Menu.selectionForeground","MenuItem.selectionForeground");
        put(SELECTED,"textHighlight","ComboBox.selectionBackground","Table.selectionBackground","List.selectionBackground","Tree.selectionBackground","TextField.selectionBackground","PasswordField.selectionBackground","TextArea.selectionBackground","Menu.selectionBackground","MenuItem.selectionBackground","TabbedPane.selected","Button.select","ToggleButton.select");
        put(CYAN,"TextField.caretForeground","PasswordField.caretForeground","TextArea.caretForeground","ProgressBar.foreground","TabbedPane.focus");
        put(BORDER,"Table.gridColor","TabbedPane.shadow","TabbedPane.darkShadow","TabbedPane.light","TabbedPane.highlight","TabbedPane.borderHightlightColor","ScrollBar.track");
        UIManager.put("Table.showGrid",false);
    }
    private static void put(Color color,String... keys){for(String key:keys)UIManager.put(key,c(key.toLowerCase().contains("foreground")||key.toLowerCase().contains("text")&&!key.toLowerCase().contains("highlight")?ThemeMode.fg(color):ThemeMode.bg(color)));}
}
