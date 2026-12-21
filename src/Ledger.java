package in.grove.privatefolio;
import java.util.*;
import java.io.*;
import java.time.*;
class Ledger {
 static class Paid{
  String name;LocalDate day;double amount;
  Paid(String n,LocalDate d,double a){name=n;day=d;amount=a;}
 }
 List<Paid> records=new ArrayList<>();
 Set<String> funds=new HashSet<>();
 double fd,salary,budget;
 String fdDate="";
 boolean restored;
 void save(OutputStream stream,Book b,Pulse p)throws Exception{
  DataOutputStream o=new DataOutputStream(stream);
  o.writeUTF("Groove 6");o.writeUTF(p.mf==null?"":p.mf.toString());o.writeUTF(p.stock==null?"":p.stock.toString());
  o.writeDouble(fd);o.writeDouble(salary);o.writeDouble(budget);o.writeUTF(fdDate);
  o.writeInt(b.rows.size());
  for(Book.Lot l:b.rows){o.writeDouble(l.units);o.writeUTF(l.name);o.writeDouble(l.cost);o.writeDouble(l.value);o.writeUTF(l.date);o.writeBoolean(funds.contains(l.name));}
  o.writeInt(records.size());for(Paid x:records){o.writeUTF(x.name);o.writeUTF(x.day.toString());o.writeDouble(x.amount);}
  o.writeInt(p.months.size());for(String m:p.months.keySet()){o.writeUTF(m);for(double a:p.months.get(m))o.writeDouble(a);}
  o.writeDouble(b.value);o.flush();
 }
 static int size(DataInputStream s)throws Exception{int n=s.readInt();if(n<0||n>20000)throw new IOException();return n;}
 void load(InputStream stream,Book b,Pulse p)throws Exception{
  DataInputStream s=new DataInputStream(stream);
  String header=s.readUTF();boolean six=header.equals("Groove 6");if(!six&&!header.equals("Groove 5"))throw new IOException();
  String mf=s.readUTF(),stock=s.readUTF();
  if(!mf.isEmpty())p.mf=LocalDate.parse(mf);
  if(!stock.isEmpty())p.stock=LocalDate.parse(stock);
  fd=s.readDouble();salary=s.readDouble();budget=s.readDouble();fdDate=s.readUTF();
  for(int n=size(s);n>0;n--){
   double units=six?s.readDouble():0;String k=s.readUTF();double c=s.readDouble(),v=s.readDouble();String d=s.readUTF();
   b.add(k,Pulse.plain(""+c),Pulse.plain(""+v),"",d);b.rows.get(b.rows.size()-1).units=units;if(s.readBoolean())funds.add(k);
  }
  for(int n=size(s);n>0;n--)records.add(new Paid(s.readUTF().trim(),LocalDate.parse(s.readUTF()),s.readDouble()));
  for(int n=size(s);n>0;n--){
   String k=s.readUTF();double[] a=new double[5];for(int i=0;i<5;i++)a[i]=s.readDouble();
   p.months.put(k,a);p.history+="\n"+k+" • purchases "+Pulse.money(a[0])+" • redeemed "+Pulse.money(a[1])+"\nTransfers in "+Pulse.money(a[2])+" • out "+Pulse.money(a[3])+"\n";
  }
  Groww.same(s.readDouble(),b.value);if(s.read()!=-1)throw new IOException();restored=true;
 }
 List<Paid> recent(){
  Map<String,Paid> last=new TreeMap<>();
  LocalDate end=null;
  for(Paid x:records)if(end==null||end.isBefore(x.day))end=x.day;
  for(Paid x:records)if(YearMonth.from(x.day).equals(YearMonth.from(end))&&funds.contains(x.name))last.put(x.name,x);
  return new ArrayList<>(last.values());
 }
 int grouped,ambiguous,matched;
 Map<Paid,Review.Entry> matches=new HashMap<>();
 void reconcile(List<Review.Entry> entries){
  matches.clear();matched=0;grouped=0;ambiguous=0;
  Map<Review.Entry,List<Paid>> all=new HashMap<>();
  Map<Paid,Integer> counts=new HashMap<>();
  for(Review.Entry e:entries){
   if(!e.type.equals("Investment")&&!e.mandate)continue;
   if(e.duplicate||e.ambiguous)continue;
   for(Paid x:records)if(Math.abs(e.amount-Math.round(x.amount*100))<=100&&Math.abs(x.day.toEpochDay()-e.day.toEpochDay())<=4){
    all.computeIfAbsent(e,k->new ArrayList<>()).add(x);counts.put(x,counts.getOrDefault(x,0)+1);
   }
  }
  for(Review.Entry e:all.keySet()){
   List<Paid> xs=all.get(e);
   if(xs.size()==1&&counts.get(xs.get(0))==1){
    e.type="Investment";e.cat="SIP";e.reason="Likely SIP • "+xs.get(0).name;
    matches.put(xs.get(0),e);matched++;
   }
  }
  Map<LocalDate,List<Paid>> days=new TreeMap<>();
  for(Paid x:records)if(!matches.containsKey(x))days.computeIfAbsent(x.day,k->new ArrayList<>()).add(x);
  for(List<Paid> group:days.values()){
   if(group.size()<2)continue;
   long combined=0;for(Paid x:group)combined+=Math.round(x.amount*100);
   List<Review.Entry> candidates=new ArrayList<>();
   for(Review.Entry e:entries)if(!e.ambiguous&&!e.duplicate&&!matches.containsValue(e)&&!all.containsKey(e)&&(e.type.equals("Investment")||e.mandate)&&Math.abs(e.day.toEpochDay()-group.get(0).day.toEpochDay())<=4&&Math.abs(e.amount-combined)<=100*group.size())candidates.add(e);
   if(candidates.size()==1){
    Review.Entry e=candidates.get(0);e.type="Investment";e.cat="SIP";e.reason="Possible grouped payment for "+group.size()+" SIPs • check once";
    for(Paid x:group){matches.put(x,e);matched++;grouped++;}
   }
  }
  for(Review.Entry e:entries){
   if(matches.containsValue(e)||e.duplicate||e.ambiguous)continue;
   if(!e.type.equals("Investment")&&!e.type.equals("Expense")&&!e.mandate)continue;
   for(Paid x:records)if(!matches.containsKey(x)&&Math.abs(e.amount-Math.round(x.amount*100))<=100&&Math.abs(x.day.toEpochDay()-e.day.toEpochDay())<=4){
     ambiguous++;
     if(e.type.equals("Expense")&&e.cat.equals("General"))e.type="Review";
     e.reason="Possible SIP • date and amount only. Check statement.";break;
   }
  }
 }
 static boolean math(Review r){
  Series series=new Series(r);
  Map<YearMonth,long[]> sums=new HashMap<>();
  for(Review.Entry x:r.entries){
   long[] a=sums.computeIfAbsent(YearMonth.from(x.day),k->new long[3]);
   if(x.duplicate&&!x.type.equals("Review"))return false;
   if(x.type.equals("Income"))a[0]+=x.amount;
   if(x.type.equals("Expense"))a[1]+=x.amount;
   if(x.type.equals("Refund"))a[1]-=x.amount;
   if(x.type.equals("Investment"))a[2]+=x.amount;
  }
  for(YearMonth k:sums.keySet()){
   Review.Month m=series.data.get(k);long[] a=sums.get(k);
   if(m.net()!=a[1]||m.saved()!=a[0]-a[1]||m.invest!=a[2]||m.saved()-m.invest!=a[0]-a[1]-a[2])return false;
  }
  return true;
 }
}
