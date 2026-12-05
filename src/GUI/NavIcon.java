package GUI;
import java.awt.*;
import javax.swing.*;
final class NavIcon implements Icon {
 private final String kind;
 NavIcon(String text){kind=text.toLowerCase(java.util.Locale.ROOT);}
 public int getIconWidth(){return 19;} public int getIconHeight(){return 19;}
 public void paintIcon(Component c,Graphics g,int x,int y){
  Graphics2D p=(Graphics2D)g.create();p.translate(x,y);p.setColor(c.getForeground());p.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  if(kind.contains("dashboard")){for(int i=0;i<2;i++)for(int j=0;j<2;j++)p.drawRoundRect(2+i*9,2+j*9,6,6,2,2);}
  else if(kind.contains("fleet")||kind.contains("vehicle gallery")||kind.contains("browse")){p.drawRoundRect(2,7,15,8,3,3);p.drawLine(4,7,7,3);p.drawLine(7,3,13,3);p.drawLine(13,3,16,7);p.drawLine(5,15,5,17);p.drawLine(14,15,14,17);}
  else if(kind.contains("reservation")||kind.contains("rental")){p.drawRoundRect(2,4,15,13,2,2);p.drawLine(2,8,17,8);p.drawLine(6,2,6,6);p.drawLine(13,2,13,6);}
  else if(kind.contains("customer")||kind.contains("profile")){p.drawOval(6,2,7,7);p.drawArc(2,10,15,12,0,180);}
  else if(kind.contains("finance")){p.drawRoundRect(2,4,15,12,3,3);p.drawLine(2,8,17,8);p.drawLine(12,12,15,12);}
  else if(kind.contains("logout")){p.drawRect(2,3,8,13);p.drawLine(7,10,17,10);p.drawLine(14,7,17,10);p.drawLine(14,13,17,10);}
  else if(kind.contains("maintenance")){p.drawOval(2,2,7,7);p.drawLine(8,8,16,16);p.drawLine(12,16,16,12);}
  else {p.drawRoundRect(3,3,13,14,2,2);p.drawLine(6,7,13,7);p.drawLine(6,11,13,11);p.drawLine(6,14,10,14);}
  p.dispose();
 }
}
