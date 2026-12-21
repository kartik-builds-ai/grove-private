package in.grove.privatefolio;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.io.*;
class Bank {
 final List<Review.Entry> rows=new ArrayList<>();
 Set<String> refs=new HashSet<>();
 int repeats,matched,ambiguous,files,unlinked;
 LocalDate first,last;
 static LocalDate date(String s){
  s=s.trim().split(" ")[0];
  if(s.matches("[0-9]{5}(\\.0+)?"))return LocalDate.of(1899,12,30).plusDays((int)Double.parseDouble(s));
  for(String f:new String[]{"uuuu-MM-dd","d/M/uuuu","d-M-uuuu","d/M/uu","d-M-uu","d-MMM-uuuu","d-MMM-uu"})
   try{return LocalDate.parse(s,new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(f).toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT));}catch(Exception ignore){}
  throw new IllegalArgumentException("Date");
 }
 static String get(List<String> a,int i){return i<0||i>=a.size()||a.get(i)==null?"":a.get(i).trim();}
 static long cash(String s){
  s=s.replaceAll("(?i)INR|Rs\\.?|[₹,\\s]","");if(s.isEmpty()||s.equals("-"))return 0;
  return new java.math.BigDecimal(s).movePointRight(2).setScale(0,java.math.RoundingMode.HALF_UP).longValueExact();
 }
 void read(byte[] bytes,Map<String,String> custom)throws Exception{
  List<List<String>> grid=new ArrayList<>();
  if(bytes.length>2&&bytes[0]==80&&bytes[1]==75){
    for(String[] a:Groww.sheet(Groww.parts(bytes),1).rows)grid.add(Arrays.asList(a));
  }else for(String line:new String(bytes,"UTF-8").replace("\ufeff","").split("\\r?\\n"))grid.add(Book.split(line));
  int day=-1,desc=-1,dr=-1,cr=-1,amt=-1,dir=-1,ref=-1,prior=rows.size();
  for(List<String> raw:grid){
   List<String> h=new ArrayList<>();for(String field:raw)h.add(field==null?"":field);
   if(day<0){
    int d=Book.col(h,"date|transactiondate|txndate|trandate|postingdate");
    if(d<0)continue;
    desc=Book.col(h,"narration|description|transactiondetails|particulars|transactiondescription|details|merchant|remarks");
    dr=Book.col(h,"withdrawalamt|withdrawalamount|withdrawals?|debit|debitamount|debitinr|withdrawalamountinr|debitamt|dr|debitamountrs|withdrawalamtinr");
    cr=Book.col(h,"depositamt|depositamount|deposits?|credit|creditamount|creditinr|creditamt|cr|creditamountrs|depositamtinr");
    amt=Book.col(h,"amount|transactionamount|amountinr|amountrs");
    dir=Book.col(h,"drcr|crdr|type|debitcredit|creditdebit|transactiontype");
    ref=Book.col(h,"chqrefno|referenceno|transactionid|refno|utr|referencenumber");
    if(desc>=0&&((dr>=0&&cr>=0)||(amt>=0&&dir>=0)))day=d;
    continue;
   }
   String cell=get(h,day);
   if(cell.isEmpty()||cell.startsWith("*")||cell.toLowerCase(Locale.ROOT).matches(".*(balance|opening|closing|statement summary|total|date).*"))continue;
   if(!cell.matches(".*[0-9].*"))continue;
   LocalDate when=date(cell);
   if(when.isAfter(LocalDate.now())||when.getYear()<1990)throw new IOException();
   long debit=cash(get(h,dr)),credit=cash(get(h,cr));
   if(dr<0||cr<0){
    String t=get(h,dir).toLowerCase(Locale.ROOT);long v=Math.abs(cash(get(h,amt)));
    if(t.matches("dr|debit|d"))debit=v;else if(t.matches("cr|credit|c"))credit=v;else throw new IOException();
   }
   if(debit==0&&credit==0)continue;
   if(debit<0||credit<0||Math.min(debit,credit)!=0||Math.max(debit,credit)>1000000000000L)throw new IOException();
   String s=get(h,desc).toLowerCase(Locale.ROOT),id=get(h,ref);long a=Math.max(debit,credit);
   String key=when+"|"+debit+"|"+credit+"|"+(id.length()>6&&!id.matches("0+")?id:s);
   boolean repeated=!refs.add(key);
   String brand=Insights.merchant(s,custom);
   String type=debit>0?"Expense":"Review",cat="General";
   if(s.matches(".*(credit card bill|credit card payment|cc payment|ccbill|credit card autopay|autopay cc|cc autopay|own account|self transfer|payment received towards credit card).*"))type="Transfer";
   else if(credit>0){
    if(s.matches(".*(refund|reversal|reversed|revert|chargeback).*"))type="Refund";
    else if(s.contains("salary")||s.contains("payroll")){type="Income";cat="Salary";}
   }else if(Inbox.sip.matcher(s).find()){type="Investment";cat="SIP";}
   else if(Inbox.mandate.matcher(s).find()||s.matches(".*(atm|cash withdrawal|fixed deposit|fd book|netbanking transfer|neft|rtgs|imps).*"))type="Review";
   Review.Entry e=new Review.Entry(when,repeated?"Review":type,cat,a);
   e.mandate=debit>0&&Inbox.mandate.matcher(s).find()&&!type.equals("Transfer");
   e.duplicate=repeated;e.reason=repeated?"Repeated bank row • verify":"Bank statement";
   if(repeated)repeats++;Insights.tag(e,brand);rows.add(e);
   if(first==null||when.isBefore(first))first=when;if(last==null||when.isAfter(last))last=when;
  }
  if(rows.size()==prior)throw new IOException();files++;
 }
 void merge(Review rev){
  matched=ambiguous=unlinked=0;
  Map<Review.Entry,Integer> demand=new IdentityHashMap<>();
  Map<Review.Entry,List<Review.Entry>> options=new IdentityHashMap<>();
  Map<Long,List<Review.Entry>> pool=new HashMap<>();
  for(Review.Entry x:rev.entries)if(!x.duplicate&&!x.ambiguous)pool.computeIfAbsent(x.amount,k->new ArrayList<>()).add(x);
  for(Review.Entry e:rows){
   if(e.duplicate)continue;
   List<Review.Entry> candidates=new ArrayList<>();
   for(Review.Entry x:pool.getOrDefault(e.amount,Collections.emptyList())){
    if(Math.abs(e.day.toEpochDay()-x.day.toEpochDay())>2)continue;
    if(!e.brand.isEmpty()&&!x.brand.isEmpty()&&!x.brand.equals(e.brand))continue;
    if(!(e.type.equals(x.type)||e.type.equals("Expense")&&(x.type.equals("Transfer")||x.type.equals("Investment"))||e.mandate&&x.type.equals("Investment")))continue;
    candidates.add(x);demand.merge(x,1,Integer::sum);
   }
   options.put(e,candidates);
  }
  for(Review.Entry e:rows){
   if(e.duplicate)continue;
   List<Review.Entry> candidates=options.get(e);
   if(candidates.size()==1&&demand.get(candidates.get(0))>1){ambiguous++;continue;}
   if(candidates.size()!=1){if(candidates.size()>1)ambiguous++;else unlinked++;continue;}
   Review.Entry x=candidates.get(0);matched++;
   if(e.brand.isEmpty())e.brand=x.brand;
   if(e.cat.equals("General"))e.cat=x.cat;
   if(!e.type.equals(x.type)){e.type="Review";e.reason="Bank / SMS category differs";}
  }
  rev.entries.clear();rev.entries.addAll(rows);
 }
}
