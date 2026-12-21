package in.grove.privatefolio;
import java.util.*;
import java.time.*;
class Coach {
 static final String[] reasons={"Travel","Electronics","Health","Celebration","Annual bill","Other one-off","Regular expense","Own transfer","Fund switch","New investment","Duplicate"};
 static boolean special(Review.Entry e){return e.event.length()>0&&Arrays.asList(reasons).indexOf(e.event)>=0&&Arrays.asList(reasons).indexOf(e.event)<6;}
 static boolean aside(Review.Entry e){
   return e.type.equals("Expense")&&(special(e)||(e.event.isEmpty()&&(e.brand.equals("Amazon Pay")||e.cat.equals("General")&&e.amount>=1000000L)));
 }
 static void explain(Review.Entry e,int i){
   if(i<0||i>=reasons.length)throw new IllegalArgumentException();
   e.event=reasons[i];e.reason=e.event;e.ambiguous=true;e.mandate=false;
   e.type=i<=6?"Expense":i==9?"Investment":i==10?"Review":"Transfer";
   if(i==9)e.cat="Equity";
 }
 static long median(List<Long> list){
   Collections.sort(list);int n=list.size();return n==0?0:(list.get((n-1)/2)+list.get(n/2))/2;
 }
 static class Bucket{
   long net,known,unresolved;int held,paid;
   Map<String,Long> category=new TreeMap<>();
   List<Review.Entry> events=new ArrayList<>();
   void add(Review.Entry e){
     if(e.type.equals("Review"))held++;
     if(e.type.equals("Refund"))net-=e.amount;
     if(!e.type.equals("Expense"))return;
     paid++;net+=e.amount;events.add(e);
     if(special(e))known+=e.amount;
     else if(aside(e))unresolved+=e.amount;
     if(!aside(e))category.merge(e.brand.isEmpty()?e.cat:e.brand,e.amount,Long::sum);
   }
   long base(){return net-known-unresolved;}
 }
 static class Spike{
   YearMonth month;Bucket b;long typical,spread,diff,limit,catChange;String driver="";int samples;boolean flag,partial;
   List<Review.Entry> focus=new ArrayList<>();
   String explanation(){
    String text=month+" • "+Series.inr(b.net/100.)+" recorded"+(partial?" so far":"")+
       (samples>=3?" vs "+Series.inr(typical/100.)+" usual ("+samples+" comparable periods)":" • limited history")+
       "\nConfirmed one-offs "+Series.inr(b.known/100.)+" • unresolved large / wallet payments "+Series.inr(b.unresolved/100.)+
       "\nAdjusted routine estimate "+Series.inr(b.base()/100.);
    if(!driver.isEmpty())text+="\nLargest routine increase • "+driver+" +"+Series.inr(catChange/100.);
    return text;
   }
 }
 static Spike inspect(Review rev,YearMonth month,LocalDate today,double budget){
  Spike s=new Spike();s.month=month;s.partial=month.equals(YearMonth.from(today));
  Map<YearMonth,Bucket> map=new HashMap<>();
  for(Review.Entry e:rev.entries){
    YearMonth k=YearMonth.from(e.day);
    if(k.isAfter(month)||k.isBefore(month.minusMonths(6))||s.partial&&e.day.getDayOfMonth()>today.getDayOfMonth())continue;
    map.computeIfAbsent(k,z->new Bucket()).add(e);
  }
  s.b=map.getOrDefault(month,new Bucket());
  List<Long> vals=new ArrayList<>();List<Bucket> past=new ArrayList<>();
  for(int i=1;i<=6;i++){
    Bucket x=map.get(month.minusMonths(i));if(x==null||x.paid==0||x.base()<=0)continue;
    vals.add(x.base());past.add(x);
  }
  s.samples=vals.size();s.typical=median(vals);List<Long> dev=new ArrayList<>();
  for(long x:vals)dev.add(Math.abs(x-s.typical));
  s.spread=median(dev);s.diff=s.b.net-s.typical;
  s.limit=Math.max(200000L,Math.max(s.typical/4,3*s.spread));
  if(s.samples>=3)for(String category:s.b.category.keySet()){
    List<Long> v=new ArrayList<>();for(Bucket x:past)v.add(x.category.getOrDefault(category,0L));
    long d=s.b.category.get(category)-median(v);
    if(d>Math.max(99999,s.catChange)){s.catChange=d;s.driver=category;}
  }
  s.flag=s.b.paid>0&&(s.samples>=3&&s.diff>s.limit||budget>0&&s.b.net>budget*110||s.b.unresolved>=1000000||s.b.known>0);
  s.b.events.sort((a,b)->Long.compare(b.amount,a.amount));
  for(Review.Entry e:s.b.events)if(e.event.isEmpty()&&(e.amount>=100000||aside(e)))s.focus.add(e);
  return s;
 }
}
