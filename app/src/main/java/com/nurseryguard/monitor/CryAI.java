package com.nurseryguard.monitor;
import android.content.Context;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;
import org.tensorflow.lite.support.audio.TensorAudio;
import java.util.concurrent.*;
final class CryAI implements AutoCloseable {
 interface Listener{void hit();void status(String s);}
 final ExecutorService worker=Executors.newSingleThreadExecutor();final Listener listener;
 volatile boolean ready=false,failed=false,busy=false,closed=false;volatile int sensitivity=3;volatile float lastScore=0;
 AudioClassifier classifier;TensorAudio tensor;final short[] ring=new short[15600];int pos=0,filled=0,since=0,streak=0;long last=0;
 CryAI(Context c,Listener l){listener=l;worker.execute(()->{try{classifier=AudioClassifier.createFromFile(c,"yamnet.tflite");tensor=classifier.createInputTensorAudio();ready=true;listener.status("AI ready");}catch(Throwable e){failed=true;listener.status("AI unavailable • sound alerts active");}});}
 void accept(short[] b,int n){if(!ready||closed)return;for(int i=0;i<n;i++){ring[pos++]=b[i];if(pos==ring.length)pos=0;if(filled<ring.length)filled++;since++;if(filled==ring.length&&since>=7800&&!busy){since=0;busy=true;short[] copy=new short[ring.length];System.arraycopy(ring,pos,copy,0,ring.length-pos);System.arraycopy(ring,0,copy,ring.length-pos,pos);try{worker.execute(()->classify(copy));}catch(Exception e){busy=false;}}}}
 void classify(short[] b){try{tensor.load(b,0,b.length);float cry=0;for(var head:classifier.classify(tensor))for(var cat:head.getCategories()){String label=cat.getLabel().toLowerCase(java.util.Locale.ROOT);if(label.contains("baby cry")||label.contains("infant cry")||label.contains("crying")||label.contains("whimper")||label.contains("sobbing")||label.contains("wail"))cry=Math.max(cry,cat.getScore());}lastScore=cry;int s=DetectionProfile.clamp(sensitivity);if(cry>=DetectionProfile.cry(s))streak++;else streak=Math.max(0,streak-1);long now=android.os.SystemClock.elapsedRealtime();if((streak>=DetectionProfile.aiWindows(s)||cry>=.55f)&&(last==0||now-last>6000)){last=now;streak=0;listener.hit();}}catch(Throwable e){ready=false;failed=true;listener.status("AI unavailable • sound alerts active");}finally{busy=false;}}
 public void close(){closed=true;try{worker.execute(()->{if(classifier!=null)classifier.close();});}catch(Exception ignored){}worker.shutdown();}
}
