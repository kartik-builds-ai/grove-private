package in.grove.privatefolio;
import java.util.*;
import java.time.*;
public class PrivacyTest{
 public static void main(String[] args)throws Exception{
  SafeData s=new SafeData();
  s.groups.get("cycle_book").put("example",true);
  s.groups.get("decision_inputs").put("fund_example",1111L);
  s.groups.get("merchants").put("demo","test");
  s.groups.get("cycle_book").put("day",12);
  s.positions=new byte[]{1,2,3};
  String phrase="example only for automated testing";
  byte[] b=s.backup(phrase.toCharArray());
  assert !Arrays.equals(s.pack(),b);
  assert Arrays.equals(s.pack(),SafeData.restore(b,phrase.toCharArray()).pack());
  try{SafeData.restore(b,"different test passphrase".toCharArray());throw new AssertionError();}catch(javax.crypto.AEADBadTagException ok){}
  b[b.length-1]^=1;
  try{SafeData.restore(b,phrase.toCharArray());throw new AssertionError();}catch(javax.crypto.AEADBadTagException ok){}
  Review r=new Review();r.question="PRIVATE EXAMPLE";r.add(LocalDate.now().minusMonths(1).toString(),"Expense","Food","7543");
  String text=SafeData.prompt(r);assert text.contains("8000")&&!text.contains("PRIVATE")&&!text.contains("7543");
  System.out.println("Backup round trip, rejected invalid backup and aggregate export passed");
 }
}
