package in.grove.privatefolio;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
final class Discovery {
 static String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
 static class Fund {
  final String[] fields;final String name,key,code,query;
  Fund(String[] f){
   fields=f;name=f[1];code=f[0];key=Market.key(name);
   query=normalize(name+" "+f[3]+" "+f[4]+" "+f[2]+" "+code);
  }
  boolean history(){return fields.length==19;}
  String info(){return (fields[3]+" "+fields[4]).trim()+"  ·  "+code;}
  String value(int i){return fields[i].replace('~','\n');}
  double[] trend(){
    String[] s=fields[17].split(",");double[] a=new double[s.length];
    for(int i=0;i<s.length;i++)a[i]=Double.parseDouble(s[i]);return a;
  }
 }
 final List<Fund> all=new ArrayList<>();int detailed;
 Discovery(InputStream source)throws IOException{
  try(BufferedReader in=new BufferedReader(new InputStreamReader(source,StandardCharsets.UTF_8))){
   String row;while((row=in.readLine())!=null){
    String[] f=row.split("\t",-1);
    if(f.length!=7&&f.length!=19)throw new IOException("Bad catalogue");
    Fund fund=new Fund(f);all.add(fund);if(fund.history())detailed++;
   }
  }
  if(all.isEmpty())throw new IOException("Empty catalogue");
  all.sort(Comparator.comparing((Fund f)->!f.history()).thenComparing(f->f.name,String.CASE_INSENSITIVE_ORDER));
 }
 List<Fund> search(String s,int filter,Set<String> saved){
  List<Fund> list=new ArrayList<>();
  String[] parts=s.toLowerCase(Locale.ROOT).trim().split("[^a-z0-9]+");
  outer:for(Fund f:all){
   if(filter==1&&!f.history()||filter==2&&!saved.contains(f.key))continue;
   for(String part:parts)if(!f.query.contains(part))continue outer;
   list.add(f);
  }return list;
 }
 static long[] plan(long amount,long available,long monthly,boolean accept,long years){
  if(amount<0||available<0||monthly<=0||years<0||Math.max(amount,Math.max(monthly,available))>1000000000L)throw new IllegalArgumentException();
  long gap=Math.max(0,6*monthly-available);
  long equity=accept&&years>=10?Math.max(0,amount-gap):0;
  return new long[]{amount-equity,equity,Math.max(0,gap-amount)};
 }
 static double[] align(double[] a,int n){
   if(n<2||a.length<n||a[a.length-n]<=0)throw new IllegalArgumentException();
   double[] part=Arrays.copyOfRange(a,a.length-n,a.length);double base=part[0];
   for(int i=0;i<n;i++)part[i]=part[i]*100/base;
   return part;
 }
}
