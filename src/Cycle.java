package in.grove.privatefolio;
import java.util.*;
import java.time.*;
class Cycle{
 static String key(YearMonth m,String name){return "skip|"+m+"|"+name.trim();}
 static long due(Map<String,Long> plan,YearMonth m,Set<String> done){
  long sum=0;for(String k:plan.keySet())if(!done.contains(key(m,k)))sum+=plan.get(k);return sum;
 }
 static String title(String k){
  return Steps.shortName(k).replaceFirst("(?i)\\s*[- ]+\\(? *(regular|direct|growth|idcw)\\b.*","").replaceAll("\\s+"," ").trim();
 }
 static boolean held(String name,Collection<String> names){
  for(String k:names)if(Market.key(title(k)).equals(Market.key(name)))return true;
  return false;
 }
 static String risk(String k){
  String n=k.toLowerCase(Locale.ROOT);
  if(n.contains("elss"))return "Check tax need and each instalment’s lock-in before making changes.";
  if(n.contains("technology")||n.contains("commodit")||n.contains("intelligence"))return "Narrow theme. Check concentration before adding more exposure.";
  if(n.contains("small cap")||n.contains("mid cap")||n.contains("next 50"))return "Large price swings are possible. Keep near-term savings separate.";
  if(n.contains("short term")||n.contains("medium term")||n.contains("liquid"))return "Credit and interest-rate risks remain. This is not a guaranteed deposit.";
  if(n.contains("us equity"))return "Overseas equity and currency risks. Check existing foreign exposure.";
  if(n.contains("hybrid")||n.contains("multi asset")||n.contains("balanced"))return "Mixed assets can lose value. Check the underlying equity allocation.";
  if(n.contains("value")||n.contains("contra"))return "Style-specific investment. Check whether another fund already serves this role.";
  return "Broad equity can fall. Check overlap and time horizon before adding money.";
 }
}
