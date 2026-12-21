package in.grove.privatefolio;
import java.time.*;
class AuditTest {
 public static void main(String[] args){
 Ledger l=new Ledger();Inbox in=new Inbox();LocalDate d=LocalDate.now();
 l.records.add(new Ledger.Paid("One",d,4999.75));
 l.records.add(new Ledger.Paid("Two",d,4999.75));
 String bank="VK-HDFCBK-S";
 in.accept(d,bank,"A/c debited NACH INR 10000 Ref 123456781234");
 in.accept(d,bank,"Paid INR 10000 via UPI Ref 123456781234");
 in.accept(d,bank,"₹210 debited from bank account UTR AA123456781");
 in.accept(d,bank,"₹210 debited from bank account UTR AA123456782");
 in.accept(d,bank,"₹210 debited from bank account");
 in.accept(d,bank,"Salary credited INR 64000 to account");
 in.accept(d,bank,"Credit card bill payment of ₹400 debited");
 in.accept(d,bank,"₹20 refunded on card");
 l.reconcile(in.items);Review r=new Review();r.entries.addAll(in.items);
 Review.Month m=new Series(r).data.get(YearMonth.from(d));
 assert l.grouped==2&&m.invest==1000000&&in.duplicate==2&&m.net()==40000&&m.saved()==6360000&&m.transfer==40000&&Ledger.math(r);
 Inbox second=new Inbox();second.accept(d,bank,"INR 5000 NACH debited from bank account");l.reconcile(second.items);assert l.matched==0;
 System.out.println("One-to-many SIP, ambiguous SIP, transfers, equal amounts, duplicate, refund and savings tests passed");
 }
}
