package im.hoho.alipaybeautify;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

// Only attached to the specific homepage list. A drawable has no touch target.
final class HomeFooter extends Drawable {
    static String selected="";
    static Bitmap bitmap;
    static final WeakHashMap<ViewGroup,HomeFooter> attached=new WeakHashMap<>();
    final WeakReference<ViewGroup> owner;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    static void select(String id){
        if(id==null||id.equals(selected)||!id.matches("anime_(sakura|ocean|violet|silver|sunset|mint)"))return;
        try(InputStream in=HomeFooter.class.getClassLoader().getResourceAsStream("assets/footers/"+id+".png")){
            Bitmap next=in==null?null:BitmapFactory.decodeStream(in);
            if(next!=null){bitmap=next;selected=id;}
        }catch(Exception ignored){}
    }
    static void bind(ViewGroup v){
        HomeFooter f=attached.get(v);
        if(f==null){f=new HomeFooter(v);attached.put(v,f);v.getOverlay().add(f);}
        f.setBounds(0,0,v.getWidth(),v.getHeight());
    }
    HomeFooter(ViewGroup v){owner=new WeakReference<>(v);}
    public void draw(Canvas c){
        ViewGroup v=owner.get();Bitmap b=bitmap;
        if(v==null||b==null||v.canScrollVertically(1))return;
        int bottom=0,limit=v.getHeight()-v.getPaddingBottom(),w=v.getWidth();
        for(int n=0;n<v.getChildCount();n++){View child=v.getChildAt(n);
            if(child.getVisibility()==View.VISIBLE && child.getHeight()>0)
                bottom=Math.max(bottom,(int)Math.ceil(child.getBottom()+child.getTranslationY()));}
        float dp=v.getResources().getDisplayMetrics().density;
        float start=bottom+10*dp, room=limit-start;
        if(bottom==0||w<=0||room<80*dp)return;
        int checkpoint=c.save();c.clipRect(0,start,w,limit);
        int tint=selected.endsWith("ocean")?0xffcadfe9:selected.endsWith("mint")?0xffcfe5d7:selected.endsWith("violet")?0xffddd4ec:selected.endsWith("silver")?0xffdae1ea:selected.endsWith("sunset")?0xfff6d8bb:0xfff1d6d6;
        paint.setShader(new LinearGradient(0,start,0,limit,tint & 0xffffff,tint,Shader.TileMode.CLAMP));
        c.drawRect(0,start,w,limit,paint);paint.setShader(null);
        float pad=8*dp,k=Math.min((room-pad*2)/b.getHeight(),w*.91f/b.getWidth());
        float left=(w-k*b.getWidth())/2,top=start+(room-k*b.getHeight())*.55f;
        c.drawBitmap(b,null,new RectF(left,top,left+k*b.getWidth(),top+k*b.getHeight()),paint);
        c.restoreToCount(checkpoint);
    }
    public void setAlpha(int a){}
    public void setColorFilter(ColorFilter f){}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
