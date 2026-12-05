package GUI;
import java.awt.*;
import javax.swing.*;
import java.util.*;
public final class VehicleThumbnails {
 private static final Map<String,ImageIcon> CACHE=new HashMap<>();
 private VehicleThumbnails(){}
 public static synchronized ImageIcon get(String brand,String model){
  String b=brand==null?"":brand.toLowerCase(Locale.ROOT).trim();
  String file=b.contains("bmw")?"bmw.jpg":b.contains("toyota")||b.contains("range rover")||b.contains("land rover")||b.contains("mitsubishi")||b.contains("nissan")?"toyota.png":b.contains("audi")?"audi.png":new String[]{"audi.png","bmw.jpg","toyota.png"}[Math.floorMod(b.hashCode(),3)];
  return CACHE.computeIfAbsent(file,VehicleThumbnails::load);
 }
 private static ImageIcon load(String file){
  java.net.URL url=VehicleThumbnails.class.getResource("/images/"+file);
  if(url!=null){ImageIcon icon=new ImageIcon(url);if(icon.getIconWidth()>0&&icon.getIconHeight()>0){double scale=Math.min(100.0/icon.getIconWidth(),56.0/icon.getIconHeight());return new ImageIcon(icon.getImage().getScaledInstance(Math.max(1,(int)(icon.getIconWidth()*scale)),Math.max(1,(int)(icon.getIconHeight()*scale)),Image.SCALE_SMOOTH));}}
  return null; // Missing asset: do not introduce a fourth vehicle image.
 }
}
