package de.olivermaass.nim;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;

/**
 * A self-contained, native Canvas game. Painted artwork, transparent character sprites and native
 * dynamic effects.
 */
public final class NimView extends View {
  private static final float W = 960, H = 540, WORLD = 1440, FLOOR = 408;
  private static final int CREAM = 0xffffedc4, GOLD = 0xffffce83, INK = 0xff101923;
  private final Paint p = new Paint(3);
  private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final RectF artRect = new RectF();
  private final Bitmap[] forestArt = new Bitmap[5];
  private final Bitmap nimArt, nimBlink, friendArt, friendBlink, rockArt, footA, footB;
  private final Bitmap[] mushroomArt = new Bitmap[3];
  private float sceneScale = 1, viewWidth = W, uiExtra = 0;
  private final Path path = new Path();
  private final SharedPreferences store;
  private PuzzleState puzzle;
  private MemoryBook memories;
  private final LivingForest living = new LivingForest();
  private final Friendship duo = new Friendship();
  private float playfulness, gait, lean, gaze, comfortPulse;
  private int watchPlant = -1;
  private final Bitmap arch, sapling, fern, lantern;
  private final int petals, echo, peek, nestle;
  private final float[] mesh = new float[2 * 25 * 25];
  private final float[][] landMesh = {new float[2 * 10 * 5], new float[2 * 10 * 5]};
  private final android.util.SparseArray<RadialGradient> lights = new android.util.SparseArray<>();
  private final Matrix lightMatrix = new Matrix();
  private int safeLeft, safeRight, safeBottom, safeTop;

  @Override
  public android.view.WindowInsets onApplyWindowInsets(android.view.WindowInsets in) {
    if (android.os.Build.VERSION.SDK_INT >= 28) {
      android.view.DisplayCutout d = in.getDisplayCutout();
      safeLeft = d == null ? 0 : d.getSafeInsetLeft();
      safeRight = d == null ? 0 : d.getSafeInsetRight();
      safeTop = d == null ? 0 : d.getSafeInsetTop();
      safeBottom = d == null ? 0 : d.getSafeInsetBottom();
    }
    return super.onApplyWindowInsets(in);
  }

  private final HashMap<Integer, Integer> pointers = new HashMap<>();
  private final HashSet<Integer> keys = new HashSet<>();
  private final float[] stars = new float[180], trees = new float[90];
  private final MediaPlayer music;
  private final SoundPool sounds;
  private final int[] notes = new int[3];
  private final int successSound, forestHello;
  private float helloCooldown = 0;
  private boolean audio = true, active = true, closed = false;
  private static final int MENU = 0, PLAY = 1, PAUSE = 2, END = 3, JOURNAL = 4;
  private int mode = MENU, room = 0, face = 1, demoStep = -1, hint = 0;
  private boolean hasSave = false;
  private float scale = 1,
      ox = 0,
      oy = 0,
      x = 115,
      y = FLOOR,
      vy = 0,
      cam = 0,
      lx = 155,
      ly = 300,
      time = 0,
      idle = 0;
  private float demoTimer = 0,
      noteFlash = 0,
      success = 0,
      hold = 0,
      notice = 0,
      gateCooldown = 0,
      jumpBuffer = 0,
      coyote = 0,
      intro = 0;
  private int flashNote = -1;
  private String message = "";
  private long last = 0;
  private boolean grounded = true, metPuzzle = false;
  private float transition = 0, landPulse = 0, walkBlend = 0, trailClock = 0, friendReveal = 0;
  private float seedGrowth = 0;
  private final float[] flyBlend = new float[3];
  private int trailHead = 0;
  private final float[] trailX = new float[12], trailY = new float[12];
  private static final Typeface SERIF = Typeface.create("serif", Typeface.NORMAL),
      SERIF_BOLD = Typeface.create("serif", Typeface.BOLD),
      SANS = Typeface.create("sans-serif", Typeface.NORMAL),
      SANS_BOLD = Typeface.create("sans-serif", Typeface.BOLD);
  private final int[] mushroomColors = {0xfff4bd86, 0xff85c9c4, 0xffb5a4df};

  public NimView(Context ctx) {
    super(ctx);
    arch = loadArt(ctx, "arch.png");
    sapling = loadArt(ctx, "sapling.png");
    fern = loadArt(ctx, "fern.png");
    lantern = loadArt(ctx, "lantern.png");
    for (int k = 0; k < 2; k++) {
      float baseline = k == 0 ? 403 : 373;
      for (int row = 0, i = 0; row <= 4; row++)
        for (int col = 0; col <= 9; col++) {
          float xx = col * 160, yy = row * 135;
          landMesh[k][i++] = xx;
          landMesh[k][i++] = yy + (ground(xx) - baseline) * (row == 3 ? 1 : row == 2 ? .4f : 0);
        }
    }
    forestArt[0] = loadArt(ctx, "forest.jpg");
    forestArt[1] = loadArt(ctx, "ruins.jpg");
    forestArt[2] = loadArt(ctx, "waterfall.jpg");
    forestArt[3] = loadArt(ctx, "seed_grove.jpg");
    forestArt[4] = loadArt(ctx, "firefly_grove.jpg");
    nimArt = loadArt(ctx, "nim_body.png");
    nimBlink = loadArt(ctx, "nim_blink.png");
    friendArt = loadArt(ctx, "friend.png");
    friendBlink = loadArt(ctx, "friend_blink.png");
    rockArt = loadArt(ctx, "rock.png");
    footA = loadArt(ctx, "nim_foot_a.png");
    footB = loadArt(ctx, "nim_foot_b.png");
    for (int i = 0; i < 3; i++) mushroomArt[i] = loadArt(ctx, "mushroom" + i + ".png");
    setFocusable(true);
    setFocusableInTouchMode(true);
    requestFocus();
    store = ctx.getSharedPreferences("nim_save_v1", Context.MODE_PRIVATE);
    audio = store.getBoolean("audio", true);
    hasSave = store.getBoolean("hasSave", false);
    puzzle = new PuzzleState(store.getInt("mask", 0));
    memories = new MemoryBook(store.getInt("memories", 0));
    room = clampRoom(store.getInt("room", 0));
    living.enter(0);
    Random r = new Random(84127);
    for (int i = 0; i < stars.length; i++) stars[i] = r.nextFloat();
    for (int i = 0; i < trees.length; i++) trees[i] = r.nextFloat();
    AudioAttributes attrs =
        new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();
    sounds = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build();
    echo = sounds.load(ctx, R.raw.echo, 1);
    peek = sounds.load(ctx, R.raw.peek, 1);
    petals = sounds.load(ctx, R.raw.petals, 1);
    nestle = sounds.load(ctx, R.raw.nestle, 1);
    notes[0] = sounds.load(ctx, R.raw.note_low, 1);
    notes[1] = sounds.load(ctx, R.raw.note_mid, 1);
    notes[2] = sounds.load(ctx, R.raw.note_high, 1);
    successSound = sounds.load(ctx, R.raw.spark, 1);
    forestHello = sounds.load(ctx, R.raw.forest_hello, 1);
    music = MediaPlayer.create(ctx, R.raw.forest_music);
    if (music != null) {
      music.setLooping(true);
      music.setVolume(.48f, .48f);
    }
    setContentDescription("NIM – Die verlorenen Mondfunken. Interaktives Märchen.");
  }

  private static Bitmap loadArt(Context ctx, String name) {
    try (java.io.InputStream in = ctx.getAssets().open("art/" + name)) {
      Bitmap b = BitmapFactory.decodeStream(in);
      if (b == null) throw new IllegalStateException("Invalid artwork: " + name);
      return b;
    } catch (java.io.IOException e) {
      throw new IllegalStateException("Missing artwork: " + name, e);
    }
  }

  private void art(Canvas c, Bitmap b, float l, float t, float r, float bottom) {
    artRect.set(l, t, r, bottom);
    c.drawBitmap(b, null, artRect, artPaint);
  }

  private int clampRoom(int r) {
    r = Math.max(0, Math.min(PuzzleState.COUNT, r));
    while (r > 0 && !puzzle.accessible(r)) r--;
    return r;
  }

  private void save() {
    if (!hasSave) return;
    store
        .edit()
        .putBoolean("hasSave", true)
        .putInt("mask", puzzle.mask())
        .putInt("room", room)
        .putInt("memories", memories.mask())
        .putBoolean("audio", audio)
        .apply();
  }

  private void sound(int id) {
    if (audio && active && !closed && mode != PAUSE) sounds.play(id, .7f, .7f, 1, 0, 1);
  }

  private void syncMusic() {
    if (closed) return;
    if (!active || !audio || mode == PAUSE) sounds.autoPause();
    if (music == null) return;
    try {
      if (active && audio && mode != PAUSE) {
        if (!music.isPlaying()) music.start();
      } else if (music.isPlaying()) music.pause();
    } catch (IllegalStateException ignored) {
    }
  }

  private void stopInput() {
    pointers.clear();
    keys.clear();
    hold = jumpBuffer = 0;
  }

  public void suspend() {
    active = false;
    stopInput();
    if (mode == PLAY) mode = PAUSE;
    save();
    syncMusic();
  }

  public void resume() {
    active = true;
    last = 0;
    syncMusic();
    invalidate();
  }

  public void close() {
    closed = true;
    if (music != null) music.release();
    sounds.release();
  }

  public boolean back() {
    if (mode == PLAY) {
      mode = PAUSE;
      save();
      stopInput();
    } else if (mode == PAUSE) {
      mode = PLAY;
    } else if (mode == END || mode == JOURNAL) {
      mode = MENU;
    } else return false;
    last = 0;
    syncMusic();
    invalidate();
    return true;
  }

  private void begin(boolean fresh) {
    if (fresh) {
      puzzle = new PuzzleState(0);
      memories = new MemoryBook(0);
      room = 0;
    } else room = clampRoom(room);
    hasSave = true;
    enter(room);
    mode = room == PuzzleState.COUNT ? END : PLAY;
    intro = fresh ? 6.4f : 0;
    save();
  }

