package com.nurseryguard.monitor;
/** Adaptive background floor, sustained/repeated sound; runs independently of AI. */
final class SoundDetector {
 private int active=0,loudActive=0,quiet=0;private boolean latched=false,loudLatched=false;
 private double floor=.003;volatile int sensitivity=3;volatile double level;volatile boolean loudHit=false,sustainedLoud=false;
 synchronized boolean accept(short[] samples,int n){
  if(n<=0)return false;
  int s=DetectionProfile.clamp(sensitivity);double energy=0,mean=0;
  for(int i=0;i<n;i++){double x=samples[i]/32768.0;energy+=x*x;mean+=x;}
  mean/=n;level=Math.sqrt(Math.max(0,energy/n-mean*mean));
  // Floor follows quieter blocks, never masks a continuous loud episode.
  double threshold=Math.max(DetectionProfile.sound(s),Math.min(.045,floor*2.6));
  double loud=Math.max(DetectionProfile.loud(s),Math.min(.070,floor*3.5));
  if(level<threshold*.7)floor=.985*floor+.015*Math.min(level,.025);
  if(level>=threshold){active=Math.min(100,active+1);quiet=0;}else{active=Math.max(0,active-1);quiet++;}
  if(level>=loud){loudActive=Math.min(100,loudActive+1);}else loudActive=Math.max(0,loudActive-1);
  if(quiet>=20){latched=false;loudLatched=false;}
  sustainedLoud=loudActive>=DetectionProfile.loudFrames(s);loudHit=!loudLatched&&sustainedLoud;
  if(loudHit)loudLatched=true;
  boolean hit=!latched&&active>=DetectionProfile.soundFrames(s);if(hit)latched=true;return hit;
 }
}
