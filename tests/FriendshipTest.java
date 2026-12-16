package de.olivermaass.nim;

import static de.olivermaass.nim.Friendship.Beat.*;

public final class FriendshipTest {
  private static int checks;

  private static void check(boolean ok) {
    checks++;
    if (!ok) throw new AssertionError("duet " + checks);
  }

  private static void quiet(Friendship f, int frames, boolean plant) {
    for (int i = 0; i < frames; i++) f.step(.02f, false, false, false, false, plant);
  }

  public static void main(String[] args) {
    Friendship f = new Friendship();
    f.enter(0);
    quiet(f, 145, true);
    check(f.beat() == FLOWER);
    float age = f.age();
    f.step(.05f, true, true, true, true, false);
    check(f.beat() == FLOWER && f.age() == age);
    f.step(.02f, false, true, false, false, true);
    check(f.beat() == FOLLOW);
    quiet(f, 220, false);
    check(f.behind());
    quiet(f, 90, false);
    check(f.beat() == HIDE && !f.behind());
    f.step(.02f, false, false, true, false, false);
    check(f.beat() == GUIDE);
    f.enter(2);
    check(f.beat() == FOLLOW && f.age() == 0);
    f.landed();
    quiet(f, 30, false);
    check(f.beat() == ECHO && f.bounce() > 40);
    f.step(.02f, false, false, false, true, true);
    check(f.beat() == GUIDE);
    f.mistake();
    f.step(.02f, false, false, false, true, false);
    check(f.beat() == NESTLE);
    f.step(.02f, false, false, true, true, true);
    check(f.beat() == GUIDE);
    f.mistake();
    f.interrupt();
    quiet(f, 5, false);
    check(f.beat() == FOLLOW);
    f.enter(1);
    f.blossom();
    quiet(f, 2, true);
    check(f.beat() == FLOWER);
    f.enter(3);
    quiet(f, 920, true);
    check(f.beat() == REST && f.eyesClosed());
    f.step(.02f, false, true, false, false, false);
    check(f.beat() == FOLLOW);
    f.mistake();
    f.enter(4);
    quiet(f, 1, false);
    check(f.beat() == FOLLOW);
    for (int r = 0; r < 5; r++) {
      PuzzleState puzzle = new PuzzleState((1 << r) - 1);
      f.enter(r);
      for (int i = 0; i < 1200; i++) {
        f.step(.02f, false, false, false, true, true);
        check(f.beat() == GUIDE);
      }
      check(!puzzle.canAdvance(r) && puzzle.mask() == (1 << r) - 1);
    }
    System.out.println("NIM Friendship: " + checks + " checks passed");
  }
}
