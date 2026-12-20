package com.nurseryguard.monitor;

/** Decision support for the pinned 521-class YAMNet model. Not a medical classifier. */
final class CryScoring {
 static final int SAMPLES=15600,CLASSES=521;
 static float threshold(int sensitivity){return new float[]{.28f,.19f,.115f,.075f,.045f}[DetectionProfile.clamp(sensitivity)-1];}
 static float score(float[] p){
  if(p.length!=CLASSES)throw new IllegalArgumentException("Unexpected model output");
  // 19 crying/sobbing, 20 infant cry, 21 whimper, 22 wail/moan.
  float s=Math.max(p[20],Math.max(.82f*p[19],Math.max(.70f*p[21],.66f*p[22])));
  // Prefer actual cry scores over play labels; never veto a strong infant prediction.
  float play=Math.max(p[14],Math.max(p[4],p[15]));
  if(play>.30f&&play>s*3f&&p[20]<.12f)s*=.65f;
  return Math.max(0,Math.min(1,s));
 }
 static float rms(float[] b){double e=0;for(float v:b)e+=v*v;return (float)Math.sqrt(e/b.length);}
 static float[] pcm(short[] b){float[] out=new float[b.length];double dc=0;for(short v:b)dc+=v/32768.0;dc/=b.length;for(int i=0;i<b.length;i++)out[i]=(float)(b[i]/32768.0-dc);return out;}
 static float gain(float rms){return rms>=.0012f&&rms<.035f?Math.min(5f,.035f/rms):1f;}
 static float[] boosted(float[] b,float gain){float[] o=new float[b.length];for(int i=0;i<b.length;i++)o[i]=Math.max(-1f,Math.min(1f,b[i]*gain));return o;}
 static final class Decision {
  private int count=0;private long lastHit=-100000;private int lastSensitivity=-1;
  boolean update(float score,float rms,int sensitivity,long now){
   int n=DetectionProfile.clamp(sensitivity);if(lastSensitivity!=n){count=0;lastSensitivity=n;}
   if(rms<.0012f){count=0;return false;}
   float t=threshold(n);
   if(score>=t)count=Math.min(4,count+1);else count=Math.max(0,count-1);
   boolean hit=score>=Math.max(.30f,t*1.65f)||count>=(n>=4?1:2);
   if(hit&&now-lastHit>=6500){lastHit=now;count=0;return true;}return false;
  }
  void reset(){count=0;}
 }
}
