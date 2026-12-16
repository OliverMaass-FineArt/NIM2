package de.olivermaass.nim;

/** Short interruptible duets. Receives observations only, never a save or puzzle object. */
final class Friendship {
  enum Beat {
    FOLLOW,
    GUIDE,
    FLOWER,
    ECHO,
    HIDE,
    NESTLE,
    REST
  }

  private Beat beat = Beat.FOLLOW;
  private float elapsed, quiet, cooldown, sympathy, blinkIn, blink;
  private int sequence, blinkIndex;
  private boolean jump, flower;
  private static final float[] BLINKS = {3.8f, 4.7f, .29f, 3.2f, 5.3f, 2.8f};

  Beat beat() {
    return beat;
  }

  float age() {
    return elapsed;
  }

  boolean eyesClosed() {
    return blink > 0 || beat == Beat.REST || (beat == Beat.NESTLE && elapsed > .5f);
  }

  boolean behind() {
    return beat == Beat.HIDE && elapsed < 1.6f;
  }

  float peek() {
    return behind() ? Math.min(1, Math.min(elapsed * 2, (1.6f - elapsed) * 3)) : 0;
  }

  void enter(int room) {
    sequence = blinkIndex = room;
    blinkIn = 2.3f + room * .41f;
    elapsed = quiet = cooldown = sympathy = blink = 0;
    jump = flower = false;
    beat = Beat.FOLLOW;
  }

  void interrupt() {
    quiet = sympathy = elapsed = 0;
    jump = flower = false;
    beat = Beat.FOLLOW;
  }

  void mistake() {
    interrupt();
    if (cooldown <= 0) sympathy = 1.5f;
  }

  void landed() {
    interrupt();
    jump = true;
  }

  void blossom() {
    interrupt();
    flower = true;
  }

  private void start(Beat next) {
    beat = next;
    elapsed = 0;
  }

  void step(float dt, boolean paused, boolean input, boolean busy, boolean guiding, boolean plant) {
    if (paused || !(dt > 0)) return;
    dt = Math.min(.05f, dt);
    blink = Math.max(0, blink - dt);
    if ((blinkIn -= dt) <= 0) {
      blink = .128f;
      blinkIn = BLINKS[blinkIndex++ % BLINKS.length];
    }
    cooldown = Math.max(0, cooldown - dt);
    if (input || busy) {
      interrupt();
      if (busy) start(Beat.GUIDE);
      return;
    }
    elapsed += dt;
    quiet += dt;
    if (sympathy > 0) {
      if (beat != Beat.NESTLE) start(Beat.NESTLE);
      sympathy -= dt;
      if (sympathy <= 0) cooldown = 3;
      return;
    }
    if (guiding) {
      jump = flower = false;
      quiet = 0;
      if (beat != Beat.GUIDE) start(Beat.GUIDE);
      return;
    }
    if (beat == Beat.GUIDE || beat == Beat.NESTLE) start(Beat.FOLLOW);
    if (beat == Beat.REST) return;
    if (beat != Beat.FOLLOW) {
      if (elapsed > (beat == Beat.ECHO ? 1.8f : 2.9f)) {
        start(Beat.FOLLOW);
        cooldown = 5;
      }
      return;
    }
    if (quiet > 17) {
      start(Beat.REST);
      return;
    }
    if (cooldown > 0) {
      jump = flower = false;
      return;
    }
    if (jump && quiet > .22f) {
      jump = false;
      start(Beat.ECHO);
    } else if (plant && (flower || quiet > 2.6f && sequence % 2 == 0)) {
      sequence++;
      flower = false;
      start(Beat.FLOWER);
    } else if (quiet > 4.1f) {
      sequence++;
      start(Beat.HIDE);
    }
  }

  float bounce() {
    if (beat != Beat.ECHO) return 0;
    float t = elapsed < .85f ? elapsed / .85f : (elapsed - .85f) / .62f;
    return Math.max(0, 4 * t * (1 - t)) * (elapsed < .85f ? 60 : 26);
  }

  float tilt() {
    switch (beat) {
      case FLOWER:
        return 8;
      case HIDE:
        return behind() ? -6 : 4;
      case NESTLE:
        return 6;
      case ECHO:
        return -bounce() * .1f;
      case REST:
        return 9;
      default:
        return 0;
    }
  }
}
