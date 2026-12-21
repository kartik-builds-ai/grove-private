package in.grove.privatefolio;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import java.time.*;
import java.time.format.*;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;
import javax.xml.parsers.*;

class Groww extends DefaultHandler {
 ArrayList<String> shared=new ArrayList<>();
 ArrayList<String[]> rows=new ArrayList<>();
 String[] row;String type;int col;boolean strings,reading;
 StringBuilder text=new StringBuilder();
 public void startElement(String u,String local,String n,Attributes a)throws SAXException{
  if(n.equals("row"))row=new String[11];
  if(n.equals("c")){
   type=a.getValue("t");String ref=a.getValue("r");
   col=ref.matches("[A-K][0-9]+")?ref.charAt(0)-65:-1;
  }
  if(n.equals("si")||n.equals("c"))text.setLength(0);
  if(n.equals("v")||n.equals("t"))reading=true;
 }
 public void characters(char[] c,int i,int l){if(reading)text.append(c,i,l);}
 public void endElement(String u,String local,String n){
  if(n.equals("v")||n.equals("t"))reading=false;
  if(n.equals("si"))shared.add(text.toString());
  if(n.equals("c")&&col>=0)row[col]="s".equals(type)?shared.get(Integer.parseInt(text.toString())):text.toString();
  if(n.equals("row"))rows.add(row);
 }
 static LocalDate date(String d){return LocalDate.parse(d,DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT));}
 static double amount(String a){double x=Double.parseDouble(a);if(!Double.isFinite(x)||Math.abs(x)>1e13)throw new IllegalArgumentException();return x;}
 static void same(double a,double b){if(!(Math.abs(a-b)<.02))throw new IllegalArgumentException();}
 static Map<String,byte[]> parts(byte[] file)throws Exception{
  Map<String,byte[]> parts=new HashMap<>();
  try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(file))){
   int count=0,total=0;
   for(ZipEntry z;(z=in.getNextEntry())!=null;){
    if(++count>100)throw new IOException();
    ByteArrayOutputStream data=new ByteArrayOutputStream();
    byte[] buf=new byte[8192];int n;
    while((n=in.read(buf))!=-1){total+=n;if(total>6000000)throw new IOException();data.write(buf,0,n);}
    if(parts.put(z.getName(),data.toByteArray())!=null)throw new IOException();
   }
  }
  return parts;
 }
 static Groww sheet(Map<String,byte[]> parts,int i)throws Exception{
  Groww parser=new Groww();
  for(String key:new String[]{"xl/sharedStrings.xml","xl/worksheets/sheet"+i+".xml"}){
   if(!parts.containsKey(key)&&key.contains("shared"))continue;
   String xml=new String(parts.get(key),"UTF-8");
   if(xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY")||xml.indexOf(0)>=0)throw new IOException();
   SAXParserFactory.newInstance().newSAXParser().parse(new InputSource(new StringReader(xml)),parser);
  }
  return parser;
 }
 static String parse(byte[] file,Book b)throws Exception{
  Groww parser=sheet(parts(file),1);
  double realised=Double.NaN,open=Double.NaN,fees=Double.NaN,rs=0,os=0;
  int mode=0,sales=0,held=0;LocalDate asof=null;String period="";
  Performance perf=new Performance();StringBuilder details=new StringBuilder();
  for(String[] r:parser.rows){
    String a=r[0];if(a==null||a.isEmpty())continue;
    if(a.startsWith("P&L Statement for stocks from ")){period=a.substring(a.indexOf("from ")+5).trim();asof=date(a.substring(a.length()-10));continue;}
    if("Realised P&L".equals(a)){realised=amount(r[1]);continue;}
    if("Unrealised P&L".equals(a)){open=amount(r[1]);continue;}
    if("Total".equals(a)&&mode==0){fees=amount(r[1]);continue;}
    if("Realised trades".equals(a)||"Unrealised trades".equals(a)){mode=0;continue;}
    if("Stock name".equals(a)&&"Buy date".equals(r[3])&&"Buy value".equals(r[5])){
      mode="Closing value".equals(r[8])?2:"Sell value".equals(r[8])?1:0;continue;
    }
    if(mode==0||r[1]==null||r[2]==null)continue;
    LocalDate buy=date(r[3]),end=date(r[6]);
    if(end.isAfter(asof)||buy.isAfter(end))throw new IOException();
    double cost=amount(r[5]),value=amount(r[8]),profit=amount(r[9]);
    same(value-cost,profit);perf.record(a,r[1],buy,end,cost,value,mode==2);
    if(mode==2){
      if(!end.equals(asof))throw new IOException();
      b.add(a,r[5],r[8],"",buy.toString());b.rows.get(b.rows.size()-1).units=amount(r[2]);held++;os+=profit;
    }else{rs+=profit;sales++;}
    details.append((mode==2?"Open":"Sold")+" | "+Review.clean(a)+" | "+r[2]+" | "+buy+" | "+r[5]+" | "+end+" | "+r[8]+" | "+r[9]+"\n");
  }
  same(rs,realised);same(os,open);
  if(asof==null||asof.isAfter(LocalDate.now())||!Double.isFinite(fees)||sales+held==0)throw new IOException();
  b.today=asof;
  return "Groww stocks • "+period+"\n"+held+" open lots • "+sales+" sales\nRealised ₹"+Review.num(rs)+" • Unrealised ₹"+Review.num(os)+"\nReported charges ₹"+Review.num(fees)+" • before tax. SIPs unknown. "+perf.summary(fees)+"\n\nStatus | Stock | Units | Bought | Cost | Sold or valued | Value | P&L\n---|---|---:|---|---:|---|---:|---:\n"+details;
 }
}
