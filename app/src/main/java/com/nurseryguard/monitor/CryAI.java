package com.nurseryguard.monitor;
import android.content.Context;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;
import org.tensorflow.lite.support.audio.TensorAudio;
import java.util.concurrent.*;
final class CryAI implements AutoCloseable {
 interface Listener{void hit();void status(String s);}
 final ExecutorService worker=Executors.newSingleThreadExecutor();final Listener listener;volatile boolean ready=false,failed=false,busy=false,closed=false;AudioClassifier classifier;TensorAudio tensor;final short[] window=new short[15600];int pos=0,streak=0;long last=0;
 CryAI(Context c,Listener l){listener=l;worker.execute(()->{try{classifier=AudioClassifier.createFromFile(c,"yamnet.tflite");tensor=classifier.createInputTensorAudio();ready=true;listener.status("AI ready");}catch(Throwable e){failed=true;listener.status("AI unavailable • sound alerts active");}});}
 void accept(short[] b,int n){if(!ready||closed)return;for(int i=0;i<n;i++){window[pos++]=b[i];if(pos==window.length){pos=0;if(!busy){busy=true;short[] copy=window.clone();try{worker.execute(()->classify(copy));}catch(Exception e){busy=false;}}}}}
 void classify(short[] b){try{tensor.load(b,0,b.length);float cry=0;for(var head:classifier.classify(tensor))for(var cat:head.getCategories()){String label=cat.getLabel().toLowerCase(java.util.Locale.ROOT);if(label.contains("baby cry")||label.contains("infant cry")||label.contains("crying")||label.contains("whimper")||label.contains("sobbing"))cry=Math.max(cry,cat.getScore());}if(cry>=.20f)streak++;else streak=0;long now=android.os.SystemClock.elapsedRealtime();if(streak>=2&&now-last>8000){last=now;listener.hit();}}catch(Throwable e){ready=false;failed=true;listener.status("AI unavailable • sound alerts active");}finally{busy=false;}}
 public void close(){closed=true;try{worker.execute(()->{if(classifier!=null)classifier.close();});}catch(Exception ignored){}worker.shutdown();}
}