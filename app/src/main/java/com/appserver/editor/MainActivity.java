package com.appserver.editor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int PICK=41, SAVE=42;
    private Uri apkUri;
    private final LinkedHashMap<String,String> hits = new LinkedHashMap<>();
    private final ArrayList<String> paths = new ArrayList<>();
    private LinearLayout root, results;
    private TextView status;
    private EditText oldUrl,newUrl;
    private String pendingName;
    private static final int BG=Color.rgb(13,16,24), PANEL=Color.rgb(25,31,44), RED=Color.rgb(239,55,75), WHITE=Color.WHITE;

    public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG); buildUi();}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(WHITE);t.setTextSize(size);return t;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(RED));return b;}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(22,28,22,28);root.setBackgroundColor(BG);scroll.addView(root);setContentView(scroll);
        TextView title=text("APP SERVER EDITOR PRO",23);title.setGravity(Gravity.CENTER);title.setTypeface(null,1);root.addView(title);
        TextView sub=text("APK scanner • URL editor • rebuild workspace",13);sub.setGravity(Gravity.CENTER);sub.setTextColor(0xffaab4c5);root.addView(sub);
        addGap(20);root.addView(buttonAction("SELECT APK FILE",v->pick()));
        status=text("No APK selected",13);status.setTextColor(0xffaab4c5);root.addView(status);addGap(12);
        root.addView(buttonAction("SCAN SERVER ADDRESSES",v->scan()));addGap(14);
        TextView h=text("DETECTED URLS",17);h.setTypeface(null,1);root.addView(h);
        results=new LinearLayout(this);results.setOrientation(1);root.addView(results);
        addGap(18);TextView edit=text("EDIT SELECTED ADDRESS",17);edit.setTypeface(null,1);root.addView(edit);
        oldUrl=new EditText(this);oldUrl.setSingleLine(true);oldUrl.setHint("Original URL (tap a result)");styleEdit(oldUrl);root.addView(oldUrl);
        newUrl=new EditText(this);newUrl.setSingleLine(true);newUrl.setHint("Replacement URL");styleEdit(newUrl);root.addView(newUrl);
        root.addView(buttonAction("REBUILD MODIFIED APK",v->rebuild()));
        TextView note=text("Note: scanning finds readable URL strings embedded in the APK. Dynamically fetched, encrypted, native or certificate-pinned endpoints may not be discoverable or replaceable. The exported modified APK is unsigned and must be signed with an authorized signing key before installation.",12);note.setTextColor(0xffffc66d);root.addView(note);
    }
    private void addGap(int h){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,h));}
    private void styleEdit(EditText e){e.setTextColor(WHITE);e.setHintTextColor(0xff8290a5);e.setBackgroundColor(PANEL);e.setPadding(14,8,14,8);}
    private Button buttonAction(String s,View.OnClickListener l){Button b=button(s);b.setOnClickListener(l);root.addView(b);return b;}
    private void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/vnd.android.package-archive");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
    protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null)return;if(r==PICK){apkUri=d.getData();getContentResolver().takePersistableUriPermission(apkUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);status.setText("Selected: "+apkUri.getLastPathSegment());}else if(r==SAVE){try{writeModified(d.getData());}catch(Exception e){status.setText("Export failed: "+e.getMessage());}}}
    private void scan(){
        if(apkUri==null){status.setText("Select an APK first.");return;}hits.clear();paths.clear();results.removeAllViews();
        try(InputStream in=getContentResolver().openInputStream(apkUri);ZipInputStream z=new ZipInputStream(new BufferedInputStream(in))){
            ZipEntry e;byte[] buf=new byte[8192];while((e=z.getNextEntry())!=null){if(e.isDirectory())continue;ByteArrayOutputStream out=new ByteArrayOutputStream();int n,total=0;while((n=z.read(buf))>0&&total<8*1024*1024){out.write(buf,0,n);total+=n;}byte[] data=out.toByteArray();String name=e.getName();if(isText(name,data)){String s=new String(data,java.nio.charset.StandardCharsets.UTF_8);java.util.regex.Matcher m=java.util.regex.Pattern.compile("https?://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(s);while(m.find()){String u=m.group();if(u.length()<500&&!hits.containsKey(u)){hits.put(u,name);paths.add(name);}}}}
            status.setText("Scan complete • "+hits.size()+" URL(s) found");
            for(String u:hits.keySet()){TextView item=text("• "+u+"\n  File: "+hits.get(u),13);item.setPadding(12,12,12,12);item.setBackgroundColor(PANEL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=7;results.addView(item,lp);item.setOnClickListener(v->oldUrl.setText(u));}
            if(hits.isEmpty())results.addView(text("No readable URL strings found. This does not mean the app has no server.",13));
        }catch(Exception e){status.setText("Scan error: "+e.getMessage());}
    }
    private boolean isText(String name,byte[] b){String n=name.toLowerCase(Locale.ROOT);if(!(n.endsWith(".xml")||n.endsWith(".json")||n.endsWith(".txt")||n.endsWith(".html")||n.endsWith(".js")||n.endsWith(".properties")||n.endsWith(".smali")||n.endsWith(".cfg")||n.endsWith(".ini")))return false;for(int i=0;i<Math.min(b.length,256);i++)if(b[i]==0)return false;return true;}
    private void rebuild(){if(apkUri==null){status.setText("Select an APK first.");return;}if(oldUrl.getText().toString().trim().isEmpty()||newUrl.getText().toString().trim().isEmpty()){status.setText("Select a detected URL and enter its replacement.");return;}pendingName="APP-SERVER-MODIFIED-UNSIGNED.apk";Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/vnd.android.package-archive");i.putExtra(Intent.EXTRA_TITLE,pendingName);startActivityForResult(i,SAVE);}
    private void writeModified(Uri dest)throws Exception{
        String from=oldUrl.getText().toString(),to=newUrl.getText().toString();if(!from.startsWith("https://")&&!from.startsWith("http://"))throw new Exception("Replacement must start with http:// or https://");
        try(InputStream in=getContentResolver().openInputStream(apkUri);ZipInputStream zin=new ZipInputStream(new BufferedInputStream(in));OutputStream raw=getContentResolver().openOutputStream(dest);ZipOutputStream zout=new ZipOutputStream(new BufferedOutputStream(raw))){
            ZipEntry e;byte[] buf=new byte[8192];int changed=0;while((e=zin.getNextEntry())!=null){if(e.isDirectory())continue;ByteArrayOutputStream out=new ByteArrayOutputStream();int n;while((n=zin.read(buf))>0)out.write(buf,0,n);byte[] data=out.toByteArray();if(isText(e.getName(),data)){String s=new String(data,java.nio.charset.StandardCharsets.UTF_8);if(s.contains(from)){s=s.replace(from,to);data=s.getBytes(java.nio.charset.StandardCharsets.UTF_8);changed++;}}ZipEntry ne=new ZipEntry(e.getName());zout.putNextEntry(ne);zout.write(data);zout.closeEntry();}zout.finish();status.setText("Exported. Updated "+changed+" file(s). APK is unsigned; sign it with the app owner's key before installation.");}
    }
}
