package in.grove.privatefolio;
import java.util.*;
class Check71{
 public static void main(String[] args)throws Exception{
  Bank b=new Bank();Review r=new Review();
  b.read("Date,Narration,Debit,Credit\n01/05/2026,A,400,\n01/05/2026,B,400,\n".getBytes("UTF-8"),Collections.emptyMap());
  r.add("2026-05-01","Expense","Food","400");b.merge(r);
  assert b.matched==0&&b.ambiguous==2&&r.entries.size()==2;
  String csv="Fund,ISIN,Weight,Date\nA,IN0000000001,100,2026-11-30\nB,IN0000000001,37,2026-11-30\nB,IN0000000002,63,2026-11-30";
  String result=Market.overlap(csv,Collections.singletonMap("A",1000L));
  assert result.contains("37.00% overlap")&&result.contains("Largest implied")&&result.contains("Highest reported");
  assert Market.overlap(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("examples/overlap.csv")),"UTF-8")).contains("35.00% overlap");
  System.out.println("Competing debits and weighted exposure passed");
 }
}
