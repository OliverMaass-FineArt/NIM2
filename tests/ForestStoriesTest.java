package de.olivermaass.nim;
public final class ForestStoriesTest {
    private static int checks;
    private static void check(boolean b){checks++;if(!b)throw new AssertionError("stories check "+checks);}
    public static void main(String[] args){
        for(int mask=0;mask<64;mask++){int normalized=PuzzleState.normalize(mask);check(normalized==0||normalized==1||normalized==3||normalized==7||normalized==15||normalized==31);check((normalized&mask)==normalized);}
        PuzzleState locked=new PuzzleState(3);check(!locked.seedAction(490,true));check(locked.seedStage()==0);locked.calmFlies(.05f,440,true,false);check(locked.flies()==0);check(!locked.releaseFlies(1115,true));
        PuzzleState p=new PuzzleState(7);check(p.accessible(3));check(!p.accessible(4));check(!p.canAdvance(3));check(!p.seedAction(810,true));check(!p.seedAction(490,false));check(!p.seedAction(Float.NaN,true));check(p.seedStage()==0);
        check(!p.seedAction(490,true));check(p.seedStage()==1);check(!p.seedAction(490,true));check(p.seedStage()==1);check(!p.seedAction(810,true));check(p.seedStage()==2);check(!p.seedAction(810,true));check(p.seedStage()==2);check(!p.seedAction(1080,true));check(p.seedStage()==3);check(p.seedAction(810,true));check(p.mask()==15);check(!p.seedAction(810,true));check(p.canAdvance(3));check(p.accessible(4));check(!p.accessible(5));
        check(!p.releaseFlies(1115,true));
        for(int i=0;i<3;i++){
            float x=PuzzleState.fireflyX(i);int before=p.flies();
            for(int j=0;j<25;j++)p.calmFlies(.05f,x,true,true);check(p.flies()==before);
            for(int j=0;j<25;j++)p.calmFlies(.05f,x,false,false);check(p.flies()==before);
            for(int j=0;j<5;j++)p.calmFlies(.05f,x,true,false);check(p.flies()==before);
            for(int j=0;j<10;j++)p.calmFlies(.05f,100,true,false);check(p.trust(i)==0);
            for(int j=0;j<20;j++)p.calmFlies(.05f,x,true,false);check(p.flies()==(before|(1<<i)));
        }
        check(!p.releaseFlies(1115,false));check(!p.releaseFlies(935,true));check(p.releaseFlies(1115,true));check(p.mask()==31);check(p.accessible(5));check(!p.releaseFlies(1115,true));p.reset(4);check(p.flies()==7);
        PuzzleState reset=new PuzzleState(15);for(int j=0;j<20;j++)reset.calmFlies(.05f,440,true,false);check(reset.flies()==1);reset.reset(4);check(reset.flies()==0);check(reset.trust(0)==0);
        reset=new PuzzleState(7);reset.seedAction(490,true);reset.reset(3);check(reset.seedStage()==0);
        MemoryBook m=new MemoryBook(0);for(int i=0;i<5;i++){check(!m.discover(i,MemoryBook.x(i),false));check(!m.discover(i,1400,true));check(m.discover(i,MemoryBook.x(i),true));check(m.found(i));check(!m.discover(i,MemoryBook.x(i),true));}check(m.mask()==31);check(new MemoryBook(m.mask()).found(4));check(!m.discover(5,100,true));check(p.mask()==31);
        System.out.println("NIM ForestStories: "+checks+" checks passed");
    }
}
