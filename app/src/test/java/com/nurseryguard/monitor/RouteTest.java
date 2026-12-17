package com.nurseryguard.monitor;
import org.junit.Test;import static org.junit.Assert.*;import java.util.Arrays;
public class RouteTest{
 @Test public void discoveryProofBindsKeyChallengeAndDirection()throws Exception{byte[] key=new byte[32],nonce=new byte[16],other=new byte[32];other[0]=1;assertArrayEquals(RouteEngine.packet(key,nonce,true),RouteEngine.packet(key,nonce,true));assertFalse(Arrays.equals(RouteEngine.packet(key,nonce,true),RouteEngine.packet(key,nonce,false)));assertFalse(Arrays.equals(RouteEngine.packet(key,nonce,true),RouteEngine.packet(other,nonce,true)));nonce[0]=1;assertFalse(Arrays.equals(RouteEngine.packet(key,nonce,true),RouteEngine.packet(key,new byte[16],true)));}
 @Test public void sirenIsNonSilentAndClippingSafe(){short[] wave=Siren.waveform();assertEquals(66150,wave.length);int peak=0;for(short x:wave)peak=Math.max(peak,Math.abs((int)x));assertTrue(peak>20000&&peak<32767);}
}