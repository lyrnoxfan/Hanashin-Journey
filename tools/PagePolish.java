import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
// Isolated scene pass: never rewrites the gallery, "Me" header or navigation assets.
class PagePolish extends PrintEdition {
 static Color mix(Color a,Color b,float t){return new Color(Math.round(a.getRed()*(1-t)+b.getRed()*t),Math.round(a.getGreen()*(1-t)+b.getGreen()*t),Math.round(a.getBlue()*(1-t)+b.getBlue()*t));}
 static void spark(Graphics2D g,int x,int y,int r){Path2D p=new Path2D.Float();p.moveTo(x,y-r);p.quadTo(x+1,y-1,x+r,y);p.quadTo(x+1,y+1,x,y+r);p.quadTo(x-1,y+1,x-r,y);p.quadTo(x-1,y-1,x,y-r);g.fill(p);}
 static BufferedImage header(){BufferedImage b=canvas(800,440);Graphics2D g=pen(b);g.setPaint(new GradientPaint(0,0,mix(ink,paper,.29f),680,380,ink));g.fillRect(0,0,800,440);
   // Put ornament at the outside edges rather than across search or shortcuts.
   g.setColor(new Color(255,244,235,38));for(int j=0;j<3;j++)g.drawOval(-235-j*17,-340-j*17,470+j*34,470+j*34);
   for(int j=0;j<12;j++)spark(g,665+(j*41)%125,14+(j*31)%97,2+j%5);g.dispose();return b;}
 static BufferedImage pay(int w,int h){BufferedImage b=canvas(w,h);Graphics2D g=pen(b);
   g.setPaint(new GradientPaint(0,0,mix(ink,paper,.34f),0,h,ink));g.fillRect(0,0,w,h);
   Graphics2D port=(Graphics2D)g.create();port.clipRect((int)(w*.66),0,(int)(w*.26),(int)(h*.15));
   int height=(int)(h*.21),width=height*art.getWidth()/art.getHeight();port.drawImage(art,(int)(w*.80)-width/2,(int)(h*.005),width,height,null);port.dispose();
   g.setColor(new Color(255,238,232,75));for(int j=0;j<9;j++)spark(g,(int)(w*(.08+.022*j)),(int)(h*(.023+.009*(j%4))),2+w/300);g.dispose();return b;}
 static void mainPass(String dest)throws Exception{
   BufferedImage proof=canvas(920,660);Graphics2D p=pen(proof);p.setColor(ivory);p.fillRect(0,0,920,660);
   for(i=0;i<ids.length;i++){String id="anime_"+ids[i];dir=new File("app/src/main/assets/themes",id);ink=Color.decode("#"+inks[i]);paper=Color.decode("#"+lights[i]);art=ImageIO.read(new File("/tmp/anime/girl_"+id+".png"));save(header(),"home_navi_bg");ImageIO.write(art,"png",new File("app/src/main/assets/footers/"+id+".png"));
    BufferedImage logo=canvas(240,88);Graphics2D g=pen(logo);g.setColor(new Color(255,247,242,200));spark(g,120,46,14);spark(g,97,47,5);spark(g,144,43,6);g.dispose();save(logo,"ltp/logo");
    for(String n:new String[]{"background_2x1","background_16x9","background_4x3"}){BufferedImage old=ImageIO.read(new File(dir,"ltp/"+n));save(pay(old.getWidth(),old.getHeight()),"ltp/"+n);}
    if(i==0){BufferedImage a=canvas(400,630);Graphics2D h=pen(a);h.setColor(new Color(241,244,248));h.fillRect(0,0,400,630);h.drawImage(header(),0,0,400,171,null);h.setColor(Color.WHITE);h.fillRoundRect(60,42,277,41,34,34);h.setColor(ink);type(h,"Search",83,70,18);for(int j=0;j<4;j++){h.setColor(ivory);h.drawOval(32+j*99,106,31,31);}h.setColor(Color.WHITE);h.fillRoundRect(12,176,376,79,23,23);h.setColor(paper);h.fillRoundRect(30,201,174,12,8,8);h.setPaint(new GradientPaint(0,263,new Color(241,244,248),0,600,paper));h.fillRect(0,260,400,370);fit(h,art,50,276,310,330);h.dispose();p.drawImage(a,22,15,null);
    BufferedImage v=pay(400,630);h=pen(v);h.setColor(ink);h.fillRoundRect(119,34,162,29,25,25);h.setColor(Color.WHITE);h.fillRoundRect(12,88,376,340,16,16);h.setColor(paper);h.fillRoundRect(106,188,188,122,8,8);h.setColor(ink);type(h,"CODE AREA",133,255,22);h.setColor(new Color(28,24,38,140));h.fillRoundRect(12,454,376,157,17,17);h.setColor(ivory);for(int j=0;j<3;j++)h.fillRoundRect(32,482+j*44,79+j*19,7,5,5);h.dispose();p.drawImage(v,468,15,null);}}
   p.dispose();ImageIO.write(proof,"png",new File(dest));}
 public static void main(String[] args)throws Exception{mainPass(args[0]);}
}
