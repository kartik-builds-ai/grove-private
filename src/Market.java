package in.grove.privatefolio;
import java.time.*;
import java.util.*;
class Market {
 static String key(String s){
  return s.toLowerCase(Locale.ROOT).split("\\(\\s*(?:former|earlier|erstwhile)")[0].replaceAll("\\b(plan|option|fund)\\b","").replaceAll("[^a-z0-9]","");
 }
 static String quotes(String body,Book b,Pulse p){
  Map<String,String> names=new HashMap<>();Map<String,Double> units=new TreeMap<>();Set<String> bad=new HashSet<>();
  for(Book.Lot l:b.rows){
   String k=key(l.name);if(names.containsKey(k)&&!names.get(k).equals(l.name))bad.add(k);
   names.put(k,l.name);units.merge(k,l.units,Double::sum);
  }
  Map<String,Double> nav=new HashMap<>();Map<String,LocalDate> days=new HashMap<>();
  for(String line:body.split("\\r?\\n")){
   if(line.trim().isEmpty())continue;
   List<String> a=line.contains(";")?Arrays.asList(line.split(";",-1)):Book.split(line);
   if(a.size()!=3&&a.size()!=6)continue;
   String k=key(a.get(a.size()==3?0:3));if(!names.containsKey(k))continue;
   double price=Book.amount(a.get(a.size()-2));LocalDate day=Bank.date(a.get(a.size()-1));
   LocalDate base=p.ledger.funds.contains(names.get(k))?p.mf:p.stock;
   if(price<=0||day.isAfter(LocalDate.now())||base!=null&&day.isBefore(base))continue;
   if(nav.containsKey(k))bad.add(k);else{nav.put(k,price);days.put(k,day);}
  }
  StringBuilder details=new StringBuilder();double total=0;int count=0;
  for(String k:units.keySet()){
   String name=names.get(k);
   if(!nav.containsKey(k)||bad.contains(k)||units.get(k)<=0){details.append("\nUnpriced • "+name+"\n");continue;}
   double value=nav.get(k)*units.get(k);total+=value;count++;
   details.append("\n"+name+"\n"+days.get(k)+" • "+Review.num(units.get(k))+" × ₹"+nav.get(k)+" = "+Series.inr(value)+"\n");
  }
  if(count==0)throw new IllegalArgumentException();
  return count+" of "+units.size()+" priced • "+Series.inr(total)+" subtotal\nAssumes units unchanged since each statement. Original statement balances preserved.\n"+details;
 }
 static String overlap(String s){return overlap(s,Collections.emptyMap());}
 static String overlap(String s,Map<String,Long> active){
  s=s.replace("\ufeff","");
  Map<String,Double> coverage=new HashMap<>();
  Map<String,Long> flows=new HashMap<>();
  Map<String,Double> exposure=new TreeMap<>();
  double highest=-1;String pair="";
  Map<String,Map<String,Double>> funds=new TreeMap<>();Set<String> dates=new HashSet<>();
  for(String line:s.split("\\r?\\n")){
   if(line.trim().isEmpty())continue;
   List<String> row=Book.split(line);
   if(row.get(0).equalsIgnoreCase("Fund"))continue;
   if(row.size()!=4)throw new IllegalArgumentException();
   String isin=row.get(1).toUpperCase(Locale.ROOT);
   if(!isin.matches("[A-Z]{2}[A-Z0-9]{9}[0-9]"))throw new IllegalArgumentException();
   String fund=row.get(0);dates.add(Bank.date(row.get(3)).toString());
   double v=Book.amount(row.get(2).replace("%",""));
   if(v>100||fund.isEmpty()||funds.computeIfAbsent(fund,k->new TreeMap<>()).put(isin,v)!=null)throw new IllegalArgumentException();
  }
  if(funds.size()<2||funds.size()>50||dates.size()!=1)throw new IllegalArgumentException();
  StringBuilder sb=new StringBuilder("Common weight • "+dates.iterator().next()+"\nSum of the smaller weight in each shared ISIN. Only listed securities included.\n");
  for(String f:funds.keySet()){
   double sum=0;for(double v:funds.get(f).values())sum+=v;
   if(sum>100.51||sum<=1)throw new IllegalArgumentException();
   coverage.put(f,sum);
     for(String name:active.keySet())if(f.equalsIgnoreCase(name)||f.equalsIgnoreCase(Steps.shortName(name))){
       if(flows.put(f,active.get(name))!=null)throw new IllegalArgumentException();
     }
     if(flows.containsKey(f))for(String id:funds.get(f).keySet())exposure.merge(id,flows.get(f)*funds.get(f).get(id)/100,Double::sum);
     sb.append("\n"+f+" • file covers "+Review.num(sum)+"%");
  }
  for(String a:funds.keySet())for(String b:funds.keySet())if(a.compareTo(b)<0){
   double match=0,largest=0;String top="";int n=0;
   for(String isin:funds.get(a).keySet())if(funds.get(b).containsKey(isin)){n++;double weight=Math.min(funds.get(a).get(isin),funds.get(b).get(isin));match+=weight;if(weight>largest){largest=weight;top=isin;}}
   sb.append("\n\n"+a+" / "+b+"\n"+Review.num(match)+"% overlap • "+n+" shared securities");
     if(largest>0)sb.append("\nLargest shared position "+top+" • "+Review.num(largest)+"%");
     if(Math.min(coverage.get(a),coverage.get(b))<95)sb.append("\nPartial coverage • missing holdings may raise overlap.");
     else if(match>highest){highest=match;pair=a+" / "+b;}

  }
  if(highest>0)sb.insert(0,"Highest reported overlap among pairs with ≥95% coverage • "+pair+" "+Review.num(highest)+"%\nReview their roles before adding money. Overlap alone is no reason to sell.\n\n");
   if(!active.isEmpty()){
    sb.append("\n\nMatched "+flows.size()+" disclosure names to your SIP list. Use exact fund names.");
    if(!exposure.isEmpty()){
      String id=Collections.max(exposure.entrySet(),Map.Entry.comparingByValue()).getKey();
      sb.append("\nLargest implied monthly allocation across matched funds • "+id+" "+Series.inr(exposure.get(id))+" at disclosed weights. Excludes other holdings.");
    }
   }
   return sb.toString();
 }
 static String sale(LocalDate buy,LocalDate day,double basis,double value,double used,double load){
  if(buy.isAfter(day)||buy.isBefore(LocalDate.of(2018,2,1))||day.isBefore(LocalDate.of(2024,7,23))||basis<=0||load>100)throw new IllegalArgumentException();
  LocalDate after=buy.plusYears(1).plusDays(1);boolean lt=!day.isBefore(after);
  double fee=value*load/100,net=value-fee,gain=net-basis,free=Math.max(0,125000-used),tax=Math.max(0,gain-(lt?free:0))*(lt?.125:.20);
  return (lt?"Long-term":"Short-term")+" scenario\nFirst day beyond 12 months • "+after+"\nExit cost "+Series.inr(fee)+"\nGain after load "+Series.inr(gain)+"\nEstimated base tax "+Series.inr(tax)+"\nProceeds after these costs "+Series.inr(net-tax)+"\nVerify actual FIFO lots, lock-in, scheme eligibility and tax-year rules. Excludes cess, surcharge, losses, other charges and exemptions.";
 }
}
