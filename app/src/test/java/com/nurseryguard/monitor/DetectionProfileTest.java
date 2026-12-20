package com.nurseryguard.monitor;
import org.junit.Test;
import static org.junit.Assert.*;
public class DetectionProfileTest {
 @Test public void higherSensitivityMonotonic(){for(int i=1;i<5;i++){assertTrue(DetectionProfile.cry(i+1)<DetectionProfile.cry(i));assertTrue(DetectionProfile.sound(i+1)<DetectionProfile.sound(i));assertTrue(DetectionProfile.loud(i+1)<DetectionProfile.loud(i));assertTrue(DetectionProfile.soundFrames(i+1)<DetectionProfile.soundFrames(i));assertTrue(DetectionProfile.loudFrames(i+1)<DetectionProfile.loudFrames(i));}}
 static short[] wave(double rms){short[] b=new short[640];for(int i=0;i<b.length;i++)b[i]=(short)(32767*rms*Math.sqrt(2)*Math.sin(i*Math.PI/8));return b;}
 @Test public void softSoundHighNotLow(){SoundDetector high=new SoundDetector(),low=new SoundDetector();high.sensitivity=5;low.sensitivity=1;boolean hitH=false,hitL=false;for(int i=0;i<40;i++){hitH|=high.accept(wave(.022),640);hitL|=low.accept(wave(.022),640);}assertTrue(hitH);assertFalse(hitL);}
 @Test public void sustainedLoudAndRetrigger(){SoundDetector s=new SoundDetector();s.sensitivity=3;boolean hit=false;for(int i=0;i<45;i++){s.accept(wave(.12),640);hit|=s.loudHit;}assertTrue(hit);for(int i=0;i<30;i++)s.accept(wave(.001),640);hit=false;for(int i=0;i<45;i++){s.accept(wave(.12),640);hit|=s.loudHit;}assertTrue(hit);}
 @Test public void silenceDoesNotTrigger(){SoundDetector s=new SoundDetector();s.sensitivity=5;for(int i=0;i<100;i++){assertFalse(s.accept(wave(.002),640));assertFalse(s.loudHit);}}
}