  private void enter(int next) {
    intro = 0;
    room = next;
    puzzle.reset(next);
    seedGrowth = puzzle.solved(3) ? 1 : 0;
    for (int i = 0; i < 3; i++) flyBlend[i] = puzzle.solved(4) ? 1 : 0;
    living.enter(next);
    duo.enter(next);
    face = 1;
    watchPlant = -1;
    comfortPulse = gait = lean = gaze = 0;
    playfulness = 0;
    helloCooldown = 0;
    transition = .7f;
    metPuzzle = false;
    landPulse = 0;
    walkBlend = 0;
    friendReveal = next == 2 && puzzle.solved(2) ? 1 : 0;
    trailClock = 0;
    trailHead = 0;
    x = 115;
    y = ground(x);
    vy = 0;
    grounded = true;
    jumpBuffer = 0;
    coyote = 0;
    cam = 0;
    lx = x + 55;
    ly = y - 112;
    for (int i = 0; i < trailX.length; i++) {
      trailX[i] = lx;
      trailY[i] = ly;
    }
    idle = 0;
    demoStep = -1;
    demoTimer = 0;
    noteFlash = 0;
    success = 0;
    hold = 0;
    hint = 0;
    notice = 0;
    gateCooldown = 0;
    pointers.clear();
    keys.clear();
    save();
  }

  private void toggleAudio() {
    audio = !audio;
    store.edit().putBoolean("audio", audio).apply();
    syncMusic();
  }

  private void newGame() {
    if (!hasSave) {
      begin(true);
      return;
    }
    new AlertDialog.Builder(getContext())
        .setTitle("Ein neuer Traum?")
        .setMessage("Der bisherige Spielstand wird ersetzt.")
        .setNegativeButton("Abbrechen", null)
        .setPositiveButton("Neu beginnen", (d, w) -> begin(true))
        .show();
  }

  private static float clamp(float a, float lo, float hi) {
    return Math.max(lo, Math.min(hi, a));
  }

  private static float sin(float a) {
    return (float) Math.sin(a);
  }

  private static float cos(float a) {
    return (float) Math.cos(a);
  }

