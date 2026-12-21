package in.grove.privatefolio;
import java.util.*;
import java.time.*;
import java.util.regex.*;
class Inbox {
 static Pattern rx(String x){return Pattern.compile(x,Pattern.CASE_INSENSITIVE);}
 static final Pattern skip=rx("\\b(otp|one[ -]?time|password|verification code|pin|cvv|failed|declined|pending|scheduled|unsuccessful|attempted|denied|rejected|cancelled|processing|initiated|due date|reminder|offer|eligible|win|apply now|will be|to be debited|due on|request to pay|collect request|auto.?pay reminder|mandate created|do not share this code)\\b"),
 amount=rx("(?:\\binr|\\brs\\.?|₹|\\brs/-)\\s*:?\\s*([0-9][0-9,]*(?:\\.\\d{1,2})?)(?![0-9,.][0-9]|[0-9])"),
 context=rx("\\b(bank|a/?c|acct|account|card|upi|imps|neft|rtgs|atm|vpa|nach|ecs|txn|salary|sip|mutual fund|wallet|pos|debit|credit)\\b"),
 balance=rx("(?:bal(?:ance)?|limit|outstanding|available|avbl|avl)\\s*(?:is|of|:|=|-|rs|inr|\\.)*\\s*$"),
 debit=rx("\\b(debited|spent|paid|withdrawn|sent|deducted|charged|transferred to|purchase of|payment made|used for|payment of)\\b"),
 credit=rx("\\b(credited|received|deposited|transferred from)\\b"),
 returned=rx("\\b(refunded|reversed|refund credited|reversal credited)\\b"),
 own=rx("\\b(self transfer|own account|own a/c|to self|credit card bill|card payment|cc payment|credit card payment|payment towards .*card)\\b"),
 sip=rx("\\b(sip|mutual fund|mf sip|bse star|bse limited|nse clearing|icc[l]|groww|kuvera|zerodha)\\b"),
 automated=rx("^(?:[a-z]{2}-)?[a-z][a-z0-9]{4,9}(?:-[a-z])?$"),
 reference=rx("\\b(?:upi (?:ref|reference)(?: no)?|utr|rrn|txn id|ref(?:erence)?(?: no)?|upi txn id)\\s*[.:#-]*\\s*([a-z0-9]{9,30})\\b");
 Map<String,String> custom=new TreeMap<>();
 ArrayList<Review.Entry> items=new ArrayList<>();
 Set<String> seen=new HashSet<>();
 int noAmount,possible,notices;
 int read,held,total,numeric,missed,duplicate,blocked;
 static Pattern mandate=rx("\\b(nach|ach|ecs|bse|nse|auto.?debit|autopay|mutual fund|sip|groww|mf utilities|indian clearing|mandate|achdr|nachdr|iccl|bseindia|mfcentral|cams|kfintech)\\b");
 static Pattern hint=rx("\\b(debit|credit|dr|cr|purchase|withdr[a-z]*|sent|transfer|paid|payment|txn|transaction|upi|salary|nach|investment|allot[a-z]*)\\b");
 static Pattern number=rx("^\\+?\\d{5,16}$");
 static Pattern reminder=rx("\\b(due by|pay now|payment due|upcoming|you can|cashback offer|to pay|shall be|will debit|mandate for|pre.?debit|approved mandate|not debited|not credited|reward points|minimum due|please pay|scheduled for|is due)\\b");
 Map<String,Set<String>> refs=new HashMap<>();

