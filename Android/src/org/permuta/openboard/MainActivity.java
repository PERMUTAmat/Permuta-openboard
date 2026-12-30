package org.permuta.openboard;



import android.app.*;

import android.os.*;

import android.content.*;

import android.graphics.Color;

import android.net.Uri;

import android.util.AtomicFile;

import android.util.Base64;

import android.view.*;

import android.webkit.*;

import android.widget.*;

import org.json.*;

import java.io.*;

import java.nio.charset.StandardCharsets;

import java.util.*;



public class MainActivity extends Activity {

    private static final String HOST="appassets.androidplatform.net";

    public interface InkPresenter {boolean present(String json);void finish(String id);void cancel();default String diagnostics(){return "{}";}default void configure(String json){}}
    private volatile InkPresenter inkPresenter;
    private FrameLayout nativeInkRoot;
    private int nativeInkChildStart;
    private boolean nativeInkAttemptStarted;
    private volatile String nativeInkFallbackReason="";
    private SharedPreferences nativeInkStartupPrefs(){return getSharedPreferences("native-ink-startup",MODE_PRIVATE);}
    // Redmi Note 13 4G: skip the native overlay before it can cover the WebView.
    private static boolean needsWebInk(String model, int sdk) {
        return sdk == 33 && "23129RA5FL".equalsIgnoreCase(model);
    }

    private void initializeNativeInk(FrameLayout root){
        if (needsWebInk(Build.MODEL, Build.VERSION.SDK_INT)) {
            nativeInkFallbackReason = "redmi_23129ra5fl_android13";
            nativeInkStartupPrefs().edit().remove("pending").apply();
            android.util.Log.i("PermutaInk", "Web ink: " + nativeInkFallbackReason);
            return;
        }
        if(Build.VERSION.SDK_INT<29)return;
        nativeInkRoot=root;nativeInkChildStart=root.getChildCount();
        // A previous process died before the first stable frame. Recover for ONE launch.
        if(nativeInkStartupPrefs().getBoolean("pending",false)){nativeInkFallbackReason="previous_startup_incomplete";nativeInkStartupPrefs().edit().putBoolean("pending",false).commit();android.util.Log.w("PermutaInk","Compatibility startup after incomplete native initialization");return;}
        nativeInkStartupPrefs().edit().putBoolean("pending",true).commit();nativeInkAttemptStarted=true;
        try{inkPresenter=(InkPresenter)Class.forName("org.permuta.openboard.NativeInkPreview").getConstructor(Activity.class,WebView.class,FrameLayout.class).newInstance(this,web,root);}
        catch(Throwable error){disableNativeInk("initialization_failed",error);}
    }
    private void nativeInkStartupSucceeded(){if(!nativeInkAttemptStarted)return;web.postDelayed(()->{if(libraryStartupReady){nativeInkStartupPrefs().edit().putBoolean("pending",false).apply();nativeInkAttemptStarted=false;}},3000);}
    private void disableNativeInk(String reason,Throwable error){
        nativeInkFallbackReason=reason;final InkPresenter failed=inkPresenter;inkPresenter=null;
        nativeInkStartupPrefs().edit().putBoolean("pending",false).apply();nativeInkAttemptStarted=false;
        android.util.Log.e("PermutaInk","Native preview disabled: "+reason,error);
        runOnUiThread(()->{try{if(failed!=null)failed.cancel();}catch(Throwable ignored){}if(nativeInkRoot!=null)while(nativeInkRoot.getChildCount()>nativeInkChildStart)nativeInkRoot.removeViewAt(nativeInkRoot.getChildCount()-1);if(web!=null){web.evaluateJavascript("window.__nativeInkExperiment&&window.__nativeInkExperiment.stop()",null);web.invalidate();}});
    }
    private WebView web;
    private volatile boolean libraryStartupReady=false;
    private volatile boolean penShortcutsActive=false;
    private volatile boolean lastPenButton=false;
    private volatile int penCompatibilityMode=0;
    private final Set<Integer> heldPenKeys=new HashSet<>();
    private boolean penContactActive=false;
    private JSONArray pendingPenMotion=new JSONArray();
    private boolean penMotionScheduled=false;
    private final Runnable penMotionFrame=()->flushPenMotion();
    private void flushPenMotion(){
        if(web==null)return;
        web.removeCallbacks(penMotionFrame);penMotionScheduled=false;
        if(pendingPenMotion.length()==0)return;
        String points=pendingPenMotion.toString();pendingPenMotion=new JSONArray();
        web.evaluateJavascript("window.permutaNativePenMotion&&window.permutaNativePenMotion("+points+")",null);
    }
    private void queuePenMotion(android.view.MotionEvent event){
        int[] origin=new int[2];web.getLocationInWindow(origin);
        for(int i=0;i<event.getHistorySize();i++)pendingPenMotion.put(new JSONArray(Arrays.asList(event.getHistoricalX(i)-origin[0],event.getHistoricalY(i)-origin[1])));
        pendingPenMotion.put(new JSONArray(Arrays.asList(event.getX()-origin[0],event.getY()-origin[1])));
        if(pendingPenMotion.length()>=256){flushPenMotion();return;}
        if(!penMotionScheduled){penMotionScheduled=true;web.postOnAnimation(penMotionFrame);}
    }
    private volatile boolean twoFingerShortcutsActive=false;
    private final TwoFingerTap twoFingerTap=new TwoFingerTap();
    private String pendingSharedFile=null;

    private ValueCallback<Uri[]> chooser;

    private byte[] exportBytes;

    private final Object stateLock=new Object();
    private final Object stateChunksLock=new Object();
    private String stateChunksToken=null;
    private ArrayList<String> stateChunks=null;
    private int stateChunksLength=0,stateChunksReceived=0;

    private AtomicFile state;

    private File previous;

    private boolean storageBlocked=false;

    private final java.util.concurrent.ConcurrentHashMap<String,Uri> recentImages=new java.util.concurrent.ConcurrentHashMap<>();

