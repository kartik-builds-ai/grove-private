package in.grove.privatefolio;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.io.*;
class Pulse {
 Ledger ledger=new Ledger();
 LocalDate mf,stock;
 String annual="",history="";
 boolean csv;
 Map<String,double[]> months=new TreeMap<>(Collections.reverseOrder());
 Map<String,String> latest=new HashMap<>();
 Map<String,LocalDate> dates=new HashMap<>();
 double salary,budget,fd,cash,need,planned,loans;
 boolean set;
 static String money(double n){return String.format(Locale.US,"₹%,.0f",n);}
 static double val(String s){return Groww.amount(s.replace(",",""));}
 static String plain(String s){return java.math.BigDecimal.valueOf(val(s)).stripTrailingZeros().toPlainString();}
 static LocalDate date(String s){return LocalDate.parse(s.trim(),new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("dd-MMM-uuuu").toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT));}
 void read(byte[] file,Book b,Review rev)throws Exception{
  if(csv)throw new IOException();
  Map<String,byte[]> parts=Groww.parts(file);
  List<String[]> rows=Groww.sheet(parts,1).rows;
  boolean cas=false,g=false,stocks=false;
  for(String[] r:rows){
   if("Scheme Name".equals(r[0])){cas="Invested Value".equals(r[4]);g="Invested Value".equals(r[7]);}
   if(r[0]!=null&&r[0].startsWith("P&L Statement for stocks"))stocks=true;
  }
  if(stocks){
   if(stock!=null)throw new IOException();
   Book sb=new Book();rev.stocks=Groww.parse(file,sb);stock=sb.today;
   for(Book.Lot x:sb.rows){b.add(x.name,plain(""+x.cost),plain(""+x.value),"",x.date);b.rows.get(b.rows.size()-1).units=x.units;}
   if(mf==null)b.today=stock;
   return;
  }
  if(mf!=null||!(cas||g))throw new IOException();
  double total=Double.NaN,cost=Double.NaN,v=b.value,c=b.cost;
  boolean header=false,tot=false;
  for(String[] r:rows){
   String name=r[0];if(name==null||name.trim().isEmpty())continue;
   if(tot){cost=val(name);total=val(r[1]);if(g&&r[4]!=null&&r[4].matches("-?[0-9.]+%"))annual=r[4];tot=false;continue;}
   if("Total Investments".equals(name)){tot=true;continue;}
   if("To Date".equals(name))mf=date(r[1]);
   if(name.startsWith("HOLDINGS AS ON "))mf=LocalDate.parse(name.substring(15).trim());
   if("Scheme Name".equals(name)){header=true;continue;}
   if(!header)continue;
   String paid=r[cas?4:7],value=r[cas?5:8];
   if(val(value)==0&&val(paid)==0)continue;
   ledger.funds.add(name.trim());b.add(name,plain(paid),plain(value),"","");b.rows.get(b.rows.size()-1).units=val(r[cas?7:6]);
  }
  if(!(Math.abs(total-b.value+v)<=.05 && Math.abs(cost-b.cost+c)<=.05))throw new IOException();
  if(mf==null||mf.isAfter(LocalDate.now())||total<=0)throw new IOException();
  b.today=LocalDate.now();
  if(cas){
   boolean on=false;
   for(String[] r:Groww.sheet(parts,2).rows){
    if("Transaction Description".equals(r[1])){on=true;continue;}
    if(!on||r[0]==null||r[1]==null)continue;
    double a=val(r[5]);if(a==0)continue;
    LocalDate day=date(r[2]);String desc=r[1].toLowerCase(Locale.ROOT);
    boolean sw=desc.matches(".*(switch|shift|stp).*");
    int k=sw?(a>0?2:3):desc.matches(".*(purchase|instalment|sys\\. investment).*")&&a>0?0:desc.contains("redempt")&&a<0?1:4;
    if(k==0&&desc.matches(".*(sip|systematic|sys\\. investment|instalment).*"))ledger.records.add(new Ledger.Paid(r[0].trim(),day,a));
    months.computeIfAbsent(YearMonth.from(day).toString(),x->new double[5])[k]+=Math.abs(a);
    if(!dates.containsKey(r[0])||day.isAfter(dates.get(r[0]))){
     dates.put(r[0],day);latest.put(r[0],day+" • "+new String[]{"Purchase","Redemption","Transfer in","Transfer out","Other"}[k]+" "+money(Math.abs(a)));
    }
   }
   if(!on)throw new IOException();
   StringBuilder h=new StringBuilder("\nMF activity · statement period only\nPurchases and redemptions are separate from switches. Never add these again to bank cash flow.\n");
   for(String key:months.keySet()){
    double[] a=months.get(key);h.append("\n"+key+"   Bought "+money(a[0])+"   Redeemed "+money(a[1])+"\nMoved in "+money(a[2])+"   Out "+money(a[3])+(a[4]>0?"   Unclassified "+money(a[4]):"")+"\n");
   }history=h.toString();
  }
 }
 String sources(){return (mf==null?"":"Funds • "+mf+(annual.isEmpty()?"":"   Groww XIRR "+annual)+"\n")+(stock==null?"":"Stocks • "+stock+"\n")+(mf==null&&stock==null?"Manual / CSV • confirm dates":"Statement values only • refresh before acting");}
 String trend(Review rev){
  TreeMap<YearMonth,Review.Month> map=new TreeMap<>();
  for(Review.Entry e:rev.entries)map.computeIfAbsent(YearMonth.from(e.day),k->new Review.Month()).accept(e);
  if(map.isEmpty())return "No spending data yet • Add income and bills or review SMS.";
  YearMonth key=map.lastKey();Review.Month m=map.get(key);
  String s=key+(key.equals(YearMonth.now())?" so far":" recorded")+"\nSpent "+money(m.net()/100.)+"   Invested "+money(m.invest/100.)+"\n";
  if(m.held>0)s+=m.held+" excluded • provisional figures\n";if(m.income==0)return s+"No confirmed income this month. Check credits.";
  s+="After investing "+money((m.saved()-m.invest)/100.)+"\n";
  if(m.saved()<0)s+="Watch • expenses exceed income.";
  else if(m.saved()<m.invest)s+="Watch • investment outflow exceeds savings.";
  else if(set&&m.net()>budget*100)s+="Watch • over your monthly budget.";
  else s+="Positive or balanced cash flow on entered items.";
  YearMonth end=key.equals(YearMonth.now())?key.minusMonths(1):key;
  Review.Month p=map.get(end),q=map.get(end.minusMonths(1));
  if(p!=null&&q!=null&&p.income>0&&q.income>0&&p.held+q.held==0){
   long delta=p.saved()-q.saved();
   s+="\n"+end+" vs prior month • savings "+(delta==0?"unchanged":(delta>0?"↑ up ":"↓ down ")+money(Math.abs(delta)/100.))+". Confirm both months are complete.";
  }else s+="\nNeed two consecutive completed months to compare.";
  return s;
 }
 String plan(Book b){
  if(!set)return "Set your budget to check monthly headroom and reserves.";
  double spare=salary-budget-planned,assets=fd+cash+b.value,loss=.35*b.value;
  return "Scenario • "+money(assets-loans)+" net after entered debts\nIncome "+money(salary)+"   Budget "+money(budget)+"\nPlanned "+money(planned)+"   Left "+money(spare)+" / month\n"+
   (spare<0?"Shortfall • review commitments first.":"Allow for annual bills before investing more.")+
   "\nCash alone covers "+Review.num(cash/need)+" months of essentials. FDs excluded from cash cover.\n"+
   "Stress test • if all imported holdings fell 35% together and cash and FDs stayed flat, loss "+money(loss)+(assets>0?" ("+Review.num(100*loss/assets)+"% of entered assets)":"")+". Larger losses are possible.\n"+
   (assets>0?"13% goal • "+money(.13*assets)+" growth in one year before taxes, excluding deposits.":"")+
   "\n10 years on invested holdings + planned month-end contributions\n8% scenario "+money(b.value*Math.pow(1.08,10)+planned*b.factor(.08,10))+"    13% scenario "+money(b.value*Math.pow(1.13,10)+planned*b.factor(.13,10))+"\nIllustrations only • excludes cash and FDs from projections.";
 }
 Map<String,double[]> groups(Book b){
  Map<String,double[]> map=new TreeMap<>();
  for(Book.Lot x:b.rows){double[] z=map.computeIfAbsent(x.name,k->new double[2]);z[0]+=x.cost;z[1]+=x.value;}
  return map;
 }
 String signal(String name,double[] z,double total){
  String k=name.toLowerCase(Locale.ROOT);double w=total>0?100*z[1]/total:0;
  String s=money(z[1])+"   "+Review.num(w)+"% of imported holdings\n"+(z[1]>=z[0]?"↑ Gain ":"↓ Loss ")+money(Math.abs(z[1]-z[0]))+" since purchase • "+Review.num(100*(z[1]/z[0]-1))+"%";
  if(latest.containsKey(name))s+="\nLast activity • "+latest.get(name);
  if(k.contains("elss"))s+="\nHold locked units • check each purchase’s unlock date.";
  else if(k.contains("idcw"))s+="\nReview payout choice before adding. Check tax and exit costs before switching.";
  else if(k.contains("next 50"))s+="\nCheck SIP plus automatic transfers before buying more.";
  else if(k.contains("medium term"))s+="\nReview issuer and interest-rate risk. Value can fall.";
  else if(k.matches(".*(technology|small cap|contra|value 50).*"))s+="\nReview concentration and overlap before adding.";
  else s+="\nHold for review • check goal and risk before trading.";
  if(targets.containsKey(name)&&total>0)s+="\nTarget "+targets.get(name)+"% • "+compare(targets.get(name),z[1],total);
  if(w>=20)s+="\nWatch • at least one fifth of imported value. Check diversification.";
  return s;
 }

 Map<String,Double> targets=new TreeMap<>();
 boolean loaded;
 String tracker(Review rev){
  StringBuilder s=new StringBuilder("Grove tracker 3\n");
  if(set)s.append("Plan,"+salary+","+budget+","+need+","+cash+","+fd+","+loans+","+planned+"\n");
  targets.forEach((k,v)->s.append("Weight,"+v+","+Base64.getEncoder().encodeToString(k.getBytes(java.nio.charset.StandardCharsets.UTF_8))+"\n"));
  for(Review.Entry e:rev.entries)s.append("Entry,"+e.day+","+e.type+","+e.cat+","+java.math.BigDecimal.valueOf(e.amount,2)+"\n");
  return s.toString();
 }
 void restore(String body,Review rev){
  if(loaded)throw new IllegalArgumentException();loaded=true;
  for(String line:body.split("\\r?\\n")){
   String[] a=line.split(",");
   switch(a[0]){
    case "Grove tracker 3":break;
    case "Plan":
     double[] x=new double[7];
     for(int i=0;i<7;i++){x[i]=Groww.amount(a[i+1]);if(x[i]<0)throw new IllegalArgumentException();}
     salary=x[0];budget=x[1];need=x[2];cash=x[3];fd=x[4];loans=x[5];planned=x[6];
     if(need<=0||need>budget)throw new IllegalArgumentException();
     rev.debt=plain(a[6]);rev.essential=plain(a[3]);rev.reserve=plain(a[4]);set=true;break;
    case "Weight":
     String name=new String(Base64.getDecoder().decode(a[2]),java.nio.charset.StandardCharsets.UTF_8);
     double t=Groww.amount(a[1]);if(name.length()>150||t<0||t>100)throw new IllegalArgumentException();
     targets.put(name,t);break;
    case "Entry":rev.add(a[1],a[2],a[3],a[4]);break;
    default:throw new IllegalArgumentException();
   }
  }
 }
 boolean flagged(String name,double v,double total){
  return total>0&&(targets.containsKey(name)?Math.abs(100*v/total-targets.get(name))>2||(targets.get(name)==0&&v>0):v>=total*.2||name.toLowerCase(Locale.ROOT).contains("idcw"));
 }

 String compare(double t,double value,double total){
  if(t<0||t>100||total<=0)throw new IllegalArgumentException();
  double gap=total*t/100-value;
  if(Math.abs(gap)<=total*.02&&!(t==0&&value>0))return "Hold • within your band. Review when goals change.";
  if(gap<0)return "Reduce review • "+money(-gap)+" above target at current total. Consider directing new contributions elsewhere before selling. Check lock-in, tax and fees.";
  return "Buy review • "+money(gap)+" below target at current total. Only use available surplus after bills and emergency needs. Recheck weights after adding cash.";
 }
}
