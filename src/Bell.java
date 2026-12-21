package in.grove.privatefolio;
import android.app.*;
import android.app.job.*;
import android.content.*;
public class Bell extends JobService {
 static int id=301;
 static boolean allowed(Context c){return c.getSystemService(NotificationManager.class).areNotificationsEnabled();}
 static void post(Context c,boolean check){
  if(!allowed(c))return;
  NotificationManager m=c.getSystemService(NotificationManager.class);
  NotificationChannel ch=new NotificationChannel("review","Private reviews",NotificationManager.IMPORTANCE_DEFAULT);
  ch.enableVibration(true);ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);m.createNotificationChannel(ch);
  PendingIntent p=PendingIntent.getActivity(c,0,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
  m.notify(check?302:id,new Notification.Builder(c,"review").setSmallIcon(android.R.drawable.ic_popup_reminder)
    .setContentTitle(check?"Groove • review flag":"Groove • daily check")
    .setContentText(check?"Review the latest import in Groove.":reminder())
    .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(p).build());
 }
 static String reminder(){
  int day=java.time.LocalDate.now().getDayOfMonth();
  if(day>=25&&day<=28)return "Check SIP balances and mandates before month-end.";
  if(day<=3)return "Reconcile last month’s savings, SIPs and transfers.";
  if(day==15)return "Review target weights, fees and exit dates before trading.";
  return "Review upcoming payments and spending.";
 }
 public boolean onStartJob(JobParameters p){post(this,false);return false;}
 public boolean onStopJob(JobParameters p){return false;}
}
