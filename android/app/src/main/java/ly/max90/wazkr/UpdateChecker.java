package ly.max90.wazkr;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.*;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.*;

public final class UpdateChecker {
 private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
 private static final String API="https://api.github.com/repos/LY-max90/wazkr/releases/latest";
 private static String pending;
 private UpdateChecker(){}
 public static void check(Activity a){ EXEC.execute(()->{
  HttpURLConnection c=null;
  try{
   c=(HttpURLConnection)new URL(API).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(10000);
   c.setRequestProperty("Accept","application/vnd.github+json"); c.setRequestProperty("User-Agent","Wazkr-Android");
   if(c.getResponseCode()!=200)return;
   BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8")); StringBuilder b=new StringBuilder(); String s;
   while((s=r.readLine())!=null)b.append(s); r.close();
   JSONObject rel=new JSONObject(b.toString()); if(rel.optBoolean("draft")||rel.optBoolean("prerelease"))return;
   String tag=rel.optString("tag_name","").replaceFirst("^[vV]","");
   PackageInfo pi=a.getPackageManager().getPackageInfo(a.getPackageName(),0);
   if(compare(tag,pi.versionName==null?"0":pi.versionName)<=0)return;
   JSONArray assets=rel.optJSONArray("assets"); String apk=null;
   if(assets!=null){String fallback=null;for(int i=0;i<assets.length();i++){JSONObject x=assets.getJSONObject(i);String name=x.optString("name","");String url=x.optString("browser_download_url","");if(!url.startsWith("https://github.com/"))continue;if("Wazkr.apk".equalsIgnoreCase(name)){apk=url;break;}if("app-release.apk".equalsIgnoreCase(name))fallback=url;else if("app-debug.apk".equalsIgnoreCase(name)&&fallback==null)fallback=url;else if(name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")&&fallback==null)fallback=url;}if(apk==null)apk=fallback;}
   if(apk==null||!apk.startsWith("https://github.com/"))return;
   final String u=apk; a.runOnUiThread(()->dialog(a,tag,u));
  }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
 });}
 private static int compare(String a,String b){try{String[]x=a.split("\\."),y=b.split("\\.");for(int i=0;i<Math.max(x.length,y.length);i++){int p=i<x.length?Integer.parseInt(x[i].replaceAll("[^0-9].*$","")):0;int q=i<y.length?Integer.parseInt(y[i].replaceAll("[^0-9].*$","")):0;if(p!=q)return Integer.compare(p,q);}}catch(Exception ignored){}return 0;}
 private static void dialog(Activity a,String v,String u){if(a.isFinishing()||a.isDestroyed())return;new AlertDialog.Builder(a).setTitle("يتوفر تحديث جديد").setMessage("الإصدار "+v+" من وَذَكِّرْ متاح. هل تريد تنزيله؟").setNegativeButton("لاحقاً",null).setPositiveButton("تحديث الآن",(d,w)->start(a,u)).show();}
 private static void start(Activity a,String u){
  if(Build.VERSION.SDK_INT>=26&&!a.getPackageManager().canRequestPackageInstalls()){pending=u;new AlertDialog.Builder(a).setTitle("السماح بالتثبيت").setMessage("اسمح لتطبيق وَذَكِّرْ بتثبيت التحديثات من هذا المصدر، ثم ارجع للتطبيق.").setPositiveButton("فتح الإعدادات",(d,w)->a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())))).setNegativeButton("إلغاء",null).show();return;}
  download(a,u);
 }
 public static void resumePending(Activity a){if(pending!=null&&(Build.VERSION.SDK_INT<26||a.getPackageManager().canRequestPackageInstalls())){String u=pending;pending=null;download(a,u);}}
 private static void download(Activity a,String u){try{
  DownloadManager dm=(DownloadManager)a.getSystemService(Context.DOWNLOAD_SERVICE);
  DownloadManager.Request req=new DownloadManager.Request(Uri.parse(u)).setTitle("تحديث وَذَكِّرْ").setDescription("جارٍ تنزيل الإصدار الجديد").setMimeType("application/vnd.android.package-archive").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalFilesDir(a,Environment.DIRECTORY_DOWNLOADS,"wazkr-update.apk");
  long id=dm.enqueue(req);Toast.makeText(a,"بدأ تنزيل التحديث…",Toast.LENGTH_LONG).show();register(a.getApplicationContext(),id);
 }catch(Exception e){Toast.makeText(a,"تعذر بدء التنزيل.",Toast.LENGTH_LONG).show();}}
 private static void register(Context c,long id){BroadcastReceiver br=new BroadcastReceiver(){public void onReceive(Context x,Intent i){if(i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1)!=id)return;try{DownloadManager dm=(DownloadManager)x.getSystemService(Context.DOWNLOAD_SERVICE);Uri uri=dm.getUriForDownloadedFile(id);if(uri==null)throw new Exception();Intent in=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_GRANT_READ_URI_PERMISSION);x.startActivity(in);}catch(Exception e){Toast.makeText(x,"تعذر فتح مثبت التحديث.",Toast.LENGTH_LONG).show();}finally{try{x.unregisterReceiver(this);}catch(Exception ignored){}}}};
  IntentFilter f=new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);if(Build.VERSION.SDK_INT>=33)c.registerReceiver(br,f,Context.RECEIVER_NOT_EXPORTED);else c.registerReceiver(br,f);
 }
}