package com.nurseryguard.monitor;

import java.util.Base64;
import okhttp3.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.security.MessageDigest;

/** Capability-derived, authenticated transient stream over Supabase Broadcast.
 * SecureLink independently authenticates and encrypts all media and commands.
 * No database table, recordings or persistent broadcast replay is used. */
final class CloudSocket extends Socket {
 static final String URL="wss://fvpwjzgmqdtmdtfquvmi.supabase.co/realtime/v1/websocket?vsn=1.0.0&apikey=";
 static final String ANON="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZ2cHdqemdtcWR0bWR0ZnF1dm1pIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODk3MjQyODgsImV4cCI6MjEwNTMwMDI4OH0.0C9wez7dZ1G1BQg3nRlMdFR-I364-rmYMYIYclXC5kk";
 static final OkHttpClient CLIENT=new OkHttpClient.Builder().connectTimeout(5,TimeUnit.SECONDS).readTimeout(0,TimeUnit.MILLISECONDS).pingInterval(15,TimeUnit.SECONDS).build();
 static final ScheduledExecutorService CLOCK=Executors.newScheduledThreadPool(1);
 final byte[] key;final boolean baby;final String topic;final String role;final BlockingQueue<byte[]> incoming=new ArrayBlockingQueue<>(64);
 final CountDownLatch joined=new CountDownLatch(1),ready=new CountDownLatch(1);final AtomicLong refs=new AtomicLong(1);
 volatile String hello="",session="";volatile boolean closed=false,subscribed=false;volatile int timeout=7000;volatile WebSocket ws;volatile ScheduledFuture<?> heartbeat;
 final ByteArrayOutputStream staging=new ByteArrayOutputStream();
 CloudSocket(byte[] key,boolean baby)throws Exception{this.key=key;this.baby=baby;role=baby?"B":"P";topic="realtime:ng4-"+SecureLink.room(key);}
 static CloudSocket open(byte[] k,boolean b,java.util.function.Consumer<CloudSocket> pending)throws Exception{
  CloudSocket s=new CloudSocket(k,b);pending.accept(s);try{s.connectCloud();return s;}catch(Exception e){s.close();throw e;}
 }
 static JSONObject obj(Object... p)throws Exception{JSONObject j=new JSONObject();for(int n=0;n<p.length;n+=2)j.put((String)p[n],p[n+1]);return j;}
 void send(String topic,String event,JSONObject payload,String ref)throws Exception{
  WebSocket w=ws;if(closed||w==null||!w.send(obj("topic",topic,"event",event,"payload",payload,"ref",ref,"join_ref","1").toString()))throw new IOException("Cloud unavailable");
 }
 void connectCloud()throws Exception{
  ws=CLIENT.newWebSocket(new Request.Builder().url(URL+ANON).build(),new WebSocketListener(){
   public void onOpen(WebSocket w,Response r){ws=w;if(closed){w.cancel();return;}try{send(topic,"phx_join",obj("config",obj("broadcast",obj("ack",false,"self",false),"presence",obj("enabled",false),"private",false),"access_token",ANON),"1");}catch(Exception e){fail();}}
   public void onMessage(WebSocket w,String message){try{JSONObject j=new JSONObject(message);String ev=j.optString("event");JSONObject p=j.optJSONObject("payload");if("phx_reply".equals(ev)&&"1".equals(j.optString("ref"))){subscribed=p!=null&&"ok".equals(p.optString("status"));joined.countDown();if(!subscribed)fail();}else if("broadcast".equals(ev)&&p!=null){JSONObject data=p.optJSONObject("payload");if(data!=null)receive(data);}else if("phx_error".equals(ev)||"phx_close".equals(ev))fail();}catch(Exception ignored){}}
   public void onFailure(WebSocket w,Throwable t,Response r){fail();}
   public void onClosed(WebSocket w,int code,String why){fail();}
  });
  if(!joined.await(6,TimeUnit.SECONDS)||!subscribed||closed)throw new IOException("Cloud channel join failed");
  heartbeat=CLOCK.scheduleAtFixedRate(()->{try{send("phoenix","heartbeat",new JSONObject(),String.valueOf(refs.incrementAndGet()));}catch(Exception e){fail();}},15,15,TimeUnit.SECONDS);
  if(baby){if(!ready.await(30,TimeUnit.SECONDS)||closed)throw new IOException("Waiting for parent");}
  else{hello=SecureLink.hex(SecureLink.random(16));long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);while(!closed&&System.nanoTime()<until){broadcast("hello",hello,"");if(ready.await(650,TimeUnit.MILLISECONDS))break;}if(session.isEmpty()||closed)throw new IOException("Baby cloud unavailable");}
 }
 byte[] mac(String role,String kind,String sid,String value)throws Exception{return SecureLink.hmac(key,SecureLink.ascii("NG4-cloud|"+role+"|"+kind+"|"+sid+"|"+value));}
 void broadcast(String kind,String sid,String value)throws Exception{
  if(ws==null||ws.queueSize()>500000)throw new IOException("Cloud congestion");
  String tag=Base64.getEncoder().encodeToString(mac(role,kind,sid,value));
  send(topic,"broadcast",obj("event","wire","type","broadcast","payload",obj("r",role,"k",kind,"s",sid,"v",value,"m",tag)),String.valueOf(refs.incrementAndGet()));
 }
 synchronized void receive(JSONObject j)throws Exception{
  String r=j.optString("r"),kind=j.optString("k"),sid=j.optString("s"),value=j.optString("v");if(closed||!r.equals(baby?"P":"B")||sid.length()>64||value.length()>240000)return;
  if(!MessageDigest.isEqual(mac(r,kind,sid,value),Base64.getDecoder().decode(j.optString("m"))))return;
  if(baby&&"hello".equals(kind)&&sid.matches("[0-9a-f]{32}")){
   if(session.isEmpty()){hello=sid;session=SecureLink.hex(SecureLink.random(16));broadcast("ready",hello,session);ready.countDown();}
   else if(sid.equals(hello))broadcast("ready",hello,session);
   return;
  }
  if(!baby&&"ready".equals(kind)&&sid.equals(hello)&&value.matches("[0-9a-f]{32}")){if(session.isEmpty()){session=value;ready.countDown();}return;}
  if(session.isEmpty()||!session.equals(sid))return;
  if("data".equals(kind)){byte[] data=Base64.getDecoder().decode(value);if(data.length==0||data.length>170000||!incoming.offer(data))fail();}
  else if("close".equals(kind))fail();
 }
 final InputStream input=new InputStream(){byte[] part=null;int pos=0;public int read()throws IOException{byte[] b=new byte[1];return read(b,0,1)<0?-1:b[0]&255;}public int read(byte[] b,int off,int len)throws IOException{if(len==0)return 0;try{while(part==null||pos>=part.length){if(closed)return -1;part=incoming.poll(timeout,TimeUnit.MILLISECONDS);pos=0;if(part==null)throw new SocketTimeoutException("Cloud read timeout");if(part.length==0)return -1;}int n=Math.min(len,part.length-pos);System.arraycopy(part,pos,b,off,n);pos+=n;return n;}catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException();}}};
 final OutputStream output=new OutputStream(){public synchronized void write(int b)throws IOException{if(closed)throw new IOException("Cloud closed");staging.write(b);}public synchronized void write(byte[] b,int off,int n)throws IOException{if(closed)throw new IOException("Cloud closed");staging.write(b,off,n);}public synchronized void flush()throws IOException{if(staging.size()==0)return;byte[] data=staging.toByteArray();staging.reset();try{if(closed||session.isEmpty()||data.length>170000)throw new IOException("Cloud packet too large or disconnected");broadcast("data",session,Base64.getEncoder().encodeToString(data));}catch(Exception e){fail();throw new IOException(e);}}};
 @Override public InputStream getInputStream(){return input;}@Override public OutputStream getOutputStream(){return output;}@Override public void setTcpNoDelay(boolean b){}@Override public void setSoTimeout(int n){timeout=n;}@Override public boolean isClosed(){return closed;}
 void fail(){closed=true;joined.countDown();ready.countDown();incoming.clear();incoming.offer(new byte[0]);if(heartbeat!=null)heartbeat.cancel(false);WebSocket w=ws;if(w!=null)w.cancel();}
 @Override public synchronized void close(){if(closed)return;try{if(!session.isEmpty())broadcast("close",session,"");}catch(Exception ignored){}closed=true;joined.countDown();ready.countDown();incoming.clear();incoming.offer(new byte[0]);if(heartbeat!=null)heartbeat.cancel(false);WebSocket w=ws;if(w!=null)w.close(1000,"done");}
}