 LocalDate oldest;
 void accept(LocalDate day,String sender,String raw){
  read++;oldest=day;
  if(raw==null||raw.length()>4096||day.isAfter(LocalDate.now())||day.getYear()<1900)return;
  String t=raw.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
  if(skip.matcher(t).find()||reminder.matcher(t).find()){blocked++;return;}
  boolean out=debit.matcher(t).find(),in=credit.matcher(t).find(),refund=returned.matcher(t).find();
  if(!out&&!in&&!refund){
   if(hint.matcher(t).find()&&amount.matcher(t).find()){
     missed++;
     if(t.matches(".*\\b(debit|dr|cr|transfer|withdrawal|purchase|nach|salary|txn)\\b.*")&&context.matcher(t).find())possible++;else notices++;
   }
   return;
  }
  boolean known=sender!=null&&automated.matcher(sender.trim()).matches();
  if(!context.matcher(t).find()&&!known)return;
  Matcher m=amount.matcher(t);long a=0;boolean uncertain=false;
  while(m.find()){
   if(balance.matcher(t.substring(Math.max(0,m.start()-40),m.start())).find())continue;
   long v;try{v=Review.paise(m.group(1));}catch(Exception invalid){return;}
   if(a!=0&&v!=a)uncertain=true;else a=v;
  }
  if(a<=0){missed++;noAmount++;return;}
  String type="Review",cat="General";
  if(refund)type="Refund";
  else if(own.matcher(t).find())type="Transfer";
  else if(in&&t.contains("salary")){type="Income";cat="Salary";}
  else if(out&&sip.matcher(t).find()&&!in){type="Investment";cat=t.matches(".*(sip|mutual fund|bse star).*")?"SIP":"Equity";}
  else if(out&&mandate.matcher(t).find())type="Review";
  else if(out&&t.matches(".*(atm|cash withdrawal|cash withdrawn|wallet load|wallet top|fixed deposit|recurring deposit).*"))type="Review";
  else if(out&&!in){
   type="Expense";
   if(t.matches(".*(swiggy|zomato|restaurant|grocer|bigbasket|blinkit|zepto).*"))cat="Food";
   else if(t.matches(".*(uber|rapido|irctc|petrol|fuel|metro|fastag).*"))cat="Transport";
   else if(t.matches(".*(amazon|flipkart|myntra).*"))cat="Shopping";
   else if(t.matches(".*(electricity|airtel|recharge|broadband).*"))cat="Bills";
   else if(t.matches(".*(hospital|pharmacy|medical).*"))cat="Health";
  }
  Matcher id=reference.matcher(t);
  String key=day+"|"+a+"|"+type;
  boolean possibleMandate=out&&mandate.matcher(t).find()&&!in&&!refund&&!own.matcher(t).find();
  boolean dup=false;
  if(known&&!uncertain&&(possibleMandate||!type.equals("Review"))){
   String side=refund?"refund":out?"out":"in";
   String ref=id.find()?id.group(1):"";
   Set<String> prior=refs.computeIfAbsent(day+"|"+a+"|"+side,k->new HashSet<>());
   dup=(!ref.isEmpty()&&!seen.add("id|"+ref+"|"+a+"|"+side))||(!prior.isEmpty()&&(ref.isEmpty()||prior.contains("")));
   if(!dup)prior.add(ref);
  }
  if(t.matches(".*\\b(switch out|switch in|switched|switch request|stp switch|units allotted|units have been allotted|allotment of units|folio no|purchase confirmation|purchase request)\\b.*")&&!t.matches(".*\\b(a/c|account|bank account)\\b.*")){type="Review";possibleMandate=false;}
  if(dup)duplicate++;
  if(!known||uncertain||dup||(!context.matcher(t).find()&&!possibleMandate&&!refund))type="Review";
  if(type.equals("Review"))held++;
  Review.Entry e=new Review.Entry(day,type,cat,a);
  e.mandate=possibleMandate&&known;e.duplicate=dup;e.ambiguous=uncertain||!known;
  e.reason=dup?"Possible duplicate":uncertain?"Multiple amounts":!known?"Numeric sender":possibleMandate?"Check mandate":type.equals("Review")?"Check credit or transfer":"SMS estimate";
  Insights.tag(e,Insights.merchant(t,custom));items.add(e);
 }
}
