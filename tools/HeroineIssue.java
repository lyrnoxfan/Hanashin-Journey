import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

// Illustration-first layout edition. Draw original-color cutouts as immutable image layers.
class HeroineIssue extends PrintEdition {
 static String[] vivid={"E45089","2589B9","8662BA","7092BC","D77636","39A481"};
 static String[] issue={"Petal Diary","Blue Current","Violet Hour","Lunar Waltz","Amber Chorus","Mint Letter"};
 static Color bright; static BufferedImage other;
 static void backdrop(Graphics2D g,int w,int h){
  g.setPaint(new GradientPaint(0,0,ink,w,h,bright));g.fillRect(0,0,w,h);
  Graphics2D k=(Graphics2D)g.create();k.scale(w/750.,h/412.);
  k.setColor(new Color(255,255,255,16));for(int x=-420;x<850;x+=17)k.drawLine(x,412,x+330,0);
  Random r=new Random(983+i);for(int n=0;n<42;n++){
   int x=r.nextInt(765),y=r.nextInt(422),a=3+r.nextInt(8);k.setColor(new Color(255,247,245,48+r.nextInt(62)));k.setStroke(new BasicStroke(1.4f));
   switch(i){case 0:k.fillOval(x,y,a*2,a);break;case 1:k.drawOval(x,y,a*2,a*2);break;case 2:k.drawPolygon(new int[]{x,x+a,x,x-a},new int[]{y-a,y,y+a,y},4);break;case 3:k.drawArc(x,y,a*2,a*2,65,250);break;case 4:k.fillOval(x,y,a,a/2+1);k.drawLine(x+a,y,x+a,y-a);break;default:k.drawArc(x,y,a*2,a,0,175);k.drawLine(x,y+a/2,x+a*2,y);}}
  k.dispose();
 }
 static void figure(Graphics2D g,BufferedImage img,int center,int top,int height){
  int width=img.getWidth()*height/img.getHeight();g.drawImage(img,center-width/2,top,width,height,null);
 }
 static void panel(Graphics2D g,BufferedImage img,int x,int top,int height,Polygon clip){
  Graphics2D p=(Graphics2D)g.create();p.clip(clip);p.setColor(paper);p.fill(clip);
  for(int a=0;a<800;a+=9)for(int b=0;b<420;b+=9){p.setColor(new Color(70,50,90,24));p.fillOval(a,b,3,3);}
  figure(p,img,x,top,height);p.dispose();g.setStroke(new BasicStroke(6));g.setColor(ivory);g.draw(clip);
 }
 static BufferedImage scene(int mode){
  int h=mode==0?350:412;BufferedImage b=canvas(750,h);Graphics2D g=pen(b);backdrop(g,750,h);
  if(mode==0){
   panel(g,other,116,18,370,new Polygon(new int[]{-8,284,196,-8},new int[]{-8,-8,h+8,h+8},4));
   figure(g,art,485,9,540);
   g.setColor(ink);g.fillRoundRect(12,h-60,218,46,14,14);g.setColor(ivory);type(g,issue[i],24,h-29,26);
  }else if(mode==1){
   // Phones render the search row over y~100..168. Keep the eyes in the band above it.
   figure(g,art,467,5,250);g.setPaint(new GradientPaint(0,158,new Color(ink.getRed(),ink.getGreen(),ink.getBlue(),0),0,251,ink));g.fillRect(0,158,750,254);
  }else{
   panel(g,other,670,60,290,new Polygon(new int[]{624,765,765,566},new int[]{-8,-8,420,420},4));
   figure(g,art,429,16,455);
  }g.dispose();return b;
 }
 static BufferedImage portrait(int w,int h,boolean framed){
  BufferedImage b=canvas(w,h);Graphics2D g=pen(b);
  if(framed)g.clip(new RoundRectangle2D.Double(1,1,w-2,h-2,h*.38,h*.38));
  backdrop(g,w,h);figure(g,art,w/2,0,(int)(h*2.5));g.dispose();return b;
 }
 public static void main(String[] args)throws Exception{
  BufferedImage board=canvas(1120,6*218);Graphics2D s=pen(board);s.setColor(ivory);s.fillRect(0,0,1120,board.getHeight());
  for(i=0;i<6;i++){String id="anime_"+ids[i];dir=new File("app/src/main/assets/themes",id);
   art=ImageIO.read(new File("/tmp/anime/girl_"+id+".png"));other=ImageIO.read(new File("/tmp/anime/girl_anime_"+ids[(i+1)%6]+".png"));
   paper=Color.decode("#"+lights[i]);ink=Color.decode("#"+inks[i]);bright=Color.decode("#"+vivid[i]);
   BufferedImage cover=scene(0),home=scene(1),me=scene(2),mark=portrait(240,88,true);save(home,"home_navi_bg");save(me,"me_navi_bg");save(mark,"ltp/logo");ImageIO.write(cover,"png",new File("app/src/main/assets/covers/"+id+".png"));
   for(String p:new String[]{"background_2x1","background_16x9","background_4x3"}){BufferedImage old=ImageIO.read(new File(dir,"ltp/"+p)),b=canvas(old.getWidth(),old.getHeight());Graphics2D g=pen(b);backdrop(g,b.getWidth(),b.getHeight());g.dispose();save(b,"ltp/"+p);}
   for(String m:new String[]{"","dark#"})for(String st:new String[]{"normal","selected"}){
    String p=m+"tab_bar_mime_icon_"+st;BufferedImage old=ImageIO.read(new File(dir,p));save(portrait(old.getWidth(),old.getHeight(),true),p);}
   if(i==0){File f=new File("app/src/main/res/drawable-nodpi");f.mkdirs();ImageIO.write(portrait(192,192,true),"png",new File(f,"ic_heroine.png"));}
   int y=i*218;s.drawImage(cover,8,y+10,415,194,null);s.drawImage(home,430,y+10,278,152,null);s.drawImage(me,715,y+10,393,194,null);s.drawImage(mark,490,y+160,116,43,null);
  }s.dispose();ImageIO.write(board,"png",new File(args[0]));
 }
}
