package in.grove.privatefolio;
import android.content.Context;
import android.util.AtomicFile;
import android.security.keystore.*;
import java.util.*;
import java.io.*;
import java.security.KeyStore;
import javax.crypto.*;

final class Vault {
 final AtomicFile file;
 final SecretKey key;
 SafeData data;
 static final String alias="groove.local.8";
 Vault(Context ctx)throws Exception{
  File dir=ctx.getNoBackupFilesDir();
  file=new AtomicFile(new File(dir,"vault8"));
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias(alias)){
   if(file.getBaseFile().exists())throw new IOException();
   KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
   gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
     .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
   gen.generateKey();
  }
  key=(SecretKey)ks.getKey(alias,null);
  AtomicFile old=new AtomicFile(new File(dir,"positions5"));
  if(file.getBaseFile().exists()||new File(dir,"vault8.bak").exists()){
   data=SafeData.unpack(SafeData.open(key,file.readFully()));validate(data);
  }else{
   SafeData first=new SafeData();
   if(old.getBaseFile().exists()||new File(dir,"positions5.bak").exists())first.positions=old.readFully();
   for(String k:SafeData.names)first.groups.get(k).putAll(ctx.getSharedPreferences(k,0).getAll());
   validate(first);save(first);
  }
  if(!Arrays.equals(data.pack(),SafeData.open(key,file.readFully())))throw new IOException();
  old.delete();
  for(String k:SafeData.names)if(!ctx.deleteSharedPreferences(k)&&!ctx.getSharedPreferences(k,0).getAll().isEmpty())throw new IOException();
 }
 static void validate(SafeData s)throws Exception{
  if(s.positions.length>0){Pulse p=new Pulse();p.ledger.load(new ByteArrayInputStream(s.positions),new Book(),p);}
  Map<String,Object> m=s.groups.get("decision_inputs");
  if(m.containsKey("date"))java.time.LocalDate.parse((String)m.get("date"));
  if(m.containsKey("budget"))Book.amount((String)m.get("budget"));
  for(String k:m.keySet())if(k.startsWith("fund_")&&(!(m.get(k) instanceof Long)||(Long)m.get(k)<0))throw new IOException();
 }
 synchronized void save(SafeData next)throws Exception{
  byte[] raw=next.pack(),encoded=SafeData.seal(key,raw);
  if(!Arrays.equals(raw,SafeData.open(key,encoded)))throw new IOException();
  FileOutputStream out=file.startWrite();
  try{out.write(encoded);out.getFD().sync();file.finishWrite(out);}
  catch(Exception ex){file.failWrite(out);throw ex;}
  if(!Arrays.equals(encoded,file.readFully()))throw new IOException();
  data=next;
 }
 synchronized void positions(byte[] b)throws Exception{
  SafeData next=SafeData.unpack(data.pack());next.positions=b;validate(next);save(next);
 }
 Group group(String name){return new Group(name);}
 final class Group{
  final String name;
  Group(String n){name=n;}
  Map<String,Object> getAll(){return new TreeMap<>(data.groups.get(name));}
  boolean contains(String k){return data.groups.get(name).containsKey(k);}
  String getString(String k,String d){return (String)data.groups.get(name).getOrDefault(k,d);}
  boolean getBoolean(String k,boolean d){return (Boolean)data.groups.get(name).getOrDefault(k,d);}
  int getInt(String k,int d){return (Integer)data.groups.get(name).getOrDefault(k,d);}
  Editor edit(){return new Editor(name);}
 }
 final class Editor{
  final String name;Map<String,Object> values;
  Editor(String n){name=n;values=group(n).getAll();}
  Editor putString(String k,String v){values.put(k,v);return this;}
  Editor putLong(String k,long v){values.put(k,v);return this;}
  Editor putInt(String k,int v){values.put(k,v);return this;}
  Editor putBoolean(String k,boolean v){values.put(k,v);return this;}
  Editor clear(){values.clear();return this;}
  Editor remove(String k){values.remove(k);return this;}
  boolean commit(){
   synchronized(Vault.this){
    try{SafeData next=SafeData.unpack(data.pack());next.groups.put(name,values);save(next);return true;}
    catch(Exception ex){return false;}
   }
  }
  void apply(){if(!commit())throw new IllegalStateException("Local storage unavailable");}
 }
}
