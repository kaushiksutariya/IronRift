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
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Typeface bold=Typeface.create("sans-serif-condensed",Typeface.BOLD),normal=Typeface.create("sans-serif",Typeface.NORMAL);
    final Poly3D world=new Poly3D();final android.content.SharedPreferences prefs;
    GameCore game;GameCore.CPU cpu;int screen=HOME,returnScreen=HOME,mode=ARCADE,p1=0,p2=1,stage=0,difficulty,series,dummy,wins,noticeFrames;
    boolean paused=false,suspended=false,retro=true,soundOn=true,recorded=false;
    String notice="",lastMove="";int lastFrame=0;long lastTime=0;double accumulator=0;
    final int[] held={0,0},queued={0,0};float downX,downY;boolean downWasMenu=false;
    final ArrayList<Button> buttons=new ArrayList<>();final SoundPool sound;int hit,guard,swish,power,roundSound;
    static final class Button{RectF r;Runnable click;Button(RectF r,Runnable c){this.r=r;click=c;}}
    GameView(Context ctx){super(ctx);setFocusable(true);setFocusableInTouchMode(true);prefs=ctx.getSharedPreferences("ironrift",0);difficulty=prefs.getInt("difficulty",2);wins=prefs.getInt("wins",0);retro=prefs.getBoolean("retro",true);soundOn=prefs.getBoolean("sound",true);
        sound=new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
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
        buttons.clear();world.draw(c,game);
        if(retro){paint.setColor(0x15000000);for(int y=1;y<720;y+=5)c.drawRect(0,y,1280,y+1,paint);}
        switch(screen){case HOME:home(c);break;case SELECT:select(c);break;case PLAY:hud(c);break;case HELP:help(c);break;case SETTINGS:settings(c);break;case RESULT:result(c);break;}
        c.restore();if(!suspended)postInvalidateOnAnimation();
    }
    void rect(Canvas c,float x,float y,float w,float h,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(x,y,x+w,y+h,paint);}
    void border(Canvas c,float x,float y,float w,float h,int col,float sw){paint.setColor(col);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(sw);c.drawRect(x,y,x+w,y+h,paint);paint.setStyle(Paint.Style.FILL);}
    void text(Canvas c,String s,float x,float y,float size,int color,boolean strong,Paint.Align align){paint.setTypeface(strong?bold:normal);paint.setTextSize(size);paint.setColor(color);paint.setTextAlign(align);paint.setStyle(Paint.Style.FILL);c.drawText(s,x,y,paint);}
    void left(Canvas c,String s,float x,float y,float size,int color,boolean strong){text(c,s,x,y,size,color,strong,Paint.Align.LEFT);}
    void center(Canvas c,String s,float x,float y,float size,int color,boolean strong){text(c,s,x,y,size,color,strong,Paint.Align.CENTER);}
    void button(Canvas c,String s,float x,float y,float w,float h,boolean selected,Runnable action){
        rect(c,x,y,w,h,selected?0xff294350:0xee192a3a);border(c,x,y,w,h,selected?GOLD:0xff526679,selected?3:1);
        center(c,s,x+w/2,y+h/2+8,24,WHITE,true);buttons.add(new Button(new RectF(x,y,x+w,y+h),action));
    }
    void home(Canvas c){
        rect(c,0,0,595,720,INK);rect(c,49,99,5,229,GOLD);
        left(c,"NEON DISTRICT  /  FIGHT LEAGUE",72,120,18,CYAN,true);left(c,"IRON RIFT",67,226,92,WHITE,true);left(c,"3D ARCADE FIGHTER",74,280,34,GOLD,true);
        left(c,"Six fighters. One arena. No retreat.",76,328,24,MUTED,false);
        button(c,"PLAY",76,385,442,72,true,()->screen=SELECT);
        button(c,"HOW TO PLAY",76,473,211,57,false,()->{returnScreen=HOME;screen=HELP;});
        button(c,"SETTINGS",302,473,216,57,false,()->{returnScreen=HOME;screen=SETTINGS;});
        left(c,"MATCH WINS   "+wins,76,586,25,CYAN,true);left(c,"NATIVE ANDROID   •   OFFLINE   •   V0.1",76,661,17,MUTED,false);
        rect(c,1055,35,185,35,0xdc142436);center(c,"ARCADE EDITION",1148,59,17,GOLD,true);
    }
    void select(Canvas c){
        rect(c,0,0,1280,720,0xd80b1420);left(c,"SELECT FIGHTERS",42,57,40,WHITE,true);button(c,"BACK",1136,20,106,46,false,()->screen=HOME);
        left(c,"PLAYER ONE",43,112,22,CYAN,true);left(c,mode==LOCAL?"PLAYER TWO":"OPPONENT",655,112,22,GOLD,true);
        for(int i=0;i<6;i++){final int id=i;card(c,ROSTER[i],40+(i%3)*191,129+(i/3)*94,p1==i,()->{p1=id;preview();});
            card(c,ROSTER[i],655+(i%3)*191,129+(i/3)*94,p2==i,()->{p2=id;preview();});}
        Profile a=ROSTER[p1],b=ROSTER[p2];left(c,a.name+" / "+a.style,42,338,24,WHITE,true);left(c,b.name+" / "+b.style,655,338,24,WHITE,true);
        left(c,"SPEED "+fmt(a.speed)+"   POWER "+fmt(a.power)+"   REACH "+fmt(a.reach),42,371,19,MUTED,false);
        left(c,"SPEED "+fmt(b.speed)+"   POWER "+fmt(b.power)+"   REACH "+fmt(b.reach),655,371,19,MUTED,false);
        left(c,"GAME MODE",42,421,22,CYAN,true);
        for(int i=0;i<5;i++){final int id=i;button(c,MODES[i],42+i*239,438,222,49,mode==i,()->mode=id);}
        left(c,"ARENA",42,526,22,CYAN,true);for(int i=0;i<3;i++){final int id=i;button(c,STAGES[i],42+i*240,540,226,49,stage==i,()->{stage=id;preview();});}
        button(c,"AI: "+DIFFICULTIES[difficulty],774,540,462,49,false,()->{difficulty=(difficulty+1)%5;save();});
        left(c,mode==STORY?a.story:mode==LOCAL?"Two-player split touch controls.":mode==SURVIVAL?"One round per rival. Restore 18 HP after a win.":"Best of three. Win two rounds.",42,628,20,MUTED,false);
        button(c,"BEGIN FIGHT",919,624,316,60,true,()->{series=0;begin(100);});
    }
    String fmt(float f){return String.format(Locale.US,"%.2f",f);}
    void card(Canvas c,Profile p,float x,float y,boolean active,Runnable r){
        rect(c,x,y,176,82,active?0xff294350:0xef172637);border(c,x,y,176,82,active?GOLD:0xff46596b,active?3:1);rect(c,x+10,y+10,30,61,Poly3D.rgb(p.color));rect(c,x+10,y+10,30,9,Poly3D.rgb(p.accent));
        left(c,p.name,x+49,y+34,25,WHITE,true);left(c,p.superName,x+49,y+57,12,MUTED,false);buttons.add(new Button(new RectF(x,y,x+176,y+82),r));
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
    RectF pad(boolean local,int player){return local?new RectF(player*640+14,531,player*640+174,691):new RectF(31,474,241,684);}
    RectF attackRect(boolean local,int player,int index){
        if(local){float x=player*640+199+(index%2)*75,y=531+(index/2)*75;return new RectF(x,y,x+66,y+66);}
        float x=1024+(index%2)*96,y=479+(index/2)*96;return new RectF(x,y,x+84,y+84);
    }
    static final int[] extras={SLEFT,SRIGHT,GUARD,JUMP,SUPER,THROW};
    static final String[] extraLabels={"S‹","S›","G","J","R","T"};
    RectF extra(boolean local,int player,int index){
        if(local){float x=player*640+358+index%3*84,y=531+index/3*75;return new RectF(x,y,x+75,y+65);}
        if(index==0)return new RectF(265,596,333,662);if(index==1)return new RectF(340,596,408,662);
        if(index==2)return new RectF(340,510,408,576);if(index==3)return new RectF(265,510,333,576);
        if(index==4)return new RectF(930,575,1010,655);return new RectF(930,479,1010,559);
    }
    void control(Canvas c,RectF r,String s,boolean pressed,int color){rect(c,r.left,r.top,r.width(),r.height(),pressed?0xba436579:0xa90b1724);border(c,r.left,r.top,r.width(),r.height(),color,2);center(c,s,r.centerX(),r.centerY()+8,r.width()<75?24:27,WHITE,true);}
    void controls(Canvas c){
        boolean local=mode==LOCAL;
        for(int p=0;p<(local?2:1);p++){
            int k=held[p];RectF r=pad(local,p);rect(c,r.left,r.top,r.width(),r.height(),0xae0a1723);border(c,r.left,r.top,r.width(),r.height(),0xff708598,2);
            float w=r.width()/3,h=r.height()/3;
            control(c,new RectF(r.left+w,r.top,r.left+2*w,r.top+h),"J",(k&JUMP)!=0,MUTED);
            control(c,new RectF(r.left,r.top+h,r.left+w,r.top+2*h),"B",(k&BACK)!=0,CYAN);
            control(c,new RectF(r.left+2*w,r.top+h,r.right,r.top+2*h),"F",(k&FWD)!=0,CYAN);
            control(c,new RectF(r.left+w,r.top+2*h,r.left+2*w,r.bottom),"D",(k&DOWN)!=0,CYAN);
            center(c,"DB",r.left+w/2,r.bottom-h/2+6,15,MUTED,true);center(c,"DF",r.right-w/2,r.bottom-h/2+6,15,MUTED,true);center(c,"•",r.centerX(),r.centerY()+7,28,MUTED,true);
            for(int i=0;i<4;i++)control(c,attackRect(local,p,i),local?(""+(i+1)):new String[]{"1 LP","2 RP","3 LK","4 RK"}[i],(k&limbKey(i+1))!=0,i<2?CYAN:GOLD);
            for(int i=0;i<6;i++)control(c,extra(local,p,i),extraLabels[i],(k&extras[i])!=0,i==4&&game.f[p].rage?RED:MUTED);
            if(local)left(c,"P"+(p+1),p*640+16,519,20,p==0?CYAN:GOLD,true);
        }
    }
    int controlAt(float x,float y,int p){boolean local=mode==LOCAL;RectF r=pad(local,p);if(r.contains(x,y)){
            float dx=x-r.centerX(),dy=y-r.centerY(),th=r.width()/6;
            int k=0;if(dx>th)k|=FWD;if(dx<-th)k|=BACK;if(dy>th)k|=DOWN;if(dy<-th)k|=JUMP;return k;
        }for(int i=0;i<4;i++)if(attackRect(local,p,i).contains(x,y))return limbKey(i+1);for(int i=0;i<6;i++)if(extra(local,p,i).contains(x,y))return extras[i];return 0;}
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
        String[] lines={"F / B   Move relative to the rival. Tap F twice to dash.","D   Crouch: block low and duck high. B or G guards high/mid.","J   Jump. S‹ / S›   Sidestep linear strikes. T   Throw or escape.","1 / 2   Left/right punch.   3 / 4   Left/right kick.","D → DF → F + 2   Heavy launcher and aerial juggle.","B → F + 1+2   Unblockable electric charge.","R   Super at 100% energy; Overdrive increases damage by 25%.","Dial combos: 112  /  344  /  1234  /  214","More strings: 311  /  442  /  2314  /  412","Training: hit Energy to test supers, tap dummy mode to change defense.","Local VS: two separate touch control areas for two people."};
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
        for(int i=0;i<2;i++){queued[i]|=newHeld[i]&~held[i];held[i]=newHeld[i];}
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
