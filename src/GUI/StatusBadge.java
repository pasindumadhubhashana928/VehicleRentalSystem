package GUI;
import java.awt.*;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.TableCellRenderer;

final class StatusBadge extends JComponent implements TableCellRenderer {
 private String text="";
 private Color foreground, background, cell;
 @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int column){
  text=value==null?"":value.toString();
  boolean light=ThemeMode.isLight();
  cell=selected?table.getSelectionBackground():table.getBackground();
  switch(text.trim().toLowerCase(Locale.ROOT)){
   case "ready for pickup","completed","approved","available","active","good","resolved","paid" -> {
    background=light?new Color(219,244,229):new Color(15,52,54);
    foreground=light?new Color(0,112,60):new Color(0,190,100);
   }
   case "awaiting return","cancelled","canceled","rejected","rented","expired","unavailable","inactive" -> {
    background=light?new Color(255,229,231):new Color(58,39,53);
    foreground=light?new Color(172,32,45):new Color(255,100,106);
   }
   case "upcoming","verify vehicle","pending","due for service","open","scheduled" -> {
    background=light?new Color(255,241,207):new Color(57,48,34);
    foreground=light?new Color(133,83,0):new Color(250,190,70);
   }
   default -> {background=light?new Color(229,235,242):new Color(42,57,76);foreground=light?new Color(50,65,85):LuxeTheme.TEXT;}
  }
  setFont(LuxeFonts.font("Dialog",Font.BOLD,11));setToolTipText(text);return this;
 }
 @Override protected void paintComponent(Graphics g){
  Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  p.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
  p.setColor(cell);p.fillRect(0,0,getWidth(),getHeight());
  if(!text.isEmpty()){
   Font f=getFont();p.setFont(f);
   while(f.getSize()>8&&p.getFontMetrics().stringWidth(text)>getWidth()-12){f=f.deriveFont((float)f.getSize()-1);p.setFont(f);}
   FontMetrics m=p.getFontMetrics();int w=Math.min(getWidth()-4,m.stringWidth(text)+16),h=Math.min(getHeight()-4,m.getHeight()+6);
   if(w>0&&h>0){int x=(getWidth()-w)/2,y=(getHeight()-h)/2;p.setColor(background);p.fillRoundRect(x,y,w,h,h,h);p.setColor(foreground);p.drawString(text,(getWidth()-m.stringWidth(text))/2,(getHeight()-m.getHeight())/2+m.getAscent());}
  }
  p.dispose();
 }
}
