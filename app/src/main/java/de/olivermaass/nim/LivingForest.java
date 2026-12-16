package de.olivermaass.nim;

/** Optional, deterministic ambient encounters. No access to PuzzleState or saving. */
public final class LivingForest {
    public static final int PLANTS=6, CREATURES=2;
    private final float[] plantX=new float[PLANTS], bloom=new float[PLANTS], pulse=new float[PLANTS];
    private final boolean[] close=new boolean[PLANTS];
    private final float[] home=new float[CREATURES], animalX=new float[CREATURES], trust=new float[CREATURES], greet=new float[CREATURES];
    private float clock;
    public void enter(int room){
        clock=0;
        float offset=room%3*13;
        float[] locations={180,292,401,987,1100,1203};
        for(int i=0;i<PLANTS;i++){plantX[i]=locations[i]+offset;bloom[i]=pulse[i]=0;close[i]=false;}
        for(int i=0;i<CREATURES;i++){home[i]=(i==0?337:1116)+offset;animalX[i]=home[i];trust[i]=greet[i]=0;}
    }
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    private static float approach(float value,float target,float speed){return value<target?Math.min(target,value+speed):Math.max(target,value-speed);}
    public void update(float seconds,float x,float y,float lx,float ly,boolean moving,boolean grounded){
        float dt=clamp(seconds,0,.05f);clock+=dt;
        for(int i=0;i<PLANTS;i++){
            float px=plantX[i], py=SceneLayout.ground(px)-28;
            boolean near=Math.abs(x-px)<49&&Math.abs(y-SceneLayout.ground(px))<32&&grounded;
            if(near&&!close[i])pulse[i]=1;close[i]=near;
            float light=(float)Math.hypot(lx-px,ly-py);
            bloom[i]=approach(bloom[i],near||light<106||pulse[i]>.25f?1:0,dt*(near?3:1.4f));
            pulse[i]=Math.max(0,pulse[i]-dt*.65f);
        }
        for(int i=0;i<CREATURES;i++){
            float dist=Math.abs(x-animalX[i]);boolean calm=grounded&&!moving&&dist<125;
            trust[i]=approach(trust[i],calm||greet[i]>.1f?1:0,dt*(calm?.65f:.85f));
            greet[i]=Math.max(0,greet[i]-dt*.5f);
            float target=home[i]+(float)Math.sin(clock*.6+i*2)*22;
            if(calm&&trust[i]>.65f)target=clamp(x+(x<home[i]?45:-45),home[i]-42,home[i]+42);
            else if(moving&&dist<75)target=home[i]+(x<animalX[i]?48:-48);
            animalX[i]=approach(animalX[i],target,dt*(moving?52:24));
        }
    }
    /** Optional touch. Does not grant sparks or affect progression. */
    public boolean tap(float wx,float wy,float playerX){
        for(int i=0;i<CREATURES;i++)if(Math.abs(playerX-animalX[i])<170&&Math.abs(wx-animalX[i])<26&&Math.abs(wy-(SceneLayout.ground(animalX[i])-19))<29){greet[i]=1;return true;}
        for(int i=0;i<PLANTS;i++)if(Math.abs(playerX-plantX[i])<170&&Math.abs(wx-plantX[i])<25&&Math.abs(wy-(SceneLayout.ground(plantX[i])-23))<31){pulse[i]=1;return true;}
        return false;
    }
    /** Only selected outside an unresolved puzzle, by the caller. */
    public int curiousPlant(float playerX){int best=-1;float d=115;for(int i=0;i<PLANTS;i++){float n=Math.abs(playerX-plantX[i]);if(n<d){best=i;d=n;}}return best;}
    public float plantX(int i){return plantX[i];} public float bloom(int i){return bloom[i];} public float pulse(int i){return pulse[i];}
    public float creatureX(int i){return animalX[i];} public float trust(int i){return trust[i];} public float greet(int i){return greet[i];}
    public float clock(){return clock;}
}
