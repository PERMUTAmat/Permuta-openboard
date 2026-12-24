import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;

// Shell-only device regression; never bundled in the application.
public class NativeBarrelDrag {
    static Object manager; static Method inject; static long down;
    static void send(int action,float x,float y,int buttons,float pressure)throws Exception{
        long now=SystemClock.uptimeMillis();if(action==MotionEvent.ACTION_DOWN)down=now;
        MotionEvent.PointerProperties p=new MotionEvent.PointerProperties();p.id=0;p.toolType=MotionEvent.TOOL_TYPE_STYLUS;
        MotionEvent.PointerCoords c=new MotionEvent.PointerCoords();c.x=x;c.y=y;c.pressure=pressure;c.size=.01f;
        MotionEvent e=MotionEvent.obtain(down,now,action,1,new MotionEvent.PointerProperties[]{p},new MotionEvent.PointerCoords[]{c},0,buttons,1,1,0,0,InputDevice.SOURCE_STYLUS,0);
        if(action==MotionEvent.ACTION_BUTTON_PRESS||action==MotionEvent.ACTION_BUTTON_RELEASE)MotionEvent.class.getMethod("setActionButton",int.class).invoke(e,MotionEvent.BUTTON_STYLUS_PRIMARY);
        inject.invoke(manager,e,2);e.recycle();SystemClock.sleep(12);
    }
    public static void main(String[] args)throws Exception{
        Class<?> cls;try{cls=Class.forName("android.hardware.input.InputManagerGlobal");}catch(ClassNotFoundException e){cls=Class.forName("android.hardware.input.InputManager");}
        manager=cls.getMethod("getInstance").invoke(null);inject=cls.getMethod("injectInputEvent",InputEvent.class,int.class);
        if(args[0].equals("ink")){
            for(int x:new int[]{650,850,1050}){send(MotionEvent.ACTION_DOWN,x,500,1,.6f);for(int y=510;y<=700;y+=10)send(MotionEvent.ACTION_MOVE,x,y,1,.6f);send(MotionEvent.ACTION_UP,x,700,0,0);}
        }else{
            send(MotionEvent.ACTION_HOVER_ENTER,500,600,0,0);
            send(MotionEvent.ACTION_BUTTON_PRESS,500,600,MotionEvent.BUTTON_STYLUS_PRIMARY,0);
            send(MotionEvent.ACTION_DOWN,500,600,MotionEvent.BUTTON_STYLUS_PRIMARY,.6f);
            for(int x=510;x<=1150;x+=10)send(MotionEvent.ACTION_MOVE,x,600,MotionEvent.BUTTON_STYLUS_PRIMARY,.6f);
            send(MotionEvent.ACTION_UP,1150,600,MotionEvent.BUTTON_STYLUS_PRIMARY,0);
            send(MotionEvent.ACTION_BUTTON_RELEASE,1150,600,0,0);
            send(MotionEvent.ACTION_HOVER_EXIT,1150,600,0,0);
        }
        System.out.println("Injected "+args[0]);
    }
}
