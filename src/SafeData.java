package in.grove.privatefolio;
import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;

final class SafeData {
 static final int LIMIT=16000000;
 static final String[] names={"decision_inputs","cycle_book","merchants","corrections"};
 final Map<String,Map<String,Object>> groups=new TreeMap<>();
 byte[] positions=new byte[0];
 SafeData(){for(String k:names)groups.put(k,new TreeMap<>());}
 static byte[] read(InputStream in)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  byte[] b=new byte[8192];int n;
  while((n=in.read(b))!=-1){if(out.size()+n>LIMIT)throw new IOException();out.write(b,0,n);}
  return out.toByteArray();
 }
 byte[] pack()throws IOException{
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  DataOutputStream out=new DataOutputStream(buf);
  out.writeInt(0x47525638);out.writeInt(positions.length);out.write(positions);
  for(String g:names){
   Map<String,Object> map=groups.get(g);out.writeInt(map.size());
   for(Map.Entry<String,Object> x:map.entrySet()){
    out.writeUTF(x.getKey());Object v=x.getValue();
    if(v instanceof String){out.writeByte(1);out.writeUTF((String)v);}
    else if(v instanceof Long){out.writeByte(2);out.writeLong((Long)v);}
    else if(v instanceof Integer){out.writeByte(3);out.writeInt((Integer)v);}
    else if(v instanceof Boolean){out.writeByte(4);out.writeBoolean((Boolean)v);}
    else throw new IOException();
   }
  }
  if(buf.size()>LIMIT-128)throw new IOException();
  return buf.toByteArray();
 }
 static SafeData unpack(byte[] raw)throws IOException{
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
  if(in.readInt()!=0x47525638)throw new IOException();
  SafeData s=new SafeData();int n=in.readInt();if(n<0||n>in.available())throw new IOException();
  s.positions=new byte[n];in.readFully(s.positions);
  for(String name:names){
   n=in.readInt();if(n<0||n>100000)throw new IOException();
   Map<String,Object> map=s.groups.get(name);
   for(int i=0;i<n;i++){
    String k=in.readUTF();Object v;
    switch(in.readByte()){
     case 1:v=in.readUTF();break;case 2:v=in.readLong();break;
     case 3:v=in.readInt();break;case 4:v=in.readBoolean();break;
     default:throw new IOException();
    }
    if(map.put(k,v)!=null)throw new IOException();
   }
  }
  if(in.read()!=-1)throw new IOException();return s;
 }
 static byte[] seal(SecretKey key,byte[] data)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);
  byte[] iv=c.getIV();if(iv.length!=12)throw new IOException();
  c.updateAAD("Groove-v8".getBytes(StandardCharsets.UTF_8));
  ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(iv);out.write(c.doFinal(data));return out.toByteArray();
 }
 static byte[] open(SecretKey key,byte[] data)throws Exception{
  if(data.length<28||data.length>LIMIT)throw new IOException();
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,data,0,12));
  c.updateAAD("Groove-v8".getBytes(StandardCharsets.UTF_8));return c.doFinal(data,12,data.length-12);
 }
 static SecretKey derive(char[] pass,byte[] salt)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(pass,salt,600000,256);
  try{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");}
  finally{spec.clearPassword();Arrays.fill(pass,'\0');}
 }
 byte[] backup(char[] pass)throws Exception{
  byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
  ByteArrayOutputStream out=new ByteArrayOutputStream();out.write(salt);out.write(seal(derive(pass,salt),pack()));return out.toByteArray();
 }
 static SafeData restore(byte[] data,char[] pass)throws Exception{
  if(data.length<44||data.length>LIMIT)throw new IOException();
  return unpack(open(derive(pass,Arrays.copyOf(data,16)),Arrays.copyOfRange(data,16,data.length)));
 }
 static String prompt(Review rev){
  StringBuilder out=new StringBuilder("# Financial habits | INR\nApproximate totals rounded to the nearest 1,000. M1 is the oldest available month in this window. Months without data are omitted. SMS coverage may be incomplete.\n\nMonth | Income | Net spending | Investments\n---|---:|---:|---:\n");
  Insights x=new Insights(rev);
  int n=0;
  for(int i=12;i>0;i--){
   Insights.Totals t=x.all.get(java.time.YearMonth.now().minusMonths(i));if(t==null)continue;
   out.append("M").append(++n);
   for(long v:new long[]{t.income,t.net(),t.investment})out.append(" | ").append(Math.round(v/100000.0)*1000L);
   out.append("\n");
  }
  if(n==0)return "";
  return out.append("\nExplain changes in spending and savings in plain language. Treat totals as estimates. Flag outliers and ask about one-offs. Do not infer missing income, debts, risk tolerance or suitable trades.").toString();
 }
}
