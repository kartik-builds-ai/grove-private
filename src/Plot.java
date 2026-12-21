package in.grove.privatefolio;
import android.graphics.*;
import android.view.*;
import android.content.*;
class Plot extends View {
 static final int jade=0xff008467,blue=0xff5265ce, muted=0xff586579, pale=0xffd9eee9;
 static final int[] palette={jade,blue,0xffe89a42,0xff9b65ce,0xff7292a1};
 Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 double[] a,b;String[] labels;int mode,selected;
 float d;
 interface Pick{void pick(int index);}
 Pick pick;
 Plot(Context c,int kind,double[] one,double[] two,String[] names,int focus){
  super(c);mode=kind;a=one;b=two;labels=names;selected=focus;d=getResources().getDisplayMetrics().density;
  setMinimumHeight((int)(d*(mode==1?150:187)));
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
 }
 void label(Canvas c,String s,float x,float y,int color,float size){
  p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size*d);c.drawText(s,x,y,p);
 }
 public boolean onTouchEvent(MotionEvent e){
  if(pick==null)return false;
  if(e.getAction()==MotionEvent.ACTION_UP){
   selected=Math.max(0,Math.min(a.length-1,(int)(e.getX()*a.length/getWidth())));performClick();
  }return true;
 }
 public boolean performClick(){super.performClick();if(pick!=null)pick.pick(selected);return true;}
 protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight(),floor=h-30*d,top=26*d;
  double max=1;
  for(double v:a)if(Double.isFinite(v))max=Math.max(max,v);
  if(mode==1){
   double total=0;for(double v:a)total+=v;
   if(total<=0)return;
   float r=Math.min(w,h)*.405f,x=w/2,y=h/2,angle=-90;
   for(int i=0;i<a.length;i++){
    if(a[i]<=0)continue;float sweep=(float)(360*a[i]/total);
    p.setStyle(Paint.Style.STROKE);p.setColor(palette[i]);p.setStrokeWidth(d*17);
    c.drawArc(x-r,y-r,x+r,y+r,angle,Math.max(.1f,sweep-Math.min(2,sweep/4)),false,p);angle+=sweep;
   }
   label(c,labels[0],x,y,0xff27334a,21);label(c,labels.length>1?labels[1]:"holdings",x,y+17*d,muted,12);return;
  }
  p.setStyle(Paint.Style.FILL);p.setColor(0xffedf0f4);p.setStrokeWidth(d);
  for(int i=0;i<4;i++){float y=floor-(floor-top)*i/3;c.drawLine(0,y,w,y,p);}
  if(mode==0){
   float dx=w/a.length;
   for(int i=0;i<a.length;i++){
    float x=dx*(i+.5f);boolean active=i==selected;
    label(c,labels[i],x,h-8*d,active?jade:muted,11);
    if(Double.isNaN(a[i])){label(c,"–",x,floor-6*d,muted,13);continue;}
    float y=floor-(float)(a[i]/max)*(floor-top);
    p.setColor(active?jade:pale);c.drawRoundRect(x-dx*.29f,Math.min(y,floor-2*d),x+dx*.29f,floor,5*d,5*d,p);
    if(active)label(c,shorten(a[i]),x,Math.min(y,floor-2*d)-7*d,jade,11);
   }return;
  }
  for(double v:b)max=Math.max(max,v);
  for(int j=0;j<2;j++){
   double[] v=j==0?a:b;int color=j==0?jade:blue;
   Path line=new Path();float x=0,y=0;
   for(int i=0;i<v.length;i++){x=6*d+(w-12*d)*i/(v.length-1);
    y=floor-(float)(v[i]/max)*(floor-top);if(i==0)line.moveTo(x,y);else line.lineTo(x,y);}
   if(j==0){Path area=new Path(line);area.lineTo(x,floor);area.lineTo(6*d,floor);area.close();
    p.setShader(new LinearGradient(0,top,0,floor,0x3600ae87,0x0400ae87,Shader.TileMode.CLAMP));c.drawPath(area,p);p.setShader(null);}
   p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f*d);c.drawPath(line,p);
   p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,4*d,p);
  }
  label(c,labels.length>1?labels[1]:"Now",18*d,h-7*d,muted,12);label(c,labels[0],w-30*d,h-7*d,muted,12);
 }
 static String shorten(double v){return v>=100000?String.format(java.util.Locale.US,"%.1fL",v/100000):v>=1000?String.format(java.util.Locale.US,"%.1fk",v/1000):""+Math.round(v);}
}
