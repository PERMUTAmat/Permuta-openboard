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

    private WebView web;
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

    private AtomicFile state;

    private File previous;

    private boolean storageBlocked=false;

    private final java.util.concurrent.ConcurrentHashMap<String,Uri> recentImages=new java.util.concurrent.ConcurrentHashMap<>();

    private String recentPermissionToken=null;

    private String imagePermission(){return Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_IMAGES":"android.permission.READ_EXTERNAL_STORAGE";}

    private boolean canReadImages(){return checkSelfPermission(imagePermission())==android.content.pm.PackageManager.PERMISSION_GRANTED||(Build.VERSION.SDK_INT>=34&&checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")==android.content.pm.PackageManager.PERMISSION_GRANTED);}

    private void recentResult(String token,JSONObject data){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())web.evaluateJavascript("window.permutaRecentImagesDone&&window.permutaRecentImagesDone("+JSONObject.quote(token)+","+data.toString()+")",null);});}

    private void loadRecentImages(String token){loadRecentImages(token,0);}
    private void loadRecentImages(String token,int offset){new Thread(()->{JSONObject result=new JSONObject();JSONArray images=new JSONArray();try{if(!canReadImages()){result.put("permission",false);}else{result.put("permission",true);Uri collection=android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        // Explicit SQL sort is honored by Samsung MediaProvider; bundle sort hints were ignored.
        try(android.database.Cursor cursor=getContentResolver().query(collection,new String[]{"_id","_display_name"},null,null,"date_added DESC, _id DESC")){int count=0,next=offset;if(cursor!=null){cursor.moveToPosition(offset-1);while(cursor.moveToNext()&&count<24){long id=cursor.getLong(0);Uri uri=ContentUris.withAppendedId(collection,id);String key="media-"+id;recentImages.put(key,uri);JSONObject image=new JSONObject();image.put("id",key);image.put("name",cursor.getString(1));image.put("thumbnail","/recent-thumb/"+key);images.put(image);count++;next=cursor.getPosition()+1;if(count==24)break;}result.put("hasMore",next<cursor.getCount());result.put("nextOffset",next);}}
        }result.put("images",images);}catch(Exception ex){try{result.put("error","Não foi possível carregar as imagens recentes.");}catch(Exception ignored){}}recentResult(token,result);},"Permuta-recent-images").start();}
    private byte[] recentThumbnail(Uri image)throws IOException{android.graphics.Bitmap bitmap=Build.VERSION.SDK_INT>=29?getContentResolver().loadThumbnail(image,new android.util.Size(512,512),null):android.provider.MediaStore.Images.Thumbnails.getThumbnail(getContentResolver(),ContentUris.parseId(image),android.provider.MediaStore.Images.Thumbnails.MINI_KIND,null);if(bitmap==null)throw new IOException("Thumbnail unavailable");try{ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);return out.toByteArray();}finally{bitmap.recycle();}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request==103){String token=recentPermissionToken;recentPermissionToken=null;if(token!=null)loadRecentImages(token);}}

    private byte[] readImageLimited(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1){if(out.size()+n>30*1024*1024)throw new IOException("Image too large");out.write(buf,0,n);}return out.toByteArray();}





    @Override public void onCreate(Bundle saved) {

        super.onCreate(saved);

        state=new AtomicFile(new File(getFilesDir(),"biblioteca.json"));

        previous=new File(getFilesDir(),"biblioteca-anterior.json");

        getWindow().setStatusBarColor(Color.TRANSPARENT);

        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);

        WindowManager.LayoutParams windowParams=getWindow().getAttributes();windowParams.preferredRefreshRate=60f;getWindow().setAttributes(windowParams);

        FrameLayout root=new FrameLayout(this);

        root.setBackgroundColor(Color.WHITE);

        root.setOnApplyWindowInsetsListener((v,insets)->{

            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets cutout=insets.getInsets(WindowInsets.Type.displayCutout()),keyboard=insets.getInsets(WindowInsets.Type.ime());v.setPadding(cutout.left,cutout.top,cutout.right,Math.max(cutout.bottom,keyboard.bottom));}

            else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());

            return insets;

        });

        web=new WebView(this);if(Build.VERSION.SDK_INT>=33){web.setAutoHandwritingEnabled(false);root.setAutoHandwritingEnabled(false);}root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);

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

                String path=uri.getPath();if(path!=null&&(path.startsWith("/recent-image/")||path.startsWith("/recent-thumb/"))){boolean thumbnail=path.startsWith("/recent-thumb/");Uri image=recentImages.get(path.substring(thumbnail?"/recent-thumb/".length():"/recent-image/".length()));if(image==null)return response(404,"Not Found","text/plain",new byte[0]);try{if(thumbnail)return response(200,"OK","image/png",recentThumbnail(image));try(InputStream input=getContentResolver().openInputStream(image)){String mime=getContentResolver().getType(image);if(input==null||mime==null||!mime.startsWith("image/"))throw new IOException();return response(200,"OK",mime,readImageLimited(input));}}catch(Exception ex){return response(403,"Unavailable","text/plain",new byte[0]);}}if("/".equals(path))path="/index.html";

                Map<String,String> types=new HashMap<>();types.put("index.html","text/html");types.put("app.js","text/javascript");types.put("update-check.js","text/javascript");types.put("geometry.js","text/javascript");types.put("style.css","text/css");types.put("android-storage.js","text/javascript");types.put("android-ui.js","text/javascript");types.put("android-navigation.js","text/javascript");types.put("android.css","text/css");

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

                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(images?"image/*":accepted!=null&&accepted.length==1&&"application/pdf".equals(accepted[0])?"application/pdf":"*/*");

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
    private void captureSharedFile(Intent intent){if(intent==null)return;String action=intent.getAction();if(!Intent.ACTION_SEND.equals(action)&&!Intent.ACTION_VIEW.equals(action))return;Uri uri=Intent.ACTION_SEND.equals(action)?(Uri)intent.getParcelableExtra(Intent.EXTRA_STREAM):intent.getData();if(uri==null||!"content".equals(uri.getScheme()))return;new Thread(()->{JSONObject payload=new JSONObject();try{String name="Documento",mime=getContentResolver().getType(uri);try(android.database.Cursor cursor=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);}byte[] bytes;try(InputStream input=getContentResolver().openInputStream(uri)){if(input==null)throw new IOException();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[32768];int n;while((n=input.read(buffer))!=-1){if(out.size()+n>64*1024*1024)throw new IOException("Arquivo maior que 64 MB");out.write(buffer,0,n);}bytes=out.toByteArray();}payload.put("name",name);payload.put("mime",mime==null?"":mime);payload.put("base64",android.util.Base64.encodeToString(bytes,android.util.Base64.NO_WRAP));}catch(Exception ex){try{payload.put("error","Não foi possível abrir o arquivo compartilhado. Salve-o como PDF ou imagem e use Importar.");}catch(Exception ignored){}}synchronized(stateLock){pendingSharedFile=payload.toString();}web.post(()->web.evaluateJavascript("window.permutaReceiveSharedFile&&window.permutaReceiveSharedFile()",null));},"Permuta-import").start();}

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

        @JavascriptInterface public void writeStateAsync(String token,String json){new Thread(()->{String result=writeState(json);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())web.evaluateJavascript("window.permutaStorageDone&&window.permutaStorageDone("+JSONObject.quote(token)+","+result+")",null);});},"Permuta-save").start();}

        @JavascriptInterface public String writeState(String json){synchronized(stateLock){if(storageBlocked)return error("Salvamento bloqueado para preservar os dados existentes.");FileOutputStream out=null;try{validateState(json);if(state.getBaseFile().exists()){String last=readLibrary();AtomicFile backup=new AtomicFile(previous);FileOutputStream old=null;try{old=backup.startWrite();old.write(last.getBytes(StandardCharsets.UTF_8));backup.finishWrite(old);}catch(Exception failure){if(old!=null)backup.failWrite(old);throw failure;}}out=state.startWrite();out.write(json.getBytes(StandardCharsets.UTF_8));state.finishWrite(out);return "{\"saved\":true}";}catch(Exception ex){if(out!=null)state.failWrite(out);return error("Não foi possível salvar os quadros.");}}}

        @JavascriptInterface public void exportFile(String name,String mime,String encoded){try{byte[] data=Base64.decode(encoded,Base64.DEFAULT);runOnUiThread(()->{if(exportBytes!=null){message("Conclua a exportação anterior.");return;}exportBytes=data;Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType(mime!=null&&mime.contains("/")?mime:"application/octet-stream");intent.putExtra(Intent.EXTRA_TITLE,name.replaceAll("[\\\\/:*?\"<>|]","_"));try{startActivityForResult(intent,102);}catch(Exception e){exportBytes=null;message("Não foi possível exportar.");}});}catch(Exception e){message("Não foi possível preparar o backup.");}}

        @JavascriptInterface public void copyObjects(String text){if(text==null||!text.startsWith("PERMUTA_OPENBOARD_OBJECTS_V1\n")||text.length()>400000)return;runOnUiThread(()->{try{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText("Permuta Openboard",text));}catch(Exception ex){android.util.Log.e("PermutaClipboard","Copy failed",ex);}});}

        @JavascriptInterface public String readObjectsClipboard(){try{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData clip=clipboard.getPrimaryClip();if(clip==null||clip.getItemCount()==0||clip.getItemAt(0).getText()==null)return "";String text=clip.getItemAt(0).getText().toString();return text.startsWith("PERMUTA_OPENBOARD_OBJECTS_V1\n")?text:"";}catch(Exception ex){return "";}}

        @JavascriptInterface public void closeApp(){runOnUiThread(()->MainActivity.this.finish());}

    }

    private void message(String text){runOnUiThread(()->Toast.makeText(this,text,Toast.LENGTH_LONG).show());}

    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==101&&chooser!=null){chooser.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);chooser=null;}if(request==102){byte[] bytes=exportBytes;exportBytes=null;if(result==RESULT_OK&&data!=null&&bytes!=null){Uri uri=data.getData();new Thread(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException();out.write(bytes);message("Arquivo salvo.");}catch(Exception e){message("Falha ao salvar o arquivo.");}},"Permuta-export").start();}}}

    @Override protected void onPause(){heldPenKeys.clear();flushPenMotion();penContactActive=false;resetTwoFingerTap();web.evaluateJavascript("window.permutaNativePenContact&&window.permutaNativePenContact(false)",null);if(lastPenButton)setPenButtonState(false);web.evaluateJavascript("if(typeof persist==='function')persist(true)",null);super.onPause();}

    private void handleBack(){web.evaluateJavascript("window.permutaAndroidBack?window.permutaAndroidBack():false",null);}

    @Override public void onBackPressed(){handleBack();}

    @Override protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);web.removeJavascriptInterface("PermutaAndroid");web.destroy();super.onDestroy();}

}

