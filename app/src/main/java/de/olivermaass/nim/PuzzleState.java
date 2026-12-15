package de.olivermaass.nim;

/** Pure Java rules: presentation and physics cannot award a spark or unlock a scene. */
public final class PuzzleState {
    public static final int COUNT = 3;
    private static final int[] MELODY = {0, 2, 1, 0};
    private int solved, noteIndex, shadow, courage;
    public PuzzleState(int savedMask) { solved = normalize(savedMask); }
    public static int normalize(int mask) { return (mask & 1)==0 ? 0 : (mask & 2)==0 ? 1 : (mask & 4)==0 ? 3 : 7; }
    public int mask() { return solved; }
    public boolean solved(int room) { return room >= 0 && room < COUNT && (solved & (1<<room)) != 0; }
    public boolean accessible(int room) { return room >= 0 && room <= COUNT && (room==0 || solved(room-1)); }
    public boolean canAdvance(int room) { return solved(room); }
    public int notes() { return noteIndex; }
    public int shadow() { return shadow; }
    public int courage() { return courage; }
    public static int melodyAt(int i) { return MELODY[i]; }
    public static int melodyLength() { return MELODY.length; }
    public boolean note(int index) {
        if (solved(0) || index<0 || index>2) return false;
        if (index==MELODY[noteIndex]) noteIndex++;
        else noteIndex = index==MELODY[0] ? 1 : 0;
        if (noteIndex==MELODY.length) { solved|=1; return true; }
        return false;
    }
    public void rotate(int direction) { if (accessible(1) && !solved(1)) shadow=Math.floorMod(shadow+direction, 6); }
    public boolean align() { if (accessible(1) && !solved(1) && shadow==4) { solved|=2; return true; } return false; }
    public boolean comfort() { if (!accessible(2) || solved(2)) return false; if (++courage>=3) { solved|=4; return true; } return false; }
    public void reset(int room) { if (!solved(room)) { if(room==0) noteIndex=0; if(room==1) shadow=0; if(room==2) courage=0; } }
}