    private String recentPermissionToken=null;
    private File pendingExportFile=null;private final java.util.concurrent.ConcurrentHashMap<String,File> exportChunks=new java.util.concurrent.ConcurrentHashMap<>();
    private String galleryFolderToken=null,albumPermissionToken=null,recentGalleryToken=null;private int recentGalleryOffset=0;
    private final java.util.concurrent.ConcurrentHashMap<String,Uri> galleryFiles=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String,String> galleryMimes=new java.util.concurrent.ConcurrentHashMap<>();
    private void galleryResult(String token,JSONObject value){runOnUiThread(()->web.evaluateJavascript("window.permutaGalleryDone&&window.permutaGalleryDone("+JSONObject.quote(token)+","+value.toString()+")",null));}
    private boolean gallerySupported(String name){return name!=null&&name.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpe?g|webp|gif|bmp|pdf|permuta|json)$");}
    private void listAlbums(String token){new Thread(()->{JSONObject reply=new JSONObject();JSONArray albums=new JSONArray();try{if(!canReadImages()){reply.put("error","Permita o acesso às fotos para escolher um álbum.");}else{java.util.LinkedHashMap<String,JSONObject> groups=new java.util.LinkedHashMap<>();try(android.database.Cursor c=getContentResolver().query(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"bucket_id","bucket_display_name","_id"},null,null,"date_added DESC")){if(c!=null)while(c.moveToNext()){String id=c.getString(0);JSONObject a=groups.get(id);if(a==null){a=new JSONObject();a.put("id",id);String display=c.getString(1);a.put("name",display==null||display.trim().isEmpty()?"Sem álbum":display);String key="album-cover-"+id;galleryFiles.put(key,ContentUris.withAppendedId(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,c.getLong(2)));galleryMimes.put(key,"image/jpeg");a.put("thumbnail","/gallery-thumb/"+Uri.encode(key));a.put("count",0);groups.put(id,a);}a.put("count",a.optInt("count")+1);}}for(JSONObject a:groups.values())albums.put(a);reply.put("albums",albums);}}catch(Exception ex){try{reply.put("error","Não foi possível listar os álbuns.");}catch(Exception ignored){}}galleryResult(token,reply);},"Permuta-albums").start();}
    private void loadAlbumImages(String token,int offset){loadAlbumImages(token,offset,false);}private void loadAlbumImages(String token,int offset,boolean recent){new Thread(()->{JSONObject result=new JSONObject();JSONArray items=new JSONArray();try{if(!canReadImages()){result.put("needsAlbumPermission",true);}else{android.content.SharedPreferences pref=getPreferences(MODE_PRIVATE);String mode=recent?"all":pref.getString("galleryMode","folder"),bucket=pref.getString("galleryAlbum","");result.put("name",recent?"Recentes":mode.equals("all")?"Toda a galeria":pref.getString("galleryAlbumName","Álbum"));String filter=mode.equals("album")?"bucket_id=?":null;String[] args=filter==null?null:new String[]{bucket};try(android.database.Cursor c=getContentResolver().query(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"_id","_display_name","mime_type"},filter,args,"date_added DESC, _id DESC")){if(c!=null){c.moveToPosition(offset-1);int count=0;while(c.moveToNext()&&count<24){long id=c.getLong(0);String key="album-"+id;galleryFiles.put(key,ContentUris.withAppendedId(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,id));galleryMimes.put(key,c.getString(2));JSONObject item=new JSONObject();item.put("id",key);item.put("name",c.getString(1));item.put("mime",c.getString(2));item.put("kind","image");items.put(item);count++;}result.put("nextOffset",offset+count);result.put("hasMore",offset+count<c.getCount());}}}result.put("items",items);}catch(Exception ex){try{result.put("error","Autorize o acesso às fotos e escolha o álbum novamente.");}catch(Exception ignored){}}galleryResult(token,result);},"Permuta-album-images").start();}
    private void loadGalleryFolder(String token,int offset){if(!getPreferences(MODE_PRIVATE).getString("galleryMode","folder").equals("folder")){loadAlbumImages(token,offset);return;}new Thread(()->{JSONObject result=new JSONObject();JSONArray items=new JSONArray();try{
        String saved=getPreferences(MODE_PRIVATE).getString("galleryTree","");if(saved.isEmpty()){result.put("needsFolder",true);}else{
            Uri tree=Uri.parse(saved),root=android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,android.provider.DocumentsContract.getTreeDocumentId(tree));
            try(android.database.Cursor label=getContentResolver().query(root,new String[]{"_display_name"},null,null,null)){if(label!=null&&label.moveToFirst())result.put("name",label.getString(0));}
            Uri children=android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree,android.provider.DocumentsContract.getTreeDocumentId(tree));java.util.ArrayList<JSONObject> all=new java.util.ArrayList<>();
            try(android.database.Cursor cursor=getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type","last_modified"},null,null,null)){
                if(cursor!=null)while(cursor.moveToNext()&&all.size()<5000){String name=cursor.getString(1);if(!gallerySupported(name)||android.provider.DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2)))continue;
                    Uri file=android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,cursor.getString(0));String key="folder-"+Integer.toHexString(file.toString().hashCode())+"-"+all.size(),mime=cursor.getString(2),kind=name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")?"pdf":name.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(permuta|json)$")?"backup":"image";
                    galleryFiles.put(key,file);galleryMimes.put(key,mime==null?"application/octet-stream":mime);JSONObject item=new JSONObject();item.put("id",key);item.put("name",name);item.put("kind",kind);item.put("mime",mime);item.put("modified",cursor.getLong(3));all.add(item);
                }
            }
            java.util.Collections.sort(all,(a,b)->Long.compare(b.optLong("modified"),a.optLong("modified")));for(int i=offset;i<Math.min(all.size(),offset+24);i++)items.put(all.get(i));result.put("nextOffset",Math.min(all.size(),offset+24));result.put("hasMore",all.size()>offset+24);
        }
        result.put("items",items);
    }catch(SecurityException ex){try{result.put("needsPermission",true);}catch(Exception ignored){}}catch(Exception ex){try{result.put("error","Não foi possível ler a pasta. Escolha-a novamente.");}catch(Exception ignored){}}galleryResult(token,result);},"Permuta-folder").start();}
    private byte[] galleryThumbnail(Uri uri)throws IOException{android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();options.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){android.graphics.BitmapFactory.decodeStream(in,null,options);}options.inJustDecodeBounds=false;options.inSampleSize=1;while(options.outWidth/options.inSampleSize>512||options.outHeight/options.inSampleSize>512)options.inSampleSize*=2;android.graphics.Bitmap bitmap;try(InputStream in=getContentResolver().openInputStream(uri)){bitmap=android.graphics.BitmapFactory.decodeStream(in,null,options);}if(bitmap==null)throw new IOException();try{ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);return out.toByteArray();}finally{bitmap.recycle();}}


    private File pdfSource(String id,String suffix)throws IOException{if(id==null||!id.matches("[a-zA-Z0-9_-]{1,80}"))throw new IOException();File dir=new File(getFilesDir(),"pdf");dir.mkdirs();return new File(dir,id+".pdf"+suffix);}
    // WebView seeks intercepted streams to Range.start. Bound the reads here, but
    // leave the stream at byte zero to avoid applying that offset twice.
    private WebResourceResponse sourceResponse(String id,Map<String,String> headers)throws IOException{File file=pdfSource(id,"");long size=file.length(),start=0,end=size-1;String range=headers.get("Range");if(range==null)range=headers.get("range");if(range!=null&&range.startsWith("bytes=")){String[] parts=range.substring(6).split("-",-1);start=Long.parseLong(parts[0]);if(parts.length>1&&!parts[1].isEmpty())end=Math.min(end,Long.parseLong(parts[1]));}if(!file.isFile()||start<0||start>end||end>=size)throw new IOException();final long count=end-start+1;FileInputStream input=new FileInputStream(file);InputStream limited=new WebViewPdfStream(input,count);Map<String,String> reply=new HashMap<>();reply.put("Content-Length",String.valueOf(count));reply.put("Accept-Ranges","bytes");reply.put("Cache-Control","no-store");if(range!=null)reply.put("Content-Range","bytes "+start+"-"+end+"/"+size);return new WebResourceResponse("application/pdf",null,range==null?200:206,range==null?"OK":"Partial Content",reply,limited);}
    private String imagePermission(){return Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_IMAGES":"android.permission.READ_EXTERNAL_STORAGE";}

    private boolean canReadImages(){return checkSelfPermission(imagePermission())==android.content.pm.PackageManager.PERMISSION_GRANTED||(Build.VERSION.SDK_INT>=34&&checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")==android.content.pm.PackageManager.PERMISSION_GRANTED);}

    private void recentResult(String token,JSONObject data){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())web.evaluateJavascript("window.permutaRecentImagesDone&&window.permutaRecentImagesDone("+JSONObject.quote(token)+","+data.toString()+")",null);});}

    private void loadRecentImages(String token){loadRecentImages(token,0);}
    private void loadRecentImages(String token,int offset){new Thread(()->{JSONObject result=new JSONObject();JSONArray images=new JSONArray();try{if(!canReadImages()){result.put("permission",false);}else{result.put("permission",true);Uri collection=android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        // Explicit SQL sort is honored by Samsung MediaProvider; bundle sort hints were ignored.
        try(android.database.Cursor cursor=getContentResolver().query(collection,new String[]{"_id","_display_name"},null,null,"date_added DESC, _id DESC")){int count=0,next=offset;if(cursor!=null){cursor.moveToPosition(offset-1);while(cursor.moveToNext()&&count<24){long id=cursor.getLong(0);Uri uri=ContentUris.withAppendedId(collection,id);String key="media-"+id;recentImages.put(key,uri);JSONObject image=new JSONObject();image.put("id",key);image.put("name",cursor.getString(1));image.put("thumbnail","/recent-thumb/"+key);images.put(image);count++;next=cursor.getPosition()+1;if(count==24)break;}result.put("hasMore",next<cursor.getCount());result.put("nextOffset",next);}}
        }result.put("images",images);}catch(Exception ex){try{result.put("error","Não foi possível carregar as imagens recentes.");}catch(Exception ignored){}}recentResult(token,result);},"Permuta-recent-images").start();}
    private byte[] recentThumbnail(Uri image)throws IOException{android.graphics.Bitmap bitmap=Build.VERSION.SDK_INT>=29?getContentResolver().loadThumbnail(image,new android.util.Size(512,512),null):android.provider.MediaStore.Images.Thumbnails.getThumbnail(getContentResolver(),ContentUris.parseId(image),android.provider.MediaStore.Images.Thumbnails.MINI_KIND,null);if(bitmap==null)throw new IOException("Thumbnail unavailable");try{ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);return out.toByteArray();}finally{bitmap.recycle();}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request==106){String token=recentGalleryToken;recentGalleryToken=null;if(token!=null)loadAlbumImages(token,recentGalleryOffset,true);}if(request==105){String token=albumPermissionToken;albumPermissionToken=null;if(token!=null)listAlbums(token);}if(request==103){String token=recentPermissionToken;recentPermissionToken=null;if(token!=null)loadRecentImages(token);}}

    private byte[] readImageLimited(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1){if(out.size()+n>30*1024*1024)throw new IOException("Image too large");out.write(buf,0,n);}return out.toByteArray();}





    @Override public void onCreate(Bundle saved) {

        super.onCreate(saved);

        state=new AtomicFile(new File(getFilesDir(),"biblioteca.json"));

        previous=new File(getFilesDir(),"biblioteca-anterior.json");

        getWindow().setStatusBarColor(Color.TRANSPARENT);

        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);

        WindowManager.LayoutParams windowParams=getWindow().getAttributes();try{android.view.Display display=getWindowManager().getDefaultDisplay();android.view.Display.Mode current=display.getMode(),best=current;for(android.view.Display.Mode mode:display.getSupportedModes())if(mode.getPhysicalWidth()==current.getPhysicalWidth()&&mode.getPhysicalHeight()==current.getPhysicalHeight()&&mode.getRefreshRate()>best.getRefreshRate())best=mode;windowParams.preferredRefreshRate=best.getRefreshRate();windowParams.preferredDisplayModeId=best.getModeId();}catch(Exception ignored){windowParams.preferredRefreshRate=0;}getWindow().setAttributes(windowParams);

        FrameLayout root=new FrameLayout(this);

        root.setBackgroundColor(Color.WHITE);

        root.setOnApplyWindowInsetsListener((v,insets)->{

            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets cutout=insets.getInsets(WindowInsets.Type.displayCutout()),keyboard=insets.getInsets(WindowInsets.Type.ime());v.setPadding(cutout.left,cutout.top,cutout.right,Math.max(cutout.bottom,keyboard.bottom));}

            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());

            return insets;

        });

        web=new WebView(this);if(Build.VERSION.SDK_INT>=33){web.setAutoHandwritingEnabled(false);root.setAutoHandwritingEnabled(false);}root.addView(web,new FrameLayout.LayoutParams(-1,-1));WebView.setWebContentsDebuggingEnabled(true);setContentView(root);
        web.getViewTreeObserver().addOnPreDrawListener(()->libraryStartupReady);
        web.postDelayed(()->{if(!libraryStartupReady){if(inkPresenter!=null)disableNativeInk("startup_timeout",null);libraryStartupReady=true;web.invalidate();}},15000);

        initializeNativeInk(root);

        WebSettings settings=web.getSettings();

        settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);

        settings.setAllowFileAccess(false);settings.setAllowContentAccess(true);

        settings.setAllowFileAccessFromFileURLs(false);settings.setAllowUniversalAccessFromFileURLs(false);

        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        settings.setSupportZoom(false);settings.setBuiltInZoomControls(false);settings.setDisplayZoomControls(false);

        settings.setUseWideViewPort(true);settings.setLoadWithOverviewMode(true);

        settings.setTextZoom(100);settings.setMediaPlaybackRequiresUserGesture(true);

        web.addJavascriptInterface(new StorageBridge(),"PermutaAndroid");

        web.setOnHoverListener((v,event)->{notifyPenButton(event);return false;});
        web.setOnGenericMotionListener((v,event)->{notifyPenButton(event);return penShortcutsActive&&isStylusMotion(event)&&(event.getActionMasked()==android.view.MotionEvent.ACTION_BUTTON_PRESS||event.getActionMasked()==android.view.MotionEvent.ACTION_BUTTON_RELEASE);});
        web.setOnTouchListener((v,event)->{notifyPenButton(event);if(event.getPointerCount()>0&&(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN||event.getToolType(0)==android.view.MotionEvent.TOOL_TYPE_STYLUS||event.getToolType(0)==android.view.MotionEvent.TOOL_TYPE_ERASER))v.requestUnbufferedDispatch(event);return false;});

        web.setWebViewClient(new WebViewClient(){

            @Override public void onPageFinished(WebView view,String url){runPerformanceCheck();runInputCheck();web.evaluateJavascript("window.permutaReceiveSharedFile&&window.permutaReceiveSharedFile()",null);}



            @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,WebResourceResponse response){android.util.Log.e("PermutaAssets","HTTP "+response.getStatusCode()+" "+request.getUrl());}

            @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){android.util.Log.e("PermutaAssets","Web error "+error.getErrorCode()+" "+error.getDescription()+" "+request.getUrl());}

            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return !isLocal(request.getUrl());}

            @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){

                Uri uri=request.getUrl();if("https".equals(uri.getScheme())&&"api.github.com".equals(uri.getHost())&&"/repos/PERMUTAmat/Permuta-openboard/releases/latest".equals(uri.getPath())&&"GET".equals(request.getMethod()))return null;if(!isLocal(uri)){android.util.Log.e("PermutaAssets","Blocked resource: "+uri);return response(403,"Forbidden","text/plain",new byte[0]);}

                String path=uri.getPath();if(path!=null&&path.startsWith("/api/pdf/")){try{return sourceResponse(path.substring(9),request.getRequestHeaders());}catch(Exception ex){return response(404,"Not Found","text/plain",new byte[0]);}}if(path!=null&&(path.startsWith("/gallery-file/")||path.startsWith("/gallery-thumb/"))){boolean thumb=path.startsWith("/gallery-thumb/");String key=path.substring(thumb?15:14);Uri file=galleryFiles.get(key);if(file==null)return response(404,"Not Found","text/plain",new byte[0]);try{if(thumb)return response(200,"OK","image/png",galleryThumbnail(file));if("application/pdf".equals(galleryMimes.get(key)))return new WebResourceResponse("application/pdf",null,getContentResolver().openInputStream(file));try(InputStream input=getContentResolver().openInputStream(file)){if(input==null)throw new IOException();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[32768];int n;while((n=input.read(buffer))!=-1){if(out.size()+n>64*1024*1024)throw new IOException();out.write(buffer,0,n);}return response(200,"OK",galleryMimes.get(key),out.toByteArray());}}catch(Exception ex){return response(403,"Unavailable","text/plain",new byte[0]);}}
if(path!=null&&(path.startsWith("/recent-image/")||path.startsWith("/recent-thumb/"))){boolean thumbnail=path.startsWith("/recent-thumb/");Uri image=recentImages.get(path.substring(thumbnail?"/recent-thumb/".length():"/recent-image/".length()));if(image==null)return response(404,"Not Found","text/plain",new byte[0]);try{if(thumbnail)return response(200,"OK","image/png",recentThumbnail(image));try(InputStream input=getContentResolver().openInputStream(image)){String mime=getContentResolver().getType(image);if(input==null||mime==null||!mime.startsWith("image/"))throw new IOException();return response(200,"OK",mime,readImageLimited(input));}}catch(Exception ex){return response(403,"Unavailable","text/plain",new byte[0]);}}if("/".equals(path))path="/index.html";

                Map<String,String> types=new HashMap<>();types.put("index.html","text/html");types.put("app.js","text/javascript");types.put("library-save.js","text/javascript");types.put("update-check.js","text/javascript");types.put("file-gallery.js","text/javascript");types.put("pdf-study.js","text/javascript");types.put("pdf-split.js","text/javascript");types.put("pdf-pages.js","text/javascript");types.put("pdf-sources.js","text/javascript");types.put("geometry.js","text/javascript");types.put("style.css","text/css");types.put("android-storage.js","text/javascript");types.put("android-ui.js","text/javascript");types.put("android-navigation.js","text/javascript");types.put("android-ink.js","text/javascript");types.put("android.css","text/css");

                String name=path.startsWith("/")?path.substring(1):path;
                if(name.startsWith("pdfjs/")&&!name.contains("..")&&!name.contains("\\"))types.put(name,name.endsWith(".mjs")?"text/javascript":name.endsWith(".wasm")?"application/wasm":"application/octet-stream");

                if(!types.containsKey(name))return response(404,"Not Found","text/plain",new byte[0]);

                try(InputStream in=getAssets().open(name)){return response(200,"OK",types.get(name),readAll(in));}catch(Exception ex){android.util.Log.e("PermutaAssets","Cannot open asset "+name,ex);return response(404,"Not Found","text/plain",new byte[0]);}

            }

        });

        web.setWebChromeClient(new WebChromeClient(){

            @Override public boolean onConsoleMessage(ConsoleMessage message){if(message.messageLevel()==ConsoleMessage.MessageLevel.ERROR)android.util.Log.e("PermutaJS",message.message()+" at "+message.lineNumber());return true;}

            @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){

                if(chooser!=null)chooser.onReceiveValue(null);chooser=callback;

                boolean images=true;String[] accepted=params.getAcceptTypes();if(accepted==null||accepted.length==0)images=false;else for(String type:accepted)if(type==null||!type.startsWith("image/"))images=false;

                if(images&&openGallery())return true;

                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(images?"image/*":accepted!=null&&accepted.length==1&&"application/pdf".equals(accepted[0])?"application/pdf":"*/*");

                try{startActivityForResult(intent,101);}catch(Exception e){chooser.onReceiveValue(null);chooser=null;message("Não foi possível abrir o seletor de arquivos.");}return true;

            }

            @Override public boolean onJsAlert(WebView view,String url,String text,JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(text).setPositiveButton("OK",(d,w)->result.confirm()).setOnCancelListener(d->result.cancel()).show();return true;}

        });

        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->handleBack());

        captureSharedFile(getIntent());
        web.loadUrl("https://"+HOST+"/index.html");

        getWindow().getDecorView().post(this::enterImmersiveMode);

    }

    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);captureSharedFile(intent);runPerformanceCheck();runInputCheck();}

    // Explicit diagnostic intent: no note text, images or personal data.
    private void runInputCheck(){
        if(!getIntent().getBooleanExtra("permutaInputCheck",false))return;
        getIntent().removeExtra("permutaInputCheck");
        web.postDelayed(()->web.evaluateJavascript("(()=>{if(typeof getPreferences!=='function')return;console.error('PERMUTA_INPUT_CHECK '+JSON.stringify({capabilities:JSON.parse(PermutaAndroid.getInputCapabilities()),mode:androidInputMode,stylus:androidStylusAvailable,fingerInk:androidFingerInk(),tool:tool,temporary:!!temporaryPenTool,contact:nativePenContactActive,editing:!!textEditing,view:typeof book!=='undefined'&&book?book.view:null,counts:typeof book!=='undefined'&&book?book.layers.map(l=>l.objects.reduce((v,o)=>(v[o.type]=(v[o.type]||0)+1,v),{})):[]}));})()",null),900);
    }

    private void runPerformanceCheck(){if(!getIntent().getBooleanExtra("permutaPerformance",false))return;String file="navigation".equals(getIntent().getStringExtra("permutaPerformanceMode"))?"navigation-check.js":"performance-check.js";getIntent().removeExtra("permutaPerformance");web.postDelayed(()->{try(InputStream in=getAssets().open(file)){web.evaluateJavascript(new String(readAll(in),StandardCharsets.UTF_8),null);}catch(Exception ex){android.util.Log.e("PermutaPerf","Benchmark unavailable",ex);}},1200);}

    private boolean isStylusMotion(android.view.MotionEvent event){return event.getPointerCount()>0&&(event.getToolType(0)==android.view.MotionEvent.TOOL_TYPE_STYLUS||event.isFromSource(android.view.InputDevice.SOURCE_STYLUS));}
    private void setPenButtonState(boolean pressed){if(!penShortcutsActive||pressed==lastPenButton)return;if(!pressed)flushPenMotion();lastPenButton=pressed;web.evaluateJavascript("window.permutaNativePenButton&&window.permutaNativePenButton("+pressed+")",null);}
    private void notifyPenButton(android.view.MotionEvent event){if(!penShortcutsActive||web==null||!isStylusMotion(event))return;int action=event.getActionMasked(),mask=android.view.MotionEvent.BUTTON_STYLUS_PRIMARY|android.view.MotionEvent.BUTTON_STYLUS_SECONDARY|android.view.MotionEvent.BUTTON_SECONDARY;if(action==android.view.MotionEvent.ACTION_BUTTON_RELEASE&&(event.getActionButton()&mask)!=0||action==android.view.MotionEvent.ACTION_HOVER_EXIT||action==android.view.MotionEvent.ACTION_CANCEL){setPenButtonState(!heldPenKeys.isEmpty());return;}boolean pressed=(event.getButtonState()&mask)!=0||action==android.view.MotionEvent.ACTION_BUTTON_PRESS&&(event.getActionButton()&mask)!=0;if(!pressed&&lastPenButton&&(action==android.view.MotionEvent.ACTION_DOWN||action==android.view.MotionEvent.ACTION_MOVE||action==android.view.MotionEvent.ACTION_UP))return;setPenButtonState(pressed||!heldPenKeys.isEmpty());}
    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event){notifyPenButton(event);if(penShortcutsActive&&isStylusMotion(event)&&(event.getActionMasked()==android.view.MotionEvent.ACTION_BUTTON_PRESS||event.getActionMasked()==android.view.MotionEvent.ACTION_BUTTON_RELEASE))return true;return super.dispatchGenericMotionEvent(event);}
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){notifyPenButton(event);notifyPenContact(event);trackTwoFingerShortcut(event);return super.dispatchTouchEvent(event);}
    @Override public boolean dispatchKeyEvent(android.view.KeyEvent event){
        int code=event.getKeyCode();android.view.InputDevice device=event.getDevice();
        boolean stylus=event.isFromSource(android.view.InputDevice.SOURCE_STYLUS)||device!=null&&device.supportsSource(android.view.InputDevice.SOURCE_STYLUS);
        boolean keyboard=device!=null&&device.isExternal()&&device.getKeyboardType()==android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC;
        if(penShortcutsActive&&PenButtonKeys.recognizes(code,stylus,keyboard,device==null?"":device.getName(),Build.MANUFACTURER+" "+Build.BRAND,penCompatibilityMode)){
            if(event.getRepeatCount()==0){if(event.getAction()==android.view.KeyEvent.ACTION_DOWN)heldPenKeys.add(code);else if(event.getAction()==android.view.KeyEvent.ACTION_UP)heldPenKeys.remove(code);setPenButtonState(!heldPenKeys.isEmpty());}return true;
        }return super.dispatchKeyEvent(event);
    }

    private void notifyPenContact(android.view.MotionEvent event){if((!penShortcutsActive&&!twoFingerShortcutsActive)||web==null||!isStylusMotion(event))return;int action=event.getActionMasked();
        if(action==android.view.MotionEvent.ACTION_MOVE){if(penShortcutsActive&&lastPenButton&&penContactActive)queuePenMotion(event);return;}
        if(action!=android.view.MotionEvent.ACTION_DOWN&&action!=android.view.MotionEvent.ACTION_UP&&action!=android.view.MotionEvent.ACTION_CANCEL)return;
        if(action==android.view.MotionEvent.ACTION_UP&&lastPenButton&&penContactActive)queuePenMotion(event);
        flushPenMotion();boolean down=action==android.view.MotionEvent.ACTION_DOWN;penContactActive=down;int[] origin=new int[2];web.getLocationInWindow(origin);float x=event.getX()-origin[0],y=event.getY()-origin[1];web.evaluateJavascript("window.permutaNativePenContact&&window.permutaNativePenContact("+down+","+x+","+y+")",null);}
    private boolean fingerPointer(android.view.MotionEvent event,int i){int type=event.getToolType(i);return type==android.view.MotionEvent.TOOL_TYPE_FINGER||type==android.view.MotionEvent.TOOL_TYPE_UNKNOWN&&event.isFromSource(android.view.InputDevice.SOURCE_TOUCHSCREEN)&&!event.isFromSource(android.view.InputDevice.SOURCE_STYLUS);}
    private void resetTwoFingerTap(){twoFingerTap.reset();}
    private void trackTwoFingerShortcut(android.view.MotionEvent event){if(!twoFingerShortcutsActive||web==null)return;for(int n=0;n<event.getPointerCount();n++)if(event.getToolType(n)==android.view.MotionEvent.TOOL_TYPE_STYLUS||event.getToolType(n)==android.view.MotionEvent.TOOL_TYPE_ERASER){resetTwoFingerTap();return;}java.util.ArrayList<Integer> indexes=new java.util.ArrayList<>();for(int i=0;i<event.getPointerCount();i++)if(fingerPointer(event,i))indexes.add(i);int count=indexes.size(),actionId=event.getPointerCount()>0&&fingerPointer(event,event.getActionIndex())?event.getPointerId(event.getActionIndex()):-1;int[] ids=new int[count],origin=new int[2];float[] xs=new float[count],ys=new float[count];web.getLocationInWindow(origin);for(int i=0;i<count;i++){int index=indexes.get(i);ids[i]=event.getPointerId(index);xs[i]=event.getX(index)-origin[0];ys[i]=event.getY(index)-origin[1];}float[] tap=twoFingerTap.update(event.getActionMasked(),actionId,ids,xs,ys,event.getEventTime(),getResources().getDisplayMetrics().density);if(tap!=null)web.post(()->web.evaluateJavascript("window.permutaNativeTwoFingerTap&&window.permutaNativeTwoFingerTap("+tap[0]+","+tap[1]+","+tap[2]+","+tap[3]+")",null));}
    private void captureSharedFile(Intent intent){if(intent==null)return;String action=intent.getAction();if(!Intent.ACTION_SEND.equals(action)&&!Intent.ACTION_VIEW.equals(action))return;Uri uri=Intent.ACTION_SEND.equals(action)?(Uri)intent.getParcelableExtra(Intent.EXTRA_STREAM):intent.getData();if(uri==null||!"content".equals(uri.getScheme()))return;new Thread(()->{JSONObject payload=new JSONObject();try{String name="Documento",mime=getContentResolver().getType(uri);try(android.database.Cursor cursor=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);}payload.put("name",name);boolean pdf="application/pdf".equals(mime)||name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf");payload.put("mime",pdf?"application/pdf":mime==null?"":mime);if(pdf){String id=java.util.UUID.randomUUID().toString();File temp=pdfSource(id,".tmp");long count=0;try(InputStream input=getContentResolver().openInputStream(uri);FileOutputStream output=new FileOutputStream(temp)){if(input==null)throw new IOException();byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))!=-1){count+=n;if(count>536870912)throw new IOException("PDF maior que 512 MB");output.write(buffer,0,n);}output.getFD().sync();}if(!temp.renameTo(pdfSource(id,"")))throw new IOException();payload.put("sourceId",id);payload.put("size",count);}else{try(InputStream input=getContentResolver().openInputStream(uri)){if(input==null)throw new IOException();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[32768];int n;while((n=input.read(buffer))!=-1){if(out.size()+n>64*1024*1024)throw new IOException();out.write(buffer,0,n);}payload.put("base64",Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP));}}}catch(Exception ex){try{payload.put("error","Não foi possível abrir o arquivo. PDFs podem ter até 512 MB.");}catch(Exception ignored){}}synchronized(stateLock){pendingSharedFile=payload.toString();}web.post(()->web.evaluateJavascript("window.permutaReceiveSharedFile&&window.permutaReceiveSharedFile()",null));},"Permuta-import").start();}

    private boolean openGallery(){

        // Samsung Gallery exposes its own album browser through ACTION_PICK.

        if("samsung".equalsIgnoreCase(Build.MANUFACTURER)){

            Intent gallery=new Intent(Intent.ACTION_PICK,android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);gallery.setType("image/*");gallery.setPackage("com.sec.android.gallery3d");gallery.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            try{startActivityForResult(gallery,101);return true;}catch(ActivityNotFoundException ignored){}

        }

        Intent picker=new Intent(Build.VERSION.SDK_INT>=33?android.provider.MediaStore.ACTION_PICK_IMAGES:Intent.ACTION_PICK);picker.setType("image/*");picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try{startActivityForResult(picker,101);return true;}catch(ActivityNotFoundException ignored){return false;}

    }

    private void enterImmersiveMode(){

        if(Build.VERSION.SDK_INT>=30){WindowInsetsController controller=getWindow().getInsetsController();if(controller!=null){controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);controller.hide(WindowInsets.Type.systemBars());}}

        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

    }

    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)enterImmersiveMode();}

    @Override protected void onResume(){super.onResume();getWindow().getDecorView().post(this::enterImmersiveMode);}

    private boolean isLocal(Uri uri){return "https".equals(uri.getScheme())&&HOST.equals(uri.getHost());}

    private WebResourceResponse response(int status,String reason,String mime,byte[] bytes){Map<String,String> headers=new HashMap<>();headers.put("Cache-Control","no-store");headers.put("Content-Security-Policy","default-src 'self'; script-src 'self' 'wasm-unsafe-eval'; worker-src 'self' blob:; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self' data:; connect-src 'self' https://api.github.com; object-src 'none'; base-uri 'none'");return new WebResourceResponse(mime,"UTF-8",status,reason,headers,new ByteArrayInputStream(bytes));}

    private static byte[] readAll(InputStream input)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[32768];int n;while((n=input.read(buffer))!=-1)out.write(buffer,0,n);return out.toByteArray();}

    private String validateState(String json)throws Exception{JSONObject data=new JSONObject(json);if(data.optInt("version")!=1||!(data.opt("books") instanceof JSONArray))throw new IOException("Biblioteca inválida");return json;}

    private String readLibrary()throws Exception{try(InputStream in=state.openRead()){return validateState(new String(readAll(in),StandardCharsets.UTF_8));}}

    private String error(String message){JSONObject value=new JSONObject();try{value.put("error",message);}catch(Exception ignored){}return value.toString();}

    public class StorageBridge {
        @JavascriptInterface public boolean isLibraryReady(){return libraryStartupReady;}
        @JavascriptInterface public void libraryReady(){runOnUiThread(()->web.postVisualStateCallback(1,new WebView.VisualStateCallback(){@Override public void onComplete(long requestId){libraryStartupReady=true;web.invalidate();nativeInkStartupSucceeded();}}));}

        @JavascriptInterface public boolean beginExportChunks(String token){if(token==null||!token.matches("[a-zA-Z0-9_-]{1,80}"))return false;try{File file=new File(getCacheDir(),"export-"+token+".tmp");try(FileOutputStream out=new FileOutputStream(file)){out.flush();}exportChunks.put(token,file);return true;}catch(Exception ex){return false;}}
        @JavascriptInterface public boolean appendExportChunks(String token,String data){try{File file=exportChunks.get(token);if(file==null)return false;byte[] bytes=Base64.decode(data,Base64.DEFAULT);if(file.length()+bytes.length>2147483647L)return false;try(FileOutputStream out=new FileOutputStream(file,true)){out.write(bytes);}return true;}catch(Exception ex){return false;}}
        @JavascriptInterface public void finishExportChunks(String token,String name,String mime){File file=exportChunks.remove(token);if(file==null)return;runOnUiThread(()->{if(exportBytes!=null||pendingExportFile!=null){file.delete();message("Conclua a exportação anterior.");return;}pendingExportFile=file;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(mime!=null&&mime.contains("/")?mime:"application/octet-stream");intent.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[\\\\/:*?\"<>|]","_"));try{startActivityForResult(intent,102);}catch(Exception ex){pendingExportFile=null;file.delete();message("Não foi possível exportar.");}});}
        @JavascriptInterface public boolean beginPdfSource(String id){try{try(FileOutputStream out=new FileOutputStream(pdfSource(id,".tmp"))){out.flush();}return true;}catch(Exception ex){return false;}}
        @JavascriptInterface public boolean appendPdfSource(String id,String data){try{byte[] bytes=Base64.decode(data,Base64.DEFAULT);File file=pdfSource(id,".tmp");if(file.length()+bytes.length>536870912)return false;try(FileOutputStream out=new FileOutputStream(file,true)){out.write(bytes);}return true;}catch(Exception ex){return false;}}
        @JavascriptInterface public boolean commitPdfSource(String id){try{return pdfSource(id,".tmp").renameTo(pdfSource(id,""));}catch(Exception ex){return false;}}
        @JavascriptInterface public void listGalleryRecent(String token,int offset){if(token==null||token.length()>80||offset<0)return;runOnUiThread(()->{if(!canReadImages()){recentGalleryToken=token;recentGalleryOffset=offset;requestPermissions(Build.VERSION.SDK_INT>=34?new String[]{imagePermission(),"android.permission.READ_MEDIA_VISUAL_USER_SELECTED"}:new String[]{imagePermission()},106);}else loadAlbumImages(token,offset,true);});}
        @JavascriptInterface public void listGalleryAlbums(String token){if(token==null||token.length()>80)return;runOnUiThread(()->{if(!canReadImages()){albumPermissionToken=token;requestPermissions(Build.VERSION.SDK_INT>=34?new String[]{imagePermission(),"android.permission.READ_MEDIA_VISUAL_USER_SELECTED"}:new String[]{imagePermission()},105);}else listAlbums(token);});}
        @JavascriptInterface public void setGallerySource(String token,String mode,String id,String name){if(token==null||token.length()>80||(!"album".equals(mode)&&!"all".equals(mode)))return;getPreferences(MODE_PRIVATE).edit().putString("galleryMode",mode).putString("galleryAlbum",id==null?"":id).putString("galleryAlbumName",name==null?"Álbum":name).apply();galleryFiles.clear();galleryMimes.clear();loadGalleryFolder(token,0);}
        @JavascriptInterface public void chooseGalleryFolder(String token){if(token==null||token.length()>80)return;runOnUiThread(()->{if(galleryFolderToken!=null)return;galleryFolderToken=token;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);try{String previous=getPreferences(MODE_PRIVATE).getString("galleryTree","");Uri initial=previous.isEmpty()?android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Pictures"):android.provider.DocumentsContract.buildDocumentUriUsingTree(Uri.parse(previous),android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(previous)));intent.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,initial);}catch(Exception ignored){}intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);try{startActivityForResult(intent,104);}catch(Exception ex){galleryFolderToken=null;JSONObject result=new JSONObject();try{result.put("error","Não foi possível abrir o seletor de pastas.");}catch(Exception ignored){}galleryResult(token,result);}});}
        @JavascriptInterface public void listGalleryFolder(String token,int offset){if(token!=null&&token.length()<=80&&offset>=0&&offset<5000)loadGalleryFolder(token,offset);}

        @JavascriptInterface public void openDownloadPage(){runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/PERMUTAmat/Permuta-openboard/releases/latest")));}catch(Exception ignored){}});}


        @JavascriptInterface public void listRecentImages(String token,boolean requestAccess){if(token==null||token.length()>80)return;runOnUiThread(()->{if(requestAccess&&!canReadImages()){if(recentPermissionToken!=null)return;recentPermissionToken=token;String[] permissions=Build.VERSION.SDK_INT>=34?new String[]{imagePermission(),"android.permission.READ_MEDIA_VISUAL_USER_SELECTED"}:new String[]{imagePermission()};requestPermissions(permissions,103);}else loadRecentImages(token);});}

        @JavascriptInterface public void listRecentImagesPage(String token,int offset){if(token==null||token.length()>80||offset<0||offset>100000)return;loadRecentImages(token,offset);}
        @JavascriptInterface public void setPenShortcutsEnabled(boolean enabled){penShortcutsActive=enabled;if(!enabled){lastPenButton=false;penContactActive=false;web.post(()->heldPenKeys.clear());web.post(()->web.evaluateJavascript("window.permutaNativePenContact&&window.permutaNativePenContact(false);window.permutaNativePenButton&&window.permutaNativePenButton(false)",null));}}
        @JavascriptInterface public String getInputCapabilities(){boolean stylus=false;for(int id:android.view.InputDevice.getDeviceIds()){android.view.InputDevice d=android.view.InputDevice.getDevice(id);if(d!=null&&d.supportsSource(android.view.InputDevice.SOURCE_STYLUS)){stylus=true;break;}}return "{\"stylus\":"+stylus+"}";}
        @JavascriptInterface public void setPenButtonCompatibility(String mode){penCompatibilityMode="xiaomi".equals(mode)?1:"standard".equals(mode)?2:0;}
        @JavascriptInterface public boolean hasNativePenContact(){return true;}
        @JavascriptInterface public boolean hasNativePenMotion(){return true;}
        @JavascriptInterface public void setTwoFingerShortcutEnabled(boolean enabled){twoFingerShortcutsActive=enabled;if(!enabled)runOnUiThread(()->resetTwoFingerTap());}
        @JavascriptInterface public String takeSharedFile(){synchronized(stateLock){String result=pendingSharedFile;pendingSharedFile=null;return result==null?"null":result;}}
        @JavascriptInterface public String readState(){synchronized(stateLock){

            try{if(!state.getBaseFile().exists()&&!new File(state.getBaseFile().getPath()+".bak").exists())return "{\"version\":1,\"books\":[]}";return readLibrary();}

            catch(Exception ex){try(InputStream in=new FileInputStream(previous)){String recovered=validateState(new String(readAll(in),StandardCharsets.UTF_8));FileOutputStream repair=null;try{repair=state.startWrite();repair.write(recovered.getBytes(StandardCharsets.UTF_8));state.finishWrite(repair);}catch(Exception failure){if(repair!=null)state.failWrite(repair);throw failure;}return recovered;}catch(Exception recovery){storageBlocked=true;return error("Não foi possível recuperar os quadros. Não reinstale o aplicativo; preserve seus dados.");}}

        }}

        @JavascriptInterface public boolean hasNativeInkPreview(){return inkPresenter!=null;}
        @JavascriptInterface public String nativeInkFallbackReason(){return nativeInkFallbackReason;}
        @JavascriptInterface public boolean presentInk(String json){final InkPresenter presenter=inkPresenter;if(presenter==null)return false;try{return presenter.present(json);}catch(Throwable error){disableNativeInk("presentation_failed",error);return false;}}
        @JavascriptInterface public void finishInk(String id){if(inkPresenter!=null)inkPresenter.finish(id);}
        @JavascriptInterface public void cancelInk(){if(inkPresenter!=null)inkPresenter.cancel();}
        @JavascriptInterface public String inkDiagnostics(){return inkPresenter==null?"{}":inkPresenter.diagnostics();}
        @JavascriptInterface public void configureInkPreview(String json){if(inkPresenter!=null)inkPresenter.configure(json);}
        @JavascriptInterface public void writeStateAsync(String token,String json){new Thread(()->{String result=writeState(json);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())web.evaluateJavascript("window.permutaStorageDone&&window.permutaStorageDone("+JSONObject.quote(token)+","+result+")",null);});},"Permuta-save").start();}

        @JavascriptInterface public boolean beginStateChunks(String token,int length){synchronized(stateChunksLock){if(storageBlocked||token==null||length<0)return false;stateChunksToken=token;stateChunks=new ArrayList<>();stateChunksLength=length;stateChunksReceived=0;return true;}}
        @JavascriptInterface public boolean appendStateChunks(String token,String chunk){synchronized(stateChunksLock){if(!Objects.equals(token,stateChunksToken)||stateChunks==null||chunk==null||chunk.length()>65536||chunk.length()>stateChunksLength-stateChunksReceived)return false;stateChunks.add(chunk);stateChunksReceived+=chunk.length();return true;}}
        @JavascriptInterface public void cancelStateChunks(String token){synchronized(stateChunksLock){if(Objects.equals(token,stateChunksToken)){stateChunks=null;stateChunksToken=null;}}}
        @JavascriptInterface public void finishStateChunks(String token){
            final ArrayList<String> chunks;final int length;
            synchronized(stateChunksLock){if(!Objects.equals(token,stateChunksToken)||stateChunks==null||stateChunksReceived!=stateChunksLength)throw new IllegalStateException("Salvamento incompleto");chunks=stateChunks;length=stateChunksLength;stateChunks=null;stateChunksToken=null;}
            new Thread(()->{String result;try{StringBuilder json=new StringBuilder(length);for(String chunk:chunks)json.append(chunk);chunks.clear();result=writeState(json.toString());}catch(Exception ex){result=error("Não foi possível salvar os quadros.");}final String reply=result;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())web.evaluateJavascript("window.permutaStorageDone&&window.permutaStorageDone("+JSONObject.quote(token)+","+reply+")",null);});},"Permuta-save").start();
        }

        @JavascriptInterface public String writeState(String json){synchronized(stateLock){if(storageBlocked)return error("Salvamento bloqueado para preservar os dados existentes.");FileOutputStream out=null;try{validateState(json);if(state.getBaseFile().exists()){String last=readLibrary();AtomicFile backup=new AtomicFile(previous);FileOutputStream old=null;try{old=backup.startWrite();old.write(last.getBytes(StandardCharsets.UTF_8));backup.finishWrite(old);}catch(Exception failure){if(old!=null)backup.failWrite(old);throw failure;}}out=state.startWrite();out.write(json.getBytes(StandardCharsets.UTF_8));state.finishWrite(out);return "{\"saved\":true}";}catch(Exception ex){if(out!=null)state.failWrite(out);return error("Não foi possível salvar os quadros.");}}}

        @JavascriptInterface public void exportFile(String name,String mime,String encoded){try{byte[] data=Base64.decode(encoded,Base64.DEFAULT);runOnUiThread(()->{if(exportBytes!=null){message("Conclua a exportação anterior.");return;}exportBytes=data;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(mime!=null&&mime.contains("/")?mime:"application/octet-stream");intent.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[\\\\/:*?\"<>|]","_"));try{startActivityForResult(intent,102);}catch(Exception e){exportBytes=null;message("Não foi possível exportar.");}});}catch(Exception e){message("Não foi possível preparar o backup.");}}

        @JavascriptInterface public void copyObjects(String text){if(text==null||!text.startsWith("PERMUTA_OPENBOARD_OBJECTS_V1\n")||text.length()>400000)return;runOnUiThread(()->{try{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText("Permuta Openboard",text));}catch(Exception ex){android.util.Log.e("PermutaClipboard","Copy failed",ex);}});}

        @JavascriptInterface public String readObjectsClipboard(){try{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData clip=clipboard.getPrimaryClip();if(clip==null||clip.getItemCount()==0||clip.getItemAt(0).getText()==null)return "";String text=clip.getItemAt(0).getText().toString();return text.startsWith("PERMUTA_OPENBOARD_OBJECTS_V1\n")?text:"";}catch(Exception ex){return "";}}

        @JavascriptInterface public void closeApp(){runOnUiThread(()->MainActivity.this.finish());}

    }

    private void message(String text){runOnUiThread(()->Toast.makeText(this,text,Toast.LENGTH_LONG).show());}

    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==104&&galleryFolderToken!=null){String token=galleryFolderToken;galleryFolderToken=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null){try{Uri tree=data.getData();getContentResolver().takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);String old=getPreferences(MODE_PRIVATE).getString("galleryTree","");getPreferences(MODE_PRIVATE).edit().putString("galleryTree",tree.toString()).putString("galleryMode","folder").apply();galleryFiles.clear();galleryMimes.clear();if(!old.isEmpty()&&!old.equals(tree.toString()))try{getContentResolver().releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}loadGalleryFolder(token,0);}catch(Exception ex){JSONObject reply=new JSONObject();try{reply.put("error","Autorize uma pasta acessível pelo seletor do Android.");}catch(Exception ignored){}galleryResult(token,reply);}}else{JSONObject reply=new JSONObject();try{reply.put("cancelled",true);}catch(Exception ignored){}galleryResult(token,reply);}}if(request==101&&chooser!=null){Uri[] chosen=null;if(result==RESULT_OK&&data!=null){if(data.getClipData()!=null){android.content.ClipData clips=data.getClipData();chosen=new Uri[clips.getItemCount()];for(int i=0;i<chosen.length;i++)chosen[i]=clips.getItemAt(i).getUri();}else if(data.getData()!=null)chosen=new Uri[]{data.getData()};}chooser.onReceiveValue(chosen);chooser=null;}if(request==102&&pendingExportFile!=null){File file=pendingExportFile;pendingExportFile=null;if(result==RESULT_OK&&data!=null){Uri target=data.getData();new Thread(()->{try(InputStream input=new FileInputStream(file);OutputStream output=getContentResolver().openOutputStream(target)){if(output==null)throw new IOException();byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))!=-1)output.write(buffer,0,n);message("Arquivo salvo.");}catch(Exception ex){message("Falha ao salvar o arquivo.");}finally{file.delete();}},"Permuta-export-stream").start();}else file.delete();return;}if(request==102){byte[] bytes=exportBytes;exportBytes=null;if(result==RESULT_OK&&data!=null&&bytes!=null){Uri uri=data.getData();new Thread(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(bytes);message("Arquivo salvo.");}catch(Exception e){message("Falha ao salvar o arquivo.");}},"Permuta-export").start();}}}

    @Override protected void onPause(){try{if(inkPresenter!=null)inkPresenter.cancel();}catch(Throwable error){disableNativeInk("pause_failed",error);}if(isFinishing()&&libraryStartupReady){nativeInkStartupPrefs().edit().putBoolean("pending",false).apply();}heldPenKeys.clear();flushPenMotion();penContactActive=false;resetTwoFingerTap();web.evaluateJavascript("window.permutaNativePenContact&&window.permutaNativePenContact(false)",null);if(lastPenButton)setPenButtonState(false);web.evaluateJavascript("if(typeof persist==='function')persist(true)",null);super.onPause();}

    private void handleBack(){web.evaluateJavascript("window.permutaAndroidBack?window.permutaAndroidBack():false",null);}

    @Override public void onBackPressed(){handleBack();}

    @Override protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);web.removeJavascriptInterface("PermutaAndroid");web.destroy();super.onDestroy();}

}

