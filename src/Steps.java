package in.grove.privatefolio;
import java.util.*;
class Steps {
 static String shortName(String name){return name.replaceFirst("(?i)\\s*\\(\\s*form.*","").replaceAll("(?i)\\s*[- ]+\\s*direct( plan)?[ -]*(growth( option)?)?\\s*$","").trim();}
 static int kind(String name){
  String k=name.toLowerCase(Locale.ROOT);
  if(k.contains("next 50"))return 1;
  if(k.contains("nifty 50")&&k.contains("index")&&!k.contains("value")&&!k.contains("nifty 500"))return 2;
  if(k.contains("flexi"))return 3;
  if(k.contains("contra"))return 4;
  if(k.contains("medium term"))return 5;
  if(k.contains("balanced advantage"))return 6;
  return 0;
 }
 static String reason(String name){
  switch(kind(name)){
    case 1:return "Check any separate multi-asset STP. Pausing the SIP will not stop that transfer.";
    case 2:return "Broad large-company index. Losses remain possible.";
    case 3:return "Diversified active equity. Check overlap and the exit cost of each lot.";
    case 4:return "Contrarian equity can lag for years. Check overlap with value funds.";
    case 5:return "Interest rate and credit risk. Keep emergency money separate.";
    case 6:return "The equity share changes over time. Capital can fall.";
    default:return "Verify the exact plan, risk and mandate first.";
  }
 }
 static Map<String,Long> last(Ledger l){
  Map<String,Long> result=new LinkedHashMap<>();
  java.time.YearMonth end=null;
  for(Ledger.Paid x:l.records)if(end==null||java.time.YearMonth.from(x.day).isAfter(end))end=java.time.YearMonth.from(x.day);
  for(Ledger.Paid x:l.records)if(java.time.YearMonth.from(x.day).equals(end)&&l.funds.contains(x.name))
    result.merge(x.name,Math.round(x.amount),Long::sum);
  return result;
 }
 static long total(Map<String,Long> m){long out=0;for(long n:m.values())out=Math.addExact(out,n);return out;}
 static final String INDEX="New Nifty 50 index • Direct Growth";
 static Map<String,Long> plan(Map<String,Long> old,int mode,long cap){
  if(mode<0||mode>2||cap<0)throw new IllegalArgumentException();
  Map<String,Long> out=new LinkedHashMap<>();
  long current=total(old),allowed=Math.min(cap,current);long sofar=0,spent=0;String core=null;
  for(String k:old.keySet()){
   if(kind(k)==2)core=k;
   long n=old.get(k);if(n<0||n>100000000)throw new IllegalArgumentException();
   sofar+=n;long next=current==0?0:Math.round(allowed*((double)sofar/current));
   out.put(k,mode==1?0:next-spent);spent=next;
  }
  if(mode==2){
   long redirect=0;
   for(String k:old.keySet())if(kind(k)==1){long n=out.get(k);long reduce=(n+1)/2;redirect+=reduce;out.put(k,n-reduce);}
   if(redirect>0)out.merge(core==null?INDEX:core,redirect,Long::sum);
  }
  if(total(out)!=(mode==1?0:allowed))throw new IllegalArgumentException();
  return out;
 }
}
