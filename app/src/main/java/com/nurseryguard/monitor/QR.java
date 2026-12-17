package com.nurseryguard.monitor;
import android.app.Activity;import android.graphics.Bitmap;import android.content.Intent;import com.google.zxing.*;import com.google.zxing.common.BitMatrix;
final class QR {
 static Bitmap make(String text)throws Exception{BitMatrix m=new MultiFormatWriter().encode(text,BarcodeFormat.QR_CODE,600,600);int[] p=new int[360000];for(int y=0;y<600;y++)for(int x=0;x<600;x++)p[y*600+x]=m.get(x,y)?0xff102e35:0xffffffff;return Bitmap.createBitmap(p,600,600,Bitmap.Config.ARGB_8888);}
 static void scan(Activity a){a.startActivityForResult(new Intent(a,ScanActivity.class),91);}
}