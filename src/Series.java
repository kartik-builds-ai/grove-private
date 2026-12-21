package in.grove.privatefolio;
import java.time.*;
import java.util.*;
class Series {
 final TreeMap<YearMonth,Review.Month> data=new TreeMap<>();
 Series(Review r){
  for(Review.Entry e:r.entries)data.computeIfAbsent(YearMonth.from(e.day),k->new Review.Month()).accept(e);
 }
 double[] spent(YearMonth end,int n){
  double[] out=new double[n];
  for(int i=0;i<n;i++){
   Review.Month m=data.get(end.minusMonths(n-i-1));
   out[i]=m==null?Double.NaN:m.expense/100.;
  }
  return out;
 }
 static double[] projection(Book b,double sip,int years,double rate){
  double[] out=new double[years+1];out[0]=b.value;
  for(int i=1;i<=years;i++)out[i]=b.value*Math.pow(1+rate,i)+sip*b.factor(rate,i);
  return out;
 }
 static String inr(double n){
  if(!Double.isFinite(n))return "—";
  String raw=Long.toString(Math.round(Math.abs(n)));
  for(int i=raw.length()-3;i>0;i-=2)raw=raw.substring(0,i)+","+raw.substring(i);
  return (n<0?"−":"")+"₹"+raw;
 }
}
