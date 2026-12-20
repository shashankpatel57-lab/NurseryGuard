package com.nurseryguard.monitor;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;
import java.util.concurrent.*;
public class CloudTransportTest {
 @Test public void encryptedDuplexCloudRoundTrip()throws Exception{
  assumeTrue("Live backend check runs only when requested","1".equals(System.getenv("NG_LIVE_CLOUD")));
  byte[] key=SecureLink.random(32);ExecutorService worker=Executors.newSingleThreadExecutor();
  Future<SecureLink> future=worker.submit(()->new SecureLink(CloudSocket.open(key,true,s->{}),key,true));
  SecureLink parent=null,baby=null;
  try{parent=new SecureLink(CloudSocket.open(key,false,s->{}),key,false);baby=future.get(15,TimeUnit.SECONDS);
   byte[] media=SecureLink.random(50000);baby.send(2,media);SecureLink.Packet video=parent.read();assertEquals(2,video.type);assertArrayEquals(media,video.data);
   parent.send(10,new byte[]{5});SecureLink.Packet config=baby.read();assertEquals(10,config.type);assertArrayEquals(new byte[]{5},config.data);
   baby.send(4,SecureLink.ascii("test alert"));assertEquals(4,parent.read().type);
  }finally{if(parent!=null)parent.close();if(baby!=null)baby.close();worker.shutdownNow();}
 }
}
