package in.grove.privatefolio;
import java.time.*;
class SeriesTest {
 public static void main(String[] args){
  Review r=new Review();YearMonth end=YearMonth.now();
  String today=end.atDay(1).toString();
  r.add(today,"Expense","Food","170.50");
  r.add(today,"Transfer","General","15000");
  r.add(today,"Review","General","800");
  r.add(today,"Refund","General","20");
  r.add(end.minusMonths(5).atDay(1).toString(),"Expense","Food","400");
  Series s=new Series(r);double[] a=s.spent(end,6);
  assert a[5]==170.50&&a[0]==400&&Double.isNaN(a[1]);
  assert s.data.get(end).net()==15050;
  assert Series.inr(12345678.7).equals("₹1,23,45,679");
  Book b=new Book();b.add("Test","85000","92000","1000","");
  for(int n:new int[]{5,10,20})for(double rate:new double[]{.08,.13}){
   double[] y=Series.projection(b,1000,n,rate);assert y[0]==92000&&y[n]==b.project(rate,n);
  }
  System.out.println("Month gaps, exclusions, refunds, Indian grouping and projections passed");
 }
}
