package org.permuta.openboard;

import java.util.Locale;

/** Device-specific aliases, without treating external keyboard Page keys as pen buttons. */
public final class PenButtonKeys {
    public static boolean recognizes(int code,boolean stylus,boolean externalKeyboard,String name,String vendor,int mode){
        if(code==308||code==309)return true; // Android STYLUS_BUTTON_PRIMARY / SECONDARY
        if(code!=92&&code!=93||mode==2)return false;
        String device=(name==null?"":name).toLowerCase(Locale.ROOT);
        String brand=(vendor==null?"":vendor).toLowerCase(Locale.ROOT);
        boolean namedPen=device.contains("stylus")||device.contains("pencil")||device.matches(".*(?:smart|focus|touch)[ -]?pen.*");
        if(externalKeyboard&&!stylus&&!namedPen)return false;
        if(stylus||namedPen)return true;
        boolean xiaomi=brand.contains("xiaomi")||brand.contains("redmi")||brand.contains("poco");
        return mode==1||xiaomi;
    }
    private PenButtonKeys(){}
}
