package de.olivermaass.nim;
/** Independent optional discoveries: never writes puzzle progress. */
public final class MemoryBook {
    private static final float[] POS={245,1165,280,265,265};
    public static final String[] TITLES={"Das Pilzgeflüster","Ein Vogel aus Licht","Mut im kleinen Herzen","Ein winziger Anfang","Ein Licht für alle"};
    public static final String[] LINES={"Manchmal singt der Wald ganz leise.","Auch ein Schatten kann fliegen.","Mut beginnt mit einem kleinen Hallo.","Aus einem Samen wächst ein Zuhause.","Gemeinsam finden wir den Weg."};
    private int mask;
    public MemoryBook(int saved){mask=saved&31;}
    public int mask(){return mask;}
    public boolean found(int room){return room>=0&&room<POS.length&&(mask&(1<<room))!=0;}
    public static float x(int room){return POS[room];}
    public boolean discover(int room,float playerX,boolean grounded){if(room<0||room>=POS.length||found(room)||!grounded||(Float.isNaN(playerX)||Float.isInfinite(playerX))||Math.abs(playerX-POS[room])>65)return false;mask|=1<<room;return true;}
}
