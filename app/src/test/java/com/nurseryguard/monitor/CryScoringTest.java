package com.nurseryguard.monitor;
import org.junit.Test;
import static org.junit.Assert.*;
public class CryScoringTest {
 @Test public void modelSlotInfantCry(){float[] scores=new float[521];scores[20]=.46f;assertEquals(.46f,CryScoring.score(scores),.0001);}
 @Test public void normalPlayIsNotCry(){float[] scores=new float[521];scores[14]=.9f;scores[4]=.7f;scores[20]=.02f;assertTrue(CryScoring.score(scores)<CryScoring.threshold(5));}
 @Test public void actualCryNotVetoed(){float[] scores=new float[521];scores[14]=.8f;scores[20]=.4f;assertEquals(.4f,CryScoring.score(scores),.0001);}
 @Test public void sensitivityChangesDecision(){float[] p=new float[521];p[20]=.09f;float score=CryScoring.score(p);assertTrue(new CryScoring.Decision().update(score,.003f,4,10000));assertFalse(new CryScoring.Decision().update(score,.003f,2,10000));}
 @Test public void silenceGatesAlert(){assertFalse(new CryScoring.Decision().update(.8f,0,5,10000));}
 @Test public void sustainedCryRetriggersButNotEveryFrame(){CryScoring.Decision d=new CryScoring.Decision();assertTrue(d.update(.6f,.03f,3,10000));assertFalse(d.update(.6f,.03f,3,10400));assertTrue(d.update(.6f,.03f,3,17000));}
 @Test public void conversionAndQuietGain(){short[] b=new short[]{16384,-16384,16384,-16384};float[] p=CryScoring.pcm(b);assertEquals(.5f,p[0],.0001);assertEquals(-.5f,p[1],.0001);assertEquals(5f,CryScoring.gain(.003f),.001f);assertEquals(1f,CryScoring.gain(.0f),.001f);}
}