  private static int mix(int a, int b, float f) {
    f = clamp(f, 0, 1);
    return Color.rgb(
        (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
        (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
        (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
  }

  private float ground(float xx) {
    return SceneLayout.ground(xx);
  }

  private float target() {
    return room == 3 ? puzzle.seedTarget() : room == 4 ? puzzle.flyTarget(x) : 700;
  }

  private boolean near() {
    return Math.abs(x - target()) <= (room == 4 && puzzle.flies() != 7 ? 82 : room >= 3 ? 88 : 235);
  }

  private boolean held(int code) {
    return pointers.containsValue(code)
        || keys.contains(code)
        || (code == 4 && pointers.containsValue(5));
  }

  private void showMessage(String m) {
    message = m;
    notice = 3.0f;
  }

  private void award() {
    duo.interrupt();
    success = 2.5f;
    hold = 0;
    demoStep = -1;
    noteFlash = 0;
    hint = 0;
    sound(successSound);
    save();
    showMessage("Ein Mondfunke ist zurück!");
  }

  private void playNote(int n) {
    if (!near() || room != 0 || puzzle.solved(0)) return;
    demoStep = -1;
    flashNote = n;
    noteFlash = .42f;
    sound(notes[n]);
    boolean right = n == PuzzleState.melodyAt(puzzle.notes());
    duo.interrupt();
    if (puzzle.note(n)) award();
    else if (!right) duo.mistake();
  }

  private void replay() {
    if (room == 0 && !puzzle.solved(0) && near()) {
      duo.interrupt();
      puzzle.reset(0);
      demoStep = 0;
      demoTimer = .82f;
      flashNote = PuzzleState.melodyAt(0);
      noteFlash = .48f;
      sound(notes[flashNote]);
    }
  }

  private void rotate(int d) {
    if (room == 1 && near() && !puzzle.solved(1)) {
      puzzle.rotate(d);
      sound(notes[1]);
      if (puzzle.align()) award();
    }
  }

  private void action() {
    if ((!near() || puzzle.solved(room)) && memories.discover(room, x, grounded)) {
      sound(forestHello);
      save();
      showMessage("Eine Erinnerung für dein Märchenbuch!");
      return;
    }
    if (puzzle.solved(room)) return;
    if (room == 3) {
      int before = puzzle.seedStage();
      if (puzzle.seedAction(x, grounded)) award();
      else if (puzzle.seedStage() != before) {
        sound(forestHello);
        showMessage(
            puzzle.seedStage() == 1
                ? "NIM trägt den kleinen Samen."
                : puzzle.seedStage() == 2
                    ? "Der Samen braucht einen Tropfen Wasser."
                    : "Bring das Wasser zum Samen zurück.");
      } else showMessage("Lumi zeigt dir den Weg.");
      return;
    }
    if (room == 4) {
      if (puzzle.releaseFlies(x, grounded)) award();
      else
        showMessage(
            puzzle.flies() == 7 ? "Bring sie zur Laterne." : "Bleib ruhig bei einem Glühwürmchen.");
      return;
    }
    if (!near()) {
      showMessage("Lumi zeigt dir den Weg.");
      return;
    }
    if (room == 0) replay();
    else if (room == 1) rotate(1);
  }

  private void update(float dt) {
    if (mode == PAUSE) return;
    time += dt;
    transition = Math.max(0, transition - dt);
    if (mode != PLAY) return;
    if (intro > 0) {
      intro = Math.max(0, intro - dt);
      return;
    }
    helloCooldown = Math.max(0, helloCooldown - dt);
    success = Math.max(0, success - dt);
    noteFlash = Math.max(0, noteFlash - dt);
    notice = Math.max(0, notice - dt);
    gateCooldown = Math.max(0, gateCooldown - dt);
    if (demoStep >= 0) {
      demoTimer -= dt;
      if (demoTimer <= 0) {
        demoStep++;
        if (demoStep >= PuzzleState.melodyLength()) {
          demoStep = -1;
        } else {
          demoTimer = .82f;
          flashNote = PuzzleState.melodyAt(demoStep);
          noteFlash = .48f;
          sound(notes[flashNote]);
        }
      }
    }
    float move = (held(2) ? 1 : 0) - (held(1) ? 1 : 0);
    if (move != 0) {
      face = move > 0 ? 1 : -1;
      idle = 0;
    } else idle += dt;
    walkBlend += (Math.abs(move) - walkBlend) * Math.min(1, dt * 10);
    landPulse = Math.max(0, landPulse - dt * 3.8f);
    if (grounded) coyote = .13f;
    else coyote = Math.max(0, coyote - dt);
    jumpBuffer = Math.max(0, jumpBuffer - dt);
    if (jumpBuffer > 0 && coyote > 0) {
      vy = -435;
      grounded = false;
      coyote = 0;
      jumpBuffer = 0;
    }
    float oldX = x;
    x = clamp(x + move * 235 * dt, 50, WORLD - 38);
    gait += Math.abs(x - oldX) * .061f;
    float floor = ground(x);
    if (grounded && vy >= 0) {
      y = floor;
    } else {
      vy += 1050 * dt;
      y += vy * dt;
      if (y >= floor) {
        if (vy > 125) {
          landPulse = 1;
          duo.landed();
        }
        y = floor;
        vy = 0;
        grounded = true;
      }
    }
    if (x > WORLD - 100) {
      if (puzzle.canAdvance(room)) {
        int next = room + 1;
        enter(next);
        if (next == PuzzleState.COUNT) {
          mode = END;
          sound(successSound);
        }
        return;
      }
      x = WORLD - 100;
      if (grounded) y = ground(x);
      if (gateCooldown == 0) {
        showMessage("Hier fehlt noch ein Mondfunke.");
        gateCooldown = 3;
      }
    }
    cam +=
        (clamp(x - viewWidth * .42f, 0, Math.max(0, WORLD - viewWidth)) - cam)
            * Math.min(1, dt * 4.5f);
    if (room == 4 && !puzzle.solved(4)) {
      int before = puzzle.flies();
      puzzle.calmFlies(dt, x, grounded, move != 0);
      if (before != puzzle.flies()) {
        sound(forestHello);
        showMessage(
            puzzle.flies() == 7 ? "Alle sind da! Zur Laterne." : "Ein kleines Licht folgt dir!");
      }
    }
    if (!metPuzzle && near()) {
      metPuzzle = true;
      if (room == 0 && !puzzle.solved(0)) replay();
    }
    float tx = x + face * 58, ty = y - 105 + sin(time * 2.7f) * 12;
    if (!puzzle.solved(room) && room < 3) {
      if (!near()) {
        tx = x + clamp(target() - x, -96, 96);
      } else if (idle > 1.3f) {
        tx =
            room == 0
                ? (demoStep >= 0
                    ? 605 + flashNote * 95
                    : hint > 0 ? 605 + PuzzleState.melodyAt(puzzle.notes()) * 95 : 520)
                : room == 1 ? 560 : 627;
        ty = ground(tx) - (room == 0 ? 154 : 130) + sin(time * 2) * 6;
      }
    }
    if (room >= 3 && !puzzle.solved(room)) {
      tx = x + clamp(target() - x, -125, 125);
      ty = ground(tx) - 102 + sin(time * 2) * 8;
    }
    if (room == 2 && near() && held(4) && !puzzle.solved(2)) {
      tx = 649 + hold * 12;
      ty = gyFriend() - 102 - 26 * friendReveal + sin(time * 3) * 4;
      hold += dt;
      if (hold >= 1.15f) {
        hold = 0;
        comfortPulse = 1;
        if (puzzle.comfort()) award();
        else sound(notes[puzzle.courage() % 3]);
      }
    } else hold = 0;
    comfortPulse = Math.max(0, comfortPulse - dt * 1.15f);
    boolean guiding = !puzzle.solved(room) && (near() || room >= 3 || x > target());
    boolean busy = demoStep >= 0 || hold > 0 || success > 0;
    Friendship.Beat previous = duo.beat();
    int plant = living.curiousPlant(x);
    duo.step(dt, false, move != 0 || !grounded || held(3) || held(4), busy, guiding, plant >= 0);
    Friendship.Beat beat = duo.beat();
    if (previous != beat) {
      if (beat == Friendship.Beat.FLOWER) {
        watchPlant = plant;
        sound(petals);
      }
      if (beat == Friendship.Beat.NESTLE) sound(nestle);
      if (beat == Friendship.Beat.ECHO) sound(echo);
    }
    playfulness +=
        ((beat == Friendship.Beat.FLOWER || beat == Friendship.Beat.HIDE ? 1 : 0) - playfulness)
            * Math.min(1, dt * 5);
    switch (beat) {
      case FLOWER:
        tx = living.plantX(watchPlant) + sin(duo.age() * 3) * 16;
        ty = ground(tx) - 55 - 9 * cos(duo.age() * 4);
        break;
      case HIDE:
        if (duo.behind()) {
          tx = x - face * 26;
          ty = y - 74;
        } else {
          tx = x + face * 48;
          ty = y - 130 + sin(duo.age() * 7) * 9;
          if (duo.age() - dt < 1.6f) sound(peek);
        }
        break;
      case ECHO:
        tx = x + face * 58;
        ty = y - 78 - duo.bounce();
        break;
      case NESTLE:
        tx = x + face * 39;
        ty = y - 65;
        break;
      case REST:
        tx = x + face * 29;
        ty = y - 54 + sin(time * 1.4f) * 3;
        break;
      default:
        break;
    }
    lean += (duo.tilt() - lean) * Math.min(1, dt * 7);
    gaze += (clamp((ly - y + 77) / 40, -1, 1) - gaze) * Math.min(1, dt * 8);
    tx = clamp(tx, 23, WORLD - 23);
    if (idle > 7 && near() && !puzzle.solved(room)) hint = 1;
    lx += (tx - lx) * Math.min(1, dt * (beat == Friendship.Beat.FOLLOW ? 4.6f : 8));
    ly += (ty - ly) * Math.min(1, dt * (beat == Friendship.Beat.FOLLOW ? 4.6f : 8));
    trailClock += dt;
    if (trailClock >= .045f) {
      trailClock = 0;
      trailHead = (trailHead + 1) % trailX.length;
      trailX[trailHead] = lx;
      trailY[trailHead] = ly;
    }
    float revealTarget =
        room == 2
            ? (puzzle.solved(2)
                ? 1
                : puzzle.courage() / 3f + (held(4) && near() ? hold / 3.45f : 0))
            : 0;
    friendReveal += (clamp(revealTarget, 0, 1) - friendReveal) * Math.min(1, dt * 4);
    if (room == 3 && puzzle.solved(3)) seedGrowth = Math.min(1, seedGrowth + dt * .65f);
    if (room == 4)
      for (int i = 0; i < 3; i++)
        if ((puzzle.flies() & (1 << i)) != 0) flyBlend[i] = Math.min(1, flyBlend[i] + dt * 1.6f);
        else flyBlend[i] = 0;
    living.update(dt, x, y, lx, ly, move != 0, grounded);
  }

  @Override
  protected void onDraw(Canvas c) {
    super.onDraw(c);
    long now = SystemClock.uptimeMillis();
    float dt = last == 0 ? 0 : Math.min(.045f, (now - last) / 1000f);
    last = now;
    if (getWidth() <= 0 || getHeight() <= 0) return;
    sceneScale = Math.max(getHeight() / H, getWidth() / WORLD);
    viewWidth = getWidth() / sceneScale;
    float sw = getWidth() - safeLeft - safeRight, sh = getHeight() - safeTop - safeBottom;
    scale = Math.min(sw / W, sh / H);
    ox = safeLeft + (sw - W * scale) / 2;
    oy = safeTop + (sh - H * scale) / 2;
    uiExtra = SceneLayout.extra(sw / scale);
    if (active && !closed) update(dt);
    cam = clamp(cam, 0, Math.max(0, WORLD - viewWidth));
    c.drawColor(0xff08151d);
    c.save();
    c.scale(sceneScale, sceneScale);
    c.clipRect(0, 0, viewWidth, H);
    int scene = (mode == MENU || mode == JOURNAL) ? 0 : room;
    float camera = (mode == MENU || mode == JOURNAL) ? 0 : cam;
    landscape(c, scene, camera);
    c.save();
    c.translate(-camera, 0);
    drawScene(c, scene);
    if (mode == MENU || mode == JOURNAL) {
      drawNim(c, 285, ground(285), 1, false, 0);
      drawLumi(c, 365, 286, 1);
    } else if (mode == END) {
      drawNim(c, 650, ground(650), 1, false, 0);
      drawLumi(c, 716, 265, 1);
    } else {
      if (duo.behind()) drawLumi(c, lx, ly, 1 - .64f * duo.peek());
      int look = idle > .7f && !duo.behind() && Math.abs(lx - x) > 24 ? (lx > x ? 1 : -1) : face;
      drawNim(
          c, x, y, look, Math.abs((held(2) ? 1 : 0) - (held(1) ? 1 : 0)) > 0 && mode == PLAY, idle);
      if (!duo.behind()) {
        if (duo.beat() != Friendship.Beat.REST) drawTrail(c);
        drawLumi(c, lx, ly, hold > 0 ? 1.38f : 1);
      }
    }
    c.restore();
    foreground(c, camera);
    c.restore();
    c.save();
    c.translate(ox, oy);
    c.scale(scale, scale);
    if (mode == MENU) menu(c);
    else if (mode == JOURNAL) journal(c);
    else if (mode == END) ending(c);
    else {
      hud(c);
      if (mode == PAUSE) pause(c);
      else if (intro > 0) introScene(c);
    }
    c.restore();
    if (transition > 0) {
      color(((int) (150 * transition / .7f) << 24) | 0x08151d);
      c.drawRect(0, 0, getWidth(), getHeight(), p);
    }
    if (active && !closed && mode != PAUSE) postInvalidateOnAnimation();
  }

  private void color(int c) {
    p.reset();
    p.setAntiAlias(true);
    p.setColor(c);
  }

  private void rect(Canvas c, float l, float t, float r, float b, int v) {
    color(v);
    c.drawRect(l, t, r, b, p);
  }

  private void oval(Canvas c, float l, float t, float r, float b, int v) {
    color(v);
    c.drawOval(l, t, r, b, p);
  }

  private void circle(Canvas c, float a, float b, float r, int v) {
    color(v);
    c.drawCircle(a, b, r, p);
  }

  private void round(Canvas c, float l, float t, float r, float b, float rad, int v) {
    color(v);
    c.drawRoundRect(l, t, r, b, rad, rad, p);
  }

  private void line(Canvas c, float x1, float y1, float x2, float y2, float stroke, int v) {
    color(v);
    p.setStrokeWidth(stroke);
    p.setStrokeCap(Paint.Cap.ROUND);
    c.drawLine(x1, y1, x2, y2, p);
  }

  private void shape(Canvas c, int v) {
    color(v);
    c.drawPath(path, p);
  }

  private void text(
      Canvas c, String s, float x, float y, float size, int v, boolean bold, boolean center) {
    color(v);
    p.setTypeface(bold ? SANS_BOLD : SANS);
    p.setTextSize(size);
    p.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
    c.drawText(s, x, y, p);
  }

  private void serif(Canvas c, String s, float x, float y, float size, int v) {
    color(v);
    p.setTypeface(SERIF);
    p.setTextSize(size);
    p.setTextAlign(Paint.Align.CENTER);
    c.drawText(s, x, y, p);
  }

  // Cache one unit falloff per hue. Per-frame alpha and radius stay on the paint/matrix.
  private void glow(Canvas c, float x, float y, float radius, int rgb, int a) {
    if (a <= 0 || radius <= 0) return;
    int hue = rgb & 0xffffff;
    RadialGradient gradient = lights.get(hue);
    if (gradient == null) {
      gradient =
          new RadialGradient(
              0,
              0,
              1,
              new int[] {0xff000000 | hue, 0x55000000 | hue, hue},
              new float[] {0, .38f, 1},
              Shader.TileMode.CLAMP);
      lights.put(hue, gradient);
    }
    lightMatrix.setScale(radius, radius);
    lightMatrix.postTranslate(x, y);
    gradient.setLocalMatrix(lightMatrix);
    color(0xffffffff);
    p.setAlpha(a);
    p.setShader(gradient);
    c.drawCircle(x, y, radius, p);
    p.setShader(null);
  }

  private void landscape(Canvas c, int s, float camera) {
    int index = Math.min(s, 4);
    if (index < 3) art(c, forestArt[index], -camera, 0, WORLD - camera, H);
    else {
      c.save();
      c.translate(-camera, 0);
      c.drawBitmapMesh(forestArt[index], 9, 4, landMesh[index - 3], 0, null, 0, artPaint);
      c.restore();
    }
    // Separate drifting veils, streaks of reflected moonlight and near-bank spray.
    c.save();
    c.translate(-camera, 0);
    if (s == 2) {
      for (int i = 0; i < 24; i++) {
        float t = (time * (.8f + trees[i] * .32f) + stars[i]) % 1;
        float px = 735 + trees[i + 28] * 76 + 13 * t, py = 269 + t * 85;
        line(
            c,
            px,
            py,
            px + 1,
            py + 5 + stars[i] * 9,
            1.3f,
            ((int) (76 * sin(t * 3.14159f)) << 24) | 0xbef9ff);
      }
      for (int i = 0; i < 9; i++) {
        float t = (time * .48f + trees[i]) % 1;
        glow(
            c,
            736 + i * 13 + t * 25,
            355 - t * 37,
            28 + t * 23,
            0xffbbecfa,
            (int) (25 * sin(t * 3.14159f)));
      }
    }
    if (s == 4)
      for (int i = 0; i < 27; i++) {
        float xx = 345 + stars[i] * 765, yy = 310 + stars[i + 27] * 43;
        line(
            c,
            xx,
            yy,
            xx + 9 + 7 * sin(time * 1.6f + i),
            yy,
            1,
            ((int) (26 + 25 * sin(time * 2 + i)) << 24) | 0xffe6a3);
      }
    if (s == 3)
      for (int i = 0; i < 10; i++) {
        float t = (time * .043f + stars[i]) % 1;
        float xx = 315 + 760 * t, yy = 96 + trees[i] * 92 + t * 92 + sin(i + time * .8f) * 20;
        c.save();
        c.translate(xx, yy);
        c.rotate(-24 + sin(time + i) * 26);
        line(c, 0, 0, 0, 10, 1, 0x88fae7b6);
        color(0x99ffedda);
        p.setStyle(Paint.Style.STROKE);
        c.drawArc(-6, -4, 6, 6, 195, 150, false, p);
        c.restore();
      }
    c.restore();
    // Gentle moving atmospheric layer over the painted environment.
    for (int i = 0; i < 5; i++) {
      float xx = (i * 330 - camera * .65f + sin(time * .12f + i) * 40 + 1800) % 1800 - 200;
      c.save();
      c.translate(xx, 295 + i % 2 * 45 + sin(time * .3f + i) * 12);
      c.scale(1.48f, .32f);
      glow(c, 0, 0, 210, 0xff86d3db, 26);
      c.restore();
    }
    if (s == 1) rect(c, 0, 0, viewWidth, H, 0x091f183a);
    if (s == 2 || s == 4 || s == 5) { // Subtle cool reflected light in the waterfall clearing.
      glow(c, 800 - camera, 290, 158, 0xff8cdbed, (int) (18 + 7 * sin(time * .95f)));
    }
    float px = ((mode == MENU || mode == JOURNAL) ? 365 : mode == END ? 716 : lx) - camera,
        py = (mode == MENU || mode == JOURNAL) ? 286 : mode == END ? 265 : ly;
    glow(c, px, py, 155, GOLD, 53);
    c.save();
    c.translate(px, ground(px + camera) - 7);
    c.scale(1.1f, .33f);
    glow(c, 0, 0, 112, 0xffffbf63, (int) clamp(132 - (ground(px + camera) - py) * .6f, 12, 120));
    c.restore();
  }

  private void drawScene(Canvas c, int s) {
    for (int i = 0; i < 18; i++) {
      float xx = 48 + i * 79 + trees[i] * 24;
      float yy = ground(xx) - 4;
      float d = (float) Math.hypot(lx - xx, ly - yy);
      if (d < 160) {
        glow(c, xx, yy, 27, GOLD, (int) (25 * (1 - d / 160)));
      }
    }
    for (int i = 0; i < 24; i++) {
      float xx = 70 + i * 59 + sin(time * .55f + i) * 16,
          yy = 275 + sin(i * 1.77f + time * .6f) * 56;
      float alpha = .5f + .5f * sin(time * 1.3f + i * 2);
      glow(c, xx, yy, 12, GOLD, (int) (25 + 30 * alpha));
      circle(c, xx, yy, 1.5f, ((int) (100 + alpha * 130) << 24) | 0xffe2a8);
    }
    if (s < PuzzleState.COUNT && mode != MENU && mode != JOURNAL && mode != END) {
      drawLivingForest(c, s);
      drawMemory(c, s);
    }
    if (s == 0) drawMushrooms(c);
    else if (s == 1) drawShadow(c);
    else if (s == 2) drawCreature(c);
    else if (s == 3) drawSeedStory(c);
    else if (s == 4) drawFireflyStory(c);
    else drawMoonTree(c);
    if (s < PuzzleState.COUNT) {
      drawGate(c, s);
      if (puzzle.solved(s)) {
        float sy = 224 + sin(time * 2) * 6;
        float sx = s == 3 ? 810 : s == 4 ? PuzzleState.LANTERN_X : 700;
        glow(c, sx, sy, 45, GOLD, 120);
        diamond(c, sx, sy, 10, GOLD);
      }
    }
    if (s < 3 && mode == PLAY && near() && hint > 0 && !puzzle.solved(s)) {
      float hx =
          s == 0
              ? 605
                  + PuzzleState.melodyAt(Math.min(puzzle.notes(), PuzzleState.melodyLength() - 1))
                      * 95
              : s == 1 ? 700 : 758;
      float hy = s == 0 ? ground(hx) - 118 : s == 1 ? 153 : ground(hx) - 235;
      float pulse = sin(time * 3) * 5;
      glow(c, hx, hy + pulse, 27, GOLD, 95);
      diamond(c, hx, hy + pulse, 6, GOLD);
    }
    if (success > 0 && s < PuzzleState.COUNT) {
      for (int i = 0; i < 18; i++) {
        float a = i * 6.283f / 18, r = (2.5f - success) * 45 + 20;
        diamond(c, (s >= 3 ? x : 700) + cos(a) * r, 240 + sin(a) * r, 2 + success * .7f, CREAM);
      }
    }
  }

  /** Small-scale decorative encounters, rendered independently from the painted backdrop. */
  private void drawLivingForest(Canvas c, int scene) {
    for (int i = 0; i < LivingForest.PLANTS; i++) {
      float xx = living.plantX(i), yy = ground(xx), b = living.bloom(i), pulse = living.pulse(i);
      if (xx < cam - 55 || xx > cam + viewWidth + 55) continue;
      float h = 24 + i % 3 * 6, sway = sin(time * 1.5f + i) * 3 + (x < xx ? 1 : -1) * pulse * 5;
      c.save();
      c.translate(xx, yy);
      c.rotate(sway * .9f);
      int stem = mix(0xff426b54, 0xff94ab64, b * .55f);
      path.reset();
      path.moveTo(0, 0);
      path.quadTo(-5, -h * .5f, 1, -h);
      color(stem);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2.2f);
      c.drawPath(path, p);
      for (int j = 0; j < 2; j++) {
        float sign = j == 0 ? -1 : 1, base = -7 - j * 9;
        path.reset();
        path.moveTo(0, base);
        path.quadTo(sign * 8, base - 12, sign * 15, base - 10);
        path.quadTo(sign * 9, base + 2, 0, base);
        path.close();
        shape(c, mix(0xff345644, 0xff839c58, b * .6f));
      }
      int petal = scene == 1 ? 0xffc7b5ee : scene == 2 ? 0xffa4dce4 : 0xffffdc8f;
      if (b > .05f) glow(c, 1, -h, 20 + 15 * b, petal, (int) (70 * b));
      for (int j = 0; j < 5; j++) {
        c.save();
        c.rotate(j * 72 + sin(time + i) * 4, 1, -h);
        float spread = 3 + 5 * b;
        oval(c, -2.5f, -h - spread - 5, 4.5f, -h + 1, mix(0xff687f75, petal, .45f + .55f * b));
        c.restore();
      }
      circle(c, 1, -h, 2.4f, mix(0xff9f9e71, CREAM, b));
      c.restore();
      if (pulse > .03f)
        for (int j = 0; j < 5; j++) {
          float age = 1 - pulse;
          float px = xx + cos(j * 1.6f) * age * 25, py = yy - h - age * 35 + sin(j * 3) * 6;
          diamond(c, px, py, 1.3f + pulse, ((int) (210 * pulse) << 24) | (petal & 0xffffff));
        }
    }
    for (int i = 0; i < LivingForest.CREATURES; i++) {
      float xx = living.creatureX(i),
          yy = ground(xx),
          trust = living.trust(i),
          greet = living.greet(i);
      if (xx < cam - 50 || xx > cam + viewWidth + 50) continue;
      float hop = Math.abs(sin(living.clock() * 3.2f + i * 2)) * (trust > .5f ? 2 : 6) + greet * 3;
      oval(c, xx - 17, yy - 2, xx + 17, yy + 4, 0x77071015);
      c.save();
      c.translate(xx, yy - hop);
      c.scale(x < xx ? -1 : 1, 1);
      int fur = scene == 1 ? 0xff52616d : scene == 2 ? 0xff456e6a : 0xff556d4e;
      // Rounded moss-mice: leaf ears, softly shaded body and tiny eyes.
      for (int side = -1; side <= 1; side += 2) {
        c.save();
        c.rotate(side * (23 + sin(time * 2 + i) * 6), side * 8, -23);
        oval(c, side * 8 - 5, -39, side * 8 + 5, -20, 0xff2e4943);
        oval(c, side * 8 - 2.5f, -35, side * 8 + 2.5f, -24, 0xff9caa72);
        c.restore();
      }
      color(fur);
      p.setShader(
          new RadialGradient(
              -5,
              -20,
              31,
              new int[] {mix(fur, 0xffa6bd89, .52f), fur, 0xff182f33},
              null,
              Shader.TileMode.CLAMP));
      c.drawOval(-17, -31, 17, 0, p);
      p.setShader(null);
      oval(c, -10, -14, 10, -1, 0x335ed1b0);
      boolean blink = (time + i * 1.9f) % 4.4f > 4.22f;
      for (int side = -1; side <= 1; side += 2) {
        float ex = side * 6 + 3;
        if (blink) line(c, ex - 2, -20, ex + 2, -20, 1.2f, CREAM);
        else {
          circle(c, ex, -20, 3.2f, CREAM);
          circle(c, ex + 1, -20, 1.4f, INK);
        }
      }
      circle(c, 5, -14, 1.7f, 0xffc19b7c);
      oval(c, -11, -4, -3, 2, 0xff283c36);
      oval(c, 6, -4, 14, 2, 0xff283c36);
      if (trust > .6f || greet > .1f) {
        float py = -45 - sin(time * 3) * 3;
        glow(c, 0, py, 12, GOLD, 45);
        diamond(c, 0, py, 3.2f, CREAM);
      }
      c.restore();
    }
  }

  private void diamond(Canvas c, float x, float y, float r, int v) {
    path.reset();
    path.moveTo(x, y - r);
    path.lineTo(x + r * .60f, y);
    path.lineTo(x, y + r);
    path.lineTo(x - r * .60f, y);
    path.close();
    shape(c, v);
  }

  private final LightingColorFilter unlit = new LightingColorFilter(0xff64778a, 0xff01050a);

  private void drawGate(Canvas c, int scene) {
    float gx = 1330, gy = ground(gx);
    boolean open = puzzle.solved(scene);
    oval(c, gx - 101, gy - 6, gx + 101, gy + 9, 0x7808181a);
    if (!open) {
      oval(c, gx - 58, gy - 163, gx + 58, gy + 2, 0xde0c2130);
      artPaint.setColorFilter(unlit);
    } else glow(c, gx, gy - 85, 128, GOLD, 155);
    art(c, arch, gx - 109, gy - 221, gx + 109, gy + 8);
    artPaint.setColorFilter(null);
    if (!open) {
      diamond(c, gx, gy - 76, 10, 0xff91b7bb);
      return;
    }
    for (int i = 0; i < 10; i++) {
      float t = (time * .41f + stars[i]) % 1;
      diamond(c, gx - 32 + trees[i] * 64, gy - 125 * t, 3 * sin(t * 3.14f), CREAM);
    }
  }

  private void drawMushrooms(Canvas c) {
    for (int i = 0; i < 3; i++) {
      float xx = 605 + i * 95, yy = ground(xx), h = 91 + i % 2 * 13;
      boolean lit = flashNote == i && noteFlash > 0;
      int col = mushroomColors[i];
      glow(c, xx, yy - h * .70f, lit ? 95 : 52, col, lit ? 180 : 60);
      art(c, mushroomArt[i], xx - 43, yy - h, xx + 43, yy + 1);
      if (lit) glow(c, xx, yy - h * .70f, 38, col, 100);
      circle(c, xx, yy - h * .76f, 11, 0xdffff0ce);
      symbol(c, xx, yy - h * .76f, i, 7);
    }
    // Four visual beats remain visible for children who cannot hear the music.
    for (int i = 0; i < PuzzleState.melodyLength(); i++) {
      float xx = 646 + i * 36;
      int mc = mushroomColors[PuzzleState.melodyAt(i)];
      if (i < puzzle.notes() || demoStep == i) glow(c, xx, 255, 24, mc, 125);
      circle(c, xx, 255, 10, mc);
      symbol(c, xx, 255, PuzzleState.melodyAt(i), 5);
      if (i < puzzle.notes()) circle(c, xx, 269, 2.5f, CREAM);
    }
    if (room == 0 && near() && !puzzle.solved(0)) {
      if (hint == 1 || demoStep >= 0) glow(c, 700, 253, 85, GOLD, 30);
    }
  }

  private void bird(Canvas c, float x, float y, float angle, float sc, int col) {
    c.save();
    c.translate(x, y);
    c.rotate(angle);
    c.scale(sc, sc);
    path.reset();
    path.moveTo(-45, 4);
    path.cubicTo(-28, -2, -18, -16, -7, -13);
    path.cubicTo(-13, -49, 17, -50, 20, -7);
    path.cubicTo(32, -9, 39, -4, 45, 2);
    path.lineTo(34, 8);
    path.quadTo(13, 28, -7, 15);
    path.lineTo(-37, 22);
    path.lineTo(-27, 9);
    path.close();
    shape(c, col);
    c.restore();
  }

  private void symbol(Canvas c, float x, float y, int i, float r) {
    if (i == 0) {
      circle(c, x, y, r * .54f, INK);
    } else if (i == 1) {
      circle(c, x - r * .6f, y, r * .4f, INK);
      circle(c, x + r * .6f, y, r * .4f, INK);
    } else {
      path.reset();
      path.moveTo(x, y - r * .8f);
      path.lineTo(x + r * .75f, y + r * .65f);
      path.lineTo(x - r * .75f, y + r * .65f);
      path.close();
      shape(c, INK);
    }
  }

  private void introScene(Canvas c) {
    float t = 6.4f - intro;
    rect(c, -uiExtra, 0, W + uiExtra, H, 0xe0122535);
    glow(c, 480, 200, 215, GOLD, 72);
    float shake = t > 1.3f && t < 2.1f ? sin(t * 43) * 8 : 0;
    circle(c, 480 + shake, 200, 85, 0xfff0dfb5);
    oval(c, 443 + shake, 174, 455 + shake, 189, INK);
    oval(c, 505 + shake, 174, 517 + shake, 189, INK);
    if (t > 1.3f && t < 2.1f) oval(c, 464 + shake, 206, 496 + shake, 237, 0xff8d7965);
    else {
      color(0xff9f8a70);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(3);
      c.drawArc(460, 195, 500, 219, 0, 180, false, p);
    }
    if (t > 1.7f) {
      for (int i = 0; i < PuzzleState.COUNT; i++) {
        float u = clamp((t - 1.7f) * .34f, 0, 1);
        float xx = 480 + (i - 2) * 125 * u + sin(t * 3 + i) * 8, yy = 200 + u * (105 + i * 17);
        glow(c, xx, yy, 40, GOLD, 120);
        diamond(c, xx, yy, 9, GOLD);
      }
    }
    serif(
        c,
        t < 1.3f ? "Eines Nachts …" : t < 2.5f ? "HATSCHI!" : "Fünf Mondfunken fallen in den Wald.",
        480,
        385,
        29,
        CREAM);
    if (t > 2.5f)
      text(c, "NIM und Lumi machen sich auf den Weg.", 480, 424, 19, 0xffbad4cb, false, true);
    text(c, "Tippen zum Weiterträumen", 480, 502, 15, 0xffb1c6c4, false, true);
  }

  private void drawShadow(Canvas c) {
    float gy = ground(700);
    glow(c, 700, 279, 165, 0xffecd4a0, 65);
    // Moonstone medallion instead of a flat rectangular puzzle panel.
    oval(c, 579, gy - 19, 821, gy + 9, 0x88101c24);
    art(c, rockArt, 579, gy - 55, 821, gy + 6);
    color(0xffb3bcaa);
    p.setShader(
        new RadialGradient(
            679,
            249,
            121,
            new int[] {0xffd6d5aa, 0xff849e93, 0xff334f55},
            null,
            Shader.TileMode.CLAMP));
    c.drawCircle(700, 279, 106, p);
    p.setShader(null);
    color(0xffa4b8aa);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.7f);
    c.drawCircle(700, 279, 99, p);
    c.drawCircle(700, 279, 91, p);
    for (int i = 0; i < 12; i++) {
      float a = i * 6.283f / 12;
      diamond(c, 700 + cos(a) * 95, 279 + sin(a) * 95, 3.8f, 0xffd4cda3);
    }
    color(0xffcbd0ba);
    p.setShader(new RadialGradient(685, 252, 95, 0xfff6e4b7, 0xff9aaea1, Shader.TileMode.CLAMP));
    c.drawCircle(700, 279, 79, p);
    p.setShader(null);
    bird(c, 700, 279, 0, 1.16f, 0xff91a499);
    bird(
        c, 700, 279, (puzzle.shadow() - 4) * 60, 1.06f, puzzle.solved(1) ? 0xff557c72 : 0xff263c47);
    circle(c, 700, 279, 4, GOLD);
    line(c, 625, gy, 775, gy, 5, 0xff455f61);
    circle(c, 700, gy - 22, 27, 0xff172d39);
    circle(c, 700, gy - 22, 21, 0xffb1ab83);
    line(
        c,
        700,
        gy - 22,
        700 + cos(puzzle.shadow() * 1.047f) * 17,
        gy - 22 + sin(puzzle.shadow() * 1.047f) * 17,
        4,
        INK);
    if (hint > 0 && !puzzle.solved(1)) glow(c, 700, 279, 85, GOLD, 55);
  }

  private float gyFriend() {
    return ground(758);
  }

  private void drawCreature(Canvas c) {
    float xx = 758, gy = ground(xx);
    int n = puzzle.solved(2) ? 3 : puzzle.courage();
    float wob = sin(time * 1.6f) * 2;
    glow(c, xx, gy - 73, 125, GOLD, 18 + n * 18);
    oval(c, xx - 87, gy - 5, xx + 87, gy + 6, 0x55071017);
    float trust = friendReveal;
    float hop = comfortPulse * sin(comfortPulse * 3.14159f);
    c.save();
    c.translate(xx + 9 - 19 * trust, gy - 2 - 9 * trust - 3 * sin(time * 1.35f));
    c.scale(.86f + .16f * trust, .83f + .18f * trust + .06f * hop);
    c.rotate((1 - trust) * 6 + sin(time * 1.5f) * 1.3f - 5 * hop, 0, -55);
    boolean shyBlink = time % 5.8f > 5.63f || comfortPulse > .87f;
    art(c, shyBlink ? friendBlink : friendArt, -103, -199 + wob, 103, 0);
    glow(c, -57, -100, 72, GOLD, (int) (12 + trust * 42 + hop * 65));
    c.restore();
    art(c, rockArt, xx - 97, gy - 65, xx + 116, gy + 12);
    if (trust > .02f) {
      for (int i = 0; i < 7; i++) {
        float t = (time * .46f + i * .133f) % 1,
            px = xx - 77 + i * 24 + sin(i + time) * 8,
            py = gy - 33 - t * 104;
        glow(c, px, py, 12, GOLD, (int) (90 * trust * sin(t * 3.14f)));
        circle(c, px, py, 1.8f, ((int) (224 * trust * sin(t * 3.14f)) << 24) | 0xffea99);
      }
    }
    for (int i = 0; i < 3; i++) {
      float xx2 = xx - 38 + i * 38;
      circle(c, xx2, gy - 215, 11, 0x990c2029);
      diamond(c, xx2, gy - 215, 7, i < n ? GOLD : 0xffa4c6cf);
      if (i < n) glow(c, xx2, gy - 215, 24, GOLD, 100);
    }
    if (hold > 0) {
      float dx = xx - 38 + n * 38, dy = gy - 215;
      color(GOLD);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2);
      c.drawArc(dx - 14, dy - 14, dx + 14, dy + 14, -90, 360 * hold / 1.15f, false, p);
      for (int i = 0; i < 7; i++) {
        float t = (time * .76f + i / 7f) % 1;
        circle(
            c,
            lx + (dx - lx) * t,
            ly + (dy - ly) * t - 24 * sin(t * 3.14f),
            1.8f * sin(t * 3.14f),
            CREAM);
      }
    }
  }

  private String storyInstruction() {
    if (room == 3) {
      String[] hints = {
        "Nimm den Samen mit ✧.",
        "Pflanze den Samen in die Erde.",
        "Hole einen Tropfen an der Quelle.",
        "Gieße den kleinen Samen."
      };
      return hints[Math.min(3, puzzle.seedStage())];
    }
    return puzzle.flies() == 7
        ? "Bring die Glühwürmchen zur Laterne. ✧"
        : "Bleib bei den Glühwürmchen ganz ruhig stehen.";
  }

  private void drawMemory(Canvas c, int room) {
    float xx = MemoryBook.x(room), yy = ground(xx) - 46;
    boolean found = memories.found(room);
    if (found) {
      circle(c, xx, yy, 3, 0xff819b87);
      return;
    }
    float visible = clamp(1 - Math.abs(x - xx) / 210, 0, 1);
    if (visible < .05f) return;
    glow(c, xx, yy, 24, 0xffb6d7f0, (int) (70 * visible));
    c.save();
    c.rotate(-12, xx, yy);
    round(c, xx - 12, yy - 15, xx + 12, yy + 15, 4, 0xff4c6875);
    line(c, xx, yy - 12, xx, yy + 11, 1.2f, CREAM);
    diamond(c, xx + 5, yy - 2, 4, CREAM);
    c.restore();
    if (Math.abs(x - xx) <= 65 && grounded) diamond(c, xx, yy - 25 + sin(time * 3) * 3, 5, GOLD);
  }

  private void drawSeed(Canvas c, float xx, float yy) {
    glow(c, xx, yy, 23, GOLD, 65);
    c.save();
    c.rotate(26, xx, yy);
    oval(c, xx - 8, yy - 14, xx + 8, yy + 14, 0xffc19b58);
    line(c, xx, yy - 9, xx, yy + 10, 1.4f, CREAM);
    c.restore();
  }

  private void drawDrop(Canvas c, float xx, float yy) {
    glow(c, xx, yy, 25, 0xff8fe4ff, 75);
    path.reset();
    path.moveTo(xx, yy - 15);
    path.cubicTo(xx - 3, yy - 7, xx - 13, yy + 3, xx, yy + 12);
    path.cubicTo(xx + 13, yy + 3, xx + 3, yy - 7, xx, yy - 15);
    shape(c, 0xff98e8f4);
    circle(c, xx - 3, yy + 2, 3, CREAM);
  }

  private void drawSeedStory(Canvas c) {
    int stage = puzzle.seedStage();
    float gy = ground(810);
    art(c, rockArt, 1018, ground(1080) - 47, 1140, ground(1080) + 5);
    glow(c, 1080, ground(1080) - 36, 44, 0xff76d4ed, 70);
    oval(c, 1048, ground(1080) - 22, 1112, ground(1080) - 7, 0xff72becd);
    drawDrop(c, 1080, ground(1080) - 43 + sin(time * 2) * 4);
    oval(c, 754, gy - 8, 866, gy + 9, 0xff302c27);
    oval(c, 763, gy - 8, 857, gy + 3, 0xff77674a);
    if (stage == 0) drawSeed(c, 490, ground(490) - 21);
    if (stage == 1) drawSeed(c, x + face * 27, y - 42);
    if (stage == 2 || stage == 3) {
      drawSeed(c, 810, gy - 10);
      if (stage == 3) drawDrop(c, x + face * 28, y - 42);
    }
    if (stage == 4) {
      float growth = .12f + .88f * seedGrowth;
      c.save();
      c.scale(growth, growth, 810, gy);
      c.rotate(1.2f * sin(time * 1.35f), 810, gy);
      glow(c, 810, gy - 124, 128, GOLD, 110);
      art(c, sapling, 706, gy - 185, 909, gy + 8);
      c.restore();
    } else {
      float tx = puzzle.seedTarget();
      glow(c, tx, ground(tx) - 61, 30, GOLD, 55);
      diamond(c, tx, ground(tx) - 73 + sin(time * 3) * 5, 6, CREAM);
    }
  }

  private void drawFireflyStory(Canvas c) {
    int flies = puzzle.flies();
    float gx = PuzzleState.LANTERN_X, gy = ground(gx);
    if (!puzzle.solved(4)) artPaint.setColorFilter(unlit);
    art(c, lantern, gx - 61, gy - 167, gx + 19, gy + 8);
    artPaint.setColorFilter(null);
    if (puzzle.solved(4)) glow(c, gx, gy - 107, 128, GOLD, 124);
    for (int i = 0; i < 3; i++) {
      boolean joined = (flies & (1 << i)) != 0;
      float xx = PuzzleState.fireflyX(i), yy = ground(xx) - 62;
      if (joined) {
        float bx = puzzle.solved(4) ? gx : lx, by = puzzle.solved(4) ? gy - 100 : ly;
        float dx = bx + cos(time * 2 + i * 2.094f) * (puzzle.solved(4) ? 12 : 34),
            dy = by + sin(time * 2 + i * 2.094f) * (puzzle.solved(4) ? 19 : 23);
        float blend = flyBlend[i] * flyBlend[i] * (3 - 2 * flyBlend[i]);
        xx += (dx - xx) * blend;
        yy += (dy - yy) * blend;
      } else {
        xx += sin(time * 1.7f + i) * 12;
        yy += sin(time * 2 + i) * 9;
      }
      glow(c, xx, yy, 28, GOLD, 95);
      oval(c, xx - 10, yy - 8, xx, yy, 0x88fff1c7);
      oval(c, xx, yy - 8, xx + 10, yy, 0x88fff1c7);
      circle(c, xx, yy, 5, CREAM);
      if (!joined) {
        float tr = puzzle.trust(i);
        color(CREAM);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        c.drawArc(xx - 15, yy - 15, xx + 15, yy + 15, -90, 360 * tr, false, p);
      }
    }
    if (!puzzle.solved(4) && flies == 7) {
      diamond(c, gx, gy - 185 + sin(time * 3) * 4, 7, GOLD);
      glow(c, gx, gy - 150, 33, GOLD, 80);
    }
  }

  private void journal(Canvas c) {
    rect(c, -uiExtra, 0, W + uiExtra, H, 0xc90a1b25);
    round(c, 200, 25, 760, 435, 26, 0xf0223940);
    serif(c, "NIMs Märchenbuch", 480, 63, 29, CREAM);
    text(
        c,
        "Tippe auf einen freigeschalteten Ort, um ihn erneut zu besuchen.",
        480,
        84,
        12,
        0xffb8d0c8,
        false,
        true);
    for (int i = 0; i < PuzzleState.COUNT; i++) {
      float yy = 115 + i * 64;
      boolean found = memories.found(i);
      diamond(c, 234, yy + 6, 10, found ? GOLD : 0xff647d7d);
      text(
          c,
          found ? MemoryBook.TITLES[i] : "Eine Erinnerung wartet im Wald",
          260,
          yy,
          18,
          found ? CREAM : 0xffa6b6b5,
          true,
          false);
      text(
          c,
          found
              ? MemoryBook.LINES[i]
              : puzzle.accessible(i) && hasSave
                  ? "Tippe hier, um den Ort zu besuchen."
                  : "Entdecke sie, wenn du magst.",
          260,
          yy + 24,
          14,
          0xffb8d0c8,
          false,
          false);
    }
    button(c, 340, 455, 280, 55, "Zum Hauptmenü", true);
  }

  private void drawMoonTree(Canvas c) {
    float gy = ground(720);
    glow(c, 720, gy - 134, 198, GOLD, 96);
    art(c, sapling, 566, gy - 270, 864, gy + 12);
  }

  private void drawNim(Canvas c, float x, float y, int facing, boolean running, float idle) {
    boolean playing = mode == PLAY || mode == PAUSE;
    float motion = playing ? walkBlend : 0, g = ground(x);
    float shift = playing ? clamp((x - lx) * .14f, -20, 20) : 0;
    c.save();
    c.translate(x + shift, g + 1);
    c.scale(1, .17f);
    glow(c, 0, 0, 52, 0xff030d15, (int) clamp(239 - (g - y) * 1.7f, 44, 239));
    c.restore();
    c.save();
    c.translate(x, y + 1.6f);
    c.scale(facing, 1);
    float phase = sin(gait), leg = phase * motion;
    for (int i = 0; i < 2; i++) {
      float side = i == 0 ? 1 : -1;
      float lift = playing && !grounded ? 3 - side * 2 : Math.max(0, side * cos(gait)) * motion * 5;
      c.save();
      c.translate(leg * side * 7, -lift);
      c.rotate(leg * side * 16, i == 0 ? -1 : 18, -7);
      art(c, i == 0 ? footA : footB, -73, -113, 45, 0);
      c.restore();
    }
    float tilt = playing ? lean : 0;
    float breath = 1 + sin(time * 2.15f) * .012f;
    float squash =
        playing ? (grounded ? 1 - landPulse * .11f : 1 + clamp(-vy / 1800, -.08f, .1f)) : 1;
    if (playing && duo.beat() == Friendship.Beat.REST) squash *= .89f;
    c.scale(1 / (breath * squash), breath * squash, 0, -12);
    c.rotate(tilt + motion * (4 + phase * 2) + sin(time * 1.7f) * .8f, 5, -12);
    c.translate(0, -Math.abs(leg) * 2.5f);
    // Continuous skin. The two ear tips lag at different rates. Their roots stay fixed.
    float lag = playing ? clamp(vy * .015f, -6, 6) : 0;
    float top = sin(time * 2.1f) * 2 + leg * 4 + lag + tilt * .38f;
    float low =
        sin(time * 2.1f - 1) * 3 + motion * (-10 + cos(gait) * 5) + lag * 1.6f + tilt * .64f;
    for (int row = 0, i = 0; row <= 24; row++)
      for (int col = 0; col <= 24; col++) {
        float u = col / 24f, v = row / 24f;
        float base = clamp((.62f - u) * 2, 0, 1);
        float upper = clamp((.28f - v) * 10, 0, 1);
        float lower = clamp((.74f - v) * 12, 0, 1);
        float eye =
            clamp(1 - Math.abs(u - .85f) * 5, 0, 1) * clamp(1 - Math.abs(v - .32f) * 6, 0, 1);
        mesh[i++] = -73 + 118 * u;
        mesh[i++] =
            -113
                + 113 * v
                + base * base * (upper * top + (1 - upper) * lower * low)
                + (playing ? gaze * eye * 3 : 0);
      }
    boolean closedEyes = playing ? duo.eyesClosed() : time % 4.9f > 4.74f;
    c.drawBitmapMesh(closedEyes ? nimBlink : nimArt, 24, 24, mesh, 0, null, 0, artPaint);
    if (playing) glow(c, 36, -78, 42, GOLD, (int) clamp(65 - Math.abs(lx - x) * .47f, 0, 52));
    c.restore();
  }

  private void drawTrail(Canvas c) {
    for (int age = trailX.length - 1; age >= 1; age--) {
      int i = (trailHead - age + trailX.length) % trailX.length;
      float fade = 1 - age / (float) trailX.length;
      float dx = trailX[i] - lx, dy = trailY[i] - ly;
      if (dx * dx + dy * dy < 36) continue;
      circle(c, trailX[i], trailY[i], 1.2f + fade * 2, ((int) (fade * 175) << 24) | 0xffd59a);
    }
  }

  private void drawLumi(Canvas c, float x, float y, float power) {
    boolean live = mode == PLAY || mode == PAUSE;
    boolean soft =
        live && (duo.beat() == Friendship.Beat.REST || duo.beat() == Friendship.Beat.NESTLE);
    float r = 11.6f + sin(time * (soft ? 2 : 4)) * .8f;
    c.save();
    c.translate(x, y);
    float speed = live ? clamp((x - trailX[(trailHead + 9) % 12]) * .7f, -24, 24) : 0;
    c.rotate(speed);
    c.scale(power, power);
    x = 0;
    y = 0;
    glow(c, x, y, 106, GOLD, soft ? 50 : 80);
    glow(c, x, y, 44, CREAM, 148);
    oval(c, x - r, y - r, x + r, y + r, 0xffffe0a1);
    circle(c, x - 3, y - 3, 7, 0xfffff8dd);
    boolean blink = soft || time % 4.7f > 4.52f;
    if (blink) {
      line(c, x - 5, y, x - 2, y, 1.3f, 0xff796d52);
      line(c, x + 2, y, x + 5, y, 1.3f, 0xff796d52);
    } else {
      circle(c, x - 4, y, 1.6f, 0xff796d52);
      circle(c, x + 4, y, 1.6f, 0xff796d52);
    }
    color(0xffa67b45);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.1f);
    c.drawArc(x - 2.5f, y + 2, x + 2.5f, y + 5, 0, 180, false, p);
    if (!soft) {
      for (int i = -1; i <= 1; i += 2) {
        c.save();
        c.scale(i, 1);
        c.rotate(10 * sin(time * 9), 8, -4);
        path.reset();
        path.moveTo(7, -7);
        path.quadTo(13, -18, 24, -17);
        path.quadTo(20, -6, 9, -3);
        shape(c, 0xaaffdf92);
        c.restore();
      }
    }
    c.restore();
  }

