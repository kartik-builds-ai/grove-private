package in.grove.privatefolio;
import java.util.*;
import java.time.*;
class CycleTest {
 public static void main(String[] args) throws Exception {
  YearMonth m=YearMonth.of(2025,12);
  Map<String,Long> amounts=new HashMap<>();
  amounts.put("Example Index",3000L);
  amounts.put("Example Hybrid",1000L);
  Set<String> skipped=new HashSet<>();
  skipped.add(Cycle.key(m,"Example Index "));
  assert Cycle.due(amounts,m,skipped)==1000;
  skipped.add(Cycle.key(m,"Example Hybrid"));
  assert Cycle.due(amounts,m,skipped)==0;
  assert Cycle.due(amounts,m.plusMonths(1),skipped)==4000;
  Review r=new Review();
  for(int i=0;i<=6;i++)r.entries.add(new Review.Entry(m.minusMonths(i).atDay(1),"Expense","Food",400000));
  Review.Entry trip=new Review.Entry(m.atDay(2),"Expense","General",2200000);
  r.entries.add(trip);
  assert Coach.inspect(r,m,m.atDay(10),10000).flag;
  Coach.explain(trip,0);
  Coach.Spike spike=Coach.inspect(r,m,m.atDay(10),10000);
  assert spike.b.net==2600000 && spike.b.base()==400000;
  System.out.println("Month rollover and exceptional expenses passed");
 }
}
