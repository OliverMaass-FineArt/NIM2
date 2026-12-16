package de.olivermaass.nim;
public final class LivingForestTest {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("forest check "+checks);}
    private static void step(LivingForest f,float x,float y,float lx,float ly,boolean moving,boolean grounded,int frames){for(int i=0;i<frames;i++)f.update(.02f,x,y,lx,ly,moving,grounded);}
    public static void main(String[] args){
        LivingForest f=new LivingForest();PuzzleState p=new PuzzleState(0);
        for(int room=0;room<3;room++){
            f.enter(room);check(f.clock()==0);
            for(int i=0;i<LivingForest.PLANTS;i++){float x=f.plantX(i);check(x<465||x>935);check(f.bloom(i)==0);check(f.pulse(i)==0);}
            float x=f.plantX(0),y=SceneLayout.ground(x);
            check(!f.tap(x,y-23,900));check(!f.tap(x,y-150,x));check(f.tap(x,y-23,x));check(f.pulse(0)==1);
            step(f,x,y,0,0,false,true,50);check(f.bloom(0)>.95f);
            step(f,700,400,0,0,false,true,180);check(f.bloom(0)==0);check(f.pulse(0)==0);
            step(f,700,400,x,y-28,false,true,70);check(f.bloom(0)>.95f);
            check(f.curiousPlant(x)==0);check(f.curiousPlant(700)==-1);
            float cx=f.creatureX(0);check(f.trust(0)==0);
            step(f,cx-45,SceneLayout.ground(cx-45),0,0,false,true,100);check(f.trust(0)>.95f);
            step(f,cx-45,SceneLayout.ground(cx-45),0,0,true,true,100);check(f.trust(0)<.1f);
            cx=f.creatureX(0);check(f.tap(cx,SceneLayout.ground(cx)-19,cx));check(f.greet(0)==1);
            step(f,cx,SceneLayout.ground(cx),0,0,false,true,50);check(f.trust(0)>.5f);
            for(int j=0;j<500;j++){float xx=(j*31)%1440;f.update(.02f,xx,SceneLayout.ground(xx),xx+40,260,j%2==0,true);for(int i=0;i<LivingForest.PLANTS;i++){check(f.bloom(i)>=0&&f.bloom(i)<=1);check(f.pulse(i)>=0&&f.pulse(i)<=1);}for(int i=0;i<LivingForest.CREATURES;i++){check(f.trust(i)>=0&&f.trust(i)<=1);check(f.creatureX(i)>0&&f.creatureX(i)<1440);}}
            check(p.mask()==0);check(!p.canAdvance(0));
        }
        f.enter(0);check(f.trust(0)==0);check(f.greet(0)==0);check(f.clock()==0);
        System.out.println("NIM LivingForest: "+checks+" checks passed");
    }
}