  private void foreground(Canvas c, float camera) {
    for (int i = 0; i < 7; i++) {
      float xx = 70 + i * 274 - camera * 1.22f, size = 142 + trees[i + 35] * 106;
      if (xx < -size || xx > viewWidth + size) continue;
      c.save();
      c.translate(xx, 571);
      c.scale(i % 2 == 0 ? 1 : -1, 1);
      c.rotate(2 * sin(time * .8f + i));
      art(c, fern, -size * .5f, -size * .59f, size * .5f, 0);
      c.restore();
    }
    color(0xffffffff);
    p.setShader(new LinearGradient(0, 455, 0, H, 0x00081118, 0x99081118, Shader.TileMode.CLAMP));
    c.drawRect(0, 455, viewWidth, H, p);
    p.setShader(null);
  }

  private void button(Canvas c, float x, float y, float w, float h, String label, boolean primary) {
    round(c, x, y, x + w, y + h, Math.min(22, h / 2), primary ? 0xffe7d5a5 : 0xdd20343e);
    text(c, label, x + w / 2, y + h / 2 + 6, 19, primary ? INK : CREAM, true, true);
  }

  private void menu(Canvas c) {
    round(c, 467, 44, 918, 490, 28, 0xd9132534);
    serif(c, "N I M", 692, 132, 72, CREAM);
    serif(c, "Die verlorenen Mondfunken", 692, 169, 22, CREAM);
    line(c, 582, 191, 802, 191, 1, 0xff9f9e89);
    text(
        c,
        "Ein kleines Abenteuer in einer großen Traumwelt",
        692,
        224,
        14,
        0xffc1d0cd,
        false,
        true);
    if (hasSave) {
      button(c, 554, 251, 276, 51, "Weiterträumen", true);
      button(c, 554, 313, 276, 51, "Neues Abenteuer", false);
    } else button(c, 554, 270, 276, 58, "Abenteuer beginnen", true);
    button(c, 554, 373, 276, 43, audio ? "Musik & Klang: an" : "Musik & Klang: aus", false);
    button(c, 554, 427, 276, 43, "Märchenbuch", false);
    text(c, "0.6.0", 692, 484, 10, 0xffa1b7b7, false, true);
  }

