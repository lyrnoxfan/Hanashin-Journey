import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

// Render page-specific layouts at their native aspect ratios. Source art is read-only.
class PrintEdition {
 static String[] ids={"sakura","ocean","violet","silver","sunset","mint"};
 static String[] titles={"SAKURA","TIDELINE","NOCTURNE","MOONRISE","DAYBREAK","HERBARIUM"};
 static String[] inks={"63374D","285067","443753","384B60","75482F","33564F"};
 static String[] lights={"F1D6D6","CADFE9","DDD4EC","DAE1EA","F6D8BB","CFE5D7"};
 static Color ink,paper,ivory=new Color(255,251,241); static int i;
 static File dir; static BufferedImage art;
 static BufferedImage canvas(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
 static Graphics2D pen(BufferedImage b){Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);return g;}
 static void type(Graphics2D g,String s,int x,int y,int size){g.setFont(new Font("Serif",Font.PLAIN,size));g.drawString(s,x,y);}
 static void fit(Graphics2D g,BufferedImage a,int x,int y,int w,int h){double k=Math.min((double)w/a.getWidth(),(double)h/a.getHeight());int W=(int)(a.getWidth()*k),H=(int)(a.getHeight()*k);g.drawImage(a,x+(w-W)/2,y+(h-H)/2,W,H,null);}
 static void save(BufferedImage b,String p)throws Exception{ImageIO.write(b,"png",new File(dir,p));}
 static void field(Graphics2D g,int w,int h,boolean dark){
   g.setColor(dark?ink:paper);g.fillRect(0,0,w,h);
   g.setStroke(new BasicStroke(Math.max(1,w/600f)));g.setColor(dark?new Color(255,255,255,27):new Color(64,37,53,26));
   for(int j=0;j<5;j++){int y=h*(42+j*5)/100;g.draw(new CubicCurve2D.Double(-w*.1,y,w*.24,y+h*.18,w*.63,y-h*.18,w*1.1,y+h*.04));}
 }
 static BufferedImage page(boolean profile)throws Exception{
   BufferedImage b=canvas(750,412);Graphics2D g=pen(b);field(g,750,412,true);
   if(profile){g.setColor(ivory);g.fillRoundRect(460,42,142,181,8,8);g.setColor(paper);g.fillRect(466,48,130,157);fit(g,art,468,50,126,153);g.setColor(ink);type(g,"PL. 0"+(i+1),472,218,11);}
   g.dispose();return b;
 }
 static BufferedImage logo(){
   BufferedImage b=canvas(240,88);Graphics2D g=pen(b);g.setColor(ivory);g.fillRoundRect(4,5,232,78,12,12);
   fit(g,art,10,7,65,73);g.setColor(ink);type(g,"PLATE   0"+(i+1),86,34,14);type(g,titles[i],85,60,19);g.dispose();return b;
 }
 static void nav()throws Exception{for(String mode:new String[]{"","dark#"})for(String tab:new String[]{"home","mime"})for(String state:new String[]{"normal","selected"}){
   String p=mode+"tab_bar_"+tab+"_icon_"+state;BufferedImage old=ImageIO.read(new File(dir,p)),b=canvas(old.getWidth(),old.getHeight());Graphics2D g=pen(b);g.scale(b.getWidth()/72.,b.getHeight()/72.);g.setStroke(new BasicStroke(state.equals("selected")?4:3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(mode.isEmpty()?ink:ivory);
   if(tab.equals("home")){g.drawPolyline(new int[]{14,36,58},new int[]{34,15,34},3);g.drawPolyline(new int[]{20,20,52,52},new int[]{32,56,56,32},4);g.drawLine(34,55,34,44);}
   else{g.drawOval(28,14,16,16);g.drawArc(15,36,42,36,12,156);}
   g.dispose();save(b,p);
 }}
 public static void main(String[] args)throws Exception{
  BufferedImage sheet=canvas(960,6*180);Graphics2D s=pen(sheet);
  for(i=0;i<ids.length;i++){String id="anime_"+ids[i];dir=new File("app/src/main/assets/themes",id);art=ImageIO.read(new File("/tmp/anime/girl_"+id+".png"));ink=Color.decode("#"+inks[i]);paper=Color.decode("#"+lights[i]);
   BufferedImage home=page(false),me=page(true),badge=logo();save(home,"home_navi_bg");save(me,"me_navi_bg");save(badge,"ltp/logo");save(canvas(200,60),"ltp/mask");nav();
   for(String p:new String[]{"background_2x1","background_16x9","background_4x3"}){BufferedImage old=ImageIO.read(new File(dir,"ltp/"+p));BufferedImage b=canvas(old.getWidth(),old.getHeight());Graphics2D g=pen(b);field(g,b.getWidth(),b.getHeight(),false);g.dispose();save(b,"ltp/"+p);}
   BufferedImage cover=canvas(750,310);Graphics2D g=pen(cover);field(g,750,310,false);g.setColor(ink);type(g,"HANASHIN   /   ART COLLECTION",32,48,14);type(g,titles[i],30,162,46);type(g,"PLATE   0"+(i+1)+"   /   06",32,270,16);fit(g,art,385,6,340,299);g.dispose();File covers=new File("app/src/main/assets/covers");covers.mkdirs();ImageIO.write(cover,"png",new File(covers,id+".png"));
   int y=i*180;s.setColor(ivory);s.fillRect(0,y,960,180);s.drawImage(cover,6,y+12,346,143,null);s.drawImage(me,364,y+12,283,155,null);s.setColor(paper);s.fillRoundRect(660,y+12,286,155,14,14);s.drawImage(badge,679,y+48,247,90,null);
  }s.dispose();ImageIO.write(sheet,"png",new File(args[0]));
 }
}
