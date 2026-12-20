package com.nurseryguard.monitor;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;

/** Direct model inference: explicit mono PCM conversion, all 521 raw output scores. */
final class CryAI implements AutoCloseable {
 interface Listener{void hit();void status(String s);}
 final ExecutorService worker=Executors.newSingleThreadExecutor();final Listener listener;
 final Context context;final CryScoring.Decision decision=new CryScoring.Decision();
 volatile boolean ready=false,failed=false,busy=false,closed=false;volatile int sensitivity=3;
 volatile float lastScore=0,fixtureScore=0;volatile long lastInference=0,windows=0,lastHitAt=0;
 volatile String lastLabel="Waiting",fault="Loading model";
 Interpreter interpreter;ByteBuffer model,input,output;
 final short[] ring=new short[CryScoring.SAMPLES];int pos=0,filled=0,since=0;long generation=0;
 CryAI(Context c,Listener l){context=c.getApplicationContext();listener=l;worker.execute(this::init);}
 static byte[] readAsset(Context c,String name)throws IOException{try(InputStream in=c.getAssets().open(name);ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)o.write(b,0,n);return o.toByteArray();}}
 void init(){try{
   byte[] data=readAsset(context,"yamnet.tflite");model=ByteBuffer.allocateDirect(data.length).order(ByteOrder.nativeOrder());model.put(data).rewind();
   interpreter=new Interpreter(model,new Interpreter.Options().setNumThreads(2));
   interpreter.allocateTensors();
   if(interpreter.getInputTensorCount()!=1||interpreter.getOutputTensorCount()!=1||interpreter.getInputTensor(0).dataType()!=DataType.FLOAT32||interpreter.getInputTensor(0).numBytes()!=CryScoring.SAMPLES*4||interpreter.getOutputTensor(0).dataType()!=DataType.FLOAT32||interpreter.getOutputTensor(0).numBytes()!=CryScoring.CLASSES*4)throw new IOException("Unexpected YAMNet tensor shape");
   input=ByteBuffer.allocateDirect(CryScoring.SAMPLES*4).order(ByteOrder.nativeOrder());
   output=ByteBuffer.allocateDirect(CryScoring.CLASSES*4).order(ByteOrder.nativeOrder());
   // Actual embedded CC0 cry waveform, not a simulation of classifier output.
   byte[] fixture=readAsset(context,"cry_selftest.pcm");if(fixture.length!=CryScoring.SAMPLES*2)throw new IOException("Invalid AI self-test file");
   short[] b=new short[CryScoring.SAMPLES];ByteBuffer.wrap(fixture).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(b);
   fixtureScore=CryScoring.score(infer(CryScoring.pcm(b)));
   float zero=CryScoring.score(infer(new float[CryScoring.SAMPLES]));
   if(fixtureScore<.18f||zero>.10f)throw new IOException("AI reference audio self-test failed");
   if(closed)return;ready=true;failed=false;fault="";listener.status("AI self-test PASS • Listening for mic audio");
  }catch(Throwable e){failure(e);}}
 float[] infer(float[] b){
  input.clear();input.asFloatBuffer().put(b);input.rewind();output.clear();
  interpreter.run(input,output);output.rewind();float[] scores=new float[CryScoring.CLASSES];output.asFloatBuffer().get(scores);
  for(float score:scores)if(!Float.isFinite(score)||score<0||score>1.01)throw new IllegalStateException("Invalid AI score");
  return scores;
 }
 synchronized void accept(short[] b,int n){if(!ready||closed)return;for(int i=0;i<n;i++){ring[pos++]=b[i];if(pos==ring.length)pos=0;if(filled<ring.length)filled++;since++;if(filled==ring.length&&since>=6400&&!busy){since=0;busy=true;short[] copy=new short[ring.length];System.arraycopy(ring,pos,copy,0,ring.length-pos);System.arraycopy(ring,0,copy,ring.length-pos,pos);long gen=generation;try{worker.execute(()->classify(copy,gen));}catch(Exception e){busy=false;}}}}
 synchronized void resetAudio(){if(filled!=0||since!=0){filled=pos=since=0;generation++;}}
 void classify(short[] b,long gen){try{
   float[] pcm=CryScoring.pcm(b);float rms=CryScoring.rms(pcm);float[] p=infer(pcm);float score=CryScoring.score(p);float gain=CryScoring.gain(rms);
   if(gain>1.15f&&score<.30f){float[] boosted=infer(CryScoring.boosted(pcm,gain));float s=CryScoring.score(boosted);if(s>score){p=boosted;score=s;}}
   long now=SystemClock.elapsedRealtime();boolean trigger; synchronized(this){if(closed||gen!=generation)return;lastScore=rms<.0012f?0:score;lastInference=now;windows++;lastLabel=label(p);trigger=decision.update(lastScore,rms,sensitivity,now);if(trigger)lastHitAt=now;}
   if(trigger)listener.hit();
  }catch(Throwable e){failure(e);}finally{busy=false;}}
 String status(){long now=SystemClock.elapsedRealtime();if(!ready)return "AI "+fault+" • Sound backup active";if(lastInference==0)return "AI self-test PASS • Waiting for microphone";if(now-lastInference>4500)return "AI mic analysis paused/stale • Sound backup active";return String.format(Locale.ROOT,"AI self-test PASS • Cry score %d%% • %s • %d windows%s",Math.round(lastScore*100),lastLabel,windows,lastHitAt>0&&now-lastHitAt<15000?" • CRY DETECTED":"");}
 boolean healthy(){return ready&&(lastInference==0||SystemClock.elapsedRealtime()-lastInference<4500);}
 static String label(float[] p){int best=0;for(int i=1;i<p.length;i++)if(p[i]>p[best])best=i;switch(best){case 19:return "Crying";case 20:return "Infant cry";case 21:return "Whimper";case 22:return "Wail";case 14:return "Baby laughter";case 4:return "Babbling";case 0:case 1:case 2:return "Speech";case 13:case 15:return "Laughter";default:return "Other sound";}}
 void failure(Throwable e){ready=false;failed=true;fault="error: "+e.getClass().getSimpleName();Log.e("NurseryGuardAI","YAMNet inference failed",e);listener.status(status());}
 public void close(){closed=true;try{worker.execute(()->{if(interpreter!=null)interpreter.close();});}catch(Exception ignored){}worker.shutdown();}
}