  private void hud(Canvas c) {
    String[] names = {
      "Das Pilzkonzert",
      "Der verlorene Schatten",
      "Ein scheuer Freund",
      "Ein winziger Samen",
      "Verirrte Glühwürmchen"
    };
    c.save();
    c.translate(-uiExtra, 0);
    round(c, 21, 16, 294, 72, 15, 0x72081820);
    text(c, "FLÜSTERWALD  /  " + (room + 1), 39, 36, 11, 0xffc7cebc, true, false);
    color(CREAM);
    p.setTypeface(SERIF_BOLD);
    p.setTextSize(20);
    c.drawText(names[Math.min(room, 4)], 39, 59, p);
    line(c, 39, 68, 270, 68, 1, 0x99dbb975);
    c.restore();
    for (int i = 0; i < PuzzleState.COUNT; i++) {
      float xx = 750 + i * 25 + uiExtra;
      diamond(c, xx, 41, 9, puzzle.solved(i) ? GOLD : 0xff657d83);
      if (puzzle.solved(i)) glow(c, xx, 41, 20, GOLD, 70);
    }
    button(c, SceneLayout.pauseX(uiExtra), 18, 57, 47, "Ⅱ", false);
    String instruction =
        room >= 3 && !puzzle.solved(room)
            ? storyInstruction()
            : puzzle.solved(room)
                ? "Der Weg ist frei – entdecke, was dahinter liegt."
                : !near()
                    ? (playfulness > .65f
                        ? "NIM und Lumi entdecken den Wald."
                        : (x > target() ? "Zurück zu Lumi nach links." : "Folge Lumi nach rechts."))
                    : room == 0
                        ? (demoStep >= 0
                            ? "Schau und hör gut zu …"
                            : "Spiele die vier Pilztöne nach.")
                        : room == 1
                            ? "Drehe den Vogelschatten, bis er in die Vorlage passt."
                            : "Halte das Licht für den kleinen Freund.";
    color(CREAM);
    p.setTypeface(SERIF);
    p.setTextSize(17);
    float half = clamp(p.measureText(instruction) * .5f + 28, 132, 335);
    round(c, 480 - half, 82, 480 + half, 119, 18, 0x90081921);
    color(0x88e3c58a);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(.9f);
    c.drawRoundRect(480 - half, 82, 480 + half, 119, 18, 18, p);
    serif(c, instruction, 480, 106, 17, CREAM);
    if (notice > 0) {
      round(c, 260, 133, 700, 168, 16, 0xdf273d43);
      text(c, message, 480, 156, 15, GOLD, true, true);
    }
    control(c, SceneLayout.controlX(1, uiExtra), 477, "‹", held(1));
    control(c, SceneLayout.controlX(2, uiExtra), 477, "›", held(2));
    control(c, SceneLayout.controlX(3, uiExtra), 477, "↑", held(3));
    control(c, SceneLayout.controlX(4, uiExtra), 477, "✧", held(4));
    if (!puzzle.solved(room) && !near()) {
      int direction = x < target() ? 2 : 1;
      float key = SceneLayout.controlX(direction, uiExtra);
      glow(c, key, 477, 43, GOLD, (int) (32 + 23 * sin(time * 2.7f)));
    }
    if (near() && !puzzle.solved(room)) {
      if (room == 0) {
        for (int i = 0; i < 3; i++) {
          float xx = 350 + i * 75;
          round(c, xx, 441, xx + 65, 510, 21, 0xe5233944);
          circle(c, xx + 32.5f, 475, 17, mushroomColors[i]);
          symbol(c, xx + 32.5f, 475, i, 8);
          if ((flashNote == i && noteFlash > 0)
              || (hint > 0 && demoStep < 0 && i == PuzzleState.melodyAt(puzzle.notes())))
            glow(c, xx + 32.5f, 475, 32, mushroomColors[i], 95);
        }
        text(c, "✧ = Vormachen", 460, 529, 12, CREAM, false, true);
      }
      if (room == 1) {
        turnButton(c, 400, -1);
        turnButton(c, 560, 1);
        if (hint > 0)
          glow(c, puzzle.shadow() == 5 || puzzle.shadow() < 2 ? 400 : 560, 476, 38, GOLD, 85);
      }
      if (room == 2) {
        float key = SceneLayout.controlX(4, uiExtra);
        glow(c, key, 477, 48, GOLD, (int) (65 + 35 * sin(time * 3)));
        color(GOLD);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        c.drawArc(
            key - 41,
            436,
            key + 41,
            518,
            -90,
            360 * (puzzle.courage() + hold / 1.15f) / 3,
            false,
            p);
        text(c, "✧ gedrückt halten", 480, 485, 17, CREAM, true, true);
      }
      if (room == 3) {
        float pulse = sin(time * 3) * .5f + .5f;
        glow(c, SceneLayout.controlX(4, uiExtra), 477, 47, GOLD, (int) (25 + 35 * pulse));
      }
      if (room == 4 && puzzle.flies() == 7) {
        glow(c, SceneLayout.controlX(4, uiExtra), 477, 46, GOLD, 55);
      }
    }
  }

