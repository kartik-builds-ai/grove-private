package in.grove.privatefolio;
class SipTest {
 public static void main(String[] a){
 Pulse p=new Pulse();p.set=true;p.salary=90000;p.budget=40000;p.planned=20000;p.cash=50000;
 assert Sip.required(120000,0,1,0)==10000;
 assert Sip.required(100000,100000,1,.08)==0;
 assert Sip.action(100,100).startsWith("Keep");
 String t=Sip.plan(p,360000,0,1,0,1000,new String[]{"A","B","C","D"},new long[]{1000,5000,0,6000},new int[]{50,0,25,25});
 assert t.contains("Increase by ₹9,000")&&t.contains("Pause")&&t.contains("Start ₹5,000")&&t.contains("Reduce by ₹1,000")&&t.contains("gap ₹10,000"):t;
 assert Sip.plan(p,360000,0,1,0,60000,new String[]{"A"},new long[]{5000},new int[]{100}).contains("Keep ₹5,000");
 System.out.println("SIP checks passed");
 }
}
