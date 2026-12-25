import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;

/** Native two-finger gesture regression, invoked only through an authorized ADB shell. */
public class NativeTouchSequence {
    static Object manager;static Method inject;static long down;
    static void event(int action,int count,float x0,float y0,float x1,float y1)throws Exception{
        long now=SystemClock.uptimeMillis();if(action==0)down=now;
        MotionEvent.PointerProperties[] ps=new MotionEvent.PointerProperties[count];MotionEvent.PointerCoords[] cs=new MotionEvent.PointerCoords[count];
        for(int i=0;i<count;i++){ps[i]=new MotionEvent.PointerProperties();ps[i].id=i;ps[i].toolType=MotionEvent.TOOL_TYPE_FINGER;cs[i]=new MotionEvent.PointerCoords();cs[i].x=i==0?x0:x1;cs[i].y=i==0?y0:y1;cs[i].pressure=1;cs[i].size=.02f;}
        MotionEvent e=MotionEvent.obtain(down,now,action,count,ps,cs,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);inject.invoke(manager,e,2);e.recycle();SystemClock.sleep(17);
    }
    public static void main(String[] args)throws Exception{
        Class<?> cls;try{cls=Class.forName("android.hardware.input.InputManagerGlobal");}catch(ClassNotFoundException e){cls=Class.forName("android.hardware.input.InputManager");}
        manager=cls.getMethod("getInstance").invoke(null);inject=cls.getMethod("injectInputEvent",InputEvent.class,int.class);
        float w=Float.parseFloat(args[0]),h=Float.parseFloat(args[1]);
        event(0,1,w*.3f,h*.6f,0,0);event(5|(1<<8),2,w*.3f,h*.6f,w*.7f,h*.6f);
        boolean pan=args.length>2&&args[2].equals("pan");
        for(int i=1;i<=24;i++){float k=i/24f,dx=pan?w*.15f*k:0,spread=pan?0:w*.12f*k;event(2,2,w*.3f+dx-spread,h*(.6f+.08f*k),w*.7f+dx+spread,h*(.6f+.08f*k));}
        float dx=pan?w*.15f:0,spread=pan?0:w*.12f;event(6|(1<<8),2,w*.3f+dx-spread,h*.68f,w*.7f+dx+spread,h*.68f);event(1,1,w*.3f+dx-spread,h*.68f,0,0);
        System.out.println("Injected "+(pan?"two-finger pan":"pinch"));
    }
}
