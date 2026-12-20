import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.Random;
class JourneyIssue extends PrintEdition {
 static String[] sky={"F7CED5","B7DFE8","363659","ACB9CE","FFBA88","C0DED0"}, ground={"A45071","367E94","77619E","647894","AA634F","427F69"},en={"SAKURA LINE","COASTAL EXPRESS","OBSERVATORY","LUNAR TRAIL","ROOFTOP RADIO","GLASS GARDEN"};
 static Color c(String s){return Color.decode("#"+s);}
 static void landscape(Graphics2D g){Color a=c(sky[i]),b=c(ground[i]);g.setPaint(new GradientPaint(0,0,a,0,480,paper));g.fillRect(0,0,800,480);
  g.setColor(i==2?ivory:new Color(255,250,229,180));g.fillOval(108,50,85,85);Random r=new Random(i+17);
  if(i==2||i==3){for(int j=0;j<65;j++){int x=r.nextInt(800),y=r.nextInt(210);g.fillOval(x,y,2+j%3,2+j%3);}}
  g.setColor(new Color(b.getRed(),b.getGreen(),b.getBlue(),90));Path2D m=new Path2D.Double();m.moveTo(0,480);for(int x=-40;x<850;x+=45)m.lineTo(x,210+r.nextInt(45));m.lineTo(850,480);m.closePath();g.fill(m);
  g.setColor(b);switch(i){
  case 0:case 1:
    if(i==1){g.fillRect(0,295,800,185);g.setColor(paper);for(int x=0;x<800;x+=63)g.drawLine(x,320+x%90,x+42,320+x%90);}
    g.setColor(ink);g.fillRect(0,365,800,9);for(int x=-25;x<800;x+=210){g.fillRect(x,122,4,244);g.draw(new QuadCurve2D.Double(x,126,x+90,151,x+210,126));}
    g.setColor(ivory);g.fillRoundRect(38,285,335,67,18,18);g.setColor(b);g.fillRect(38,330,335,10);for(int x=51;x<355;x+=29){g.setColor(ink);g.fillRoundRect(x,294,21,24,5,5);}break;
  case 2:g.fillArc(37,173,207,178,0,180);g.fillRect(42,260,198,65);g.setColor(ink);g.drawArc(93,174,82,173,15,150);g.fillRect(36,257,208,6);break;
  case 3:for(int x=-25;x<810;x+=27){int y=241+r.nextInt(50);g.fillPolygon(new int[]{x,x+20,x+40},new int[]{y+87,y,y+87},3);}break;
  case 4:for(int x=0;x<800;){int w=30+r.nextInt(66),y=205+r.nextInt(105);g.setColor(b);g.fillRect(x,y,w,480-y);g.setColor(paper);for(int n=x+6;n<x+w-4;n+=16)g.fillRect(n,y+13,6,9);g.setColor(ink);g.drawLine(x+8,y,x+8,y-32);x+=w+4;}break;
  default:for(int x=0;x<800;x+=105){g.drawLine(x,75,x+60,27);g.drawLine(x+60,27,x+105,75);g.drawLine(x,75,x,344);}for(int n=0;n<75;n++){int x=r.nextInt(800),y=300+r.nextInt(75);g.fillOval(x,y,24,10);g.drawLine(x+12,y+5,x+19,y+31);}break;}
  if(i==0)for(int j=0;j<52;j++){g.setColor(j%2==0?ivory:new Color(235,142,165));int x=r.nextInt(800),y=r.nextInt(305);g.fillOval(x,y,8,4);}
 }
 static BufferedImage layer(int kind){int w=800,h=kind==0?480:440;BufferedImage b=canvas(w,h);Graphics2D g=pen(b);landscape(g);
  int height=kind==0?455:kind==1?235:385, cx=kind==0?562:kind==1?485:488,top=kind==1?0:16;int W=art.getWidth()*height/art.getHeight();g.drawImage(art,cx-W/2,top,W,height,null);
  if(kind==0){g.setColor(ink);g.fillRoundRect(24,29,179,30,15,15);g.setColor(ivory);type(g,"HANASHIN   /   04",37,50,17);g.setColor(ivory);g.fillRoundRect(19,386,345,70,14,14);g.setColor(ink);type(g,"DESTINATION   /   0"+(i+1),36,410,14);type(g,en[i],36,440,28);}
  else if(kind==1){g.setPaint(new GradientPaint(0,138,new Color(ink.getRed(),ink.getGreen(),ink.getBlue(),0),0,246,ink));g.fillRect(0,138,w,h-138);}
  g.dispose();return b;}
 static void put(BufferedImage b,String path)throws Exception{File f=new File(path);f.getParentFile().mkdirs();ImageIO.write(b,"png",f);}
 public static void main(String[] args)throws Exception{String base="app/src/main/assets/";BufferedImage sheet=canvas(1000,960);Graphics2D p=pen(sheet);p.setColor(ivory);p.fillRect(0,0,1000,960);
  for(i=0;i<6;i++){String id="anime_"+ids[i];dir=new File(base+"themes/"+id);art=ImageIO.read(new File("/tmp/anime/girl_"+id+".png"));ink=c(inks[i]);paper=c(lights[i]);BufferedImage poster=layer(0),home=layer(1),me=layer(2);
   put(poster,base+"covers/"+id+".png");save(home,"home_navi_bg");save(me,"me_navi_bg");
   BufferedImage face=canvas(240,125);Graphics2D f=pen(face);f.setColor(paper);f.fillRect(0,0,240,125);int hh=270,ww=art.getWidth()*hh/art.getHeight();f.drawImage(art,122-ww/2,0,ww,hh,null);f.dispose();put(face,base+"tickets/"+id+".png");
   BufferedImage badge=canvas(240,88);Graphics2D q=pen(badge);q.setClip(new RoundRectangle2D.Double(1,1,238,86,20,20));q.setColor(ivory);q.fillRect(0,0,240,88);q.drawImage(face,0,0,124,88,null);q.setColor(ink);type(q,"LINE  /  0"+(i+1),130,37,16);type(q,"HANASHIN",130,61,16);q.dispose();save(badge,"ltp/logo");
   BufferedImage foot=layer(2);Graphics2D fg=pen(foot);fg.setPaint(new GradientPaint(0,0,Color.WHITE,0,56,new Color(255,255,255,0)));fg.fillRect(0,0,800,56);fg.dispose();put(foot,base+"footers/"+id+".png");
   for(String n:new String[]{"background_2x1","background_16x9","background_4x3"}){BufferedImage prev=ImageIO.read(new File(dir,"ltp/"+n));BufferedImage b=canvas(prev.getWidth(),prev.getHeight());Graphics2D g=pen(b);g.setColor(paper);g.fillRect(0,0,b.getWidth(),b.getHeight());g.translate(0,b.getHeight()-b.getWidth()*.6);g.scale(b.getWidth()/800.,b.getWidth()/800.);landscape(g);g.dispose();save(b,"ltp/"+n);}
   int x=(i%2)*500,y=(i/2)*320;p.drawImage(poster,x+8,y+8,484,290,null);p.setColor(ink);type(p,"0"+(i+1)+"     /     "+en[i],x+12,y+315,15);
  }p.dispose();put(sheet,args[0]);}
}
