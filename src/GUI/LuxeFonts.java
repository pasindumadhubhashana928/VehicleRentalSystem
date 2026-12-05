package GUI;
import java.awt.*;
import javax.swing.*;
import java.io.InputStream;
final class LuxeFonts {
 private static final Font BOLD=load("OpenSans-Bold.ttf"), HEAVY=load("OpenSans-ExtraBold.ttf");
 private LuxeFonts(){}
 private static Font load(String file){
  try(InputStream in=LuxeFonts.class.getResourceAsStream("/fonts/"+file)){
   if(in==null)throw new IllegalStateException("Missing bundled font");
   Font f=Font.createFont(Font.TRUETYPE_FONT,in);
   GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);return f;
  }catch(Exception e){return new Font("Dialog",Font.BOLD,15);}
 }
 static Font font(String ignored,int style,int size){
  int scaled=size<=10?size:size<=18?size+1:size;
  return (size>=20?HEAVY:BOLD).deriveFont((float)scaled);
 }
 static void symbols(Component c){
  String text=c instanceof AbstractButton b?b.getText():c instanceof JLabel l?l.getText():null;
  Font f=c.getFont();
  if(text!=null&&f!=null&&f.canDisplayUpTo(text)>=0){
   Font candidate=new Font("Dialog",Font.BOLD,f.getSize());
   if(candidate.canDisplayUpTo(text)<0)c.setFont(candidate);
  }
  if(c instanceof Container container)for(Component child:container.getComponents())symbols(child);
 }
}
