package in.grove.privatefolio;
import java.time.LocalDate;
import java.util.*;
class Performance {
 final TreeMap<LocalDate,Double> flows=new TreeMap<>();
 final TreeMap<String,Double> mix=new TreeMap<>(), pnl=new TreeMap<>();
 double total;
 void record(String name,String isin,LocalDate buy,LocalDate end,double cost,double value,boolean held){
  flows.merge(buy,-cost,Double::sum);
  flows.merge(end,value,Double::sum);
  if(!held)return;
  String upper=name.toUpperCase(Locale.ROOT);
  String group=upper.contains("GOLDBONDS")||upper.contains("TATAGOLD")?"Gold":
    upper.contains("TATSILV")?"Silver":"Other securities";
  mix.merge(group,value,Double::sum);total+=value;
  pnl.merge(Review.clean(name),value-cost,Double::sum);
 }
 double balance(double rate){
  double v=0;
  for(Map.Entry<LocalDate,Double> f:flows.entrySet())
    v+=f.getValue()*Math.pow(1+rate,(flows.lastKey().toEpochDay()-f.getKey().toEpochDay())/365.);
  return v;
 }
 double irr(){
  if(flows.size()<2)return Double.NaN;
  double lo=-.999,hi=10;
  if(!(balance(lo)>0&&balance(hi)<0))return Double.NaN;
  for(int i=0;i<90;i++){
   double mid=(lo+hi)/2;
   if(balance(mid)>0)lo=mid;else hi=mid;
  }
  return Math.abs(balance(hi))<.01?hi*100:Double.NaN;
 }
 String summary(double fees){
  StringBuilder s=new StringBuilder("\nAll trades • gross ₹"+Review.num(balance(0))+" • less listed charges ₹"+Review.num(balance(0)-fees));
  double x=irr();
  s.append("\nEstimated trade XIRR ").append(Double.isFinite(x)?Review.num(x)+"%":"unavailable");
  if(flows.size()>1)s.append("\nAgainst 13% • ₹").append(Review.num(balance(.13))).append(" at last trade or valuation date (positive = ahead)");
  s.append("\nBuys are outflows. Sales and closing marks are inflows. Excludes charges from XIRR, dividends, interest, cash and tax. Mixed flows may have multiple roots. Not your total wealth return.");
  if(total>0){
   s.append("\n\nOpen holdings only • by reported name");
   for(String k:mix.keySet())s.append("\n"+k+"  "+Review.num(100*mix.get(k)/total)+"%  •  ₹"+Review.num(mix.get(k)));
   s.append("\nVerify metal labels and compare with all accounts before rebalancing.");
   s.append("\n\nOpen gains and losses");
   for(String k:pnl.keySet())s.append("\n"+k+"  "+(pnl.get(k)>0?"+":"")+"₹"+Review.num(pnl.get(k)));
  }
  return s.toString();
 }
}
