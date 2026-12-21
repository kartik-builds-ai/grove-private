package in.grove.privatefolio;
import java.time.*;
import java.util.*;
import java.util.regex.*;
class Insights {
 static final String[] brands={"Swiggy","Zomato","Blinkit","Instamart","Amazon","Groww","Amazon Pay"};
 static String merchant(String raw,Map<String,String> custom){
  String s=raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
  if(s.contains("instamart"))return brands[3];
  if(s.contains("swiggy")||s.contains("bundltechnolog"))return brands[0];
  if(s.contains("zomato"))return brands[1];
  if(s.contains("blinkit")||s.contains("grofers")||s.contains("blinkcommerce"))return brands[2];
  if(s.contains("amazonpay")||s.contains("amznpy"))return brands[6];
  if(s.contains("amazon")||s.contains("amzn"))return brands[4];
  if(s.contains("groww")||s.contains("nextbilliontech"))return brands[5];
  for(String key:custom.keySet())if(s.contains(key))return custom.get(key);
  return "";
 }
 static void tag(Review.Entry e,String name){
  e.brand=name;
  if(e.type.equals("Expense")){
   switch(name){
    case "Swiggy":e.cat="Food";break;
    case "Zomato":e.cat="Food";break;
    case "Blinkit":case "Instamart":e.cat="Groceries";break;
    case "Amazon":e.cat="Shopping";break;
    case "Amazon Pay":e.cat="General";break;
    case "Groww":e.type="Investment";e.cat="Equity";break;
   }
  }
  if(name.equals("Groww")&&e.type.equals("Refund")){e.type="Review";e.reason="Verify broker refund";}
 }
 static class Totals{
  Map<String,Long> merchants=new TreeMap<>();
  long large,payments;long income,expense,refund,investment,unclear,unknown,largest;
  int held,expenses;
  long net(){return expense-refund;} long base(){return net()-large-payments;}
  void add(Review.Entry e){
   boolean spend=e.type.equals("Expense"),back=e.type.equals("Refund");
   if(spend){if(Coach.aside(e))large+=e.amount;expense+=e.amount;expenses++;largest=Math.max(largest,e.amount);if(e.cat.equals("General"))unknown+=e.amount;}
   if(back)refund+=e.amount;
   if(e.type.equals("Income"))income+=e.amount;
   if(e.type.equals("Investment"))investment+=e.amount;
   if(e.type.equals("Review")){held++;unclear+=e.amount;}
   if(!e.brand.isEmpty()&&(spend||back||e.type.equals("Investment")))merchants.merge(e.brand,back?-e.amount:e.amount,Long::sum);
  }
 }
 TreeMap<YearMonth,Totals> all=new TreeMap<>();
 Insights(Review r){for(Review.Entry e:r.entries)all.computeIfAbsent(YearMonth.from(e.day),k->new Totals()).add(e);}
 long typical(int n,boolean median,boolean base){
  long[] v=new long[n];long sum=0;
  for(int i=0;i<n;i++){
   Totals t=all.get(YearMonth.now().minusMonths(i+1));if(t==null||t.expenses==0||t.net()<0)return -1;
   v[i]=base?t.base():t.net();sum+=v[i];
  }
  if(!median)return sum/n;
  Arrays.sort(v);return (v[(n-1)/2]+v[n/2])/2;
 }
 String summary(){
  StringBuilder s=new StringBuilder();
  for(int i=12;i>=0;i--){
   YearMonth k=YearMonth.now().minusMonths(i);Totals t=all.get(k);if(t==null)continue;
   s.append("Flow "+k+" "+t.expense/100+" "+t.refund/100+" "+t.investment/100+" "+t.income/100+" "+t.held+" "+t.unknown/100+" "+t.largest/100+" "+t.expenses);
   for(String b:brands)s.append(" "+t.merchants.getOrDefault(b,0L)/100);
   s.append(" "+t.large/100+" "+t.base()/100+" "+Review.num(t.net()/100.)+" "+Review.num(t.base()/100.)+"\n");
  }
  return s.toString();
 }
}
