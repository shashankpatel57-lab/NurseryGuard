package com.nurseryguard.monitor;
import java.io.*;import java.net.*;import java.nio.ByteBuffer;import java.nio.charset.StandardCharsets;import java.security.*;import java.util.Arrays;import javax.crypto.*;import javax.crypto.spec.*;
final class SecureLink implements Closeable {
 static final int MAX=700000; static final SecureRandom RNG=new SecureRandom();
 final Socket socket; final DataInputStream in; final DataOutputStream out; final byte[] tx,rx; long sent=0,received=0;
 static byte[] random(int n){byte[] b=new byte[n];RNG.nextBytes(b);return b;}
 static byte[] hmac(byte[] k,byte[] b)throws Exception{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(k,"HmacSHA256"));return m.doFinal(b);}
 static byte[] join(byte[]... bs)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();for(byte[] x:bs)b.write(x);return b.toByteArray();}
 static byte[] ascii(String s){return s.getBytes(StandardCharsets.UTF_8);}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();}
 static String room(byte[] key)throws Exception{return hex(Arrays.copyOf(hmac(key,ascii("NurseryGuard relay room v1")),16));}
 SecureLink(Socket s,byte[] key,boolean baby)throws Exception{
  socket=s;s.setTcpNoDelay(true);s.setSoTimeout(7000);in=new DataInputStream(new BufferedInputStream(s.getInputStream()));out=new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
  byte[] mine=random(32),other=new byte[32];out.write(mine);out.flush();in.readFully(other);
  byte[] transcript=join(ascii("NurseryGuard v1"),baby?mine:other,baby?other:mine);
  byte[] root=hmac(key,transcript);tx=hmac(root,ascii(baby?"baby to parent":"parent to baby"));rx=hmac(root,ascii(baby?"parent to baby":"baby to parent"));
  send(0,ascii(baby?"baby":"parent"));Packet p=read();if(p.type!=0||!MessageDigest.isEqual(p.data,ascii(baby?"parent":"baby")))throw new IOException("Pairing authentication failed");
 }
 static byte[] crypt(int mode,byte[] key,long counter,byte[] data)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");byte[] nonce=ByteBuffer.allocate(12).putInt(0).putLong(counter).array();c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));return c.doFinal(data);}
 synchronized void send(int type,byte[] data)throws Exception{if(data.length>MAX-17)throw new IOException("Oversize");byte[] encrypted=crypt(Cipher.ENCRYPT_MODE,tx,sent++,join(new byte[]{(byte)type},data));out.writeInt(encrypted.length);out.write(encrypted);out.flush();}
 Packet read()throws Exception{int n=in.readInt();if(n<17||n>MAX)throw new IOException("Invalid frame");byte[] b=new byte[n];in.readFully(b);byte[] plain=crypt(Cipher.DECRYPT_MODE,rx,received++,b);return new Packet(plain[0]&255,Arrays.copyOfRange(plain,1,plain.length));}
 public void close(){try{socket.close();}catch(Exception ignored){}}
 static final class Packet {final int type;final byte[] data;Packet(int t,byte[] d){type=t;data=d;}}
}