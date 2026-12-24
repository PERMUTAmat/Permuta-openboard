package org.permuta.openboard;

import java.util.HashMap;
import java.util.Map;

/** Motion-event recognizer with no WebView dependency. Coordinates are physical pixels. */
public final class TwoFingerTap {
    private final Map<Integer, float[]> starts = new HashMap<>();
    private boolean tracking, hadTwo, invalid;
    private long firstTime;
    private float initialDistance, centerX, centerY;
    private float[] first, second;

    public void reset() { tracking=false; hadTwo=false; invalid=false; starts.clear(); first=null; second=null; }

    public float[] update(int action, int actionId, int[] ids, float[] xs, float[] ys, long time, float density) {
        // Android MotionEvent action values: DOWN=0, UP=1, MOVE=2, CANCEL=3, POINTER_DOWN=5, POINTER_UP=6.
        if (action==3) { reset(); return null; }
        if (!tracking && (action==0 || action==5) && ids.length>=1 && ids.length<=2) {
            reset(); tracking=true; firstTime=time;
        }
        if (!tracking) return null;
        float scale=Math.max(.5f,density), travel=24*scale;
        for (int i=0;i<ids.length;i++) {
            float[] start=starts.get(ids[i]);
            if (start==null) starts.put(ids[i],new float[]{xs[i],ys[i]});
            else if (Math.hypot(xs[i]-start[0],ys[i]-start[1])>travel) invalid=true;
        }
        if (ids.length>2) invalid=true;
        if (ids.length==2 && !hadTwo) {
            hadTwo=true; if (time-firstTime>300) invalid=true;
            first=starts.get(ids[0]); second=starts.get(ids[1]);
            initialDistance=(float)Math.hypot(xs[0]-xs[1],ys[0]-ys[1]);
            centerX=(xs[0]+xs[1])/2; centerY=(ys[0]+ys[1])/2;
        }
        if (hadTwo && ids.length==2) {
            float distance=(float)Math.hypot(xs[0]-xs[1],ys[0]-ys[1]);
            if (Math.abs(distance-initialDistance)>Math.max(12*scale,initialDistance*.06f) || Math.hypot((xs[0]+xs[1])/2-centerX,(ys[0]+ys[1])/2-centerY)>travel) invalid=true;
        }
        if (time-firstTime>650) invalid=true;
        int remaining=ids.length;
        if (action==1 || action==6) for (int id:ids) if (id==actionId) { remaining--; break; }
        if (remaining!=0) return null;
        float[] result=(action==1||action==6)&&hadTwo&&!invalid&&first!=null&&second!=null ? new float[]{first[0],first[1],second[0],second[1]} : null;
        reset(); return result;
    }
}
