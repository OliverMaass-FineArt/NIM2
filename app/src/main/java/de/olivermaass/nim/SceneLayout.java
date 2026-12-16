package de.olivermaass.nim;

/** Android-independent geometry shared by rendering and touch handling. */
public final class SceneLayout {
    private SceneLayout() {}
    public static final float WIDTH=960, HEIGHT=540, WORLD=1440;
    private static final float[] GROUND={390,392,386,378,383,390,387,374,369,370};
    public static float ground(float x) {
        float f=Math.max(0,Math.min(1,x/WORLD))*(GROUND.length-1);
        int i=Math.min(GROUND.length-2,(int)f);
        return GROUND[i]+(GROUND[i+1]-GROUND[i])*(f-i);
    }
    public static float extra(float uiWidth) { return Math.max(0,(uiWidth-WIDTH)*.5f); }
    public static float controlX(int code,float extra) {
        switch(code){case 1:return 66-extra;case 2:return 158-extra;case 3:return 794+extra;case 4:return 886+extra;default:throw new IllegalArgumentException("control");}
    }
    public static int controlAt(float x,float y,float extra) {
        if(y<435||y>527)return 0;
        for(int code=1;code<=4;code++) if(Math.abs(x-controlX(code,extra))<=44)return code;
        return 0;
    }
    public static float pauseX(float extra){return 881+extra;}
}
