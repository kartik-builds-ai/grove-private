package in.grove.privatefolio;
import java.util.*;
import java.time.*;
class InsightsTest{
 public static void main(String[] args)throws Exception{
  Inbox i=new Inbox();
  i.custom.put("localshop","Local");
  for(String name:new String[]{"Swiggy Instamart","Zomato","Blinkit","Amazon","Groww","Swiggy","Amazon Pay","Local Shop"}){
   i.accept(LocalDate.now(),"VK-HDFCBK","Card spent Rs "+(i.items.size()+10)+" at "+name);
  }
  assert i.items.get(0).brand.equals("Instamart")&&i.items.get(4).type.equals("Investment")&&i.items.get(6).brand.equals("Amazon Pay")&&i.items.get(7).brand.equals("Local");
  Bank bank=new Bank();String file="Date,Narration,Chq./Ref.No.,Withdrawal Amt.,Deposit Amt.\n01/05/26,UPI-ZOMATO,abc1123456,400.00,\n01/05/26,UPI-ZOMATO,abc1123456,400.00,\n01/05/26,SALARY,def123456,,65000\n02/05/26,credit card bill,CCC123456,12500,\n03/05/26,REFUND ZOMATO,, ,100";
  bank.read(file.getBytes("UTF-8"),i.custom);Review rev=new Review();rev.add("2026-05-01","Expense","Food","400");bank.merge(rev);
  Insights.Totals m=new Insights(rev).all.get(YearMonth.of(2026,5));assert m.income==6500000&&m.net()==30000&&m.held==1&&bank.repeats==1&&bank.matched==1&&m.merchants.get("Zomato")==30000;
  String overlap=Market.overlap("Fund,ISIN,Weight,Date\nA,IN0000000001,20,2026-11-30\nB,IN0000000001,37,2026-11-30");
  assert overlap.contains("20.00% overlap");
  Book b=new Book();b.add("Example","500","550","","");b.rows.get(0).units=10;Pulse p=new Pulse();
  assert Market.quotes("Example,61,2026-12-01",b,p).contains("610 subtotal");
  assert Market.quotes("454;ISIN;ISIN;Example;62;01-Dec-2026",b,p).contains("620 subtotal");
  assert Market.sale(LocalDate.of(2025,1,1),LocalDate.of(2026,1,1),50000,60000,0,0).contains("2,000");
  assert Market.sale(LocalDate.of(2025,1,1),LocalDate.of(2026,1,2),50000,60000,0,0).contains("Long-term");
  System.out.println("Merchant, reconciliation, NAV, overlap and tax checks passed");
 }
}
