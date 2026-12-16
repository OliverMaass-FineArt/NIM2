package de.olivermaass.nim;

/** Pure Java rules. Only verified puzzle actions can award sparks. */
public final class PuzzleState {
  public static final int COUNT = 5;
  private static final int[] MELODY = {0, 2, 1, 0};
  private static final float[] SEED_TARGETS = {490, 810, 1080, 810};
  private static final float[] FIREFLY_X = {440, 690, 935};
  public static final float LANTERN_X = 1115;
  private int solved, noteIndex, shadow, courage, seedStage, flies;
  private final float[] trust = new float[3];

  public PuzzleState(int savedMask) {
    solved = normalize(savedMask);
  }

  public static int normalize(int mask) {
    int result = 0;
    for (int i = 0; i < COUNT; i++) {
      if ((mask & (1 << i)) == 0) break;
      result |= 1 << i;
    }
    return result;
  }

  public int mask() {
    return solved;
  }

  public boolean solved(int room) {
    return room >= 0 && room < COUNT && (solved & (1 << room)) != 0;
  }

  public boolean accessible(int room) {
    return room >= 0 && room <= COUNT && (room == 0 || solved(room - 1));
  }

  public boolean canAdvance(int room) {
    return solved(room);
  }

  public int notes() {
    return noteIndex;
  }

  public int shadow() {
    return shadow;
  }

  public int courage() {
    return courage;
  }

  public static int melodyAt(int i) {
    return MELODY[i];
  }

  public static int melodyLength() {
    return MELODY.length;
  }

  public boolean note(int index) {
    if (solved(0) || index < 0 || index > 2) return false;
    if (index == MELODY[noteIndex]) noteIndex++;
    else noteIndex = index == MELODY[0] ? 1 : 0;
    if (noteIndex == MELODY.length) {
      solved |= 1;
      return true;
    }
    return false;
  }

  public void rotate(int direction) {
    if (accessible(1) && !solved(1)) shadow = (shadow + direction % 6 + 6) % 6;
  }

  public boolean align() {
    if (accessible(1) && !solved(1) && shadow == 4) {
      solved |= 2;
      return true;
    }
    return false;
  }

  public boolean comfort() {
    if (!accessible(2) || solved(2)) return false;
    if (++courage >= 3) {
      solved |= 4;
      return true;
    }
    return false;
  }

  public int seedStage() {
    return solved(3) ? 4 : seedStage;
  }

  public float seedTarget() {
    return SEED_TARGETS[Math.min(seedStage, 3)];
  }

  public boolean seedAction(float x, boolean grounded) {
    if (!accessible(3)
        || solved(3)
        || !grounded
        || (Float.isNaN(x) || Float.isInfinite(x))
        || Math.abs(x - seedTarget()) > 88) return false;
    if (++seedStage == 4) {
      solved |= 8;
      return true;
    }
    return false;
  }

  public static float fireflyX(int i) {
    return FIREFLY_X[i];
  }

  public int flies() {
    return solved(4) ? 7 : flies;
  }

  public float trust(int i) {
    return (flies() & (1 << i)) != 0 ? 1 : trust[i];
  }

  public float flyTarget(float x) {
    float best = LANTERN_X, d = Float.MAX_VALUE;
    for (int i = 0; i < 3; i++) {
      if ((flies() & (1 << i)) == 0 && Math.abs(x - FIREFLY_X[i]) < d) {
        best = FIREFLY_X[i];
        d = Math.abs(x - best);
      }
    }
    return best;
  }

  /** A calm, grounded NIM must approach each creature. Moving away resets partial trust. */
  public void calmFlies(float dt, float x, boolean grounded, boolean moving) {
    if (!accessible(4)
        || solved(4)
        || (Float.isNaN(dt) || Float.isInfinite(dt))
        || (Float.isNaN(x) || Float.isInfinite(x))
        || dt <= 0) return;
    dt = Math.min(.05f, dt);
    for (int i = 0; i < 3; i++)
      if ((flies & (1 << i)) == 0) {
        if (grounded && !moving && Math.abs(x - FIREFLY_X[i]) <= 82) {
          trust[i] = Math.min(1, trust[i] + dt / .85f);
          if (trust[i] >= 1) flies |= 1 << i;
        } else trust[i] = Math.max(0, trust[i] - dt * 2);
      }
  }

  public boolean releaseFlies(float x, boolean grounded) {
    if (!accessible(4)
        || solved(4)
        || flies != 7
        || !grounded
        || (Float.isNaN(x) || Float.isInfinite(x))
        || Math.abs(x - LANTERN_X) > 88) return false;
    solved |= 16;
    return true;
  }

  public void reset(int room) {
    if (!solved(room)) {
      if (room == 0) noteIndex = 0;
      if (room == 1) shadow = 0;
      if (room == 2) courage = 0;
      if (room == 3) seedStage = 0;
      if (room == 4) {
        flies = 0;
        java.util.Arrays.fill(trust, 0);
      }
    }
  }
}
