package com.nurseryguard.monitor;
import android.app.Activity;import android.graphics.Bitmap;import com.google.zxing.*;import com.google.zxing.common.BitMatrix;import com.google.zxing.integration.android.IntentIntegrator;import java.util.*;
final class QR {
 static Bitmap make(String text)throws Exception{BitMatrix m=new MultiFormatWriter().encode(text,BarcodeFormat.QR_CODE,600,600);int[] p=new int[360000];for(int y=0;y<600;y++)for(int x=0;x<600;x++)p[y*600+x]=m.get(x,y)?0xff102e35:0xffffffff;return Bitmap.createBitmap(p,600,600,Bitmap.Config.ARGB_8888);}
 static void scan(Activity a){new IntentIntegrator(a).setDesiredBarcodeFormats(IntentIntegrator.QR_CODE).setPrompt("Scan the NurseryGuard QR on the baby phone").setBeepEnabled(false).setOrientationLocked(true).initiateScan();}
}