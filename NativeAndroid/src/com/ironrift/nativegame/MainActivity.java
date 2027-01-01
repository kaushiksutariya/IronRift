package com.ironrift.nativegame;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.view.*;
import android.content.pm.ActivityInfo;

public final class MainActivity extends Activity {
    private GameView game;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if(Build.VERSION.SDK_INT>=28){WindowManager.LayoutParams p=getWindow().getAttributes();p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;getWindow().setAttributes(p);}
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        game=new GameView(this);setContentView(game);immersive();
    }
    private void immersive(){
        if(Build.VERSION.SDK_INT>=30){WindowInsetsController i=getWindow().getInsetsController();if(i!=null){i.hide(WindowInsets.Type.systemBars());i.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);}}
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
    @Override protected void onPause(){super.onPause();if(game!=null)game.suspend();}
    @Override protected void onResume(){super.onResume();if(game!=null)game.wake();}
    @Override protected void onDestroy(){if(game!=null)game.dispose();super.onDestroy();}
    @Override public void onBackPressed(){if(game!=null)game.back();else super.onBackPressed();}
}
