package in.grove.privatefolio;
import java.io.*;import java.util.*;
class DiscoveryTest {
 public static void main(String[] args)throws Exception{
  assert Arrays.equals(Discovery.plan(4000,90000,10000,false,12),new long[]{4000,0,0});
  assert Arrays.equals(Discovery.plan(4000,58000,10000,true,12),new long[]{2000,2000,0});
  assert Arrays.equals(Discovery.plan(4000,30000,10000,true,15),new long[]{4000,0,26000});
  assert Discovery.plan(4000,80000,10000,true,9)[1]==0;
  assert Discovery.align(new double[]{80,100,110},2)[1]==110;
  Discovery d=new Discovery(new FileInputStream("assets/discover.tsv"));
  assert d.detailed>1;
  for(Discovery.Fund f:d.all)if(f.history()){
    assert f.trend().length>=3;
    assert d.search(f.code,1,Collections.emptySet()).contains(f);
    assert d.search(f.name,2,Collections.singleton(f.key)).contains(f);
  }
  System.out.println("Checked "+d.all.size()+" catalogue entries, "+d.detailed+" histories and allocation safeguards");
 }
}
