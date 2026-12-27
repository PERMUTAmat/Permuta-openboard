package org.permuta.openboard;

import android.app.Activity;
import android.graphics.*;
import android.view.*;
import android.webkit.WebView;
import android.widget.FrameLayout;
import androidx.graphics.lowlatency.LowLatencyCanvasView;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import org.json.*;

/* Presentation only: geometry is produced by the existing JavaScript ink engine. */
public final class NativeInkPreview implements MainActivity.InkPresenter {
    private final LowLatencyCanvasView view;
    private final WebView web;
    private final ConcurrentLinkedQueue<JSONObject> pending=new ConcurrentLinkedQueue<>();
    private static final class Stroke {final Path stable=new Path();JSONObject data;Bitmap raster;Canvas rasterCanvas;final RectF rasterBounds=new RectF();int commands=0;}
    private static final class DrawStroke {final Path path;final JSONObject data;final Stroke owner;DrawStroke(Path p,JSONObject d,Stroke s){path=p;data=d;owner=s;}}
    private final LinkedHashMap<String,Stroke> strokes=new LinkedHashMap<>();
    private final ConcurrentLinkedQueue<String> retired=new ConcurrentLinkedQueue<>();
    private final AtomicLong generation=new AtomicLong(),lifecycle=new AtomicLong();
    private volatile boolean resetRequested=false;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint copyPaint=new Paint();
    private final Rect previousInk=new Rect();
    private final RectF coverageDamage=new RectF();
    private Bitmap scratch;
    private Canvas scratchCanvas;
    private static final class Raster {final Bitmap bitmap;final Canvas canvas;Raster(int w,int h){bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);canvas=new Canvas(bitmap);}}
    private final ArrayList<Raster> rasters=new ArrayList<>();
    private volatile boolean adaptiveRaster=false,skipIdleDraws=false,clearHidden=false;
    private final Object metricsLock=new Object();
    private final double[] drawTimes=new double[512];
    private long drawCount=0,emptyDraws=0,packetCount=0,finishCount=0,retireCount=0,errorCount=0,skipCount=0;
    private int liveCount=0,maxLive=0,scratchWidth=0,scratchHeight=0,lastDirtyArea=0;
    private volatile String submittedId="";
    private long fence=0;

    public NativeInkPreview(Activity activity,WebView browser,FrameLayout root){
        web=browser;view=new LowLatencyCanvasView(activity,null,0);
        // The WebView owns committed ink. Do not also draw this view's bitmap.
        view.setWillNotDraw(true);
        view.setClickable(false);view.setFocusable(false);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        view.setRenderCallback(new LowLatencyCanvasView.Callback(){
            @Override public void onRedrawRequested(Canvas c,int w,int h){draw(c);}
            @Override public void onDrawFrontBufferedLayer(Canvas c,int w,int h){draw(c);}
        });
        copyPaint.setBlendMode(BlendMode.SRC);
        root.addView(view,new FrameLayout.LayoutParams(-1,-1));
    }
    private static void append(Path path,JSONArray commands)throws JSONException{
        for(int i=0;i<commands.length();){int op=commands.getInt(i++);
            if(op==0){path.moveTo((float)commands.getDouble(i++),(float)commands.getDouble(i++));}
            else if(op==1){path.lineTo((float)commands.getDouble(i++),(float)commands.getDouble(i++));}
            else if(op==4)path.close();
            else if(op==2||op==3){float x=(float)commands.getDouble(i++),y=(float)commands.getDouble(i++),rx=(float)commands.getDouble(i++),ry=op==2?(float)commands.getDouble(i++):rx,angle=op==2?(float)commands.getDouble(i++):0;Path oval=new Path();oval.addOval(x-rx,y-ry,x+rx,y+ry,Path.Direction.CW);if(angle!=0){Matrix m=new Matrix();m.setRotate(angle*180f/(float)Math.PI,x,y);oval.transform(m);}path.addPath(oval);}
            else throw new JSONException("Unknown ink command");
        }
    }
    // Cache coverage only for long previews; short handwriting keeps the validated vector path.
    // Document points and final WebView geometry remain untouched. Apply opacity once to prefix + live tail.
    private void cacheCoverage(Stroke stroke,Path path,JSONObject data)throws JSONException{
        JSONArray m=data.getJSONArray("matrix"),r=data.getJSONArray("rect");float tx=(float)m.getDouble(0),ty=(float)m.getDouble(1),z=(float)m.getDouble(2);
        RectF b=new RectF();path.computeBounds(b,false);b.set(b.left*z+tx,b.top*z+ty,b.right*z+tx,b.bottom*z+ty);stroke.rasterBounds.union(b);coverageDamage.union(b);
        Canvas c=stroke.rasterCanvas;int saved=c.save();try{c.clipRect((float)r.getDouble(0),(float)r.getDouble(1),(float)r.getDouble(2),(float)r.getDouble(3));c.translate(tx,ty);c.scale(z,z);
        JSONArray clips=data.optJSONArray("clips");if(clips!=null){Path clip=new Path();for(int i=0;i<clips.length();i++){JSONArray a=clips.getJSONArray(i);float x=(float)a.getDouble(0),y=(float)a.getDouble(1);clip.addRect(x,y,x+(float)a.getDouble(2),y+(float)a.getDouble(3),Path.Direction.CW);}c.clipPath(clip);}
        paint.setColor(Color.WHITE);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);c.drawPath(path,paint);}finally{c.restoreToCount(saved);}
    }
    private void tailDamage(JSONObject data)throws JSONException{if(data==null)return;Path tail=new Path();append(tail,data.getJSONArray("tail"));if(tail.isEmpty())return;RectF b=new RectF();tail.computeBounds(b,false);JSONArray m=data.getJSONArray("matrix");float x=(float)m.getDouble(0),y=(float)m.getDouble(1),z=(float)m.getDouble(2);b.set(b.left*z+x,b.top*z+y,b.right*z+x,b.bottom*z+y);coverageDamage.union(b);}
    private void draw(Canvas canvas){
        final long started=System.nanoTime();
        try{
            boolean changed=resetRequested,fullPatch=resetRequested;coverageDamage.setEmpty();
            if(resetRequested){strokes.clear();resetRequested=false;}
            JSONObject next;
            while((next=pending.poll())!=null){changed=true;String id=next.getString("id");Stroke stroke=strokes.get(id);if(stroke==null){stroke=new Stroke();strokes.put(id,stroke);}tailDamage(stroke.data);tailDamage(next);if(next.optBoolean("reset")){fullPatch=true;stroke.stable.reset();if(stroke.raster!=null)stroke.raster.eraseColor(Color.TRANSPARENT);stroke.rasterBounds.setEmpty();stroke.commands=0;}JSONArray prefix=next.getJSONArray("prefix");stroke.commands+=prefix.length();if(stroke.raster==null){append(stroke.stable,prefix);if(stroke.commands>8192){stroke.raster=Bitmap.createBitmap(canvas.getWidth(),canvas.getHeight(),Bitmap.Config.ARGB_8888);stroke.rasterCanvas=new Canvas(stroke.raster);cacheCoverage(stroke,stroke.stable,next);stroke.stable.reset();}}else if(prefix.length()>0){Path patch=new Path();append(patch,prefix);cacheCoverage(stroke,patch,next);}stroke.data=next;}
            String retiredId;while((retiredId=retired.poll())!=null){changed=true;fullPatch=true;strokes.remove(retiredId);synchronized(metricsLock){retireCount++;}}
            synchronized(metricsLock){liveCount=strokes.size();maxLive=Math.max(maxLive,liveCount);}
            if(strokes.isEmpty()){synchronized(metricsLock){emptyDraws++;}final long expected=generation.get();web.post(()->{if(expected==generation.get()&&submittedId.isEmpty()){view.cancel();if(clearHidden)view.clear();}});return;}
            if(skipIdleDraws&&!changed){synchronized(metricsLock){skipCount++;}return;}
            ArrayList<DrawStroke> scene=new ArrayList<>();Rect ink=new Rect();
            for(Stroke stroke:strokes.values()){
                JSONObject data=stroke.data;if(data==null)continue;Path path=new Path(stroke.stable);append(path,data.getJSONArray("tail"));scene.add(new DrawStroke(path,data,stroke));
                JSONArray m=data.getJSONArray("matrix");float tx=(float)m.getDouble(0),ty=(float)m.getDouble(1),scale=(float)m.getDouble(2);
                RectF bounds=new RectF();path.computeBounds(bounds,false);bounds.set(bounds.left*scale+tx,bounds.top*scale+ty,bounds.right*scale+tx,bounds.bottom*scale+ty);
                if(stroke.raster!=null)bounds.union(stroke.rasterBounds);
                int pad=3+(data.optBoolean("stroke")?(int)Math.ceil(data.getDouble("size")*scale/2):0);
                Rect rect=new Rect((int)Math.floor(bounds.left)-pad,(int)Math.floor(bounds.top)-pad,(int)Math.ceil(bounds.right)+pad,(int)Math.ceil(bounds.bottom)+pad);
                if(ink.isEmpty())ink.set(rect);else ink.union(rect);
            }
            Rect dirty=new Rect(ink);if(!previousInk.isEmpty())dirty.union(previousInk);
            if(!fullPatch&&strokes.size()==1&&strokes.values().iterator().next().raster!=null&&!coverageDamage.isEmpty())dirty.set((int)Math.floor(coverageDamage.left)-4,(int)Math.floor(coverageDamage.top)-4,(int)Math.ceil(coverageDamage.right)+4,(int)Math.ceil(coverageDamage.bottom)+4);
            if(!dirty.intersect(0,0,canvas.getWidth(),canvas.getHeight()))return;
            int width=dirty.width(),height=dirty.height();
            if(adaptiveRaster){
                int rw=Math.min(canvas.getWidth(),(width+127)/128*128),rh=Math.min(canvas.getHeight(),(height+127)/128*128);
                Raster chosen=null;
                for(Raster raster:rasters)if(raster.bitmap.getWidth()>=width&&raster.bitmap.getHeight()>=height&&raster.bitmap.getWidth()*raster.bitmap.getHeight()<=rw*rh*2&&(chosen==null||raster.bitmap.getAllocationByteCount()<chosen.bitmap.getAllocationByteCount()))chosen=raster;
                if(chosen==null){chosen=new Raster(rw,rh);rasters.add(chosen);if(rasters.size()>3)rasters.remove(0);}
                scratch=chosen.bitmap;scratchCanvas=chosen.canvas;
            }else if(scratch==null||scratch.getWidth()<width||scratch.getHeight()<height){
                // Grow in bounded blocks; old bitmap stays owned by any queued GPU draw.
                scratch=Bitmap.createBitmap(Math.min(canvas.getWidth(),(width+127)/128*128),Math.min(canvas.getHeight(),(height+127)/128*128),Bitmap.Config.ARGB_8888);
                scratchCanvas=new Canvas(scratch);
            }
            synchronized(metricsLock){scratchWidth=scratch.getWidth();scratchHeight=scratch.getHeight();lastDirtyArea=width*height;}
            Canvas target=scratchCanvas;
            int clearSave=target.save();if(adaptiveRaster)target.clipRect(0,0,width,height);target.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);target.restoreToCount(clearSave);
            for(DrawStroke item:scene){
                JSONObject data=item.data;JSONArray r=data.getJSONArray("rect"),m=data.getJSONArray("matrix");
                int save=target.save();try{
                    target.translate(-dirty.left,-dirty.top);
                    target.clipRect((float)r.getDouble(0),(float)r.getDouble(1),(float)r.getDouble(2),(float)r.getDouble(3));
                    target.translate((float)m.getDouble(0),(float)m.getDouble(1));target.scale((float)m.getDouble(2),(float)m.getDouble(2));
                    JSONArray clips=data.optJSONArray("clips");if(clips!=null){Path clip=new Path();for(int i=0;i<clips.length();i++){JSONArray rect=clips.getJSONArray(i);float x=(float)rect.getDouble(0),y=(float)rect.getDouble(1);clip.addRect(x,y,x+(float)rect.getDouble(2),y+(float)rect.getDouble(3),Path.Direction.CW);}target.clipPath(clip);}
                    if(item.owner.raster!=null){
                        target.restoreToCount(save);save=target.save();target.translate(-dirty.left,-dirty.top);
                        target.clipRect((float)r.getDouble(0),(float)r.getDouble(1),(float)r.getDouble(2),(float)r.getDouble(3));
                        Paint tint=new Paint(Paint.ANTI_ALIAS_FLAG);tint.setColorFilter(new PorterDuffColorFilter(Color.parseColor(data.getString("color")),PorterDuff.Mode.SRC_IN));tint.setAlpha(Math.round((float)data.getDouble("opacity")*255));
                        int layer=target.saveLayer(null,tint);target.drawBitmap(item.owner.raster,0,0,null);
                        target.translate((float)m.getDouble(0),(float)m.getDouble(1));target.scale((float)m.getDouble(2),(float)m.getDouble(2));
                        JSONArray pageClips=data.optJSONArray("clips");if(pageClips!=null){Path clip=new Path();for(int i=0;i<pageClips.length();i++){JSONArray a=pageClips.getJSONArray(i);float x=(float)a.getDouble(0),y=(float)a.getDouble(1);clip.addRect(x,y,x+(float)a.getDouble(2),y+(float)a.getDouble(3),Path.Direction.CW);}target.clipPath(clip);}
                        paint.setColor(Color.WHITE);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);target.drawPath(item.path,paint);target.restoreToCount(layer);continue;
                    }
                    paint.setColor(Color.parseColor(data.getString("color")));paint.setAlpha(Math.round((float)data.getDouble("opacity")*255));paint.setStyle(data.optBoolean("stroke")?Paint.Style.STROKE:Paint.Style.FILL);paint.setStrokeWidth((float)data.getDouble("size"));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);target.drawPath(item.path,paint);
                }finally{target.restoreToCount(save);}
            }
            // Publish a finished patch in one draw. Never expose an erased front buffer.
            // The hardware recorder may consume the bitmap after this callback returns.
            // Never publish the mutable scratch bitmap that the next patch will overwrite.
            Bitmap published=scratch.copy(Bitmap.Config.ARGB_8888,false);
            canvas.save();canvas.clipRect(dirty);canvas.drawBitmap(published,new Rect(0,0,width,height),dirty,copyPaint);canvas.restore();previousInk.set(ink);
        }catch(Exception error){synchronized(metricsLock){errorCount++;}android.util.Log.e("PermutaInk","Preview rejected",error);}
        finally{synchronized(metricsLock){drawTimes[(int)(drawCount++%drawTimes.length)]=(System.nanoTime()-started)/1e6;}}
    }
    @Override public boolean present(String json){
        try{JSONObject data=new JSONObject(json);String id=data.getString("id");submittedId=id;generation.incrementAndGet();pending.add(data);synchronized(metricsLock){packetCount++;}web.post(()->{if(id.equals(submittedId))view.renderFrontBufferedLayer();});return true;}
        catch(Exception error){android.util.Log.e("PermutaInk","Preview unavailable",error);return false;}
    }
    @Override public void finish(String id){
        synchronized(metricsLock){finishCount++;}
        final long epoch=lifecycle.get();
        web.post(()->web.postVisualStateCallback(++fence,new WebView.VisualStateCallback(){@Override public void onComplete(long request){
            web.postOnAnimation(()->web.postOnAnimation(()->{
                if(epoch!=lifecycle.get())return;
                if(id.equals(submittedId))submittedId="";
                // Retire this stroke only. A newer stroke must not erase it early.
                retired.add(id);view.renderFrontBufferedLayer();
            }));web.invalidate();
        }}));
    }
    @Override public void cancel(){lifecycle.incrementAndGet();final long expected=generation.incrementAndGet();submittedId="";pending.clear();retired.clear();resetRequested=true;web.post(()->{if(expected==generation.get())view.cancel();});}
    @Override public void configure(String json){try{JSONObject c=new JSONObject(json);adaptiveRaster=c.optBoolean("adaptive",false);skipIdleDraws=c.optBoolean("skipIdle",false);clearHidden=c.optBoolean("clearHidden",false);synchronized(metricsLock){drawCount=emptyDraws=packetCount=finishCount=retireCount=errorCount=skipCount=0;maxLive=0;}}catch(JSONException ignored){}}
    @Override public String diagnostics(){synchronized(metricsLock){try{JSONObject d=new JSONObject();int n=(int)Math.min(drawCount,drawTimes.length);double[] times=java.util.Arrays.copyOf(drawTimes,n);java.util.Arrays.sort(times);d.put("immutablePatches",true).put("draws",drawCount).put("empty",emptyDraws).put("packets",packetCount).put("finishes",finishCount).put("retired",retireCount).put("errors",errorCount).put("skipped",skipCount).put("live",liveCount).put("maxLive",maxLive).put("pending",pending.size()).put("retirePending",retired.size()).put("scratchWidth",scratchWidth).put("scratchHeight",scratchHeight).put("dirtyArea",lastDirtyArea).put("drawP95Ms",n==0?0:times[(int)Math.min(n-1,Math.floor(n*.95))]).put("drawMaxMs",n==0?0:times[n-1]).put("adaptive",adaptiveRaster).put("skipIdle",skipIdleDraws);return d.toString();}catch(JSONException e){return "{}";}}}
}
