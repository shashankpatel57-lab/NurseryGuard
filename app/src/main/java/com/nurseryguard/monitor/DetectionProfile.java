package com.nurseryguard.monitor;
/** Sensitivity 1..5 is monotonic for both AI and acoustic detection. */
final class DetectionProfile {
 static int clamp(int n){return Math.max(1,Math.min(5,n));}
 static double sound(int n){return new double[]{.065,.044,.030,.019,.012}[clamp(n)-1];}
 static double loud(int n){return new double[]{.090,.065,.045,.028,.018}[clamp(n)-1];}
 static float cry(int n){return new float[]{.38f,.28f,.20f,.13f,.08f}[clamp(n)-1];}
 static int soundFrames(int n){return new int[]{26,22,18,14,10}[clamp(n)-1];}
 static int loudFrames(int n){return new int[]{42,35,29,22,16}[clamp(n)-1];}
 static int aiWindows(int n){return n>=4?1:2;}
}
