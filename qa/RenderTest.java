package de.olivermaass.nim;

import static org.junit.Assert.*;

import android.graphics.*;
import android.view.*;
import java.lang.reflect.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RenderTest {
  NimView v;
  Bitmap b;
  Canvas c;
  PuzzleState p;

  Field field(String n) throws Exception {
    Field f = NimView.class.getDeclaredField(n);
    f.setAccessible(true);
    return f;
  }

  void set(String n, Object val) throws Exception {
    field(n).set(v, val);
  }

  void call(String n, Class<?> type, Object val) throws Exception {
    Method m = NimView.class.getDeclaredMethod(n, type);
    m.setAccessible(true);
    m.invoke(v, val);
  }

  void tick(int frames) throws Exception {
    for (int i = 0; i < frames; i++) call("update", float.class, .02f);
  }

  void tap(int action, float x, float y) {
    MotionEvent e = MotionEvent.obtain(0, 0, action, x, y, 0);
    v.onTouchEvent(e);
    e.recycle();
  }

  void press(float x, float y) {
    tap(0, x, y);
    tap(1, x, y);
  }

  void pos(float x) throws Exception {
    set("x", x);
    set("y", SceneLayout.ground(x));
  }

  void shot(String name) throws Exception {
    set("last", 0L);
    v.draw(c);
    try (java.io.FileOutputStream f = new java.io.FileOutputStream(frameFile(name))) {
      b.compress(Bitmap.CompressFormat.PNG, 100, f);
    }
  }

  @Test
  public void journey() throws Exception {
    v = new NimView(RuntimeEnvironment.getApplication());
    v.layout(0, 0, 960, 540);
    b = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    c = new Canvas(b);
    v.draw(c);
    press(650, 300);
    press(500, 200);
    p = (PuzzleState) field("puzzle").get(v);
    for (int r = 0; r < 5; r++) {
      assertEquals(r, field("room").getInt(v));
      pos(1340);
      tap(0, 158, 477);
      tick(3);
      tap(1, 158, 477);
      assertEquals(r, field("room").getInt(v));
      pos(520);
      tick(205);
      shot("scene" + r);
      if (r == 0) {
        press(454, 475);
        tick(35);
        shot("nestle");
        for (int x : new int[] {382, 532, 457, 382}) press(x, 475);
      }
      if (r == 1) {
        press(400, 470);
        press(400, 470);
      }
      if (r == 2) {
        tap(0, 886, 477);
        tick(143);
        shot("friend");
        tick(45);
        tap(1, 886, 477);
      }
      if (r == 3) {
        for (int x : new int[] {490, 810, 1080, 810}) {
          pos(x);
          press(886, 477);
        }
        pos(620);
        tick(180);
        shot("tree");
      }
      if (r == 4) {
        for (int x : new int[] {440, 690, 935}) {
          pos(x);
          tick(50);
        }
        pos(1115);
        press(886, 477);
        pos(970);
        tick(170);
        shot("lake");
      }
      assertTrue("puzzle " + r, p.solved(r));
      pos(1340);
      tap(0, 158, 477);
      tick(2);
      tap(1, 158, 477);
    }
    assertEquals(31, p.mask());
    assertEquals(3, field("mode").getInt(v));
    v.close();
  }

  @Test
  public void resumeWide() throws Exception {
    android.content.Context ctx = RuntimeEnvironment.getApplication();
    ctx.getSharedPreferences("nim_save_v1", 0)
        .edit()
        .putBoolean("hasSave", true)
        .putInt("mask", 7)
        .putInt("room", 3)
        .putInt("memories", 5)
        .putBoolean("audio", false)
        .commit();
    v = new NimView(ctx);
    v.layout(0, 0, 1200, 540);
    c = new Canvas(Bitmap.createBitmap(1200, 540, Bitmap.Config.ARGB_8888));
    v.draw(c);
    press(770, 280);
    p = (PuzzleState) field("puzzle").get(v);
    assertEquals(7, p.mask());
    assertEquals(3, field("room").getInt(v));
    assertEquals(5, ((MemoryBook) field("memories").get(v)).mask());
    assertFalse(field("audio").getBoolean(v));
    tap(0, 158, 477);
    tick(15);
    float first = field("x").getFloat(v);
    assertTrue(first > 150);
    v.suspend();
    tick(120);
    assertEquals(first, field("x").getFloat(v), 0);
    v.resume();
    v.draw(c);
    press(600, 200);
    tick(20);
    assertEquals(first, field("x").getFloat(v), 0);
    pos(490);
    press(1126, 477);
    assertEquals(1, p.seedStage());
    press(1145, 40);
    press(590, 340);
    assertEquals(0, p.seedStage());
    assertEquals(7, p.mask());
    v.close();
  }

  @Test
  public void duetsAndCancel() throws Exception {
    v = new NimView(RuntimeEnvironment.getApplication());
    v.layout(0, 0, 960, 540);
    b = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    c = new Canvas(b);
    v.draw(c);
    press(650, 300);
    press(500, 200);
    p = (PuzzleState) field("puzzle").get(v);
    Friendship duo = (Friendship) field("duo").get(v);
    tick(150);
    assertEquals(Friendship.Beat.FLOWER, duo.beat());
    press(794, 477);
    tick(68);
    assertEquals(Friendship.Beat.ECHO, duo.beat());
    tick(80);
    tap(0, 158, 477);
    tick(5);
    tap(MotionEvent.ACTION_CANCEL, 158, 477);
    float stopped = field("x").getFloat(v);
    tick(350);
    assertEquals(stopped, field("x").getFloat(v), 0);
    assertEquals(0, p.mask());
    assertFalse(p.canAdvance(0));
    v.close();
  }

  java.io.File frameFile(String name) {
    java.io.File folder = new java.io.File(System.getProperty("nim.frames"));
    folder.mkdirs();
    return new java.io.File(folder, name + ".png");
  }

  void two(int action) {
    MotionEvent.PointerProperties[] ids = new MotionEvent.PointerProperties[2];
    MotionEvent.PointerCoords[] xy = new MotionEvent.PointerCoords[2];
    for (int i = 0; i < 2; i++) {
      ids[i] = new MotionEvent.PointerProperties();
      ids[i].id = i;
      xy[i] = new MotionEvent.PointerCoords();
      xy[i].x = i == 0 ? 158 : 794;
      xy[i].y = 477;
    }
    MotionEvent e =
        MotionEvent.obtain(
            0,
            0,
            action | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            2,
            ids,
            xy,
            0,
            0,
            1,
            1,
            0,
            0,
            0,
            0);
    v.onTouchEvent(e);
    e.recycle();
  }

  @Test
  public void twoFingers() throws Exception {
    v = new NimView(RuntimeEnvironment.getApplication());
    v.layout(0, 0, 960, 540);
    b = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
    c = new Canvas(b);
    v.draw(c);
    press(650, 300);
    press(500, 200);
    tap(0, 158, 477);
    tick(3);
    two(MotionEvent.ACTION_POINTER_DOWN);
    tick(8);
    assertFalse(field("grounded").getBoolean(v));
    float x = field("x").getFloat(v);
    two(MotionEvent.ACTION_POINTER_UP);
    tick(4);
    assertTrue(field("x").getFloat(v) > x);
    tap(1, 158, 477);
    tick(45);
    assertTrue(field("grounded").getBoolean(v));
    v.close();
  }
}