  private void turnButton(Canvas c, float cx, int dir) {
    round(c, cx - 50, 448, cx + 50, 505, 25, 0xc4152b36);
    c.save();
    c.translate(cx, 476);
    c.scale(dir, 1);
    color(CREAM);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(3);
    p.setStrokeCap(Paint.Cap.ROUND);
    c.drawArc(-13, -13, 13, 13, 81, 275, false, p);
    line(c, 13, 0, 6, -6, 3, CREAM);
    line(c, 13, 0, 19, -7, 3, CREAM);
    c.restore();
  }

  private void control(Canvas c, float x, float y, String s, boolean pressed) {
    circle(c, x, y, 38, pressed ? 0xcde1d6ae : 0x66091620);
    color(0xbbe8c98e);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.3f);
    c.drawCircle(x, y, 37, p);
    text(c, s, x, y + 11, 32, pressed ? INK : CREAM, true, true);
  }

  private void pause(Canvas c) {
    rect(c, -uiExtra, 0, W + uiExtra, H, 0x99101a24);
    round(c, 293, 85, 667, 460, 30, 0xf21e3442);
    serif(c, "Eine kleine Pause", 480, 145, 30, CREAM);
    button(c, 342, 176, 276, 56, "Weiterträumen", true);
    button(c, 342, 248, 276, 52, audio ? "Musik & Klang: an" : "Musik & Klang: aus", false);
    button(c, 342, 316, 276, 52, "Rätsel neu versuchen", false);
    button(c, 342, 384, 276, 48, "Zum Hauptmenü", false);
  }

  private void ending(Canvas c) {
    round(c, 172, 40, 788, 267, 28, 0xe51e3442);
    serif(c, "Der Wald leuchtet wieder", 480, 101, 39, CREAM);
    text(c, "Fünf Mondfunken haben den Flüsterwald geweckt.", 480, 145, 20, CREAM, false, true);
    text(c, "NIM und Lumi sagen Danke!", 480, 176, 18, 0xffb6d2c8, false, true);
    for (int i = 0; i < PuzzleState.COUNT; i++) {
      glow(c, 408 + i * 36, 221, 24, GOLD, 110);
      diamond(c, 408 + i * 36, 221, 11, GOLD);
    }
    button(c, 340, 442, 280, 58, "Zum Hauptmenü", true);
  }

  private boolean box(float x, float y, float a, float b, float w, float h) {
    return x >= a && x <= a + w && y >= b && y <= b + h;
  }

  private void touchDown(float xx, float yy, int id) {
    if (mode == PLAY) {
      duo.interrupt();
      idle = 0;
    }
    if (mode == PLAY && intro > 0) {
      intro = 0;
      return;
    }
    if (mode == MENU) {
      if (hasSave && box(xx, yy, 554, 251, 276, 51)) begin(false);
      else if (hasSave && box(xx, yy, 554, 313, 276, 51)) newGame();
      else if (!hasSave && box(xx, yy, 554, 270, 276, 58)) begin(true);
      else if (box(xx, yy, 554, 373, 276, 43)) toggleAudio();
      else if (box(xx, yy, 554, 427, 276, 43)) mode = JOURNAL;
      return;
    }
    if (mode == JOURNAL) {
      if (box(xx, yy, 340, 455, 280, 55)) mode = MENU;
      else if (hasSave && xx >= 220 && xx <= 740) {
        int i = (int) ((yy - 92) / 64);
        if (yy >= 92 && i >= 0 && i < PuzzleState.COUNT && puzzle.accessible(i)) {
          enter(i);
          mode = PLAY;
        }
      }
      return;
    }
    if (mode == END) {
      if (box(xx, yy, 340, 442, 280, 58)) mode = MENU;
      return;
    }
    if (mode == PAUSE) {
      if (box(xx, yy, 342, 176, 276, 56)) mode = PLAY;
      else if (box(xx, yy, 342, 248, 276, 52)) toggleAudio();
      else if (box(xx, yy, 342, 316, 276, 52)) {
        enter(room);
        mode = PLAY;
      } else if (box(xx, yy, 342, 384, 276, 48)) {
        save();
        mode = MENU;
      }
      return;
    }
    if (box(xx, yy, SceneLayout.pauseX(uiExtra), 18, 57, 47)) {
      mode = PAUSE;
      stopInput();
      save();
      return;
    }
    int ctl = controlAt(xx, yy);
    if (ctl != 0) {
      pointers.put(id, ctl);
      if (ctl == 3) jumpBuffer = .16f;
      if (ctl == 4) action();
      return;
    }
    float wx = (xx * scale + ox) / sceneScale + cam, wy = (yy * scale + oy) / sceneScale;
    if (room < PuzzleState.COUNT
        && Math.abs(wx - MemoryBook.x(room)) < 42
        && Math.abs(wy - (ground(MemoryBook.x(room)) - 46)) < 55
        && memories.discover(room, x, grounded)) {
      sound(forestHello);
      save();
      showMessage("Eine Erinnerung für dein Märchenbuch!");
      return;
    }
    if (room >= 3
        && !puzzle.solved(room)
        && Math.abs(wx - target()) < 75
        && Math.abs(wy - (ground(target()) - 50)) < 100) {
      action();
      return;
    }
    if (room == 2 && near() && !puzzle.solved(2) && box(wx, wy, 647, gyFriend() - 208, 222, 215)) {
      pointers.put(id, 5);
      return;
    }
    if (living.tap(wx, wy, x)) {
      int flower = living.curiousPlant(x);
      if (flower >= 0 && Math.abs(wx - living.plantX(flower)) < 26) duo.blossom();
      if (helloCooldown == 0 && (!near() || puzzle.solved(room))) {
        sound(forestHello);
        helloCooldown = .75f;
      }
      invalidate();
      return;
    }
    if (!near() || puzzle.solved(room)) return;
    if (room == 0) {
      for (int i = 0; i < 3; i++)
        if (box(xx, yy, 350 + i * 75, 441, 65, 69)
            || box(wx, wy, 560 + i * 95, ground(605 + i * 95) - 115, 90, 120)) {
          playNote(i);
          return;
        }
    }
    if (room == 1) {
      if (box(xx, yy, 350, 448, 100, 57)) rotate(-1);
      else if (box(xx, yy, 510, 448, 100, 57) || box(wx, wy, 565, 174, 270, 230)) rotate(1);
    }
  }

  private int controlAt(float x, float y) {
    return SceneLayout.controlAt(x, y, uiExtra);
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    if (scale <= 0) return true;
    int a = e.getActionMasked(), i = e.getActionIndex();
    if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
      int before = mode;
      touchDown((e.getX(i) - ox) / scale, (e.getY(i) - oy) / scale, e.getPointerId(i));
      if (mode != before) {
        last = 0;
        syncMusic();
      }
      performClick();
    } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP)
      pointers.remove(e.getPointerId(i));
    else if (a == MotionEvent.ACTION_CANCEL) stopInput();
    else if (a == MotionEvent.ACTION_MOVE && mode == PLAY) {
      for (int j = 0; j < e.getPointerCount(); j++) {
        int id = e.getPointerId(j);
        if (pointers.containsKey(id)) {
          int old = pointers.get(id);
          if (old == 5) {
            if (Math.abs(e.getX(j) / sceneScale + cam - 758) > 145
                || Math.abs(e.getY(j) / sceneScale - gyFriend() + 104) > 145) pointers.remove(id);
            continue;
          }
          int ctl = controlAt((e.getX(j) - ox) / scale, (e.getY(j) - oy) / scale);
          pointers.put(id, ctl);
          if (ctl != old && ctl == 3) jumpBuffer = .16f;
          if (ctl != old && ctl == 4) action();
        }
      }
    }
    invalidate();
    return true;
  }

  @Override
  public boolean performClick() {
    super.performClick();
    return true;
  }

  private int keyCode(int k) {
    if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_A) return 1;
    if (k == KeyEvent.KEYCODE_DPAD_RIGHT || k == KeyEvent.KEYCODE_D) return 2;
    if (k == KeyEvent.KEYCODE_SPACE || k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_W)
      return 3;
    if (k == KeyEvent.KEYCODE_E || k == KeyEvent.KEYCODE_ENTER) return 4;
    return 0;
  }

  @Override
  public boolean onKeyDown(int k, KeyEvent e) {
    if (mode == PLAY) {
      duo.interrupt();
      if (intro > 0) {
        intro = 0;
        return true;
      }
      int ctl = keyCode(k);
      if (ctl != 0) {
        if (keys.add(ctl)) {
          if (ctl == 3) jumpBuffer = .16f;
          if (ctl == 4) action();
        }
        return true;
      }
      if (k >= KeyEvent.KEYCODE_1 && k <= KeyEvent.KEYCODE_3) {
        playNote(k - KeyEvent.KEYCODE_1);
        return true;
      }
      if (k == KeyEvent.KEYCODE_Q) {
        rotate(-1);
        return true;
      }
      if (k == KeyEvent.KEYCODE_ESCAPE) {
        back();
        return true;
      }
    } else if (k == KeyEvent.KEYCODE_ENTER && mode == MENU) {
      begin(!hasSave);
      return true;
    } else if (k == KeyEvent.KEYCODE_ESCAPE) {
      return back();
    }
    return super.onKeyDown(k, e);
  }

  @Override
  public boolean onKeyUp(int k, KeyEvent e) {
    int ctl = keyCode(k);
    if (ctl != 0) {
      keys.remove(ctl);
      return true;
    }
    return super.onKeyUp(k, e);
  }
}
