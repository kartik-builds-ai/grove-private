package in.grove.privatefolio;
import java.time.*;
class InboxTest {
 public static void main(String[] args){
  Inbox b=new Inbox();LocalDate d=LocalDate.now().minusYears(2);
  String[] msgs={"Rs.1,250.00 debited from A/c XX6789 via UPI to Zomato. Avl Bal Rs.8,000.00","Your salary of INR 82,500 credited to account","OTP 000000 for INR 4000 debited","UPI transaction failed Rs.123 paid","Rs.3000 will be debited SIP","Your A/c debited INR 7,500.00 SIP","INR 500 credited by UPI","₹200 refunded to card","Credit card payment of Rs 1234 debited from account","Rs 500 spent on card","Rs 500 spent on card","Balance INR 22000. Account debited Rs 200", "INR 80 paid via UPI Ref 12345678901","UPI Rs 80 debited Ref 12345678901","INR 3000 debited UPI; INR 40 charges"};
  for(String s:msgs)b.accept(d,"VM-NEWBNK-S",s);
  b.accept(d,"+910000000000","I paid INR 500");
  b.accept(d,"123456","INR 1200 spent on card");
  Review.Month m=new Review.Month();for(Review.Entry e:b.items)m.accept(e);
  assert b.read==17&&b.held==5:b.read+" "+b.held;
  assert m.income==8250000&&m.expense==203000&&m.refund==20000&&m.transfer==123400&&m.invest==750000:m.expense;
  System.out.println("17 inbox examples passed");
 }
}
