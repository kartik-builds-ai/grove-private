package in.grove.privatefolio;

import android.app.*;
import android.graphics.*;
import java.time.YearMonth;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Main extends Activity {
  LinearLayout page;
  Book book;
  byte[] pending;
  int ink = 0xff202b40, green = 0xff007d62, mint = 0xffe2f7f0, white = -1;

  int dp(int x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  GradientDrawable bg(int color) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(17));
    return g;
  }

  void put(View v) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.bottomMargin = dp(12);
    page.addView(v, p);
  }

  void txt(String s, int size, int color, int back) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setLineSpacing(dp(3), 1);
    if (back != 0) {
      t.setBackground(bg(back));
      int p = dp(17);
      t.setPadding(p, p, p, p);
    }
    if (size >= 22) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    put(t);
  }

  void note(String s) {
    txt(s, 15, ink, 0);
  }

  void btn(String s, View.OnClickListener f) {
    Button b = new Button(this);
    b.setText(s);
    b.setAllCaps(false);
    b.setTextSize(16);
    b.setTextColor(white);
    b.setBackground(bg(green));
    b.setMinHeight(dp(54));
    b.setOnClickListener(f);
    put(b);
  }

  void screen(String title) {
    root=false;
    ScrollView sc = new ScrollView(this);
    sc.setBackgroundColor(paper);
    page = new LinearLayout(this);
    page.setOrientation(1);
    page.setPadding(dp(21), dp(30), dp(21), dp(34));
    page.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
    if (Build.VERSION.SDK_INT >= 30)
      page.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
    sc.addView(page);
    setContentView(sc);
    TextView up=label("‹   Back",16,green,true);up.setMinHeight(dp(44));up.setOnClickListener(v->onBackPressed());put(up);
    if(discoverActive&&vault!=null)btn("Hide • lock Groove",v->shield("Hidden. Unlock to reload."));
    txt(title, 29, ink, 0);
  }

  public void onCreate(Bundle b) {
    super.onCreate(null);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    getWindow().setStatusBarColor(0xff075446);
    getWindow().setNavigationBarColor(0xff075446);
  }
  protected void onSaveInstanceState(Bundle b){ b.clear(); }
  protected void onPause(){
    foreground=false;accepted=false;vault=null;lastSearch="";compareWith=null;discoverActive=false;
    if(modal!=null){modal.dismiss();modal=null;}
    bank=null;marketResult="";audit=null;rev=null;pulse=null;book=null;queue=null;smsInfo="";demo=false;month=null;filter=0;page=null;
    setContentView(new View(this));super.onPause();
  }
  public void onBackPressed(){
    if(rev!=null&&!root){if(rev.scanned&&smsInfo.isEmpty())rev.scanned=false;dashboard(Math.max(tab,0));return;}
    if(rev!=null&&tab>0){dashboard(0);return;}
    finishAndRemoveTask();
  }

  volatile Review rev;
  ArrayList<Review.Entry> queue;
  void startReview(){ bank=null;marketResult="";audit=null;storageStatus="";pulse=new Pulse();book=new Book();rev=new Review();queue=new ArrayList<>(); }
  EditText words(String hint,String val){
    EditText e=field(hint,false);e.setInputType(1|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    e.setText(val);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(240)});return e;
  }
  Spinner choices(String[] options,String selected){
    Spinner sp=new Spinner(this);sp.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,options));
    sp.setSelection(Math.max(0,Arrays.asList(options).indexOf(selected)));put(sp);return sp;
  }
  int tab=-1, muted=0xff596779, red=0xffbe4147, paper=0xfff6f8fb;
  boolean root,demo;
  YearMonth month,edge;int horizon=10,filter=0;
  TextView label(String title,int size,int color,boolean bold){
    TextView t=new TextView(this);t.setText(title);t.setTextColor(color);t.setTextSize(size);
    if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    return t;
  }
  LinearLayout rowBox(){
    LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;
  }
  void flex(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
  LinearLayout begin(){
    LinearLayout prev=page;LinearLayout box=new LinearLayout(this);box.setOrientation(1);
    GradientDrawable back=bg(white);back.setStroke(dp(1),0xffe7ebf2);box.setBackground(back);
    box.setPadding(dp(16),dp(16),dp(16),dp(5));put(box);page=box;return prev;
  }
  void line(String a,String b,int color){
    LinearLayout r=rowBox();flex(r,label(a,14,muted,false));TextView v=label(b,15,color,true);v.setMaxWidth(dp(166));r.addView(v);put(r);
  }
  void section(String s){put(label(s,19,ink,true));}
  void link(String s,String sub,Runnable go){
    LinearLayout r=rowBox();r.setPadding(dp(14),dp(12),dp(14),dp(12));r.setBackground(bg(white));
    LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.addView(label(s,16,ink,true));
    if(!sub.isEmpty())col.addView(label(sub,13,muted,false));flex(r,col);
    r.addView(label("  ›",24,green,true));r.setOnClickListener(v->go.run());put(r);
  }
  void chips(String[] names,int index,java.util.function.IntConsumer change){
    LinearLayout r=rowBox();r.setBackground(bg(0xffedf1f6));r.setPadding(dp(3),dp(3),dp(3),dp(3));
    for(int i=0;i<names.length;i++){
      final int j=i;TextView t=label(names[i],14,i==index?green:muted,true);
      t.setGravity(Gravity.CENTER);t.setMinHeight(dp(44));if(i==index)t.setBackground(bg(white));
      t.setSelected(i==index);t.setOnClickListener(v->change.accept(j));flex(r,t);
    }put(r);
  }
  View glyph(int i,int color){
   return new View(this){
    protected void onDraw(Canvas c){
     Paint p=new Paint(1);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(1.9f);p.setColor(color);p.setStyle(Paint.Style.STROKE);
     c.scale(getWidth()/24f,getHeight()/24f);
     if(i==0){Path h=new Path();h.moveTo(3,10);h.lineTo(12,3);h.lineTo(21,10);h.lineTo(21,21);h.lineTo(15,21);h.lineTo(15,14);h.lineTo(9,14);h.lineTo(9,21);h.lineTo(3,21);h.close();c.drawPath(h,p);}
     if(i==1){c.drawRoundRect(2,5,22,20,3,3,p);c.drawLine(2,10,22,10,p);c.drawLine(6,15,10,15,p);}
     if(i==2){c.drawLine(4,19,4,14,p);c.drawLine(11,19,11,9,p);c.drawLine(18,19,18,4,p);}
     if(i==3){c.drawCircle(12,12,9,p);c.drawCircle(12,12,5,p);c.drawLine(12,12,21,3,p);}
     if(i==4){p.setStyle(Paint.Style.FILL);for(int j=5;j<=19;j+=7)c.drawCircle(j,12,1.9f,p);}
    }
   };
  }
  void dashboard(int index){
    discoverActive=false;
    if(rev==null)startReview();
    tab=index;root=true;
    LinearLayout frame=new LinearLayout(this);frame.setOrientation(1);frame.setBackgroundColor(paper);
    LinearLayout top=rowBox();top.setPadding(dp(18),dp(12),dp(18),dp(10));
    ImageView icon=new ImageView(this);icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));top.addView(icon,dp(32),dp(32));
    flex(top,label("  Groove",21,ink,true));TextView tag=label("Hide  ◉",15,green,true);tag.setPadding(dp(10),dp(12),dp(10),dp(12));tag.setOnClickListener(v->shield("Hidden. Unlock to reload saved data."));top.addView(tag);frame.addView(top);
    ScrollView sc=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(16),dp(8),dp(16),dp(20));
    page.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
    if(Build.VERSION.SDK_INT>=30)page.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
    sc.addView(page);frame.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout nav=rowBox();nav.setBackgroundColor(white);
    String[] names={"Home","Spend","Invest","Actions","More"};
    for(int i=0;i<5;i++){
     final int j=i;int color=i==tab?green:muted;LinearLayout item=new LinearLayout(this);item.setOrientation(1);item.setGravity(Gravity.CENTER);item.setPadding(0,dp(10),0,dp(9));
     item.addView(glyph(i,color),dp(24),dp(24));item.addView(label(names[i],12,color,true));item.setSelected(i==tab);
     item.setOnClickListener(v->{if(j==3)actionView=0;dashboard(j);});flex(nav,item);
    }
    frame.addView(nav);setContentView(frame);
    if(demo)link("Exit sample","Fictional amounts only",this::home);
    Series data=new Series(rev);
    if(month==null){month=data.data.isEmpty()?YearMonth.now():data.data.lastKey();edge=month;}
    if(index==0)overview(data);
    if(index==1)spending(data);
    if(index==2)investments();
    if(index==3)actions();
    if(index==4)more();
  }
  String fmt(YearMonth m){return m.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy",Locale.ENGLISH));}
  String money(double n){return Series.inr(n);}
  void review(){month=null;dashboard(0);}
  void overview(Series data){
   discoverEntry();
   if(book.rows.isEmpty()&&rev.entries.isEmpty()&&!pulse.set&&pulse.ledger.fd==0){
    txt("Your money at a glance",25,ink,0);
    LinearLayout prev=begin();
    put(label("Start with one source",18,ink,true));
    note("Choose statements for investments or bank alerts for spending. You can add the other later.");
    btn("Open statements",v->openFiles());
    page=prev;
    if(!smsInfo.isEmpty())note(smsInfo);
    link(allowed()?"Refresh SMS":"Use bank SMS","Automatically organise payments on this phone",this::smsStart);
    link("Explore a sample","Try the charts with fictional data",this::sample);
    link("Enter manually","Income, expenses or investments",()->dashboard(4));
    note("Switching apps clears this session. Save a tracker from More if you want to keep it.");return;
   }
   if(!demo){
     if(bank!=null)bankSummary();
     if(!rev.entries.isEmpty()){
      chips(new String[]{"Apps","Lifestyle","Bank files"},-1,i->{if(i==0)merchants();else if(i==1)living();else reconcileGuide();});
     }
     if(!book.rows.isEmpty()||pulse.ledger.fd>0)buckets();
     if(!data.data.isEmpty())monthCheck(data);
     if(audit!=null||!rev.entries.isEmpty())link("Check my totals","Savings, SIPs and excluded alerts",this::auditPage);
   }
   if(!book.rows.isEmpty()&&demo){
     balance();link("View holdings","Allocation and returns by investment",()->dashboard(2));
   }
   if(!data.data.isEmpty()){
     spendingChart(data);
     link("Break down spending","Categories, income and investments",()->dashboard(1));
   }else link("Track spending","Add a transaction or scan SMS",()->dashboard(1));
   if(!demo&&!data.data.isEmpty()){section("Spending questions");showFlags(2);}
   section("Next steps");
   int held=0;for(Review.Entry e:rev.entries)if(e.type.equals("Review"))held++;
   if(held>0)link("Check "+held+" unclear payments","Excluded from totals until reviewed",()->heldList(0));
   if(!smsInfo.isEmpty())note(smsInfo+" • estimates only");
   if(book.rows.isEmpty())link("Add investments","Choose statements together in More",()->dashboard(4));
   if(pulse.set)txt(pulse.plan(book),15,ink,white);
   else link("Set my budget","See what is left after bills and SIPs",this::planner);
   link("Review SIPs","Monthly changes and goals",()->{actionView=0;dashboard(3);});
  }
  void balance(){
   LinearLayout prev=begin();
   put(label("Investments   •   Current value",14,muted,false));
   txt(money(book.value),30,ink,0);
   double diff=book.value-book.cost;
   line("Total invested",money(book.cost),ink);
   line("Gain / loss",(diff>0?"+":"")+money(diff)+"  ("+pct(diff*100/book.cost)+")",diff>=0?green:red);
   put(label(pulse.sources(),12,muted,false));page=prev;
  }
  void spendingChart(Series data){
   LinearLayout prev=begin();
   line("Spending",fmt(month)+(month.equals(YearMonth.now())?" so far":""),ink);
   Review.Month m=data.data.get(month);
   txt(m==null?"No entries":money(m.expense/100.),28,ink,0);
   Review.Month prior=data.data.get(month.minusMonths(1));
   if(m!=null&&prior!=null&&!month.equals(YearMonth.now())&&m.held+prior.held==0){
    long delta=m.expense-prior.expense;
    put(label((delta==0?"Unchanged":money(Math.abs(delta)/100.)+(delta>0?" more":" less"))+" vs "+fmt(month.minusMonths(1)),14,delta>0?red:green,true));
   }
   String[] labels=new String[6];for(int i=0;i<6;i++)labels[i]=fmt(edge.minusMonths(5-i)).substring(0,3);
   int focus=5-(int)java.time.temporal.ChronoUnit.MONTHS.between(month,edge);
   Plot bars=new Plot(this,0,data.spent(edge,6),null,labels,focus);bars.pick=i->{month=edge.minusMonths(5-i);dashboard(tab);};
   bars.setContentDescription("Spending before refunds. Select a month below.");put(bars);
   LinearLayout r=rowBox();
   for(int i=0;i<3;i++){
    final int j=i;TextView t=label(new String[]{"‹  Prev","Latest","Next  ›"}[i],14,green,true);
    t.setGravity(Gravity.CENTER);t.setMinHeight(dp(44));
    boolean on=i==1||(i==0?month.isAfter(data.data.firstKey()):month.isBefore(data.data.lastKey()));
    if(on)t.setOnClickListener(v->{month=j==1?data.data.lastKey():month.plusMonths(j-1);if(j==1||month.isAfter(edge)||month.isBefore(edge.minusMonths(5)))edge=month;dashboard(tab);});else t.setAlpha(.32f);flex(r,t);
   }put(r);
   put(label("Before refunds • dash means no entries. Check for incomplete months.",12,muted,false));page=prev;
  }
  void spending(Series data){
   if(!demo){link("Apps & merchants","Swiggy, Instamart, Amazon and more",this::merchants);link("Cost of living","Adjust for unusual debits",this::living);link("Reconcile bank statements","CSV or XLSX",this::reconcileGuide);link("Check my totals","Monthly math, omissions and possible duplicates",this::auditPage);}
   if(!data.data.isEmpty()){
    spendingChart(data);YearMonth selected=month;link("Why this amount?","Explain "+fmt(selected)+" purchases",()->why(selected));Review.Month m=data.data.get(month);
    if(m!=null){
     section(fmt(month)+" breakdown");LinearLayout prev=begin();
     line("Income",m.income>0?money(m.income/100.):"Unconfirmed",ink);
     line("Refunds",money(m.refund/100.),green);
     line("Net spent",money(m.net()/100.),ink);
     line("Invested",money(m.invest/100.),Plot.blue);
     if(m.income>0)line("Saved before investing",money(m.saved()/100.),green);
     if(m.income>0)line("Left after investing",money((m.saved()-m.invest)/100.),m.saved()<m.invest?red:green);
     line("Transfers excluded",money(m.transfer/100.),muted);page=prev;
     if(m.held>0)link(m.held+" excluded this month","Review unclear payments across all months",()->heldList(0));
     if(m.expense>0){
      section("Where it went");prev=begin();
      ArrayList<String> cats=new ArrayList<>(m.cats.keySet());cats.sort((a,b)->Long.compare(m.cats.get(b),m.cats.get(a)));
      for(String cat:cats){line(cat,money(m.cats.get(cat)/100.),ink);meter((double)m.cats.get(cat)/m.expense);}page=prev;
     }
    }
    link("Edit transactions","All dates",()->editList(0));
    link("Monthly history","Latest 12 recorded months",()->{screen("Cash flow");txt(rev.flow(true),15,ink,white);});
   }else{section("Track spending");note("Start with a payment, salary or bank alerts.");}
   link("Add transaction","Income, spending, refund or SIP",()->entry(null,false));
   if(!demo)link("Recurring payments","Check repeated deductions",this::recurring);
   if(!demo)link(allowed()?"Reload SMS":"Enable SMS","Starts a fresh session",this::smsStart);
  }
  void meter(double fraction){
   ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
   p.setProgressTintList(android.content.res.ColorStateList.valueOf(green));p.setMax(1000);p.setProgress((int)(1000*fraction));put(p);
  }


  void editList(int start){
    screen("Check transactions");
    note("Review = excluded possible duplicate or uncertain item. Tap a row to correct it.");
    btn("Back to review",v->review());
    for(int i=start;i<Math.min(start+25,rev.entries.size());i++){
      Review.Entry e=rev.entries.get(i);
      btn(e.day+"  "+e.type+" • "+e.cat+"  "+Review.money(e.amount),v->entry(e,false));
    }
    if(start>0)btn("Previous",v->editList(start-25));
    if(start+25<rev.entries.size())btn("Next",v->editList(start+25));
  }
  void entry(Review.Entry old,boolean sms){
    screen(sms?"Check bank alert":"Transaction");
    note(sms?"SMS receipt date and first amount are estimates. Check against the statement. Skip duplicates.":"Use the transaction date and a positive amount.");
    if(old!=null&&!old.reason.isEmpty())note(old.reason);
    note("Mark own transfers and credit card payments as Transfer if purchases are already counted. Review excludes uncertain items.");
    EditText d=words("YYYY-MM-DD",old==null?java.time.LocalDate.now().toString():old.day.toString());
    EditText a=field("Amount in INR",false);
    if(old!=null)a.setText(java.math.BigDecimal.valueOf(old.amount,2).toPlainString());
    Spinner type=choices(Review.kinds,old==null?"Expense":old.type),cat=choices(Review.cats,old==null?"General":old.cat);
    CheckBox persist=new CheckBox(this);
    if(old!=null&&!old.key.isEmpty()){
      persist.setText("Remember only this alert’s type and category on this phone");persist.setTextColor(ink);put(persist);
    }
    btn(sms?"Accept & next":"Save in this session",v->{
      try{
        String t=type.getSelectedItem().toString(),k=cat.getSelectedItem().toString();
        if(old!=null&&!sms){
          Review temp=new Review();temp.add(d.getText().toString(),t,k,a.getText().toString());
          Review.Entry replacement=temp.entries.get(0);
          replacement.key=old.key;replacement.brand=old.brand;
          if(persist.isChecked()&&!old.key.isEmpty()){
           vault.group("corrections").edit().putString(old.key,t+","+k).apply();
           replacement.reason="Your saved classification";
          }
          rev.entries.set(rev.entries.indexOf(old),replacement);
        }else rev.add(d.getText().toString(),t,k,a.getText().toString());
        if(sms)advance();else review();
      }catch(Exception ex){alert("Check date and amount. Up to 100,000 entries.");}
    });
    if(sms)btn("Skip & next",v->advance());
    else if(old!=null)btn("Remove entry",v->{rev.entries.remove(old);review();});
    btn("Back to review",v->review());
  }
  void advance(){queue.remove(0);rev.candidates=queue.size();if(queue.isEmpty())review();else entry(queue.get(0),true);}
  public void onRequestPermissionsResult(int request,String[] names,int[] grants){
    super.onRequestPermissionsResult(request,names,grants);
    if(!foreground||vault==null){afterUnlock=()->permissionDone(request);return;}
    permissionDone(request);
  }
  void permissionDone(int request){
    if(request==7){
      if(!allowed()){home();smsAccess();}
      else {home();scanInbox();}
      return;
    }
    if(request==33){if(rev==null)home();if(Bell.allowed(this))scheduleCheck();reminders();return;}
  }
  String smsInfo="";
  boolean allowed(){return checkSelfPermission(android.Manifest.permission.READ_SMS)==0;}
  void smsAccess(){
    screen("Bank SMS access");
    txt(allowed()?"SMS permission granted":"SMS permission unavailable",18,ink,mint);
    if(allowed()){
      note("Groove scans incoming SMS when you open it. No live background reading. Personal chats, OTPs and non-transaction messages are not needed. Transactions are estimates.");
      if(!smsInfo.isEmpty())note(smsInfo);
      btn("Refresh in a new session",v->smsStart());
    }else{
      note("If Android offers an SMS permission, allow it only if you trust this build. If missing or disabled, the installer or phone may restrict it. No need to change your default messaging app.");
      btn("Request SMS permission",v->askSms());
    }
    note("Opening Android settings clears this session.");
    btn("App settings",v->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
  }
  void askSms(){
    dialog().setTitle("Build your dashboard from SMS?")
    .setMessage("Android grants broad inbox access. On open, Groove checks incoming SMS for payments. Numeric sender alerts are checked for review. RCS chats are excluded. Only estimated dates, types, categories and amounts are kept in memory. No uploads or automatic saves. Revoke SMS access in Settings to stop automatic scans.")
    .setPositiveButton("Allow scan",(d,i)->requestPermissions(new String[]{android.Manifest.permission.READ_SMS},7))
    .setNegativeButton("Cancel",null).show();
  }
  Vault vault;
  boolean foreground,asking,accepted;
  Runnable afterUnlock;
  Dialog modal;
  CancellationSignal cancelAuth;
  AlertDialog.Builder dialog(){
   return new AlertDialog.Builder(this){
    public AlertDialog show(){
     AlertDialog d=create();modal=d;
     if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
     d.show();return d;
    }
   };
  }
  void shield(String message){
   lastSearch="";compareWith=null;discoverActive=false;
   rev=null;book=null;pulse=null;audit=null;queue=null;bank=null;marketResult="";smsInfo="";vault=null;
   if(modal!=null){modal.dismiss();modal=null;}
   screen("Groove locked");
   note(message);
   btn("Unlock",v->unlock());
  }
  void authenticateOK(){
   asking=false;accepted=true;if(foreground)enter();
  }
  void unlock(){
   if(!foreground||asking||vault!=null)return;
   KeyguardManager km=getSystemService(KeyguardManager.class);
   if(!km.isDeviceSecure()){shield("Set a phone PIN or password in Android settings first.");return;}
   asking=true;
   if(Build.VERSION.SDK_INT>=30){
    cancelAuth=new CancellationSignal();
    new android.hardware.biometrics.BiometricPrompt.Builder(this)
      .setTitle("Unlock Groove").setSubtitle("Use your fingerprint or phone screen lock")
      .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG|
       android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
      .build().authenticate(cancelAuth,getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
        public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result){
         if(!isDestroyed()&&asking)authenticateOK();
        }
        public void onAuthenticationError(int code,CharSequence msg){asking=false;accepted=false;}
      });
   }else{
    Intent auth=km.createConfirmDeviceCredentialIntent("Unlock Groove",null);
    if(auth==null){asking=false;return;}startActivityForResult(auth,81);
   }
  }
  void enter(){
   if(!foreground||!accepted)return;
   accepted=false;
   try{vault=new Vault(this);}
   catch(Exception e){shield("Could not open encrypted data. Do not uninstall or clear storage. Check device storage and retry.");return;}
   Runnable next=afterUnlock;afterUnlock=null;
   home();
   if(next!=null)next.run();else if(allowed())scanInbox();
  }
  protected void onResume(){
   super.onResume();foreground=true;
   if(Bell.allowed(this)&&getSharedPreferences("alerts",0).getBoolean("daily",true)&&getSystemService(android.app.job.JobScheduler.class).getPendingJob(Bell.id)==null)scheduleCheck();
   if(accepted){enter();return;}
   if(vault==null){shield("Unlock before viewing data or scanning SMS.");unlock();}
  }
  protected void onDestroy(){
   if(cancelAuth!=null)cancelAuth.cancel();
   if(pending!=null)Arrays.fill(pending,(byte)0);
   afterUnlock=null;super.onDestroy();
  }
  void privateReport(){
   String text=SafeData.prompt(rev);
   screen("AI summary");
   note("Only rounded monthly totals from the last 12 completed months. No names, free text, specific dates, identifiers or individual transactions. Totals may still be recognisable. This file is plain text.");
   if(text.isEmpty())note("No completed months with entries in this window.");
   else{txt(text,14,ink,white);btn("Save summary locally",v->saveText(text));}
   btn("Back",v->dashboard(4));
  }
  void security(){
   screen("Security & backup");
   note("Device lock required. Saved portfolio, SIP choices, watchlist, merchant rules and corrections are encrypted. Hide on the dashboard locks the whole screen.");
   btn("Create encrypted backup",v->password(null));
   btn("Check or restore a backup",v->startActivityForResult(
      new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true),83));
   note("Backups include saved records only. Unsaved imports, raw messages, Android permissions and reminder settings are excluded. Choose a local folder. Losing the passphrase makes the backup unrecoverable.");
   btn("Preview reduced AI summary",v->privateReport());
   btn("Back",v->dashboard(4));
  }
  EditText passField(String hint){
   EditText p=field(hint,false);
   p.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   p.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);p.setSaveEnabled(false);
   p.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);return p;
  }
  void password(byte[] backup){
   boolean create=backup==null;
   screen(create?"Encrypt backup":"Check backup");
   note("Use a unique passphrase of at least 16 characters. Keep it in your password manager. Do not share it in chat.");
   EditText a=passField("Backup passphrase"),b=create?passField("Repeat passphrase"):null;
   Button go=new Button(this);go.setText(create?"Encrypt and choose location":"Verify and preview");put(go);
   go.setOnClickListener(v->{
    if(a.length()<16||create&&!android.text.TextUtils.equals(a.getText(),b.getText())){alert("Check the length and matching passphrase.");return;}
    char[] pass=new char[a.length()];a.getText().getChars(0,a.length(),pass,0);a.setText("");if(create)b.setText("");
    go.setEnabled(false);go.setText("Working…");
    Vault current=vault;LinearLayout session=page;
    SafeData snapshot=current.data;
    new Thread(()->{
     try{
      if(create){
       byte[] sealed=snapshot.backup(pass);
       runOnUiThread(()->{
        if(vault!=current||page!=session)return;
        pending=sealed;
        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
          .setType("application/octet-stream").putExtra(Intent.EXTRA_LOCAL_ONLY,true)
          .putExtra(Intent.EXTRA_TITLE,"Groove-backup.grv"),82);
       });
      }else{
       SafeData restored=SafeData.restore(backup,pass);Vault.validate(restored);
       runOnUiThread(()->{
        if(vault!=current||page!=session)return;
        screen("Backup verified");
        note((restored.positions.length>0?"Contains a saved portfolio.":"No saved portfolio in this backup.")+" Restore replaces all saved records including corrections and checklist choices.");
        btn("Keep current data",x->security());
        btn("Restore saved records",x->dialog().setTitle("Replace saved records?").setMessage("Current records will be overwritten. Save a backup of them first if needed.")
         .setNegativeButton("Cancel",null).setPositiveButton("Replace",(d,i)->{
          if(vault!=current)return;
          try{current.save(restored);home();alert("Restored");}catch(Exception failure){alert("Restore failed. Check storage.");}
         }).show());
       });
      }
     }catch(Exception ex){runOnUiThread(()->{if(vault==current&&page==session){alert("Check passphrase, backup format or storage.");password(backup);}});}
     finally{Arrays.fill(pass,'\0');}
    }).start();
   });
   btn("Cancel",v->security());
  }
  protected void onActivityResult(int req,int code,Intent data){
   super.onActivityResult(req,code,data);
   if(req==81){asking=false;if(code==RESULT_OK)authenticateOK();return;}
   afterUnlock=()->{
    if(req==82||req==83){
     try{
      if(code==RESULT_OK&&data!=null){
       Uri uri=data.getData();
       if(req==82){
        if(pending==null)throw new IOException();
        try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(pending);}
        try(InputStream in=getContentResolver().openInputStream(uri)){if(!Arrays.equals(pending,SafeData.read(in)))throw new IOException();}
        alert("Encrypted backup saved and read back");
       }else{
        try(InputStream in=getContentResolver().openInputStream(uri)){password(SafeData.read(in));return;}
       }
      }
     }catch(Exception e){alert("Backup could not be verified. Keep your previous backup.");}
     finally{if(pending!=null)Arrays.fill(pending,(byte)0);pending=null;}
     security();return;
    }
    handleFile(req,code,data);
   };
  }

  void scanInbox(){
    final Review session=rev;
    if(session.scanned||!session.entries.isEmpty())return;
    session.scanned=true;
    screen("Reading bank alerts");
    note("Scanning your SMS inbox on this phone. Older messages can take a moment. Switching apps stops this scan.");
    TextView status=new TextView(this);status.setTextColor(ink);put(status);
    btn("Skip scan",v->{session.scanned=false;if(bank!=null){bank.merge(session);pulse.ledger.reconcile(session.entries);}review();});
    final Vault scanVault=vault;
    new Thread(()->{
      Inbox data=new Inbox();
      for(Map.Entry<String,?> rule:scanVault.group("merchants").getAll().entrySet())data.custom.put(rule.getKey(),rule.getValue().toString());
      try(android.database.Cursor cur=getContentResolver().query(android.provider.Telephony.Sms.Inbox.CONTENT_URI,new String[]{"date","address","body","_id"},null,null,"date DESC")){
        if(cur==null)throw new java.io.IOException();
        while(cur.moveToNext()){
          if(rev!=session||!session.scanned)return;
          String from=cur.getString(1);
          data.total++;
          if(from==null)continue;
          if(Inbox.number.matcher(from.trim()).matches())data.numeric++;
          else if(!Inbox.automated.matcher(from.trim()).matches())continue;
          int before=data.items.size();
          data.accept(java.time.Instant.ofEpochMilli(cur.getLong(0)).atZone(java.time.ZoneId.systemDefault()).toLocalDate(),from,cur.getString(2));
          if(data.items.size()>before){
            Review.Entry e=data.items.get(before);e.key="v1_"+cur.getLong(3)+"_"+cur.getLong(0);
            String saved=scanVault.group("corrections").getString(e.key,null);
            if(saved!=null){
             String[] parts=saved.split(",");
             if(parts.length>=2){e.type=parts[0];e.cat=parts[1];if(parts.length==3)e.event=parts[2];e.reason=e.event.isEmpty()?"Your saved classification":e.event;e.mandate=false;e.duplicate=false;e.ambiguous=true;}
            }
          }
          if(data.read%500==0){final int count=data.read;runOnUiThread(()->{if(rev==session&&session.scanned)status.setText(count+" messages checked");});}
        }
        runOnUiThread(()->{
          if(rev!=session||!session.scanned)return;
          audit=data;pulse.ledger.reconcile(data.items);
          session.entries.addAll(data.items);
          smsInfo=data.read==0?"No supported sender IDs in the accessible SMS inbox. Check your message type.":data.read+" sender-matched SMS checked"+(data.oldest==null?"":" • oldest "+data.oldest)+"\n"+data.items.size()+" likely transactions found";
          if(bank!=null){bank.merge(session);pulse.ledger.reconcile(session.entries);smsInfo="Bank rows only • linked alerts excluded from totals";audit=null;}
          review();
        });
      }catch(Exception e){runOnUiThread(()->{if(rev==session&&session.scanned){smsInfo="Inbox query failed. Check More → Bank SMS access.";if(bank!=null){bank.merge(session);pulse.ledger.reconcile(session.entries);}review();}});}
    }).start();
  }
  void heldList(int offset){
    screen("Unclear transactions");
    note("These items are excluded. Check the date and amount against your bank. Tap to classify or remove a duplicate.");
    btn("Dashboard",v->review());
    int i=0;
    for(Review.Entry e:rev.entries)if(e.type.equals("Review")){
      if(i>=offset&&i<offset+25)btn(e.day+"   "+Review.money(e.amount)+"  "+e.reason,v->entry(e,false));i++;
    }
    if(offset>0)btn("Previous",v->heldList(offset-25));
    if(i>offset+25)btn("Next",v->heldList(offset+25));
  }

  void context(){privateReport();} Inbox audit; String storageStatus="";
  boolean hasBook(){return vault!=null&&vault.data.positions.length>0;}
  void keepBook() throws Exception{
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   pulse.ledger.save(out,book,pulse);vault.positions(out.toByteArray());pulse.ledger.restored=true;
  }
  void restoreBook(){
   storageStatus="";audit=null;
   if(!hasBook())return;
   try{pulse.ledger.load(new ByteArrayInputStream(vault.data.positions),book,pulse);storageStatus="Encrypted on this phone";}
   catch(Exception e){startReview();storageStatus="Snapshot unavailable";}
  }
  void keepPrompt(){
   dialog().setTitle("Save these positions on this phone?")
   .setMessage("Replaces the previous saved portfolio, including any asset types missing from this session. Saves positions, dates, fund activity, FD and planning estimates. No SMS, account IDs or transaction edits. Only use complete statements.")
   .setPositiveButton("Save", (d,i)->{try{keepBook();alert("Saved on this phone");}catch(Exception e){alert("Could not save");}}).setNegativeButton("Cancel",null).show();
  }
  void forgetBook(){
    dialog().setTitle("Remove saved portfolio?").setMessage("Deletes the Groove snapshot, saved mandate inputs and budget. Original statements and SMS are untouched.")
      .setPositiveButton("Remove",(d,i)->{try{vault.positions(new byte[0]);}catch(Exception ex){alert("Could not remove portfolio");return;}logbook().edit().clear().commit();prefs().edit().clear().commit();home();if(allowed())scanInbox();}).setNegativeButton("Cancel",null).show();
  }
  void buckets(){
    Ledger l=pulse.ledger;double mf=0;
    for(Book.Lot x:book.rows)if(l.funds.contains(x.name))mf+=x.value;
    section("My accounts");
    LinearLayout prev=begin();
    line("Mutual funds",pulse.mf==null?"Add statement":money(mf),green);
    line("Stocks & other",book.rows.size()==0||pulse.stock==null&&mf==book.value?"Add statement":money(book.value-mf),Plot.blue);
    double f=pulse.set?pulse.fd:l.fd;
    line("FD estimate",f>0?money(f):"Add details",ink);
    if(f>0&&book.value>0)line("Subtotal incl. FD",money(book.value+f),ink);
    put(label("Statement values + reported deposits only. Excludes cash and debts. "+storageStatus,12,muted,false));page=prev;
    chips(new String[]{"Funds","FDs","Other","SIPs"},-1,i->{if(i==0||i==2)assets(i==0);else if(i==1)deposits();else sipLog();});
    link("Next investment","Review existing funds and upcoming payments",()->{actionView=0;dashboard(3);});
   boolean scheduled=getSystemService(android.app.job.JobScheduler.class).getPendingJob(Bell.id)!=null;
   if(!scheduled||!Bell.allowed(this))link("Turn on review reminders","Currently off • optional private notifications",this::reminders);
  }
  void assets(boolean funds){
    screen(funds?"Mutual funds":"Stocks & other");
    note(pulse.sources());int n=0;
    for(Map.Entry<String,double[]> x:pulse.groups(book).entrySet()){
     String k=x.getKey();if(pulse.ledger.funds.contains(k)!=funds)continue;
     double[] z=x.getValue();n++;LinearLayout prev=begin();
     put(label(k,15,ink,true));line(money(z[1]),money(z[1]-z[0])+" vs cost",z[1]<z[0]?red:green);
     put(label(direction(k,z),14,muted,false));page.setOnClickListener(v->target(k,z));page=prev;
    }
    if(n==0)link("Load statement","Select all your holdings files together",this::openFiles);
    note("Tap a position for allocation and review details. No live prices.");
  }
  String direction(String k,double[] z){
    String s=k.toLowerCase(Locale.ROOT);
    if(pulse.targets.containsKey(k)&&book.value>0)return pulse.compare(pulse.targets.get(k),z[1],book.value);
    if(s.contains("idcw"))return "Review before adding • check whether you intended payouts. Verify tax and exit costs before switching.";
    if(s.contains("elss"))return "Check each lot’s lock-in before considering a sale.";
    if(s.contains("next 50"))return "Check both SIP and STP before increasing this fund.";
    if(s.contains("medium term"))return "Check credit risk and exit load. Do not count this as a guaranteed deposit.";
    if(s.matches(".*(technology|small cap|value 50|contra).*"))return "Review overlap before adding. Reduce only if above your chosen limit.";
    if(s.contains("balanced advantage"))return "Review equity risk before treating this as a reserve.";
    return "No trade signal • set a target to check the allocation.";
  }
  void deposits(){
    screen("Fixed deposits");Ledger l=pulse.ledger;
    note("Combined principal • update the earlier estimate from your bank. Use the earliest maturity date. SMS alone cannot verify an FD balance.");
    double amt=pulse.set?pulse.fd:l.fd;
    EditText amount=field("Total principal ₹",false);if(amt>0)amount.setText(Pulse.plain(""+amt));
    note("Next maturity • optional");EditText date=words("YYYY-MM-DD",l.fdDate);
    btn("Save FD details on phone",v->{try{
      double a=Book.amount(amount.getText().toString());String dt=date.getText().toString().trim();
      if(!dt.isEmpty())java.time.LocalDate.parse(dt);
      if(!l.restored&&hasBook()){alert("Reopen saved portfolio before editing FDs");return;}
      l.fd=a;l.fdDate=dt;if(pulse.set)pulse.fd=a;keepBook();review();
    }catch(Exception ex){alert("Check principal and date. Could not save.");}});
    note("This saves the displayed portfolio and FD details locally. No bank login. A maturity date puts a review on the dashboard.");
    if(!l.fdDate.isEmpty())txt("Next maturity • "+l.fdDate,16,ink,mint);
    link("Set reminders","Choose daily phone alerts",this::reminders);
  }
  void possibleSips(){
   screen("Possible SIP debits");note("Check against your bank before classifying. Similar amounts across schemes cannot identify a specific fund.");
   int count=0;
   for(Review.Entry e:rev.entries)if(e.reason.startsWith("Possible SIP")){count++;link(e.day+" • "+Review.money(e.amount),e.type+" • check debit",()->entry(e,false));}
   if(count==0)note("No unreviewed candidates.");
  }
  void sipLog(){
    screen("SIP tracker");Ledger l=pulse.ledger;
    note("Fund purchases are separate from debits. Likely matches need a unique payment within ₹1 and four days. Neither a missing alert nor a match confirms the mandate.");
    if(l.records.isEmpty())note("Import MFCentral Detailed CAS to match purchases.");
    else{
      int linked=0;Set<Review.Entry> active=new HashSet<>(rev.entries);
      for(Review.Entry match:l.matches.values())if(active.contains(match)&&match.type.equals("Investment"))linked++;
      line("Likely links",linked+" / "+l.records.size(),green);
      if(l.ambiguous>0)link(l.ambiguous+" possible SIP debits","Check amounts that could match multiple funds",this::possibleSips);
      ArrayList<Ledger.Paid> sorted=new ArrayList<>(l.records);sorted.sort((a,b)->b.day.compareTo(a.day));
      int i=0;
      for(Ledger.Paid a:sorted){
       if(++i>100){note("Latest 100 shown");break;}
       Review.Entry e=l.matches.get(a);boolean found=e!=null&&rev.entries.contains(e)&&e.type.equals("Investment");
       LinearLayout prev=begin();put(label(a.name,14,ink,true));line(a.day.toString(),cash(a.amount),ink);
       put(label(found?(e.reason.startsWith("Possible grouped")?e.reason:"Likely debit • "+e.day+" • "+Review.money(e.amount)):"Statement only • verify bank debit",13,found?green:muted,false));page=prev;
      }
    }
    section("Bank investments without a link");
    int i=0;
    for(Review.Entry e:rev.entries)if(e.type.equals("Investment")&&!l.matches.containsValue(e)&&i++<50)link(e.day+" • "+Review.money(e.amount),e.cat+" • check classification",()->entry(e,false));
    if(i==0)note("None found in this session.");
  }
  Vault.Group prefs(){return vault.group("decision_inputs");}
  void storeChoices(Map<String,Long> inputs,double budget,java.time.LocalDate date){
   Vault.Editor editor=prefs().edit().clear().putString("date",date.toString()).putString("budget",""+budget);
   for(String k:inputs.keySet())editor.putLong("fund_"+k,inputs.get(k));
   if(!editor.commit())throw new IllegalStateException();
   pulse.ledger.budget=budget;if(pulse.set)pulse.budget=budget;
  }
  Map<String,Long> instructions(){
   if(!demo&&!prefs().getString("date","").isEmpty()){
    Map<String,Long> amounts=new TreeMap<>();
    for(Map.Entry<String,?> pair:prefs().getAll().entrySet())if(pair.getKey().startsWith("fund_"))amounts.put(pair.getKey().substring(5),(Long)pair.getValue());
    return amounts;
   }
   return Steps.last(pulse.ledger);
  }
  void changeSips(){
   screen("Confirm monthly debits");
   note("Use your provider’s active mandates, not net allotments. Enter zero after a pause is effective. No change is sent to the bank.");
   Map<String,Long> old=instructions();
   Map<String,EditText> edits=new LinkedHashMap<>();
   note("Monthly expense budget");EditText budget=field("₹ per month",false);
   if(monthlyBudget()>0)budget.setText(Pulse.plain(""+monthlyBudget()));
   for(String k:old.keySet()){
     note(Steps.shortName(k));EditText x=field("Monthly debit ₹",false);x.setText(""+old.get(k));edits.put(k,x);
   }
   note("Optional new mandate");EditText nm=words("Fund name and plan",""),am=field("New monthly debit ₹",false);
   EditText day=field("Common SIP day (1–28, optional)",false);
   if(logbook().contains("day"))day.setText(""+logbook().getInt("day",0));
   btn("Save verified amounts on phone",v->{
    try{
     long b=Long.parseLong(budget.getText().toString());if(b<=0||b>100000000)throw new IllegalArgumentException();
     for(String k:edits.keySet())old.put(k,Long.parseLong(edits.get(k).getText().toString()));
     String name=nm.getText().toString().trim();
     if(!name.isEmpty()||am.length()>0){
      if(name.isEmpty()||name.length()>150||old.containsKey(name))throw new IllegalArgumentException();
      old.put(name,Long.parseLong(am.getText().toString()));
     }
     int scheduled=day.length()==0?0:Integer.parseInt(day.getText().toString());
     if(scheduled<0||scheduled>28)throw new IllegalArgumentException();
     Steps.plan(old,0,Steps.total(old));logbook().edit().putInt("day",scheduled).apply();storeChoices(old,b,java.time.LocalDate.now());dashboard(3);
    }catch(Exception e){alert("Use whole rupees, a positive budget and distinct names.");}
   });
   btn("Clear saved mandate inputs",v->dialog().setTitle("Forget amounts and budget?").setMessage("Your investments and bank instructions will not change.").setPositiveButton("Forget",(d,i)->{prefs().edit().clear().apply();home();if(allowed())scanInbox();}).setNegativeButton("Cancel",null).show());
  }
  int actionView=0;
  void buffer(){
   screen("Cash before your next SIP");
   double budget=monthlyBudget();
   note("Illustrative six-month buffer based on your spending budget. Exclude investments, locked FDs and earmarked savings. Use whole rupees. Inputs stay on this screen.");
   EditText cash=field("Accessible cash today",false),bills=field("Bills due before payday, including EMIs",false),due=field("Pending SIP debits before payday",false);
   due.setText(""+Cycle.due(instructions(),YearMonth.now(),doneKeys()));
   btn("Check before deciding",v->{
    try{
     double available=Book.amount(cash.getText().toString())-Book.amount(bills.getText().toString()),pending=Book.amount(due.getText().toString());
     if(budget<=0)throw new IllegalArgumentException();
     double left=available-pending,target=6*budget;
     alert("After bills and SIPs "+money(left)+" • buffer target "+money(target)+"\n"+(available<0?"Bills alone exceed cash. Prioritise essentials and check debit deadlines.":left<0?"Short by "+money(-left)+". Check whether upcoming SIPs can still be skipped.":left<target?"Buffer gap "+money(target-left)+". A confirmed skip could retain up to "+money(pending)+". Reassess next cycle.":"No cash shortfall under these assumptions. Skip only if your risk preference or goals warrant it. Cash coverage does not make funds safe."));
    }catch(Exception ex){alert("Enter cash, bills and pending SIPs. Use 0 if none and check your budget.");}
   });
   link("Back to Actions","No orders sent",()->dashboard(3));
  }
  Vault.Group logbook(){return vault.group("cycle_book");}
  YearMonth cycle=YearMonth.now();
  Set<String> doneKeys(){return logbook().getAll().keySet();}
  void details(String title,String body){dialog().setTitle(title).setMessage(body).setPositiveButton("Close",null).show();}
  Map<String,Double> fundsNow(){
   Map<String,Double> funds=new TreeMap<>();
   for(Book.Lot x:book.rows)if(x.units>0&&pulse.ledger.funds.contains(x.name))funds.merge(Cycle.title(x.name),x.value,Double::sum);
   return funds;
  }
  int watchCount(){
   int n=0;for(String k:logbook().getString("watch","").split("\\|"))if(Cycle.held(k,fundsNow().keySet()))n++;return n;
  }
  void watchPage(){
   screen("Watchlist");
   Map<String,Double> funds=fundsNow();
   String list=logbook().getString("watch","");
   note("Matched by scheme name in your saved statement. Tap for the reason. No new purchases under your current protection preference.");
   if(!list.isEmpty())for(String name:list.split("\\|")){
    boolean held=Cycle.held(name,funds.keySet());
    link(name,held?"Already held  •  Add ₹0":"Watch only  •  Buy ₹0",()->details(name,Cycle.risk(name)));
   }
   EditText add=words("Scheme name","");
   btn("Add to watchlist",v->{
    String value=add.getText().toString().trim();
    if(value.isEmpty()||value.contains("|")||value.length()>150||Arrays.asList(list.split("[|]")).contains(value)){alert("Enter a distinct scheme name");return;}
    logbook().edit().putString("watch",list.isEmpty()?value:list+"|"+value).apply();watchPage();
   });
   if(!list.isEmpty())btn("Clear watchlist",v->dialog().setMessage("Clear all watchlist entries?").setPositiveButton("Clear",(d,i)->{logbook().edit().remove("watch").apply();watchPage();}).setNegativeButton("Cancel",null).show());
   link("Back to Actions","SIPs and holdings",()->dashboard(3));
  }
  void overlapPage(){
   screen("Fund overlap");
   note("Shared weight = smaller portfolio weight for each common ISIN, added together. Positive identified securities only. No cash, derivatives overlay or look-through.");
   note("Select a CSV with Fund, ISIN, Weight, Date. Use percentage points and a single reporting date. Missing assets can understate overlap.");
   link("Compare a CSV","Fund, ISIN, Weight, Date",()->openTool(12));
   link("Back to Actions","SIPs and holdings",()->dashboard(3));
  }
  void transfers(){
   screen("STP decision");
   note(logbook().getString("history","No verified live mandate."));
   txt("Keep unchanged pending verification",16,ink,0xffffedaa);
   note("Check active STPs and the next date with the provider. If finished, do nothing. If still active and you want no additional target fund exposure, review pausing the remaining transfers before the next date. Check exit loads and tax first.");
   note("An STP moves invested units. Stopping it leaves the source fund at market risk and frees no monthly cash. A SIP skip does not stop it.");
   String[] states={"Unchecked","Active","Ended","Paused"};
   int i=logbook().getInt("transfer",0);
   section("Record provider status");
   chips(states,i,j->{logbook().edit().putInt("transfer",j).apply();transfers();});
   note("Local note only. No orders sent.");
   link("Back to Actions","SIPs and holdings",()->dashboard(3));
  }
  void fundDecisions(){
   Map<String,Double> funds=fundsNow();
   section("Existing funds  ·  "+funds.size());
   note("Hold pending review. Tap a fund for details. All amounts below are proposed changes, not orders.");
   for(String k:funds.keySet()){
    LinearLayout before=begin();
    TextView badge=label(" HOLD ",13,0xff594304,true);badge.setBackground(bg(0xffffe583));badge.setPadding(dp(8),dp(6),dp(8),dp(6));put(badge);
    put(label(k,16,ink,true));
    line("Sell ₹0    •    Switch ₹0","Extra buy ₹0",ink);
    page.setOnClickListener(v->details(k,"Statement value "+money(funds.get(k))+"\n\n"+Cycle.risk(k)+"\n\nNo sale inferred from a skipped SIP. Verify current values, exit costs and tax before changing units."));
    page=before;
   }
  }
  void monthlyDecisions(Map<String,Long> old,boolean fresh){
   YearMonth now=YearMonth.now();
   int day=logbook().getInt("day",0);
   if(cycle.isBefore(now.minusMonths(1))||cycle.isAfter(now.plusMonths(1)))cycle=now;
   YearMonth show=cycle;
   String[] months=new String[3];for(int j=0;j<3;j++)months[j]=now.plusMonths(j-1).format(java.time.format.DateTimeFormatter.ofPattern("MMM yy",Locale.ENGLISH));
   chips(months,show.equals(now)?1:show.isBefore(now)?0:2,j->{cycle=now.plusMonths(j-1);dashboard(3);});
   LinearLayout before=begin();
   String date=day==0?"Date unknown":show.atDay(day).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.ENGLISH));
   line("SIP date",date,ink);
   TextView balance=label("",21,ink,true);put(balance);
   TextView caption=label("",14,muted,false);put(caption);
   Plot ring=new Plot(this,1,new double[]{0,0},null,new String[]{"","skipped"},0);
   put(ring);
   Runnable refresh=()->{
    long due=Cycle.due(old,show,doneKeys()),normal=Steps.total(old);int count=0,active=0;
    for(String k:old.keySet())if(old.get(k)>0){active++;if(doneKeys().contains(Cycle.key(show,k)))count++;}
    balance.setText(money(due)+"  •  planned debits");
    caption.setText("Skipped "+money(normal-due)+"   /   Usual "+money(normal));
    ring.a=new double[]{normal-due,due};ring.labels[0]=count+" / "+active;ring.setContentDescription(count+" skipped of "+active);ring.invalidate();
   };
   refresh.run();page=before;
   note("Green = skipped. Blue = scheduled. Check Groww for actual debits. Ticks apply to this month only.");
   if(!fresh)link("Reconfirm SIPs","Mandate amounts may have changed",this::changeSips);
   link("Watchlist  •  "+watchCount()+" held","Check names and new ideas",this::watchPage);
   link("Fund overlap","Compare dated disclosures",this::overlapPage);
   link("STP  •  "+new String[]{"Verify first","Active • review","Ended • no action","Paused • no action"}[logbook().getInt("transfer",0)],"Separate from SIPs • open decision",this::transfers);
   section("SIP checklist");
   for(String k:old.keySet()){
    long a=old.get(k);String key=Cycle.key(show,k.trim());before=begin();
    put(label(Cycle.title(k),15,ink,true));
    CheckBox box=new CheckBox(this);box.setChecked(doneKeys().contains(key));box.setTextColor(ink);box.setEnabled(a>0);
    Runnable row=()->box.setText(a==0?"Paused":box.isChecked()?"Done • skipped "+money(a)+" → ₹0":"Scheduled "+money(a)+" • mark skipped");
    row.run();
    box.setOnCheckedChangeListener((v,checked)->{
      Vault.Editor e=logbook().edit();if(checked)e.putBoolean(key,true);else e.remove(key);e.apply();row.run();refresh.run();
    });put(box);page=before;
   }
   link("Skip rules & next debit","Provider confirmation required",()->details("Before changing a SIP","Keep pending debits funded. Groww skips requested within two days may affect a later cycle. Three consecutive skips or misses can cancel a SIP. Check the effective date before ticking. A skip does not carry over to later months."));
   fundDecisions();
   link("Check my cash buffer","Enter actual unpaid debits",this::buffer);
   link("Update active amounts","Permanent changes only",this::changeSips);
  }

  void actions(){
   if(demo){future();return;}
   section("Your actions");
   discoverEntry();
   chips(new String[]{"Plan","Spending","Holdings"},actionView,i->{actionView=i;dashboard(3);});
   if(actionView==1){link("Reconcile statements","Select local CSV or XLSX files",this::reconcileGuide);showFlags(13);link("How flags work","Baseline and thresholds",this::allFlags);link("Lifestyle","Routine spending",this::living);return;}
   if(actionView==2){
    txt("No automatic sales or switches",18,ink,mint);
    note("Pausing future contributions leaves units invested. Review money needed soon first. Confirm lock-ins, FIFO costs, tax and actual exit load before any redemption.");
    link("Estimate sale costs","Eligible equity lots only",this::tax);
    link("Compare overlap","Fund, ISIN, Weight, Date • CSV • same month-end",()->openTool(12));
    note("Use the fund names below, one row per security, weights in percent. Use full disclosures, not just top holdings.");
    for(Map.Entry<String,double[]> x:pulse.groups(book).entrySet()){
     String k=x.getKey();String name=k.toLowerCase(Locale.ROOT);
     String action=name.contains("elss")?"Check lock-in":name.contains("idcw")?"Review payout option":name.matches(".*(technology|small cap|value 50|medium term).*")?"Review risk first":"Hold for review";
     link(action+" • "+Steps.shortName(k),money(x.getValue()[1])+"  ·  "+direction(k,x.getValue()),()->target(k,x.getValue()));
    }
    return;
   }
   Map<String,Long> old=instructions();long sum=Steps.total(old);
   String dt=prefs().getString("date","");
   boolean fresh=!dt.isEmpty()&&!java.time.LocalDate.parse(dt).plusDays(31).isBefore(java.time.LocalDate.now());
   monthlyDecisions(old,fresh);
   link("Equity scenario only","See an alternative for long-term money",this::growthExample);
   link("Plan & projections","SIP calculator and future values",this::planningPage);
   link("Reminders","Private daily review",this::reminders);
   note("Local plan only. Existing investments can lose value. 13% is not guaranteed.");
  }
  void planningPage(){screen("Planning");future();}
  void growthExample(){
   screen("If you accept equity risk");
   note("Illustration only. Do not apply during the principal-protection pause. Assumes a long horizon, a funded reserve and a willingness to tolerate significant declines.");
   Map<String,Long> old=instructions(),next=Steps.plan(old,2,Steps.total(old));
   note("Example rule • redirect half the Next 50 SIP to a broad Nifty 50 index. This reduces the tilt toward the next 50 companies. The 50% split is an illustration, not an optimised return forecast.");
   for(String k:next.keySet())if(!next.get(k).equals(old.get(k))){
    LinearLayout prev=begin();put(label(Steps.shortName(k),16,ink,true));note(Sip.action(old.getOrDefault(k,0L),next.get(k)));page=prev;
   }
   note("Other payments unchanged. Total monthly amount "+money(Steps.total(next))+". Check tracking difference, expense ratio and holdings before choosing a fund. No existing units sold.");
   link("Back to protection plan","No changes made",()->dashboard(3));
  }

  double monthlyBudget(){return pulse.set?pulse.budget:pulse.ledger.budget;}
  Coach.Spike inspect(YearMonth k){return Coach.inspect(rev,k,java.time.LocalDate.now(),monthlyBudget());}
  void showFlags(int limit){
    int flagged=0;
    for(int i=0;i<=12;i++){
      YearMonth k=YearMonth.now().minusMonths(i);
      Coach.Spike s=inspect(k);
      if(!s.flag)continue;
      if(flagged++>=limit)break;
      String reason=!s.focus.isEmpty()?"Check "+money(s.focus.get(0).amount/100.)+" on "+s.focus.get(0).day:
        s.b.known>0?money(s.b.known/100.)+" explained":"Check spending categories";
      link(fmt(k)+" • "+money(s.b.net/100.),reason,()->why(k));
    }
    if(flagged==0)note("No unusual month detected in the available entries. You can still tag a purchase in Spend.");
    if(flagged>limit)link("View other months","See all spending questions",this::allFlags);
  }
  void allFlags(){
   screen("Unusual months");showFlags(13);
   note("A flag means recorded spending is over 110% of budget, a large payment is unclear, or spending beats the prior median by more than the largest of ₹2,000, 25% and three median absolute deviations. Earlier months with one-off costs removed are the baseline. Missing records can distort the result.");
  }
  void why(YearMonth k){
   Coach.Spike s=inspect(k);screen(fmt(k)+" • spending");
   txt(s.explanation(),16,ink,white);
   if(s.samples>=3)note((s.partial?"Same dates so far":"Whole months")+" • "+money(Math.abs(s.diff)/100.)+(s.diff>=0?" above":" below")+" prior median. "+s.b.held+" excluded entries.");
   if(s.b.events.isEmpty()){note("No expenses recorded.");return;}
   section("Did something change?");
   note("Was there a trip, electronics purchase, annual bill or transfer? Start with the largest payment. Choose a reason only if you recognise it.");
   int n=0;
   for(Review.Entry e:s.b.events){
    if(n++>=10)break;
    link(money(e.amount/100.)+" • "+e.day,(e.brand.isEmpty()?e.cat:e.brand)+"   "+(e.event.isEmpty()?"What was this?":e.event),()->answer(e,k));
   }
   if(n>10)link("See smaller payments","Browse all expenses this month",()->browseMonth(k,0));
   link("All unusual months","Return to the questions",this::allFlags);
   btn("Back to Actions",v->dashboard(3));
  }
  void browseMonth(YearMonth k,int start){
   screen(fmt(k));List<Review.Entry> all=inspect(k).b.events;
   for(int i=start;i<Math.min(all.size(),start+25);i++){
    Review.Entry e=all.get(i);
    link(e.day+" • "+Review.money(e.amount),e.event.isEmpty()?e.cat:e.event,()->answer(e,k));
   }
   if(start>0)btn("Previous",v->browseMonth(k,start-25));
   if(start+25<all.size())btn("Next",v->browseMonth(k,start+25));
   link("Month summary","Return",()->why(k));
  }
  void answer(Review.Entry e,YearMonth k){
    screen("What was this for?");
    txt(Review.money(e.amount)+"\n"+e.day+" • "+(e.brand.isEmpty()?e.cat:e.brand),20,ink,mint);
    note("One-off costs remain in actual spending. Own transfers and switches move existing money. Only new investments count as contributions. Duplicates go to review.");
    Spinner options=choices(Coach.reasons,"Regular expense");
    CheckBox remember=new CheckBox(this);
    if(!e.key.isEmpty()){remember.setText("Remember this answer on this phone");remember.setTextColor(ink);put(remember);}
    btn("Apply answer",v->{
      int i=options.getSelectedItemPosition();Coach.explain(e,i);
      if(remember.isChecked()&&!e.key.isEmpty())vault.group("corrections").edit().putString(e.key,e.type+","+e.cat+","+e.event).apply();
      pulse.ledger.reconcile(rev.entries);why(k);
    });
    link("Not sure","Leave this payment unchanged",()->why(k));
    link("Edit details","Change category, amount or transaction type",()->entry(e,false));
  }
  String coachNotes(){
    StringBuilder out=new StringBuilder("\n## Action review\nConfirmed planning budget (INR) "+monthlyBudget()+"\nReview current SIP debits separately from sales. Explain assumptions about time horizon, risks and costs. Check each flagged exception before increasing contributions. Do not assume an unexplained payment is discretionary.\n");
    for(int i=0;i<13;i++){
      Coach.Spike s=inspect(YearMonth.now().minusMonths(i));if(s.flag)out.append("\n").append(s.explanation()).append("\n");
    }
    for(Review.Entry e:rev.entries)if(!e.event.isEmpty())out.append(e.day+" • "+Review.money(e.amount)+" • "+e.event+"\n");
    return out.toString();
  }

  void recurring(){
    screen("Recurring payments");
    note("Same category and amount in three consecutive months. Check your bank for the merchant and renewal date. Separate payments can share a price.");
    Map<String,Set<YearMonth>> months=new TreeMap<>();
    for(Review.Entry e:rev.entries)if(e.type.equals("Investment")||e.type.equals("Expense"))months.computeIfAbsent(e.cat+" • "+Review.money(e.amount),k->new HashSet<>()).add(YearMonth.from(e.day));
    int count=0;
    for(String k:months.keySet()){
      Set<YearMonth> values=months.get(k);YearMonth latest=Collections.max(values);
      if(!latest.isBefore(YearMonth.now().minusMonths(1))&&values.contains(latest.minusMonths(1))&&values.contains(latest.minusMonths(2))){
        count++;line(k,fmt(latest),ink);
      }
    }
    if(count==0)note("No recent three-month patterns found.");
    link("Check SIPs","See statement dates",this::sipLog);
  }
  void monthCheck(Series series){
   YearMonth now=YearMonth.now();Review.Month m=series.data.get(now);
   if(m==null){note("No current-month transactions yet. Check the inbox scan.");return;}
   LinearLayout prev=begin();section(fmt(now)+" so far");
   line("Income seen",m.income>0?money(m.income/100.):"Unconfirmed",ink);
   line("Net spent",money(m.net()/100.),ink);line("Invested",money(m.invest/100.),Plot.blue);
   if(m.income>0){line("Saved before investing",money(m.saved()/100.),green);line("After investments",money((m.saved()-m.invest)/100.),m.saved()<m.invest?red:ink);}
   if(m.held>0)put(label(m.held+" entries excluded. Check before making changes.",13,red,false));
   double budget=pulse.set?pulse.budget:pulse.ledger.budget;
   if(budget>0){
    double left=budget-m.net()/100.;int days=now.lengthOfMonth()-java.time.LocalDate.now().getDayOfMonth()+1;
    put(label((pulse.set||prefs().contains("budget")?"Budget":"Earlier budget estimate")+" • "+money(budget),13,muted,false));
    put(label(left>=0?money(left)+" left • about "+money(left/days)+" per day including today. Set aside unpaid bills first.":money(-left)+" over budget. Check transfers and one-off bills before increasing SIPs.",14,left>=0?green:red,true));
   }
   page=prev;
  }
  Bank bank;
  int merchantRange=1;
  String marketResult="";
  Map<String,String> rules(){
    Map<String,String> m=new TreeMap<>();
    for(Map.Entry<String,?> e:vault.group("merchants").getAll().entrySet())m.put(e.getKey(),e.getValue().toString());
    return m;
  }
  void merchants(){
   screen("App spending");
   note("Based on payment descriptions only. Generic Swiggy payments can include groceries. Amazon Pay is a payment channel. A dash means no identifiable alert.");
   chips(new String[]{"This month","3 mo","6 mo","12 mo"},merchantRange,x->{merchantRange=x;merchants();});
   Insights data=new Insights(rev);
   int n=new int[]{1,3,6,12}[merchantRange];
   YearMonth end=YearMonth.now().minusMonths(merchantRange==0?0:1);
   line("Period",n==1?fmt(end):fmt(end.minusMonths(n-1))+" – "+fmt(end),ink);
   List<String> brands=new ArrayList<>(Arrays.asList(Insights.brands));for(String s:rules().values())if(!brands.contains(s))brands.add(s);
   LinearLayout before=begin();
   for(String name:brands){
    long sum=0;int found=0;
    for(int i=0;i<n;i++){
      Insights.Totals t=data.all.get(end.minusMonths(i));if(t!=null&&t.merchants.containsKey(name)){sum+=t.merchants.get(name);found++;}
    }
    if(name.equals("Groww"))line("Groww • funding",found==0?"—":money(sum/100.),Plot.blue);
    else line(name.equals("Swiggy")?"Swiggy • mixed":name,found==0?"—":money(sum/100.),ink);
   }
   page=before;
   note("Groww funding counts toward investments. These are subsets of the existing totals. Do not add them to monthly expenses.");
   link("Add or remove an app","Use a merchant keyword from your statement",this::merchantRules);
   link("Cost of living","Monthly estimates and large payments",this::living);
   int shown=0;
   for(Review.Entry e:rev.entries){
     YearMonth k=YearMonth.from(e.day);
     if(!e.brand.isEmpty()&&!k.isAfter(end)&&k.isAfter(end.minusMonths(n))&&shown++<60)
      link(e.brand+" • "+Review.money(e.amount),e.day+" • "+e.type+" • "+e.cat,()->entry(e,false));
   }
   if(shown>60)note("First 60 labelled records shown. Totals cover the entire selected period.");
  }
  void merchantRules(){
    screen("Merchant rules");note("Use a distinct keyword found on payment alerts. No logins or account numbers. Rules apply to unmatched names on your next scan. Saving a rule does not grant access to other apps.");
    EditText name=words("App name",""),match=words("Merchant keyword","");
    btn("Save this rule on phone",v->{
      String code=match.getText().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]",""),label=name.getText().toString().trim();
      if(!code.matches("(?=.*[a-z])[a-z0-9]{4,40}")||label.length()>30||label.length()<2||Arrays.asList(Insights.brands).contains(label)){alert("Use a new name and 4–40 letters or digits.");return;}
      vault.group("merchants").edit().putString(code,label).apply();merchantRules();
    });
    for(Map.Entry<String,String> r:rules().entrySet())link(r.getValue(),"Remove keyword • "+r.getKey(),()->{vault.group("merchants").edit().remove(r.getKey()).apply();merchantRules();});
    note("Reopen Groove to rescan. Unsaved session edits will clear.");
  }
  void living(){
    screen("Cost of living");
    Insights data=new Insights(rev);
    note("Illustrative spending, not verified bank balances. Typical = median of the previous six completed calendar months. Missing alerts and excluded transactions can move this either way.");
    long six=data.typical(6,true,true),avg=data.typical(6,false,true);
    if(six>=0){
     LinearLayout before=begin();section("Typical month");txt(money(six/100.),26,ink,0);
     line("6-month average",money(avg/100.),ink);
     line("Unfiltered median",money(data.typical(6,true,false)/100.),muted);
     line("With 15% cushion",money(six*1.15/100.),green);
     line("Six months at this pace",money(six*6/100.),ink);page=before;
    }else note("Six months of expense data needed.");
    note("Adjusted spending sets aside confirmed one-offs, unresolved Amazon Pay debits and unclassified single payments of ₹10,000 or more. Those may include real bills. Add verified rent, annual bills and cash costs missing from your records.");
    link("See amounts set aside","Check high-value exceptions first",this::largePayments);
    for(int i=0;i<=12;i++){
     YearMonth k=YearMonth.now().minusMonths(i);
     Insights.Totals t=data.all.get(k);if(t==null)continue;
     LinearLayout before=begin();section(fmt(k)+(i==0?" so far":""));
     line("Net recorded",money(t.net()/100.),ink);
     line("Set aside",money((t.large+t.payments)/100.),muted);
     line("Adjusted",money(t.base()/100.),green);
     line("Held separately",""+t.held,muted);page=before;
    }
  }
  void largePayments(){
    screen("Largest unclear payments");
    note("Check these first. Classify actual bills under a specific category. Keep self transfers and investments out of spending.");
    List<Review.Entry> entries=new ArrayList<>();
    for(Review.Entry e:rev.entries)if(!YearMonth.from(e.day).isBefore(YearMonth.now().minusMonths(12))&&Coach.aside(e)&&!Coach.special(e))entries.add(e);
    entries.sort((x,y)->Long.compare(y.amount,x.amount));
    for(Review.Entry e:entries)link(Review.money(e.amount),e.day+" • "+(e.brand.isEmpty()?"Unclassified":e.brand),()->entry(e,false));
    if(entries.isEmpty())note("No large exceptions found.");
  }
  void tools(){
    screen("Investment tools");
    link("Refresh prices","AMFI complete NAV text or local price CSV",()->openTool(11));
    note("CSV • Name,Price,Date. Use exact holding names and YYYY-MM-DD. Reprices your latest units for this session. No automatic trading. Only unambiguous matches on or after your statement date are used.");
    link("Compare fund overlap","Fund,ISIN,Weight,Date • CSV",()->openTool(12));
    note("One row per security per fund. Use the same disclosure date and percentage points, e.g. 4.25 for 4.25%. Full portfolios give better coverage.");
    link("Before selling","Exit cost and tax scenario for one eligible lot",this::tax);
    if(!marketResult.isEmpty())txt(marketResult,15,ink,white);
  }
  void tax(){
    screen("Before selling");
    note("Illustration for one eligible Indian listed equity or equity-oriented fund lot with applicable STT. Do not use for debt funds, foreign shares or unverified hybrids. Use actual FIFO cost. Review your tax statement first.");
    EditText bought=words("Bought • YYYY-MM-DD",""),sold=words("Sale date • YYYY-MM-DD",java.time.LocalDate.now().toString());
    EditText cost=field("Cost of units sold ₹",false),value=field("Gross sale value ₹",false),used=field("Eligible annual LTCG already used ₹",false),load=field("Applicable exit load %",false);
    TextView result=label("",16,ink,false);
    btn("Estimate costs",v->{try{
     result.setText(Market.sale(java.time.LocalDate.parse(bought.getText()),java.time.LocalDate.parse(sold.getText()),Book.amount(cost.getText().toString()),Book.amount(value.getText().toString()),Book.amount(used.getText().toString()),Book.amount(load.getText().toString())));
    }catch(Exception e){result.setText("Check inputs. Use purchases from Feb 2018 and sales from 23 July 2024.");}});put(result);
    note("Model • 20% short term or 12.5% on eligible long-term gains exceeding the remaining ₹1.25 lakh annual threshold. Check latest rules before acting.");
  }
  void reconcileGuide(){
   screen("Bank reconciliation");
   note("Choose bank and credit card exports together. CSV or first XLSX sheet. Need Date, Narration or Description, Withdrawal Amt and Deposit Amt, or Amount and Dr/Cr. Use day-first dates or YYYY-MM-DD. Avoid overlapping files.");
   note("For comparison, statement rows alone drive the dashboard in this session. SMS is used to match and classify. Include all accounts for the same date range. The original files are unchanged. Opening the picker clears session edits.");
   btn("Select bank files",v->openTool(10));
   if(bank!=null)bankSummary();
  }
  void bankSummary(){
   LinearLayout prev=begin();section("Statement session");
   note(bank.first+" to "+bank.last+" • "+bank.files+" files");
   line("Rows",""+bank.rows.size(),ink);line("Likely SMS links",""+bank.matched,green);
   line("No matching alert",""+bank.unlinked,muted);line("Multiple candidates",""+bank.ambiguous,muted);
   line("Possible repeats held",""+bank.repeats,red);page=prev;
   note("Each month shows classified net spending, investments and unresolved entries. Missing statements can understate totals.");
   Insights totals=new Insights(rev);
   for(YearMonth m:new TreeSet<>(totals.all.keySet()).descendingSet()){
    Insights.Totals t=totals.all.get(m);
    link(m+" • spent "+money(t.net()/100.0),"Invested "+money(t.investment/100.0)+" • "+t.held+" held for review",()->why(m));
   }
   note("Bank rows replace SMS totals. Transactions with unclear categories may still need confirmation. Reopen the app to return to SMS.");
  }
  void openTool(int req){
    startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,req==10).putExtra(Intent.EXTRA_LOCAL_ONLY,true),req);
  }
  byte[] toolBytes(Uri uri)throws Exception{
   if(uri==null||!"content".equals(uri.getScheme()))throw new IOException();
   try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
     byte[] block=new byte[8192];int count;while((count=in.read(block))!=-1){if(out.size()+count>12000000)throw new IOException();out.write(block,0,count);}return out.toByteArray();
   }
  }
  void toolResult(int req,Intent data)throws Exception{
   home();
   if(req==10){
    Bank imported=new Bank();ClipData group=data.getClipData();
    if(group==null)imported.read(toolBytes(data.getData()),rules());
    else{if(group.getItemCount()>12)throw new IOException();for(int i=0;i<group.getItemCount();i++)imported.read(toolBytes(group.getItemAt(i).getUri()),rules());}
    bank=imported;
    if(allowed())scanInbox();else{bank.merge(rev);pulse.ledger.reconcile(rev.entries);review();}
   }else{
    String body=new String(toolBytes(data.getData()),StandardCharsets.UTF_8).replace("\ufeff","");
    marketResult=req==11?Market.quotes(body,book,pulse):Market.overlap(body,prefs().contains("date")?instructions():Collections.emptyMap());
    screen(req==11?"Price check":"Fund overlap");txt(marketResult,15,ink,white);
    btn("Return to dashboard",v->{if(allowed())scanInbox();else review();});
   }
  }


  void auditPage(){
   screen("Check my totals");
   if(audit!=null){
    line("Incoming messages",String.valueOf(audit.total),ink);line("Sender IDs checked",String.valueOf(audit.read),ink);
    line("Numeric senders checked",String.valueOf(audit.numeric),ink);
    line("Possible duplicates held",String.valueOf(audit.duplicate),ink);
    line("Unparsed money notices",String.valueOf(audit.missed),ink);
    line("No usable amount",String.valueOf(audit.noAmount),muted);
    line("Unclear bank wording",String.valueOf(audit.possible),muted);
    line("Other notices",String.valueOf(audit.notices),muted);
    if(!rev.entries.isEmpty())link("Review recurring payments","Repeated categories and amounts",this::recurring);
    note("Notice counts include possible non-payments. Numeric senders need review. RCS, deleted messages and alerts the bank never sent cannot be verified.");
   }
   txt(Ledger.math(rev)?"Monthly arithmetic reconciles for the included entries.":"Check your corrections for duplicate entries.",15,ink,mint);
   link("Check excluded payments","Review possible duplicates and unclear credits",()->heldList(0));
   link("SIP reconciliation","Never count a statement purchase as a second debit",this::sipLog);
   note("Savings = income − spending + refunds. Money left = savings − investments. Transfers and unclear alerts are excluded. Check against your bank statement before using the surplus.");
   for(Map.Entry<YearMonth,Review.Month> pair:new Series(rev).data.descendingMap().entrySet()){
    Review.Month m=pair.getValue();LinearLayout prev=begin();section(fmt(pair.getKey()));line("Income",m.income>0?Review.money(m.income):"Unconfirmed",ink);
    line("Spending after refunds",Review.money(m.net()),ink);line("Invested",Review.money(m.invest),Plot.blue);
    if(m.income>0){line("Saved",Review.money(m.saved()),green);line("After investments",Review.money(m.saved()-m.invest),ink);}
    line("Excluded for review",""+m.held,muted);page=prev;
   }
  }
  int flagsCount(){int n=0;for(int i=0;i<13;i++)if(inspect(YearMonth.now().minusMonths(i)).flag)n++;return n;}
  Discovery universe;
  Discovery.Fund compareWith;
  boolean discoverActive;
  String lastSearch="";
  int searchMode=1;
  void discoverEntry(){
   link("Discover & Invest","Search funds  •  Compare risk  •  Plan cash",this::discover);
  }
  void discover(){
   discoverActive=true;screen("Discover & Invest");
   if(universe==null){
    note("Opening the offline catalogue…");
    LinearLayout owner=page;Vault session=vault;
    new Thread(()->{
     try{
      Discovery loaded=new Discovery(getAssets().open("discover.tsv"));
      runOnUiThread(()->{if(owner==page&&session==vault){universe=loaded;discover();}});
     }catch(Exception ex){runOnUiThread(()->{if(owner==page&&session==vault)note("Catalogue unavailable. Reopen the app.");});}
    }).start();return;
   }
   long amount=skipped();
   LinearLayout prior=begin();
   put(label("Protect new savings",18,ink,true));
   line("Skipped this month",money(amount),green);
   line("Keep accessible",money(amount),ink);
   line("New mutual funds","₹0",ink);
   note("Based on your checklist. Confirm skipped debits before moving money.");
   page=prior;
   link("Where should this go?","See the split and try a long-term scenario",this::cashPlan);
   link("Find a fund",universe.all.size()+" plans  ·  "+universe.detailed+" histories",()->searchFunds());
   if(!demo){
    link("My funds & watchlist","Review coverage before adding funds",()->{searchMode=2;lastSearch="";searchFunds();});
    link("Portfolio mix","See concentration by category",this::mixPage);
    link("My overlap","Shared portfolio weights",this::overlapPage);
   }
   link("How the numbers work","Sources, methodology and missing data",this::researchNotes);
   note(universe.all.size()<10?"Fictional demonstration only.":"Offline snapshot • NAV dates vary. No orders, bank transfers or live quotes.");
  }
  void mixPage(){
   screen("Portfolio mix");
   Map<String,String> types=new HashMap<>();
   for(Discovery.Fund f:universe.all){
    String type=f.value(2).replaceFirst("^[^(]*[(]","").replace(")","");
    types.putIfAbsent(f.key,type);
   }
   Map<String,Double> groups=new TreeMap<>();double total=0;
   for(Map.Entry<String,Double> e:fundsNow().entrySet()){
    String cat=types.getOrDefault(Market.key(e.getKey()),"Unmatched");
    groups.merge(cat,e.getValue(),Double::sum);total+=e.getValue();
   }
   if(total<=0){note("Import a detailed fund statement first.");return;}
   note("Weights use your saved mutual fund values. Categories match by scheme name and may group different investment styles. This is not underlying stock exposure.");
   List<String> order=new ArrayList<>(groups.keySet());order.sort((a,b)->Double.compare(groups.get(b),groups.get(a)));
   double[] ring=new double[Math.min(order.size(),5)];
   for(int i=0;i<order.size();i++)ring[Math.min(i,4)]+=groups.get(order.get(i));
   Plot graph=new Plot(this,1,ring,null,new String[]{""+order.size(),"categories"},0);
   graph.setContentDescription("Category percentages listed below");put(graph);
   for(int i=0;i<order.size();i++){
    String name=order.get(i);double w=100*groups.get(name)/total;
    line("● "+name,Review.num(w)+"%",Plot.palette[Math.min(i,4)]);
   }
   if(order.size()>5)note("The grey segment groups categories five and below.");
   note("Before adding a new scheme, compare its role with the largest categories here. An absent category alone is not a reason to buy.");
   link("Back to Discover","",this::discover);
  }
  long skipped(){
   if(demo||!prefs().contains("date"))return 0;
   Map<String,Long> m=instructions();return Steps.total(m)-Cycle.due(m,YearMonth.now(),doneKeys());
  }
  void cashPlan(){
   screen("Your allocation");long amount=skipped();
   section("This month • protect principal");
   line("Accessible bank savings",money(amount),green);
   if(!demo)for(String k:instructions().keySet())line(Cycle.title(k),"₹0 extra",ink);
   line("All other funds","₹0",ink);
   note("Keep bills and pending mandates covered. Check total deposits plus interest at each bank against applicable deposit insurance limits. No sale or switch is assumed.");
   if(!demo)link("Check monthly skips","Confirm the amounts first",()->{actionView=0;dashboard(3);});
   section("What if I accept losses?");
   note("Illustration only. Six months of spending is an adjustable planning assumption via your expenses. Only surplus with a 10+ year horizon is modelled for equity.");
   EditText amt=field("Amount available after bills (₹)",false),reserve=field("Other accessible reserves after bills (₹)",false),budget=field("Monthly essentials (₹)",false),years=field("Years until needed",false);
   if(amount>0)amt.setText(""+amount);
   if(!demo&&prefs().contains("budget"))budget.setText(""+Math.round(monthlyBudget()));
   CheckBox risk=new CheckBox(this);risk.setText("Model a possible loss of 40% or more");risk.setTextColor(ink);put(risk);
   btn("Calculate scenario",v->{
    try{
     long n=Long.parseLong(amt.getText().toString().trim());
     long[] p=Discovery.plan(n,Long.parseLong(reserve.getText().toString().trim()),Long.parseLong(budget.getText().toString().trim()),risk.isChecked(),Long.parseLong(years.getText().toString().trim()));
     details("Illustration • no changes", "Bank reserve  "+money(p[0])+"\nBroad equity index  "+money(p[1])+"\nRemaining reserve gap  "+money(p[2])+"\n\n"+(p[1]>0?"A hypothetical 40% fall would cost "+money(.4*p[1])+". Losses may be larger. Compare fees and index tracking before considering any fund.":"No equity in this scenario. Check horizon, risk and reserves first."));
    }catch(Exception ex){alert("Use whole non-negative numbers and a positive monthly budget.");}
   });
   link("Research broad indices","Compare funds, no purchase",()->{lastSearch=universe.all.size()<10?"index":"nifty 50 index";searchMode=1;searchFunds();});
   link("Back to Discover","",this::discover);
  }
  void researchNotes(){
   screen("About the data");
   if(universe.all.size()<10)note("Fictional schemes and generated monthly prices. Not actual market data.");
   else note("AMFI NAVAll catalogue • December 2026. Selected direct growth histories from MFapi.in based on scheme codes. Static data, no network calls. Some classes have incomplete plan labels. Confirm the code with the provider.");
   note("Rolling returns use every overlapping 3, 5 or 10 year window ending at a completed month-end. Median, range and share reaching 13% describe the past. The windows are not independent and cannot predict your odds.");
   note("Risk uses up to 60 complete months. Drawdown measures peak to trough in observed NAVs. Volatility is the sample standard deviation of monthly returns × √12. Downside uses the root mean square of monthly losses, including zeros for positive months, × √12.");
   note("Return / risk divides annualised compound return by volatility. It is not a Sharpe ratio. Compare similar funds over equal periods. Differences in track records, expenses and managers matter. Fees, management history and official benchmarks are shown only where verified.");
   link("Discover & Invest","",this::discover);
  }
  void searchFunds(){
   screen("Find a fund");
   Set<String> held=new HashSet<>(),saved=new HashSet<>();
   if(!demo){
    for(String n:fundsNow().keySet())held.add(Market.key(n));
    for(String n:logbook().getString("watch","").split("\\|"))if(!n.isEmpty())saved.add(Market.key(n));
    saved.addAll(held);
   }
   if(compareWith!=null)link("Comparing with "+compareWith.name,"Tap to clear comparison",()->{compareWith=null;searchFunds();});
   chips(new String[]{"All","History","Mine"},searchMode,i->{searchMode=i;lastSearch="";searchFunds();});
   EditText query=words("Fund, category or AMFI code",lastSearch);
   note("History shows plans with risk data. Mine matches saved scheme names across plan variants.");
   LinearLayout results=new LinearLayout(this);results.setOrientation(1);put(results);
   int[] offset={0};
   Runnable render=new Runnable(){
    public void run(){
     lastSearch=query.getText().toString();
     List<Discovery.Fund> found=universe.search(lastSearch,searchMode,saved);
     results.removeAllViews();LinearLayout original=page;page=results;
     int start=offset[0],end=Math.min(found.size(),start+15);
     note(found.isEmpty()?"No matches in this view. Try All or a shorter name.":(start+1)+"–"+end+" of "+found.size());
     if(start>0)btn("Previous",v->{offset[0]-=15;run();});
     for(Discovery.Fund f:found.subList(start,end)){
      String flag=held.contains(f.key)?"Held scheme  ·  ":saved.contains(f.key)?"Watchlist  ·  ":"";
      link(f.name,flag+f.info()+(f.history()?"  ·  History":""),()->profile(f));
     }
     if(end<found.size())btn("Next 15",v->{offset[0]+=15;run();((ScrollView)original.getParent()).scrollTo(0,0);});
     page=original;
    }
   };
   query.addTextChangedListener(new android.text.TextWatcher(){
    public void onTextChanged(CharSequence s,int a,int b,int c){}
    public void beforeTextChanged(CharSequence s,int a,int b,int c){}
    public void afterTextChanged(android.text.Editable e){offset[0]=0;render.run();}
   });render.run();
   link("Back to Discover","",this::discover);
  }
  void profile(Discovery.Fund f){
   screen("Fund details");
   put(label(f.name,20,ink,true));note(f.info()+"\n"+f.value(2));
   line("NAV • "+f.value(6),f.value(5),ink);
   try{if(Bank.date(f.value(6)).isBefore(java.time.LocalDate.now().minusDays(10)))note("Older NAV • verify that this plan is still available.");}catch(Exception e){note("Confirm this NAV date before use.");}
   txt("Protection plan • ₹0 new money",15,green,mint);
   note("A mutual fund can lose principal. Check its latest Riskometer and availability before investing.");
   if(!demo&&Cycle.held(f.name,fundsNow().keySet()))note("Already held at scheme level. Check the exact plan and option before comparing.");
   if(f.history()){
    if(compareWith!=null&&!compareWith.code.equals(f.code))btn("Compare both",v->compareFunds(compareWith,f));
    btn("Choose a fund to compare",v->{compareWith=f;lastSearch="";searchMode=1;searchFunds();});
    historyCard(f);
   }else note("Catalogue entry only. No return or risk history installed for this plan.");
   link("Search again","",this::searchFunds);link("About these metrics","",this::researchNotes);
  }
  void historyCard(Discovery.Fund f){
   section("Rolling annual returns");
   note("NAV history "+f.value(7)+" to "+f.value(8)+" • final partial month excluded.");
   for(int i=9;i<=11;i++)txt(new int[]{3,5,10}[i-9]+" years\n"+f.value(i),15,ink,white);
   section("Risk  •  "+(f.trend().length-1)+" months");
   line("Worst drawdown",f.value(12),red);
   line("Annual volatility",f.value(13),ink);
   line("Downside deviation",f.value(14),ink);
   line("Annualised return",f.value(16),ink);
   line("Return / volatility",f.value(15),ink);
   note(f.value(18).isEmpty()?"Fees, manager record and official benchmark unavailable here. Check the latest AMC factsheet.":f.value(18));
  }
  void compareFunds(Discovery.Fund a,Discovery.Fund b){
   screen("Compare funds");
   put(label("A  •  "+a.name,16,green,true));put(label("B  •  "+b.name,16,0xff5265ce,true));
   double[] x=a.trend(),y=b.trend();int n=Math.min(x.length,y.length);
   if(a.value(8).substring(0,7).equals(b.value(8).substring(0,7))){
    x=Discovery.align(x,n);y=Discovery.align(y,n);
    note("Growth of ₹100 over "+(n-1)+" complete months. Green A and blue B.");
    Plot p=new Plot(this,2,x,y,new String[]{"End","Start"},0);p.setContentDescription("A "+money(x[n-1])+" B "+money(y[n-1]));put(p);
    line("Final value • A / B",money(x[n-1])+" / "+money(y[n-1]),ink);
   }
   note("Each fund’s own history follows. A / B. Different periods can distort comparisons.");
   line("Risk window (months)",(a.trend().length-1)+" / "+(b.trend().length-1),ink);
   String[] labels={"3y median","5y median","10y median","Worst decline","Volatility","Downside","Return / risk","Annualised return"};
   for(int i=9;i<=16;i++)line(labels[i-9],a.value(i).replace("Insufficient history","—").split(" ")[0]+" / "+b.value(i).replace("Insufficient history","—").split(" ")[0],ink);
   link("Choose another","",this::searchFunds);
   link("Finish comparison","",()->{compareWith=null;discover();});
  }

  void investments(){
   discoverEntry();
   if(!demo){link("Investment tools","Prices, overlap and tax before selling",this::tools);buckets();}
   if(book.rows.isEmpty()){
    section("Your investments");note("Import one fund statement and an optional stock report together. You can also enter balances manually.");
    btn("Choose files",v->openFiles());link("Add a holding","Enter cost and current value",this::form);return;
   }
   balance();
   Map<String,double[]> map=pulse.groups(book);
   ArrayList<String> names=new ArrayList<>(map.keySet());names.sort((a,b)->Double.compare(map.get(b)[1],map.get(a)[1]));
   if(book.value>0){
    section("Portfolio mix");LinearLayout prev=begin();
    double[] weights=new double[Math.min(5,names.size())];
    for(int i=0;i<names.size();i++)weights[Math.min(i,4)]+=map.get(names.get(i))[1];
    Plot ring=new Plot(this,1,weights,null,new String[]{""+names.size()},0);
    ring.setContentDescription("Allocation by current value, listed below");put(ring);
    for(int i=0;i<weights.length;i++){
     LinearLayout r=rowBox();r.addView(label("●  ",16,Plot.palette[i],true));TextView title=label(i==4&&names.size()>5?"Other holdings":names.get(i),13,ink,false);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);flex(r,title);r.addView(label("  "+pct(100*weights[i]/book.value),14,ink,true));put(r);
    }page=prev;
   }
   section("Holdings");chips(new String[]{"All","Gains","Losses","Review"},filter,i->{filter=i;dashboard(2);});
   put(label("Tap a holding to check its target. Returns are since purchase.",13,muted,false));
   int count=0;
   for(String k:names){
    double[] z=map.get(k);double diff=z[1]-z[0];
    if(filter==1&&diff<=0||filter==2&&diff>=0||filter==3&&!pulse.flagged(k,z[1],book.value))continue;
    count++;LinearLayout prev=begin();
    put(label(k,15,ink,true));line(money(z[1])+"   ›",(diff>0?"+":"")+money(diff)+"  "+pct(100*diff/z[0]),diff<0?red:green);
    page.setOnClickListener(v->target(k,z));page=prev;
   }
   if(count==0)note("No matching holdings.");
   if(!pulse.history.isEmpty())link("Fund activity","Purchases, sales and switches",()->{screen("Fund activity");txt(pulse.history,16,ink,white);});
   if(!rev.stocks.isEmpty())link("Stock trades","Open positions, sales and fees",()->{screen("Stock activity");txt(rev.stocks,14,ink,white);});
   link("Portfolio report","All entries and detailed calculations",this::report);
   if(rev.stocks.isEmpty()&&pulse.mf==null)link("Add holding","Enter another balance",this::form);
  }
  void future(){
   section("Plan ahead");if(!demo)link("Next investment","Review SIPs, reminders and holdings",()->{actionView=0;dashboard(3);});
   if(!pulse.set)link("Set your budget first","Income, expenses, cash and planned SIPs",this::planner);
   else link("SIP coach","Calculate monthly changes for your goal",this::sipCoach);
   if(book.value>0||pulse.set||book.sip>0){
    double monthly=pulse.set?pulse.planned:book.sip;
    LinearLayout prev=begin();
    put(label("Projected investment value",16,ink,true));
    chips(new String[]{"5 years","10 years","20 years"},horizon==5?0:horizon==10?1:2,i->{horizon=new int[]{5,10,20}[i];if(demo)dashboard(3);else planningPage();});
    double[] a=Series.projection(book,monthly,horizon,.13),b=Series.projection(book,monthly,horizon,.08);
    Plot plot=new Plot(this,2,a,b,new String[]{horizon+" years"},0);plot.setContentDescription("Two growth scenarios. End values below.");put(plot);
    line("●  13% scenario",money(a[horizon]),green);line("●  8% scenario",money(b[horizon]),Plot.blue);
    line("Monthly input",money(monthly),ink);
    put(label("Starts at "+money(book.value)+". Assumes steady annual returns and month-end payments before costs and tax. Actual results will vary.",13,muted,false));page=prev;
   }
   if(pulse.set){link("Adjust budget","Update monthly inputs",this::planner);txt(pulse.plan(book),15,ink,white);}
   note("13% is a stretch goal. A higher SIP changes the amount invested, not the rate of return.");
  }
  void more(){
   link("Security & backup","Device lock, encrypted backups and AI summary",this::security);
   section("Data & privacy");if(!demo){link("Apps & merchants","Manage local spending rules",this::merchants);link("Reconcile bank files","Combine statements without adding duplicate SMS",this::reconcileGuide);link("Investment tools","NAV, overlap and tax",this::tools);}
   if(!demo){
    link("Check my totals","On-device audit",this::auditPage);
    if(!vault.group("corrections").getAll().isEmpty())link("Forget saved classifications","Effective next scan",()->dialog().setTitle("Clear saved categories?").setPositiveButton("Clear",(d,i)->{vault.group("corrections").edit().clear().apply();dashboard(4);}).setNegativeButton("Cancel",null).show());
    if(!book.rows.isEmpty()&&(pulse.mf!=null||pulse.stock!=null))link("Save portfolio on phone","Keep snapshot for future sessions",this::keepPrompt);
    if(hasBook())link("Remove saved portfolio","Clears the local financial snapshot",this::forgetBook);
   }
   if(!demo){
    link("Open statements","Start fresh with Excel, CSV or a tracker",this::openFiles);
    link("Bank SMS access",allowed()?"On • automatic on open":"Off • check SMS permission",this::smsAccess);
    link("Reminders & sound","Daily check and private alerts",this::reminders);
   }
   link("Enter transaction","Salary, spending or investing",()->entry(null,false));
   if(rev.stocks.isEmpty()&&pulse.mf==null)link("Enter a holding","Cost and current value",this::form);
   if(!demo){
    link("Save tracker & clear","Plain text • budget, entries and targets",()->saveText(pulse.tracker(rev)));
    link("Reduced AI summary","Review the prompt before sharing",this::context);
   }
   link("Financial checks","Reserve, concentration and risk",()->{screen("Financial checks");txt(rev.health(book),16,ink,white);});
   link("File guide","What you can import",this::guide);
   link("Clear this session","Remove current entries from memory",this::home);
   note("Offline • switching apps or opening a file picker clears the session. Saved portfolio and explicit exports persist. Reminders store a schedule.");
  }
  void openFiles(){
   Runnable open=()->startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).putExtra(Intent.EXTRA_LOCAL_ONLY,true),1);
   if(!book.rows.isEmpty()||!rev.entries.isEmpty()||pulse.set)
    dialog().setTitle("Replace current session?").setMessage("Opening the picker clears these entries even if cancelled. Select all files together. SMS can be rescanned.").setPositiveButton("Choose files",(d,i)->open.run()).setNegativeButton("Cancel",null).show();
   else open.run();
  }
  void smsStart(){
    if(!allowed()){askSms();return;}
    home();scanInbox();
  }
  void guide(){
   screen("Choose your files");
   note("Select one MFCentral detailed or Groww MF holdings XLSX plus one optional Groww stock P&L. Alternatively use a holdings CSV. Add a saved tracker or cash CSV in the same picker. Cash entries replace SMS totals.");
   note("Cash CSV • Date,Type,Category,Amount\n2026-11-20,Expense,Food,500\nTypes • Income, Expense, Investment, Refund, Transfer, Review. Use General if unsure.");
   note("Holdings CSV • Name,Invested,Current Value,Monthly SIP,Date\nSIP and date optional. Use YYYY-MM-DD and omit totals.");
   btn("Choose files",v->openFiles());
  }
  void sample(){
   startReview();demo=true;
   for(int i=0;i<6;i++){
    String day=YearMonth.now().minusMonths(5-i).atDay(1).toString();
    rev.add(day,"Income","Salary","80000");rev.add(day,"Expense","Housing","13500");
    rev.add(day,"Expense","Food",""+new int[]{6300,11800,4800,14600,8700,5600}[i]);
    rev.add(day,"Expense","Transport","3300");rev.add(day,"Investment","SIP","18000");
   }
   book.add("Example broad index","100000","112000","12000","");
   book.add("Example bond fund","62000","63500","4000","");
   book.add("Example gold ETF","26000","24300","2000","");review();
  }
  void home(){
    smsInfo="";demo=false;filter=0;actionView=0;month=null;startReview();restoreBook();
    if(prefs().contains("budget"))pulse.ledger.budget=Double.parseDouble(prefs().getString("budget","0"));
    dashboard(0);
  }


  EditText field(String hint, boolean date) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setTextColor(ink);
    e.setHintTextColor(0xff556e64);
    e.setSingleLine();
    e.setSaveEnabled(false);
    e.setImeOptions(0x1000000);
    e.setInputType(date ? 20 : 8194);
    put(e);
    return e;
  }

  void form() {
    screen("Add a balance");
    note(
        "Use one entry per account, or one per deposit for XIRR. Switching apps clears all"
            + " entries.");
    Spinner sp = new Spinner(this);
    sp.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"Groww", "HDFC SmartWealth", "Other"}));
    put(sp);
    EditText name=words("Fund name, direct or regular, option","");
    EditText c = field("Invested ₹", false),
        v = field("Current value ₹", false),
        s = field("Monthly SIP ₹  (optional)", false),
        d = field("Deposit YYYY-MM-DD  (optional)", true);
    btn(
        "Calculate",
        x -> {
          try {
            book.add(
                name.getText().toString().trim().isEmpty()?sp.getSelectedItem().toString():name.getText().toString(),
                c.getText().toString(),
                v.getText().toString(),
                s.getText().toString(),
                d.getText().toString());
            report();
          } catch (Exception ex) {
            alert("Check amounts and date. Invested must be positive.");
          }
        });
    btn(
        "Cancel",
        x -> {
          if (book.rows.isEmpty()) review();
          else report();
        });
  }

  void alert(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  String cash(double x) {
    return String.format(Locale.US, "₹%,.2f", x);
  }

  String pct(double x) {
    return Double.isNaN(x) ? "Unavailable" : String.format(Locale.US, "%.2f%%", x);
  }

  String summary() {
    double r = book.xirr(), diff = book.value - book.fv(.13);
    return "Invested    "
        + cash(book.cost)
        + "\nGain    "
        + cash(book.value - book.cost)
        + "  ("
        + pct(100 * (book.value / book.cost - 1))
        + ")\nMonthly SIP    "
        + (rev.stocks.isEmpty()&&pulse.mf==null?cash(book.sip):"Unknown • projections assume zero")
        + (rev.stocks.isEmpty()?"\nAnnualized XIRR    ":"\nOpen lots only • XIRR    ")
        + pct(r)
        + "\n\n"
        + (book.dated
            ? "Open holdings • 13% path    "
                + cash(book.fv(.13))
                + "\n"
                + cash(Math.abs(diff))
                + (diff < 0 ? " below goal" : " above goal")
            : "Add a date for every deposit to compare with the 13% path.");
  }

  String plan(int y) {
    double a = book.project(.13, y), b = book.project(.08, y);
    return "At 13%     "
        + cash(a)
        + "\nAt 8%       "
        + cash(b)
        + "\n\nAt 8%, matching the higher projection would take an extra "
        + cash((a - b) / book.factor(.08, y))
        + " per month. Check your budget before increasing a SIP.";
  }

  String row(Book.Lot r) {
    return r.name
        + "  •  "
        + (r.date.isEmpty() ? "Undated" : r.date)
        + "\n"
        + cash(r.cost)
        + " → "
        + cash(r.value)
        + "\nMonthly SIP   "
        + cash(r.sip);
  }

  void report() {
    screen("Portfolio overview");
    btn("Dashboard",v->review());
    if(!rev.stocks.isEmpty())txt(rev.stocks.split("\\n\\nStatus \\|")[0],16,ink,mint);
    if(book.rows.isEmpty()){note("No open positions.");return;}
    note(pulse.sources() + "   /   " + book.rows.size() + " entries   /   INR");
    txt(cash(book.value), 26, white, ink);
    txt(summary(), 16, ink, white);
    btn("Plan future investments", x -> planner());
    if(rev.stocks.isEmpty()&&pulse.mf==null)btn("Add another balance", x -> form());
    btn("Clear session", x -> home());
    txt("Future value", 23, ink, 0);
    Spinner years = new Spinner(this);
    years.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"1 year", "5 years", "10 years", "15 years", "20 years"}));
    years.setSelection(2);
    put(years);
    txt(plan(10), 16, ink, mint);
    TextView t = (TextView) page.getChildAt(page.getChildCount() - 1);
    years.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> p) {}

          public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
            if (book != null) t.setText(plan(new int[] {1, 5, 10, 15, 20}[i]));
          }
        });
    note(
        "Illustrations only. Month-end SIPs, constant annual rates, before taxes and costs. XIRR"
            + " uses actual days ÷ 365. Short holding periods can distort annualized returns. No"
            + " live prices.");
    txt("Review entries", 22, ink, 0);
    note(
        "Check for overlapping holdings across providers. Verify totals against your apps before"
            + " acting.");
    if(!demo)btn("AI summary • rounded totals only", x -> context());
    if(!demo)btn("Private portfolio • unredacted text", x -> export());
    note(
        "Plain text. Choose a private folder. Opening the save picker ends this session even if"
            + " cancelled.");
    StringBuilder list = new StringBuilder();
    for (Book.Lot r : book.rows) list.append(row(r)).append("\n\n");
    txt(list.toString(), 15, ink, white);
  }

  Pulse pulse;
  void scheduleCheck(){
   getSharedPreferences("alerts",0).edit().putBoolean("daily",true).apply();int result=getSystemService(android.app.job.JobScheduler.class).schedule(new android.app.job.JobInfo.Builder(Bell.id,new ComponentName(this,Bell.class)).setPeriodic(86400000L).build());
   if(result==0)alert("Could not schedule daily reminders");
  }
  void reminders(){
    screen("Private reminders");
    android.app.job.JobScheduler jobs=getSystemService(android.app.job.JobScheduler.class);
    boolean on=jobs.getPendingJob(Bell.id)!=null;
    txt(on?"Daily reminder scheduled":"Reminders off",21,white,ink);
    note("Optional daily local reminder. Check SIPs before debits and targets monthly. Android may delay notifications. Opening Groove restores enabled reminders after a reboot. No live signals.");
    note("Days 1–3 • reconcile last month. Day 15 • review targets. Days 25–28 • check SIP mandates and funding. Other days • payment check. On import, review flags use your target band or a 20% concentration and IDCW check.");
    if(on)btn("Turn off reminders",v->{getSharedPreferences("alerts",0).edit().putBoolean("daily",false).apply();jobs.cancel(Bell.id);getSystemService(NotificationManager.class).cancelAll();reminders();});
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
     btn("Allow notifications & enable daily review",v->requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},33));
    else if(!Bell.allowed(this))note("Notifications blocked in phone settings.");
    else{
     if(!on)btn("Enable daily check",v->{
      getSharedPreferences("alerts",0).edit().putBoolean("daily",true).apply();int ok=jobs.schedule(new android.app.job.JobInfo.Builder(Bell.id,new ComponentName(this,Bell.class)).setPeriodic(86400000L).build());
      if(ok==0)alert("Android could not schedule a reminder.");reminders();});
     btn("Test notification",v->Bell.post(this,false));
    }
    btn("More",v->dashboard(4));
  }
  void sipCoach(){
    if(!pulse.set){alert("Set your monthly budget first, then tap SIP coach.");planner();return;}
    screen("SIP coach");
    btn("Dashboard",v->review());
    note("One goal at a time. Budget limit is the smaller of planned investing and income after spending. Allow for other commitments in your budget. Keep emergency money separate.");
    String[] titles={"Goal amount at the end (₹)","Already invested for this goal (₹)","Years left (whole years)","Assumed annual return % • 0 to 20","Minimum cash reserve (₹)"};
    EditText[] fields=new EditText[5];
    for(int i=0;i<5;i++){note(titles[i]);fields[i]=field("Enter amount",false);if(i==3)fields[i].setText("8");}
    note("Enter confirmed active SIPs, excluding transfers. Use 0 for a new fund. Choose how to split future contributions in whole percentages adding to 100. Zero share pauses future payments. This does not sell units.");
    ArrayList<EditText[]> lines=new ArrayList<>();
    LinearLayout list=new LinearLayout(this);list.setOrientation(1);put(list);
    Runnable add=()->{
     LinearLayout before=page;page=list;
     EditText name=words("Fund or plan name",""),amount=field("Current monthly SIP ₹",false),share=field("Future share %",false);
     lines.add(new EditText[]{name,amount,share});page=before;
    };
    if(instructions().isEmpty())add.run();
    else{
      note("Prefilled from saved mandates or the latest statement. Confirm current amounts. Enter zero for inactive SIPs.");
      for(Map.Entry<String,Long> rec:instructions().entrySet()){
        add.run();EditText[] fieldsRow=lines.get(lines.size()-1);fieldsRow[0].setText(rec.getKey());fieldsRow[1].setText(""+rec.getValue());
      }
    }
    btn("+ Add another SIP",v->add.run());
    TextView output=new TextView(this);output.setTextSize(17);output.setTextColor(ink);output.setPadding(dp(14),dp(16),dp(14),dp(16));output.setBackground(bg(mint));
    btn("Calculate monthly changes",v->{
      try{
        double[] a=new double[5];
        for(int i=0;i<5;i++)a[i]=Book.amount(fields[i].getText().toString());
        if(a[2]!=Math.floor(a[2]))throw new IllegalArgumentException();
        int n=lines.size();String[] names=new String[n];long[] current=new long[n];int[] weights=new int[n];
        for(int i=0;i<n;i++){
          EditText[] line=lines.get(i);names[i]=line[0].getText().toString();
          double x=Book.amount(line[1].getText().toString());
          if(x!=Math.floor(x))throw new IllegalArgumentException();
          current[i]=(long)x;weights[i]=Integer.parseInt(line[2].getText().toString());
        }
        output.setText(Sip.plan(pulse,a[0],a[1],(int)a[2],a[3]/100,a[4],names,current,weights));
      }catch(Exception ex){output.setText("Check all fields. Use distinct names, whole rupees for SIPs, 1–60 years, a positive reserve and shares totalling 100%.");}
    });put(output);
    note("Scenario only • month-end payments, constant assumed returns before fees and taxes. Higher SIPs increase the amount invested, not the return rate. Check minimums, pending debits and risk before changing any mandate.");
    btn("Back to dashboard",v->review());
  }


  void planner(){
    screen("Can I afford this?");
    note("Scenario only • use monthly take-home and all bills, including EMIs and annual costs spread over 12 months. Enter cash and FDs outside imported holdings only.");
    String[] labels={"Monthly income","Spending budget","Essential part of spending","Accessible cash outside FDs","Fixed deposits","Outstanding debts","Planned monthly investments"};
    double[] old={pulse.salary,pulse.budget,pulse.need,pulse.cash,pulse.fd,pulse.loans,pulse.planned};
    EditText[] boxes=new EditText[7];
    for(int i=0;i<7;i++){note(labels[i]);boxes[i]=field("₹ • enter 0 if none",false);if(!pulse.set){double hint=i==0?pulse.ledger.salary:i==1?pulse.ledger.budget:i==4?pulse.ledger.fd:0;if(hint>0)boxes[i].setText(Pulse.plain(""+hint));}if(pulse.set)boxes[i].setText(java.math.BigDecimal.valueOf(old[i]).stripTrailingZeros().toPlainString());}
    btn("Calculate my outlook",v->{
      try{
       double[] a=new double[7];for(int i=0;i<7;i++)a[i]=Review.paise(boxes[i].getText().toString())/100.;
       if(a[2]<=0||a[2]>a[1])throw new IllegalArgumentException();
       pulse.salary=a[0];pulse.budget=a[1];pulse.need=a[2];pulse.cash=a[3];pulse.fd=a[4];pulse.loans=a[5];pulse.planned=a[6];pulse.set=true;
       rev.debt=boxes[5].getText().toString();rev.reserve=boxes[3].getText().toString();rev.essential=boxes[2].getText().toString();review();
      }catch(Exception ex){alert("Fill all fields. Essentials must be positive and within spending.");}
    });
    btn("Back",v->review());
  }
  String brief(){
    StringBuilder s=new StringBuilder("\n\n## Grove review\n"+pulse.sources()+"\n"+pulse.trend(rev)+"\n"+pulse.plan(book)+"\n"+pulse.history);
    pulse.groups(book).forEach((k,z)->s.append("\n\n"+Review.clean(k)+"\n"+pulse.signal(k,z,book.value)));
    return s.toString()+coachNotes();
  }
  void watch(){ dashboard(2); }
  void target(String k,double[] z){
    screen("Check my allocation");
    note(k);txt(pulse.signal(k,z,book.value),16,ink,white);
    note("Use only with a complete, freshly valued portfolio. Enter your chosen target share of imported investments, excluding cash and FDs. This tests one position at a time. A 2 percentage point band avoids reacting to small moves.");
    EditText e=field("Target weight %",false);
    if(pulse.targets.containsKey(k))e.setText(""+pulse.targets.get(k));TextView result=new TextView(this);result.setTextSize(17);result.setTextColor(ink);
    btn("Set target for session & compare",v->{
      try{double t=Book.amount(e.getText().toString());double sum=t;for(String key:pulse.targets.keySet())if(!key.equals(k))sum+=pulse.targets.get(key);if(sum>100.00001){alert("Assigned targets exceed 100%. Lower another target first.");return;}result.setText(pulse.compare(t,z[1],book.value));pulse.targets.put(k,t);}
      catch(Exception ex){result.setText("Use 0 to 100 and a positive total.");}
    });put(result);btn("Remove target",v->{pulse.targets.remove(k);watch();});btn("All investments",v->watch());
  }

  void export() {
    dialog().setTitle("Save unredacted text?").setMessage("Includes real holdings and amounts. Keep this file private. For AI use the reduced summary instead.").setPositiveButton("Save locally",(d,i)->fullExport()).setNegativeButton("Cancel",null).show();
  }
  void fullExport(){
    StringBuilder md =
        new StringBuilder(
            "# Grove • "
                + book.today
                + "\n\nValue "
                + cash(book.value)
                + "\n\n"
                + summary()
                + "\n\n## 10-year illustration\n\n"
                + plan(10)
                + "\n\n## Entries\n");
    for (Book.Lot r : book.rows)
      md.append("\n    ").append(row(r).replace("\n", "\n    ")).append("\n");
    if(!rev.stocks.isEmpty())md.append("\n\n## Groww detail (same positions)\n").append(rev.stocks);
    saveText(md.toString());
  }

  void saveText(String body) {
    boolean tracker=body.startsWith("Grove tracker 3");pending = body.getBytes(StandardCharsets.UTF_8);
    startActivityForResult(
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(tracker?"text/plain":"text/markdown")
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            .putExtra(Intent.EXTRA_TITLE, (tracker?"Grove-tracker-":"Grove-") + java.time.LocalDate.now() + (tracker?".txt":".md")),
        2);
  }

  void load(Uri u) throws Exception {
    if (!"content".equals(u.getScheme())) throw new IOException();
    try (InputStream in = getContentResolver().openInputStream(u);
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) != -1) {
        if (out.size() + n > 1000000) throw new IOException();
        out.write(b, 0, n);
      }
      byte[] bytes=out.toByteArray();
      if(bytes.length>1&&bytes[0]==80&&bytes[1]==75){
        pulse.read(bytes,book,rev);
      }else{
        if(out.toString("UTF-8").startsWith("Grove tracker 3")){pulse.restore(out.toString("UTF-8"),rev);return;}
        int count=book.rows.size();
        rev.load(book,out.toString("UTF-8"));
        if(book.rows.size()!=count){if(pulse.stock!=null||pulse.mf!=null||pulse.csv)throw new IOException();pulse.csv=true;}
      }
    }
  }

  void handleFile(int req,int code,Intent data){
    try {
      if (code != RESULT_OK || data == null) return;
      if(req>=10&&req<=12){toolResult(req,data);return;}
      if (req == 2) {
        if (pending == null) {
          alert("Session expired. Please export again.");
          return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
          out.write(pending);
        }
        alert("Report saved");
      } else if (req == 1) {
        startReview();
        ClipData group = data.getClipData();
        if (group == null) load(data.getData());
        else {
          if (group.getItemCount() > 8) throw new IOException();
          for (int i = 0; i < group.getItemCount(); i++) load(group.getItemAt(i).getUri());
        }
        if(allowed()&&rev.entries.isEmpty())scanInbox();
        else{if(!rev.entries.isEmpty())smsInfo="File transactions only. Automatic SMS totals skipped to avoid duplicates";review();}
        if(book.value>0&&getSystemService(android.app.job.JobScheduler.class).getPendingJob(Bell.id)!=null)
          for(Map.Entry<String,double[]> x:pulse.groups(book).entrySet())if(pulse.flagged(x.getKey(),x.getValue()[1],book.value)){Bell.post(this,true);break;}
      }
    } catch (Exception e) {
      home();
      if(req>=10){screen("Check the file");note("Unsupported or ambiguous rows. Check file type, columns, dates, name matches, distinct ISINs and percentages. No totals from this import were used.");btn("Back",v->home());return;}
      alert(
          req == 1
              ? "Check dates, totals and duplicates. One MF workbook plus stock P&L or one holdings CSV. Up to 8 files, 1 MB each,"
                    + " 1,500 rows total."
              : "Could not save report.");
    } finally {
      if (pending != null) Arrays.fill(pending, (byte) 0);
      pending = null;
    }
  }
}
