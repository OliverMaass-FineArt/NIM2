package de.olivermaass.nim;
public final class SceneLayoutTest {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("layout check "+checks);}
    public static void main(String[] args){
        for(float width:new float[]{800,960,1080,1200,1440}){
            float extra=SceneLayout.extra(width);
            check(extra>=0);
            for(int i=1;i<=4;i++){
                float cx=SceneLayout.controlX(i,extra);
                check(SceneLayout.controlAt(cx,477,extra)==i);
                check(SceneLayout.controlAt(cx-40,477,extra)==i);
                check(SceneLayout.controlAt(cx+40,477,extra)==i);
                check(SceneLayout.controlAt(cx,420,extra)==0);
            }
            check(SceneLayout.controlAt(480,477,extra)==0);
            check(SceneLayout.pauseX(extra)+57<=960+extra);
        }
        check(SceneLayout.ground(-10)==390);
        check(SceneLayout.ground(1440)==370);
        check(SceneLayout.ground(2000)==370);
        for(int i=0;i<1440;i+=5){float y=SceneLayout.ground(i);check(y>=369&&y<=392);check(Math.abs(y-SceneLayout.ground(i+5))<1);}
        System.out.println("NIM SceneLayout: "+checks+" checks passed");
    }
}
