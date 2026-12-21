package in.grove.privatefolio;
import java.time.*;
class PulseTest {
 public static void main(String[] args){
  Pulse p=new Pulse();Review r=new Review();
  p.restore("Grove tracker 3\nPlan,100,50,20,30,40,0,60\n",r);
  p.targets.put("Example",25.);
  for(int i=1;i<=2;i++){
   String d=YearMonth.now().minusMonths(i).atDay(1).toString();
   r.add(d,"Income","Salary","100");r.add(d,"Expense","Food",""+(10*i));r.add(d,"Investment","SIP","20");
  }
  Pulse q=new Pulse();Review u=new Review();q.restore(p.tracker(r),u);
  assert q.trend(u).contains("↑ up")&&u.entries.size()==6;
  assert q.plan(new Book()).contains("Shortfall");
  assert q.signal("Example",new double[]{10,10},100).contains("Buy review");
  assert q.flagged("Example",10,100)&&!q.flagged("Example",24,100);
  assert q.compare(25,26,100).startsWith("Hold")&&q.compare(25,30,100).startsWith("Reduce");
  assert Review.sms(LocalDate.now(),"Your OTP 456789 amount debited INR 800")==null;
  System.out.println("Tracker, SMS exclusion, cash trend and target checks passed");
 }
}
