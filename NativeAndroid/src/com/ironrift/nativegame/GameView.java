package com.ironrift.nativegame;

import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.media.*;
import android.view.*;
import java.util.*;
import static com.ironrift.nativegame.GameCore.*;

final class GameView extends View {
    static final int HOME=0,SELECT=1,PLAY=2,HELP=3,SETTINGS=4,RESULT=5;
    static final int INK=0xef0b121e,PANEL=0xf0152232,GOLD=0xfff5bf61,CYAN=0xff6ad9e8,WHITE=0xffeef4ff,MUTED=0xffa2b2c4,RED=0xfffa5548;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);final Paint artPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);Bitmap rosterArt;final Typeface bold=Typeface.create("sans-serif-condensed",Typeface.BOLD),normal=Typeface.create("sans-serif",Typeface.NORMAL);
    final Poly3D world=new Poly3D();final android.content.SharedPreferences prefs;
    GameCore game;GameCore.CPU cpu;int screen=HOME,returnScreen=HOME,mode=ARCADE,p1=0,p2=3,stage=0,difficulty,series,dummy,wins,noticeFrames;
    boolean paused=false,suspended=false,retro=true,soundOn=true,recorded=false;
    String notice="",lastMove="";int lastFrame=0;long lastTime=0;double accumulator=0;
    final int[] held={0,0},queued={0,0};float downX,downY;boolean downWasMenu=false;
    final ArrayList<Button> buttons=new ArrayList<>();final SoundPool sound;int hit,guard,swish,power,roundSound;
    static final class Button{RectF r;Runnable click;Button(RectF r,Runnable c){this.r=r;click=c;}}
    GameView(Context ctx){super(ctx);setFocusable(true);setFocusableInTouchMode(true);prefs=ctx.getSharedPreferences("ironrift",0);difficulty=prefs.getInt("difficulty",2);wins=prefs.getInt("wins",0);retro=prefs.getBoolean("retro",true);soundOn=prefs.getBoolean("sound",true);
        sound=new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        try(java.io.InputStream stream=ctx.getAssets().open("fighter-roster.webp")){rosterArt=BitmapFactory.decodeStream(stream);}catch(Exception ignored){}
        hit=load("impact.wav");guard=load("guard.wav");swish=load("swing.wav");power=load("power.wav");roundSound=load("round.wav");preview();
    }
    int load(String name){try(AssetFileDescriptor a=getContext().getAssets().openFd(name)){return sound.load(a,1);}catch(Exception e){return 0;}}
    void cue(int id,float vol){if(soundOn&&id!=0)sound.play(id,vol,vol,1,0,1);}
    void preview(){game=new GameCore(p1,p2,stage,mode);world.initialized=false;}
    void begin(int carry){game=new GameCore(p1,p2,stage,mode);if(mode==SURVIVAL)game.f[0].hp=carry;cpu=new GameCore.CPU(Math.min(4,difficulty+series/3),418+series*113+p2);screen=PLAY;paused=false;recorded=false;world.initialized=false;notice="";noticeFrames=0;lastMove="";lastFrame=0;clearInputs();lastTime=0;accumulator=0;}
    void clearInputs(){Arrays.fill(held,0);Arrays.fill(queued,0);}
    void save(){prefs.edit().putInt("difficulty",difficulty).putInt("wins",wins).putBoolean("retro",retro).putBoolean("sound",soundOn).apply();}
    void suspend(){suspended=true;if(screen==PLAY)paused=true;clearInputs();sound.autoPause();}
    void wake(){suspended=false;lastTime=0;accumulator=0;sound.autoResume();invalidate();}
    void dispose(){sound.release();}
    void back(){if(screen==PLAY){paused=!paused;clearInputs();}else if(screen==HELP||screen==SETTINGS)screen=returnScreen;else if(screen==HOME)((MainActivity)getContext()).finish();else{screen=HOME;preview();}invalidate();}
    void update(){
        int h,p;
        if(mode==LOCAL){h=held[1];p=queued[1];}
        else if(mode==TRAINING&&dummy!=3){h=dummy==1?GUARD:dummy==2?DOWN:0;p=0;}
        else{cpu.choose(game,1);h=cpu.held;p=cpu.pressed;}
        game.step(held[0],queued[0],h,p);Arrays.fill(queued,0);world.tickSparks();
        if(noticeFrames>0)noticeFrames--;
        for(GameCore.Event e:game.events){
            switch(e.kind){
                case "SWING":cue(swish,.19f);if(e.actor==0){lastMove=e.label;lastFrame=0;}break;
                case "HIT":case "COUNTER":cue(e.label.equals("POWER CHARGE")||e.label.equals(game.f[e.actor].p.superName)?power:hit,.65f);world.burst(game,e);if(e.kind.equals("COUNTER"))flash("COUNTER HIT",45);break;
                case "BLOCK":cue(guard,.6f);world.burst(game,e);if(e.actor==0)flash(e.label.equals("THROW ESCAPE")?"THROW ESCAPE":"BLOCKED",25);break;
                case "LAUNCH":flash("LAUNCH!",48);break;
                case "WALL":flash("WALL SPLAT",48);break;
                case "RAGE":flash((e.actor==0?"P1":"P2")+" OVERDRIVE",65);cue(roundSound,.5f);break;
                case "SUPER":flash(e.label,60);cue(power,.5f);break;
                case "ROUND":flash("FIGHT!",45);cue(roundSound,.6f);break;
                case "FINISH":cue(roundSound,.65f);break;
            }
        }
        if(game.f[0].attack!=null)lastFrame=game.f[0].frame;
        if(game.phase==MATCH_END&&!recorded){recorded=true;if(game.winner==0){wins++;save();}screen=RESULT;clearInputs();}
    }
    void flash(String s,int frames){notice=s;noticeFrames=frames;}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);long now=System.nanoTime();
        if(lastTime==0)lastTime=now;
        if(!suspended&&screen==PLAY&&!paused){accumulator+=Math.min(.1,(now-lastTime)/1e9);int count=0;while(accumulator>=1.0/60&&count++<6&&screen==PLAY){accumulator-=1.0/60;update();}}
        else accumulator=0;lastTime=now;
        c.save();c.scale(getWidth()/1280f,getHeight()/720f);
        buttons.clear();if(screen==PLAY)world.draw(c,game);else{rect(c,0,0,1280,720,0xff101825);}
        if(retro&&screen==PLAY){paint.setColor(0x15000000);for(int y=1;y<720;y+=5)c.drawRect(0,y,1280,y+1,paint);}
        switch(screen){case HOME:home(c);break;case SELECT:select(c);break;case PLAY:hud(c);break;case HELP:help(c);break;case SETTINGS:settings(c);break;case RESULT:result(c);break;}
        c.restore();if(!suspended)postInvalidateOnAnimation();
    }
    void rect(Canvas c,float x,float y,float w,float h,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(x,y,x+w,y+h,paint);}
    void border(Canvas c,float x,float y,float w,float h,int col,float sw){paint.setColor(col);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(sw);c.drawRect(x,y,x+w,y+h,paint);paint.setStyle(Paint.Style.FILL);}
    void text(Canvas c,String s,float x,float y,float size,int color,boolean strong,Paint.Align align){paint.setTypeface(strong?bold:normal);paint.setTextSize(size);paint.setColor(color);paint.setTextAlign(align);paint.setStyle(Paint.Style.FILL);c.drawText(s,x,y,paint);}
    void left(Canvas c,String s,float x,float y,float size,int color,boolean strong){text(c,s,x,y,size,color,strong,Paint.Align.LEFT);}
    void center(Canvas c,String s,float x,float y,float size,int color,boolean strong){text(c,s,x,y,size,color,strong,Paint.Align.CENTER);}
    void gradient(Canvas c,float x,float y,float w,float h,int top,int bot){paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(x,y,x,y+h,top,bot,Shader.TileMode.CLAMP));c.drawRect(x,y,x+w,y+h,paint);paint.setShader(null);}
    void button(Canvas c,String s,float x,float y,float w,float h,boolean selected,Runnable action){
        gradient(c,x,y,w,h,selected?0xff91672b:0xff263b51,selected?0xff3e2812:0xff142030);
        border(c,x,y,w,h,selected?GOLD:0xff60768b,selected?2.5f:1.3f);rect(c,x+2,y+2,w-4,2,selected?0xffffdda0:0xff526c81);
        center(c,s,x+w/2,y+h/2+8,24,WHITE,true);buttons.add(new Button(new RectF(x,y,x+w,y+h),action));
    }
    void stageBackdrop(Canvas c){
        gradient(c,0,0,1280,720,0xff0d1322,0xff243644);
        paint.setShader(new RadialGradient(260,175,475,new int[]{0x9947cbea,0x33266889,0x00000000},null,Shader.TileMode.CLAMP));c.drawRect(0,0,640,585,paint);paint.setShader(new RadialGradient(1040,180,475,new int[]{0x99e84f52,0x335b234b,0x00000000},null,Shader.TileMode.CLAMP));c.drawRect(640,0,1280,585,paint);paint.setShader(null);
        paint.setColor(0xff30475c);paint.setStrokeWidth(3);for(int i=0;i<=5;i++){float x=25+i*246;c.drawLine(x,0,x,385,paint);c.drawLine(x,57,x+100,157,paint);c.drawLine(x+100,157,x,257,paint);}
        rect(c,0,401,1280,2,0xff385064);paint.setColor(0x5069a5c0);paint.setStrokeWidth(1.5f);
        for(int i=-7;i<=7;i++)c.drawLine(640,398,640+i*165,720,paint);
        for(int i=0;i<8;i++){float y=406+i*i*5.4f;c.drawLine(0,y,1280,y,paint);}
    }
    void art(Canvas c,int fighter,float x,float y,float w,float h,boolean mirror,boolean portrait){
        if(rosterArt==null){rect(c,x,y,w,h,Poly3D.rgb(ROSTER[fighter].color));return;}
        int cw=rosterArt.getWidth()/3,ch=rosterArt.getHeight()/2,sx=fighter%3*cw,sy=fighter/3*ch;
        Rect src=portrait?new Rect(sx+cw*23/100,sy,sx+cw*78/100,sy+ch*48/100):new Rect(sx,sy,sx+cw,sy+ch);
        c.save();if(mirror){c.scale(-1,1,x+w/2,y+h/2);}
        artPaint.setAlpha(255);c.drawBitmap(rosterArt,src,new RectF(x,y,x+w,y+h),artPaint);c.restore();
    }
    void goldTitle(Canvas c,String s,float x,float y,float size){
        paint.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC));paint.setTextSize(size);paint.setTextAlign(Paint.Align.CENTER);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(5);paint.setColor(0xff512517);c.drawText(s,x,y+3,paint);paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0,y-size,0,y,new int[]{0xfffff3b1,0xffffcf60,0xffe88a21},null,Shader.TileMode.CLAMP));c.drawText(s,x,y,paint);paint.setShader(null);
    }
    void home(Canvas c){
        stageBackdrop(c);
        art(c,0,506,89,565,565,false,false);art(c,3,786,114,475,475,true,false);
        gradient(c,0,0,554,720,0xf20b131e,0xf00b1420);rect(c,47,114,5,216,GOLD);
        left(c,"NEON DISTRICT / FIGHT LEAGUE",72,120,19,CYAN,true);goldTitle(c,"IRON RIFT",278,218,88);
        left(c,"ARCADE FIGHTING",73,272,34,WHITE,true);left(c,"Choose your fighter. Enter the arena.",74,320,22,MUTED,false);
        button(c,"PLAY",74,380,410,74,true,()->screen=SELECT);
        button(c,"CONTROLS",74,470,199,58,false,()->{returnScreen=HOME;screen=HELP;});
        button(c,"SETTINGS",285,470,199,58,false,()->{returnScreen=HOME;screen=SETTINGS;});
        left(c,"WINS: "+wins,75,600,22,CYAN,true);left(c,"OFFLINE / MOBILE EDITION",75,660,16,MUTED,true);
    }
    void select(Canvas c){
        stageBackdrop(c);rect(c,0,0,1280,78,0xd80a1422);
        left(c,"PLAYER 1",36,50,26,GOLD,true);text(c,"PLAYER 2",1120,50,26,CYAN,true,Paint.Align.RIGHT);
        goldTitle(c,"SELECT YOUR FIGHTER",640,58,53);button(c,"BACK",1140,17,105,44,false,()->screen=HOME);
        // Intentionally use the original full-body illustration atlas for the menu, not a fake in-game screenshot.
        art(c,p1,48,79,416,416,false,false);art(c,p2,816,79,416,416,true,false);
        pedestal(c,249,482,GOLD);pedestal(c,1031,482,CYAN);
        profile(c,p1,392,128,GOLD,false);profile(c,p2,652,128,CYAN,false);
        goldTitle(c,"VS",641,324,68);
        rect(c,16,500,1248,99,0xde0a1420);
        left(c,"P1",29,521,16,GOLD,true);left(c,"P2",656,521,16,CYAN,true);
        for(int i=0;i<6;i++){final int id=i;portrait(c,i,28+i*100,530,90,63,p1==i,GOLD,()->{p1=id;preview();});portrait(c,i,654+i*100,530,90,63,p2==i,CYAN,()->{p2=id;preview();});}
        rect(c,0,607,1280,113,0xef0b131e);
        button(c,"MODE: "+MODES[mode],28,624,320,54,false,()->{mode=(mode+1)%MODES.length;preview();});
        button(c,"ARENA: "+STAGES[stage],360,624,319,54,false,()->{stage=(stage+1)%STAGES.length;preview();});
        button(c,"AI: "+DIFFICULTIES[difficulty],691,624,214,54,false,()->{difficulty=(difficulty+1)%5;save();});
        button(c,"FIGHT",917,616,334,68,true,()->{series=0;begin(100);});
        left(c,"Tap a portrait to select. Tap mode or arena to cycle.",29,703,17,MUTED,false);
    }
    void pedestal(Canvas c,float cx,float cy,int color){
        paint.setColor(0x9a0b1621);c.drawOval(cx-174,cy-26,cx+174,cy+14,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);paint.setColor(color);c.drawOval(cx-169,cy-28,cx+169,cy+11,paint);paint.setStyle(Paint.Style.FILL);
    }
    void profile(Canvas c,int id,float x,float y,int color,boolean right){
        Profile p=ROSTER[id];left(c,p.name,x,y+16,37,color,true);left(c,p.style,x,y+44,17,WHITE,true);left(c,"SIGNATURE",x,y+80,15,MUTED,true);left(c,p.superName,x,y+105,21,WHITE,true);
        stars(c,"SPEED",x,y+141,Math.round(p.speed*4),color);stars(c,"POWER",x,y+176,Math.round(p.power*4),color);stars(c,"REACH",x,y+211,Math.round(p.reach*4),color);
    }
    void stars(Canvas c,String label,float x,float y,int score,int color){left(c,label,x,y,17,MUTED,true);for(int i=0;i<5;i++)center(c,"★",x+89+19*i,y,20,i<score?color:0xff495363,true);}
    void portrait(Canvas c,int id,float x,float y,float w,float h,boolean selected,int color,Runnable action){
        rect(c,x,y,w,h,0xff233242);art(c,id,x+1,y+1,w-2,h-2,false,true);
        rect(c,x,y+h-20,w,20,0xce101824);center(c,ROSTER[id].name,x+w/2,y+h-5,13,WHITE,true);
        border(c,x,y,w,h,selected?color:0xff526175,selected?3.5f:1);
        buttons.add(new Button(new RectF(x,y,x+w,y+h),action));
    }
    void bar(Canvas c,float x,float y,float w,float h,float value,int col,boolean reverse){rect(c,x,y,w,h,0xff101821);float fill=(w-6)*clamp(value/100,0,1);rect(c,reverse?x+w-3-fill:x+3,y+3,fill,h-6,col);border(c,x,y,w,h,0xff8a9aa8,2);}
    void hud(Canvas c){
        Fighter a=game.f[0],b=game.f[1];rect(c,0,0,1280,133,0xd50b131f);
        left(c,a.p.name,40,38,35,CYAN,true);text(c,b.p.name,1240,38,35,GOLD,true,Paint.Align.RIGHT);
        bar(c,40,51,507,37,a.hp,a.hp<=25?RED:GOLD,false);bar(c,733,51,507,37,b.hp,b.hp<=25?RED:GOLD,true);
        left(c,a.hp+" HP",50,77,21,INK,true);text(c,b.hp+" HP",1230,77,21,INK,true,Paint.Align.RIGHT);
        bar(c,40,96,350,15,a.energy,a.rage?RED:CYAN,false);bar(c,890,96,350,15,b.energy,b.rage?RED:CYAN,true);
        left(c,a.rage?"OVERDRIVE":Math.round(a.energy)+"% ENERGY",400,110,17,a.rage?RED:CYAN,true);text(c,b.rage?"OVERDRIVE":Math.round(b.energy)+"% ENERGY",880,110,17,b.rage?RED:CYAN,true,Paint.Align.RIGHT);
        rect(c,560,25,160,92,INK);border(c,560,25,160,92,GOLD,2);
        center(c,mode==TRAINING?"∞":String.format(Locale.US,"%02d",(game.remaining+59)/60),640,80,52,WHITE,true);center(c,"ROUND "+game.round,640,106,17,GOLD,true);
        for(int i=0;i<game.roundTarget;i++){rect(c,42+i*22,119,15,8,game.wins[0]>i?GOLD:0xff364556);rect(c,1223-i*22,119,15,8,game.wins[1]>i?GOLD:0xff364556);}
        left(c,STAGES[stage],30,160,19,MUTED,true);button(c,"II",1152,140,90,42,false,()->{paused=true;clearInputs();});
        if(a.combo>=2)left(c,a.combo+" HITS / "+a.comboDamage+" DMG",32,210,31,CYAN,true);if(b.combo>=2)text(c,b.combo+" HITS / "+b.comboDamage+" DMG",1245,210,31,GOLD,true,Paint.Align.RIGHT);
        if(game.phase==INTRO)banner(c,"ROUND "+game.round);else if(game.phase==ROUND_END)banner(c,game.lastRound<0?"DRAW":game.remaining==0?"TIME UP":"K.O.");else if(noticeFrames>0)banner(c,notice);
        if(mode==TRAINING){
            rect(c,24,224,320,163,PANEL);left(c,"TRAINING / FRAME DATA",36,248,18,CYAN,true);left(c,lastMove,36,279,24,WHITE,true);
            Attack m=a.attack;left(c,m==null?"READY":"S "+m.start+"  A "+m.active+"  R "+m.recovery+"  F "+lastFrame,36,306,17,MUTED,true);
            button(c,new String[]{"IDLE","GUARD","CROUCH","CPU"}[dummy],36,323,146,45,false,()->dummy=(dummy+1)%4);
            button(c,"ENERGY",190,323,140,45,false,()->game.energy(0,100));
            button(c,"RESET",36,397,290,38,false,()->{game.resetRound();game.start();clearInputs();});
        }
        if(!paused)controls(c);else pause(c);
    }
    void banner(Canvas c,String s){rect(c,0,281,1280,79,0xb3091320);center(c,s,640,339,58,GOLD,true);}
    void roundControl(Canvas c,float x,float y,float r,String symbol,String label,boolean pressed,int color){
        paint.setColor(pressed?0xc0587693:0xbc111f30);c.drawCircle(x,y,r,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setColor(pressed?WHITE:color);paint.setStrokeWidth(pressed?4:2.5f);c.drawCircle(x,y,r-2,paint);paint.setStyle(Paint.Style.FILL);
        center(c,symbol,x,y+(label.isEmpty()?10:1),r*.91f,color,true);
        if(!label.isEmpty())center(c,label,x,y+r*.55f,r*.33f,WHITE,true);
    }
    void dpad(Canvas c,boolean local,int p,int held){
        float x=ControlLayout.padX(local,p),y=ControlLayout.padY(local),r=ControlLayout.padRadius(local),w=r*.70f;
        paint.setColor(0x8c09131f);c.drawCircle(x,y,r+7,paint);
        int leftBit=p==0?BACK:FWD,rightBit=p==0?FWD:BACK;
        roundControl(c,x-r*.65f,y,w/2,"‹","", (held&leftBit)!=0,CYAN);
        roundControl(c,x+r*.65f,y,w/2,"›","", (held&rightBit)!=0,CYAN);
        roundControl(c,x,y-r*.65f,w/2,"⌃","", (held&(JUMP|SLEFT|SRIGHT))!=0,CYAN);
        roundControl(c,x,y+r*.65f,w/2,"⌄","", (held&DOWN)!=0,CYAN);
        paint.setColor(0xd9314355);c.drawCircle(x,y,r*.29f,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f);paint.setColor(0xff7d95ad);c.drawCircle(x,y,r*.29f,paint);paint.setStyle(Paint.Style.FILL);
        center(c,"◆",x,y+7,22,0xff8298ad,true);
    }
    void controls(Canvas c){
        boolean local=mode==LOCAL;String[] icons={"□","△","×","○"};String[] labs={"1 LP","2 RP","3 LK","4 RK"};int[] colors={0xffe986ba,0xff78eace,0xff88b9ff,0xfff77675};
        for(int p=0;p<(local?2:1);p++){
            int k=held[p];dpad(c,local,p,k);
            for(int i=0;i<4;i++)roundControl(c,ControlLayout.actionX(local,p,i),ControlLayout.actionY(local,i),ControlLayout.faceRadius(local),icons[i],labs[i],(k&limbKey(i+1))!=0,colors[i]);
            Fighter f=game.f[p];int color=f.rage?GOLD:0xff8196aa;
            roundControl(c,ControlLayout.burstX(local,p),ControlLayout.burstY(local),ControlLayout.burstRadius(local),"ϟ","BURST",(k&SUPER)!=0,color);
            if(local)left(c,"P"+(p+1),p*640+18,506,20,p==0?GOLD:CYAN,true);
        }
    }
    int controlAt(float x,float y,int p){return ControlLayout.at(x,y,mode==LOCAL,p);}
    void pause(Canvas c){
        buttons.clear();rect(c,0,0,1280,720,0xb9000000);rect(c,415,162,450,393,INK);border(c,415,162,450,393,GOLD,2);center(c,"PAUSED",640,230,47,WHITE,true);
        button(c,"RESUME",460,265,360,53,true,()->{paused=false;clearInputs();});
        button(c,"MOVE LIST",460,332,360,53,false,()->{returnScreen=PLAY;screen=HELP;});
        button(c,"RESTART",460,399,360,53,false,()->begin(100));
        button(c,"EXIT TO SELECTION",460,466,360,53,false,()->{paused=false;screen=SELECT;preview();});
    }
    void result(Canvas c){
        rect(c,0,0,1280,720,0xe3101725);String name=game.f[game.winner].p.name;center(c,name+" WINS",640,189,76,GOLD,true);center(c,game.wins[0]+"  —  "+game.wins[1],640,258,45,WHITE,true);
        boolean advance=game.winner==0&&(mode==SURVIVAL||(mode==ARCADE||mode==STORY)&&series<4);
        center(c,advance?"RIVAL DEFEATED / STAGE "+(series+1):mode==ARCADE&&game.winner==0?"ARCADE CHAMPION":"MATCH COMPLETE",640,327,30,CYAN,true);
        if(advance)button(c,"NEXT RIVAL",440,377,400,62,true,()->{int carry=mode==SURVIVAL?Math.min(100,game.f[0].hp+18):100;series++;p2=(p2+1)%6;if(p2==p1)p2=(p2+1)%6;stage=(stage+1)%3;begin(carry);});
        button(c,"REMATCH",440,452,400,62,!advance,()->{series=0;begin(100);});
        button(c,"FIGHTER SELECT",440,527,400,62,false,()->{screen=SELECT;preview();});
    }
    void help(Canvas c){
        rect(c,0,0,1280,720,INK);left(c,"HOW TO PLAY",42,63,43,GOLD,true);button(c,"BACK",1138,26,104,47,false,()->screen=returnScreen);
        String[] lines={"← / →   Move. Double tap toward rival to dash; hold away to guard.","↑   Jump.   ↓   Crouch, duck high and block low.","Upper diagonal   Sidestep into/out of the camera plane.","□ 1 / △ 2   Punches.   × 3 / ○ 4   Kicks.","Down → down-forward → forward + 2   Heavy launcher.","Back → forward + 1+2   Electric charge (unblockable).","1+3 or 2+4 together   Throw / escape.","BURST   Super at 100% energy (Overdrive: +25% damage).","Combos: 112 / 344 / 1234 / 214 / 311 / 442 / 2314 / 412","Training: refill energy and change dummy behavior.","Local VS: two sets of touch controls."};
        for(int i=0;i<lines.length;i++)left(c,lines[i],48,116+i*51,24,i==4||i==5?GOLD:WHITE,false);
    }
    void settings(Canvas c){
        rect(c,0,0,1280,720,INK);left(c,"SETTINGS",43,63,43,GOLD,true);button(c,"BACK",1138,26,104,47,false,()->{save();screen=returnScreen;});
        left(c,"AI DIFFICULTY",52,177,29,WHITE,true);button(c,DIFFICULTIES[difficulty],510,137,335,60,false,()->{difficulty=(difficulty+1)%5;save();});
        left(c,"RETRO SCANLINES",52,269,29,WHITE,true);button(c,retro?"ON":"OFF",510,229,335,60,false,()->{retro=!retro;save();});
        left(c,"SOUND EFFECTS",52,361,29,WHITE,true);button(c,soundOn?"ON":"OFF",510,321,335,60,false,()->{soundOn=!soundOn;save();});
        left(c,"MATCH WINS",52,454,29,WHITE,true);left(c,""+wins,510,454,36,CYAN,true);left(c,"Offline. Progress remains on your device.",52,642,20,MUTED,false);
    }
    boolean menuAt(float x,float y){for(Button b:buttons)if(b.r.contains(x,y))return true;return false;}
    void recompute(MotionEvent e,int skip){
        int[] newHeld={0,0};
        if(screen==PLAY&&!paused&&game.phase==FIGHT)for(int i=0;i<e.getPointerCount();i++){if(i==skip)continue;float x=e.getX(i)*1280/getWidth(),y=e.getY(i)*720/getHeight();int player=mode==LOCAL&&x>=640?1:0;newHeld[player]|=controlAt(x,y,player);}
        for(int i=0;i<2;i++){newHeld[i]=ControlLayout.combine(newHeld[i],i);queued[i]|=newHeld[i]&~held[i];held[i]=newHeld[i];}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int act=e.getActionMasked(),idx=e.getActionIndex();float x=e.getX(idx)*1280/getWidth(),y=e.getY(idx)*720/getHeight();
        if(act==MotionEvent.ACTION_DOWN){downX=x;downY=y;downWasMenu=menuAt(x,y);recompute(e,-1);}
        else if(act==MotionEvent.ACTION_POINTER_DOWN||act==MotionEvent.ACTION_MOVE)recompute(e,-1);
        else if(act==MotionEvent.ACTION_POINTER_UP)recompute(e,idx);
        else if(act==MotionEvent.ACTION_UP){recompute(e,idx);if(downWasMenu&&Math.abs(x-downX)<45&&Math.abs(y-downY)<45){for(int i=buttons.size()-1;i>=0;i--){Button b=buttons.get(i);if(b.r.contains(x,y)&&b.r.contains(downX,downY)){b.click.run();break;}}}performClick();}
        else if(act==MotionEvent.ACTION_CANCEL)clearInputs();
        invalidate();return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
