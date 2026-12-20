package im.hoho.alipaybeautify;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.InputStream;

/** Offline, single-focus catalog. Browsing never changes the active theme. */
final class JourneyDesk extends LinearLayout {
 final Activity a; final ConfigStore.Config config;
 final String[] keys={"sakura","ocean","violet","silver","sunset","mint"};
 final String[] names={"樱色始发站","海风列车","紫夜天文台","银月山径","落日屋顶","薄荷温室"};
 final String[] places={"临街站台 · 晴","沿海支线 · 微风","山顶观测站 · 入夜","山间步道 · 月出","旧城街区 · 黄昏","玻璃花房 · 清晨"};
 final String[] accents={"#A44368","#286581","#6B5398","#526380","#99583A","#387567"};
 int pick,scene; LinearLayout sheet; ImageView picture; TextView heading,caption,apply; TextView[] tabs=new TextView[4]; ImageView[] portraits=new ImageView[6];
 final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(12*1024){protected int sizeOf(String k,Bitmap b){return Math.max(1,b.getByteCount()/1024);}};
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 int col(String s){return Color.parseColor(s);}
 GradientDrawable bg(String s,int r){GradientDrawable g=new GradientDrawable();g.setColor(col(s));g.setCornerRadius(dp(r));return g;}
 TextView label(String s,int size,String color){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(col(color));t.setGravity(19);return t;}
 LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setGravity(16);return l;}
 void margins(LinearLayout v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout.LayoutParams weight(int h){return new LinearLayout.LayoutParams(0,dp(h),1);}
 JourneyDesk(Activity host){super(host);a=host;config=ConfigStore.read();for(int i=0;i<6;i++)if(id(i).equals(config.theme))pick=i;
  setOrientation(VERTICAL);setBackgroundColor(col("#FFF9F0"));a.getWindow().setStatusBarColor(col("#222033"));a.getWindow().setNavigationBarColor(col("#222033"));
  LinearLayout top=row();margins(top,18,0);top.setBackgroundColor(col("#222033"));addView(top,-1,dp(56));
  TextView brand=label("花信  /  少女巡游",19,"#FFF5E7");brand.setTypeface(Typeface.DEFAULT_BOLD);top.addView(brand,weight(56));
  TextView gear=label("界面设置",14,"#F3C8CB");top.addView(gear,-2,dp(48));gear.setOnClickListener(v->settings());
  ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);addView(scroll,new LayoutParams(-1,0,1));sheet=new LinearLayout(a);sheet.setOrientation(VERTICAL);scroll.addView(sheet);
  picture=new ImageView(a);picture.setScaleType(ImageView.ScaleType.FIT_CENTER);sheet.addView(picture,-1,dp(228));
  LinearLayout inner=new LinearLayout(a);inner.setOrientation(VERTICAL);margins(inner,18,14);sheet.addView(inner);
  heading=label("",27,"#262236");heading.setTypeface(Typeface.create("serif",1));inner.addView(heading);
  caption=label("",14,"#61586A");inner.addView(caption,-1,dp(34));
  LinearLayout switches=row();inner.addView(switches,-1,dp(50));String[] ss={"主视觉","首页","我的","付款卡头"};for(int i=0;i<4;i++){final int n=i;tabs[i]=label(ss[i],14,"#383348");tabs[i].setGravity(17);switches.addView(tabs[i],weight(44));tabs[i].setOnClickListener(v->{scene=n;refresh();});}
  TextView map=label("站点图鉴   /   选择同行角色",16,"#393047");map.setTypeface(Typeface.DEFAULT_BOLD);inner.addView(map,-1,dp(52));
  for(int r=0;r<2;r++){LinearLayout line=row();inner.addView(line);for(int j=0;j<3;j++){int n=r*3+j;LinearLayout card=new LinearLayout(a);card.setOrientation(VERTICAL);margins(card,3,3);line.addView(card,weight(94));portraits[n]=new ImageView(a);portraits[n].setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(portraits[n],-1,dp(58));TextView title=label(names[n],12,"#43354D");title.setGravity(17);card.addView(title,-1,dp(25));card.setOnClickListener(v->{pick=n;refresh();scroll.smoothScrollTo(0,0);});}}
  apply=label("",16,"#FFFFFF");apply.setGravity(17);apply.setTypeface(Typeface.DEFAULT_BOLD);addView(apply,-1,dp(56));apply.setOnClickListener(v->{String old=config.theme;try{config.theme=id(pick);ConfigStore.write(config);ConfigStore.touchApply();refresh();Toast.makeText(a,"选择已保存，请重新进入支付宝",0).show();}catch(Exception e){config.theme=old;Toast.makeText(a,"配置未完整写入，请检查文件访问权限",1).show();}});refresh();
 }
 String id(int n){return "anime_"+keys[n];}
 Bitmap load(String path){Bitmap b=cache.get(path);if(b!=null)return b;try(InputStream in=a.getAssets().open(path)){b=BitmapFactory.decodeStream(in);if(b!=null)cache.put(path,b);}catch(Exception ignored){}return b;}
 void refresh(){String key=id(pick);heading.setText(String.format("%02d   %s",pick+1,names[pick]));caption.setText(places[pick]+"     ·     "+(key.equals(config.theme)?"已选站点":"预览中"));
  String root="themes/"+key+"/";String path=scene==0?"covers/"+key+".png":root+(scene==1?"home_navi_bg":scene==2?"me_navi_bg":"ltp/logo");
  picture.setBackgroundColor(col(scene==3?"#F3E9DE":"#FFF9F0"));picture.setImageBitmap(load(path));picture.setContentDescription(names[pick]+tabs[scene].getText()+"素材预览");
  for(int j=0;j<4;j++){tabs[j].setBackground(bg(j==scene?"#30283F":"#F1EAE3",9));tabs[j].setTextColor(col(j==scene?"#FFFFFF":"#483D53"));}
  for(int j=0;j<6;j++){portraits[j].setImageBitmap(load("tickets/"+id(j)+".png"));portraits[j].setAlpha(j==pick?1f:.83f);}
  apply.setBackgroundColor(col(accents[pick]));apply.setText((key.equals(config.theme)?"重新应用":"使用此主题")+"   ·   "+names[pick]);}
 void settings(){boolean[] state={config.hidePull,config.hideWealth,config.hideMessage};new AlertDialog.Builder(a).setTitle("界面设置").setMultiChoiceItems(new String[]{"隐藏首页 AI 面板","隐藏理财入口","隐藏消息入口"},state,(d,i,val)->state[i]=val).setNeutralButton("文件权限",(d,w)->{if(Build.VERSION.SDK_INT>=30)try{a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,android.net.Uri.parse("package:"+a.getPackageName())));}catch(Exception ignored){}}).setNegativeButton("取消",null).setPositiveButton("保存",(d,w)->{config.hidePull=state[0];config.hideWealth=state[1];config.hideMessage=state[2];try{ConfigStore.write(config);Toast.makeText(a,"设置已保存",0).show();}catch(Exception e){Toast.makeText(a,"保存失败",1).show();}}).show();}
}
