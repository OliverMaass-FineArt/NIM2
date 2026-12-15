package de.olivermaass.nim;
public final class PuzzleStateTest {
    static int checks;
    static void check(boolean b) { checks++; if (!b) throw new AssertionError("check "+checks); }
    public static void main(String[] args) {
        PuzzleState p=new PuzzleState(0);
        check(!p.accessible(1)); check(!p.align()); check(!p.comfort()); check(!p.canAdvance(0));
        p.note(0); p.note(1); check(p.notes()==0); p.note(0); p.note(2); p.reset(0); check(p.notes()==0);
        p.note(0);p.note(2);p.note(1);check(p.note(0)); check(p.canAdvance(0)); check(p.accessible(1)); check(!p.accessible(2));
        p.rotate(1); check(!p.align()); p.rotate(3);check(p.align());check(p.mask()==3);check(!p.canAdvance(2));
        check(!p.comfort());check(!p.comfort());check(p.comfort());check(p.mask()==7);check(p.accessible(3));
        check(!p.comfort());check(!p.note(0));p.reset(2);check(p.solved(2));
        check(new PuzzleState(4).mask()==0);check(new PuzzleState(5).mask()==1);check(new PuzzleState(7).accessible(3));
        PuzzleState q=new PuzzleState(1);q.rotate(-2);check(q.align());
        System.out.println("NIM: "+checks+" checks passed");
    }
}
