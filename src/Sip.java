package in.grove.privatefolio;
import java.util.*;
class Sip {
 static String action(long old,long next){
  if(old==next)return "Keep "+Pulse.money(next);
  if(next==0)return "Pause "+Pulse.money(old)+" → ₹0";
  if(old==0)return "Start "+Pulse.money(next);
  return (next>old?"Increase":"Reduce")+" by "+Pulse.money(Math.abs(next-old))+" → "+Pulse.money(next);
 }
 static double required(double goal,double now,int years,double rate){
  double growth=Math.pow(1+rate,years);
  return Math.ceil(Math.max(0,goal-now*growth)/(rate==0?12*years:(growth-1)/Math.expm1(Math.log1p(rate)/12)));
 }
 static String plan(Pulse p,double goal,double now,int years,double rate,double reserve,String[] names,long[] current,int[] weights){
  if(!p.set||goal<=0||years<1||years>60||rate<0||rate>.2||reserve<=0||now<0)throw new IllegalArgumentException();
  long old=0;int sum=0,last=-1;
  Set<String> seen=new HashSet<>();
  for(int i=0;i<names.length;i++){
   if(names[i].trim().isEmpty()||!seen.add(names[i].trim().toLowerCase(Locale.ROOT))||weights[i]<0||weights[i]>100||current[i]<0)throw new IllegalArgumentException();
   sum+=weights[i];old+=current[i];if(weights[i]>0)last=i;
  }
  if(sum!=100)throw new IllegalArgumentException();
  long need=(long)required(goal,now,years,rate);
  long cap=(long)Math.floor(Math.max(0,Math.min(p.planned,p.salary-p.budget)));
  boolean low=p.cash<reserve;
  long amount=Math.min(need,low?Math.min(cap,old):cap);
  StringBuilder s=new StringBuilder("Monthly SIP • "+action(old,amount)+"\nCurrent "+Pulse.money(old)+"   Goal needs "+Pulse.money(need)+"\nBudget limit "+Pulse.money(cap)+"\nAt 8% you would need "+Pulse.money(required(goal,now,years,.08))+" / month.");
  if(low)s.append("\nCash below your reserve by "+Pulse.money(reserve-p.cash)+". No total increase. Rebuild cash first.");
  if(amount<need)s.append("\nMonthly gap "+Pulse.money(need-amount)+". Consider more time or a smaller goal.");
  if(need==0)s.append("\nCurrent assets already cover the modelled goal. Check a lower return before pausing.");
  if(low||p.loans>0)s.append("\nCheck reserve and debt costs before any switch or new SIP.");
  long assigned=0;int running=0;
  for(int i=0;i<names.length;i++){
   running+=weights[i];long n=(amount*running+50)/100-assigned;
   assigned+=n;
   if(n+current[i]>0)s.append("\n\n"+names[i]+"\n"+action(current[i],n)+" / month");
  }
  return s.toString();
 }
}
