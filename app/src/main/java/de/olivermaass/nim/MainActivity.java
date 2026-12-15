package de.olivermaass.nim;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

public final class MainActivity extends Activity {
    private NimView game;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive(); game=new NimView(this); setContentView(game);
    }
    private void immersive() { getWindow().getDecorView().setSystemUiVisibility(5894 | View.SYSTEM_UI_FLAG_LAYOUT_STABLE); }
    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); if(focus) immersive(); }
    @Override protected void onPause(){ super.onPause(); if(game!=null)game.suspend(); }
    @Override protected void onResume(){ super.onResume(); if(game!=null)game.resume(); }
    @Override protected void onDestroy(){ if(game!=null)game.close(); super.onDestroy(); }
    @Override public void onBackPressed(){ if(game!=null && game.back())return; super.onBackPressed(); }
}
