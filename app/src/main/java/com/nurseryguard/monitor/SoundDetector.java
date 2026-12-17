package com.nurseryguard.monitor;
// Sustained loud sound, not a trained cry classifier.
final class SoundDetector {
 private int active=0,quiet=0;private boolean latched=false; private double floor=0.004; volatile int sensitivity=2; volatile double level;
 boolean accept(short[] samples,int n){double e=0;for(int i=0;i<n;i++){double x=samples[i]/32768.0;e+=x*x;}level=Math.sqrt(e/Math.max(1,n)); double threshold=Math.max(sensitivity==3?.018:sensitivity==2?.032:.055,floor*3.2);if(level<threshold)floor=.995*floor+.005*level;
 if(level>threshold){active++;quiet=0;}else{quiet++;active=Math.max(0,active-1);}if(quiet>25)latched=false;
 if(!latched&&active>= (sensitivity==3?7:12)){latched=true;return true;}return false;}
}