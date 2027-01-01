package com.ironrift.nativegame;

import java.util.*;

/** Engine-independent fixed-rate arcade simulation, ported from the Unity design. */
public final class GameCore {
    public static final int FWD=1,BACK=2,DOWN=4,JUMP=8,SLEFT=16,SRIGHT=32,GUARD=64,LP=128,RP=256,LK=512,RK=1024,SUPER=2048,THROW=4096;
    public static final int HIGH=0,MID=1,LOW=2,GRAB=3;
    public static final int IDLE=0,MOVE=1,CROUCH=2,BLOCK=3,ATTACK=4,AIR=5,STUN=6,BLOCKSTUN=7,KNOCK=8,RECOVER=9;
    public static final int INTRO=0,FIGHT=1,ROUND_END=2,MATCH_END=3;
    public static final int ARCADE=0,STORY=1,SURVIVAL=2,TRAINING=3,LOCAL=4;
    public static final String[] MODES={"ARCADE","STORY","SURVIVAL","TRAINING","LOCAL VS"};
    public static final String[] DIFFICULTIES={"ROOKIE","EASY","NORMAL","HARD","MASTER"};
    public static final String[] STRINGS={"112","344","1234","214","311","442","2314","412"};
    public static final class Profile {
        final String name,style,story,superName; final int color,accent,skin; final float speed,power,reach,height,build;
        final Map<String,Attack> moves;
        Profile(String n,String s,String story,String sup,int c,int a,int sk,float v,float d,float r,float h,float b,int id){
            name=n;style=s;this.story=story;superName=sup;color=c;accent=a;skin=sk;speed=v;power=d;reach=r;height=h;build=b;moves=catalog(this,id);
        }
    }
    public static final Profile[] ROSTER={
        new Profile("KESTREL","KICKBOXING","A former rescue pilot fights to clear a debt.","SKYBREAK",0x235D83,0xFFBE56,0xB77F51,1.05f,1,1,1.04f,1,0),
        new Profile("SABLE","CLOSE-QUARTERS","A courier fights for the freedom of the lower city.","NIGHTFALL",0x654C99,0x38E7C6,0xA96A4A,1.18f,.91f,.96f,.95f,.86f,1),
        new Profile("ATLAS","POWER GRAPPLER","An industrial worker protects the last free district.","FAULTLINE",0xA44031,0xE4A455,0x82503B,.87f,1.14f,1.08f,1.12f,1.18f,2),
        new Profile("VOLT","STREET MARTIAL ARTS","A mechanic searches for the arena's power source.","ARC SURGE",0x3A6348,0xD6FA38,0xC89578,1.12f,.97f,1,1,.93f,3),
        new Profile("ONYX","PRECISION STRIKES","A wanderer tests the limits of discipline.","IRON ECLIPSE",0x333645,0xEA6C51,0xC69A6F,1,1.04f,1.04f,1.06f,1,4),
        new Profile("IRIS","ACROBATIC KICKS","A rooftop athlete seeks a place among the champions.","PRISM CRASH",0xA83269,0x6CE6FF,0xD0A77D,1.15f,.93f,1.1f,.96f,.88f,5)
    };
    public static final String[] STAGES={"FOUNDRY 09","NEON TRANSIT","EMBER COURT"};
    public static final float[] RADII={7f,7.8f,6.5f};
    public static final class Attack {
        final String id,name;final int limb,level,start,active,recovery,damage,stun,blockStun;final float range,width,push,lift;final boolean knock,unblock,tracking,superMove,wall;
        Attack(String id,String n,int l,int lv,int s,int a,int r,int d,int st,int bs,float rg,float w,float p,float lift,boolean knock,boolean u,boolean tr,boolean sup,boolean wall){
            this.id=id;name=n;limb=l;level=lv;start=s;active=a;recovery=r;damage=d;stun=st;blockStun=bs;range=rg;width=w;push=p;this.lift=lift;this.knock=knock;unblock=u;tracking=tr;superMove=sup;this.wall=wall;
        }
        int total(){return start+active+recovery;}
    }
    static Attack a(String id,String name,int limb,int level,int st,int ac,int rc,int dmg,int stun,int block,float range,float width){
        return new Attack(id,name,limb,level,st,ac,rc,dmg,stun,block,range,width,.18f,0,false,false,false,false,false);
    }
    static void add(Map<String,Attack> m,Attack a){m.put(a.id,a);}
    static Map<String,Attack> catalog(Profile p,int id){
        Map<String,Attack> m=new LinkedHashMap<>();
        add(m,a("1","LEAD JAB",1,HIGH,10,3,13,6,15,8,1.55f,.43f));
        add(m,a("2","CROSS",2,MID,13,3,17,9,19,10,1.7f,.45f));
        add(m,a("3","SHIN KICK",3,LOW,15,4,19,8,18,10,1.78f,.50f));
        add(m,new Attack("4","ROUND KICK",4,HIGH,17,4,22,12,23,13,1.95f,.83f,.18f,0,false,false,true,false,false));
        for(int n=1;n<=4;n++){
            add(m,new Attack("c"+n,n<3?"RISING FIST":"SWEEP",n,n<3?MID:LOW,12+n,3,18+n,7+n,20,12,1.55f+n*.1f,.52f,.18f,0,n==4,false,false,false,false));
            add(m,a("j"+n,n<3?"AIR STRIKE":"FLYING KICK",n,MID,8+n,5,15+n,8+n,20,11,1.65f+n*.1f,.6f));
            add(m,new Attack("d"+n,n<3?"DASH STRIKE":"RUSH KICK",n,MID,12+n,4,18+n,9+n,23,12,1.9f+n*.11f,.48f,.18f,0,false,false,false,false,n==4));
        }
        add(m,new Attack("112","HAMMER END",2,MID,12,4,21,13,25,13,1.9f,.53f,.18f,0,false,false,false,false,true));
        add(m,new Attack("344","CRESCENT END",4,MID,15,4,25,14,27,13,2.1f,.85f,.18f,0,true,false,true,false,false));
        add(m,new Attack("1234","RIFT FINISH",4,MID,17,4,25,15,27,13,2.15f,.63f,.18f,0,true,false,false,false,true));
        add(m,new Attack("214","PIVOT FINISHER",4,LOW,15,4,23,11,24,13,1.95f,.7f,.18f,0,true,false,false,false,false));
        add(m,a("311","BODY HOOK",1,MID,12,3,20,11,24,12,1.7f,.53f));
        add(m,new Attack("442","VAULT FIST",2,MID,14,4,22,13,26,13,1.85f,.55f,.18f,3.5f,false,false,false,false,false));
        add(m,new Attack("2314","BREAKLINE",4,MID,19,4,26,15,27,14,2.1f,.62f,.18f,0,true,false,false,false,false));
        add(m,a("412","HOOK FINISH",2,MID,11,3,16,10,19,11,1.8f,.62f));
        add(m,new Attack("launcher","HEAVY LAUNCHER",2,MID,18,4,27,15,30,15,1.85f,.44f,.18f,6.8f,false,false,false,false,false));
        add(m,new Attack("charge","POWER CHARGE",0,MID,43,5,37,27,40,0,2.15f,.48f,.95f,0,true,true,false,false,true));
        add(m,new Attack("throw","CLINCH",0,GRAB,12,2,25,16,35,0,1.08f,.65f,.7f,0,true,false,false,false,false));
        Attack s;
        switch(id){
            case 1:s=new Attack("super",p.superName,1,HIGH,17,5,28,29,36,15,2.25f,.7f,.85f,0,true,false,true,true,false);break;
            case 2:s=new Attack("super",p.superName,0,GRAB,29,5,40,35,45,0,1.30f,.7f,1.3f,0,true,false,false,true,true);break;
            case 3:s=new Attack("super",p.superName,0,MID,36,6,39,29,40,0,2.50f,.5f,1,0,true,true,false,true,true);break;
            case 4:s=new Attack("super",p.superName,2,MID,21,4,31,32,43,18,2.95f,.43f,1.4f,0,true,false,false,true,true);break;
            case 5:s=new Attack("super",p.superName,4,MID,22,5,33,30,40,18,2.55f,.9f,.6f,5.5f,false,false,true,true,false);break;
            default:s=new Attack("super",p.superName,0,MID,24,6,35,32,45,20,2.75f,.98f,1.2f,0,true,false,true,true,true);
        }
        add(m,s);return Collections.unmodifiableMap(m);
    }
    static boolean throwChord(int k){return (k&(LP|LK))==(LP|LK)||(k&(RP|RK))==(RP|RK);}
    static int limb(int k){return (k&LP)!=0?1:(k&RP)!=0?2:(k&LK)!=0?3:(k&RK)!=0?4:0;}
    static int limbKey(int l){return 1<<(6+l);}
    static float len(float x,float z){return (float)Math.sqrt(x*x+z*z);}
    static float clamp(float n,float min,float max){return Math.max(min,Math.min(max,n));}
    static class Entry {int k,t;Entry(int k,int t){this.k=k;this.t=t;}}
    static final class InputBuffer {
        final ArrayDeque<Entry> dirs=new ArrayDeque<>(),buttons=new ArrayDeque<>();
        int previous,lastF=-1000,l=-1000,r=-1000,specialAt;boolean dash;String special;
        void clear(){dirs.clear();buttons.clear();previous=0;lastF=l=r=-1000;special=null;dash=false;}
        void record(int held,int pressed,int t){
            dash=false;int dir=held&(FWD|BACK|DOWN);
            if(dir!=previous){if(dir==FWD){dash=t-lastF<=15;lastF=t;}dirs.add(new Entry(dir,t));previous=dir;}
            if((pressed&FWD)!=0&&dir!=FWD){dash=t-lastF<=15;lastF=t;dirs.add(new Entry(FWD,t));}
            for(int k:new int[]{LP,RP,LK,RK,SUPER,THROW})if((pressed&k)!=0){buttons.add(new Entry(k,t));if(k==LP)l=t;if(k==RP)r=t;}
            while(!dirs.isEmpty()&&t-dirs.peek().t>26)dirs.remove();while(!buttons.isEmpty()&&t-buttons.peek().t>66)buttons.remove();
            if(special!=null&&t-specialAt>24)special=null;
            if((pressed&(LP|RP))!=0&&Math.abs(l-r)<=3&&motion(t,BACK,FWD)){special="charge";specialAt=t;}
            else if((pressed&RP)!=0&&motion(t,DOWN,DOWN|FWD,FWD)){special="launcher";specialAt=t;}
            else if(throwChord(held|pressed)&&(pressed&(LP|RP|LK|RK))!=0){special="throw";specialAt=t;}
        }
        boolean motion(int t,int... seq){int i=seq.length-1;Iterator<Entry> it=dirs.descendingIterator();while(it.hasNext()&&i>=0){Entry e=it.next();if(t-e.t>23)break;if(e.k==seq[i])i--;}return i<0;}
        int peek(){return buttons.isEmpty()?0:buttons.peek().k;}int pop(){return buttons.isEmpty()?0:buttons.remove().k;}
        void consume(){buttons.clear();special=null;}
    }
    public static final class Fighter {
        public final Profile p;public final int index;final InputBuffer buffer=new InputBuffer();
        float x,z,y,vy,fx=1,fz,ax=1,az,energy;int hp=100,state=IDLE,stun,timer,frame,dash,held,press,combo,comboDamage,comboTimer,juggle,wallTimer;
        boolean rage,boost,connected,launched,knockLand;Attack attack;String chain="";
        Fighter(int index){this.index=index;p=ROSTER[index];}
        boolean ground(){return y<=.001f&&!launched;}boolean disabled(){return stun>0||state==KNOCK||state==RECOVER;}
    }
    public static final class Event {public final String kind,label;public final int actor,target,value;Event(String k,int a,int b,int v,String l){kind=k;actor=a;target=b;value=v;label=l;}}
    public final Fighter[] f;
    public final List<Event> events=new ArrayList<>();
    public final int stage,mode,roundTarget;public final int[] wins={0,0};final float radius;
    public int phase=INTRO,tick,remaining=3600,phaseTimer=90,round=1,winner=-1,lastRound=-1;
    public GameCore(int a,int b,int stage,int mode){this.mode=mode;this.stage=stage;radius=RADII[stage];roundTarget=mode==SURVIVAL||mode==TRAINING?1:2;f=new Fighter[]{new Fighter(a),new Fighter(b)};resetRound();if(mode==TRAINING)start();}
    void resetRound(){for(int i=0;i<2;i++){Fighter a=f[i];a.x=i==0?-1.25f:1.25f;a.z=a.y=a.vy=0;a.fx=i==0?1:-1;a.fz=0;a.ax=a.fx;a.az=0;a.hp=100;a.energy=0;a.rage=a.boost=a.connected=a.launched=a.knockLand=false;a.stun=a.timer=a.frame=a.dash=a.combo=a.comboDamage=a.comboTimer=a.juggle=a.wallTimer=0;a.attack=null;a.chain="";a.state=IDLE;a.buffer.clear();}phase=INTRO;phaseTimer=90;remaining=3600;lastRound=-1;}
    public void start(){phase=FIGHT;phaseTimer=0;}
    void emit(String kind,int a,int b,int val,String label){events.add(new Event(kind,a,b,val,label));}
    public void energy(int i,float e){Fighter a=f[i];a.energy=clamp(e,0,100);a.rage=a.energy>=100;}
    void gain(int i,float v){Fighter a=f[i];if(a.rage)return;a.energy=Math.min(100,a.energy+v);if(a.energy>=100){a.rage=true;emit("RAGE",i,1-i,0,"OVERDRIVE");}}
    public void step(int held0,int pressed0,int held1,int pressed1){
        events.clear();tick++;
        if(phase!=FIGHT){if(phase==MATCH_END)return;if(--phaseTimer<=0){
            if(phase==INTRO){start();emit("ROUND",-1,-1,0,"FIGHT!");}
            else if(wins[0]>=roundTarget||wins[1]>=roundTarget){winner=wins[0]>wins[1]?0:1;phase=MATCH_END;}
            else{round++;resetRound();}
        }return;}
        f[0].held=held0;f[0].press=pressed0;f[1].held=held1;f[1].press=pressed1;
        for(int i=0;i<2;i++){Fighter a=f[i],b=f[1-i];a.buffer.record(a.held,a.press,tick);if(a.attack==null){float d=len(b.x-a.x,b.z-a.z);if(d>.001f){a.fx=(b.x-a.x)/d;a.fz=(b.z-a.z)/d;}}}
        update(0);update(1);separate();
        Hit a=evaluate(0),b=evaluate(1);if(a!=null)apply(a);if(b!=null)apply(b);
        if(mode==TRAINING){for(Fighter x:f)if(x.hp<=0)x.hp=100;return;}
        remaining=Math.max(0,remaining-1);
        if(f[0].hp<=0||f[1].hp<=0||remaining==0){lastRound=f[0].hp==f[1].hp?-1:f[0].hp>f[1].hp?0:1;if(lastRound>=0)wins[lastRound]++;phase=ROUND_END;phaseTimer=135;emit("FINISH",lastRound,lastRound<0?-1:1-lastRound,0,remaining==0?"TIME UP":"K.O.");}
    }
    boolean has(Fighter a,int k){return (a.held&k)==k;}
    boolean tap(Fighter a,int k){return (a.press&k)==k;}
    void update(int i){
        Fighter a=f[i],b=f[1-i];
        if(a.comboTimer>0&&--a.comboTimer==0)a.combo=a.comboDamage=0;if(a.dash>0)a.dash--;if(a.wallTimer>0)a.wallTimer--;
        if(a.y>0||a.vy>0||a.launched){a.vy-=.26f;a.y+=a.vy/60;
            if(a.y<=0){a.y=a.vy=0;boolean fell=a.launched||a.knockLand;a.launched=a.knockLand=false;a.juggle=0;if(fell){a.attack=null;a.chain="";a.stun=0;a.state=KNOCK;a.timer=35;emit("KNOCK",1-i,i,0,"KNOCKDOWN");}else if(a.attack==null&&a.state==AIR)a.state=IDLE;}}
        if(a.state==KNOCK){if(--a.timer<=0||(a.timer<13&&tap(a,JUMP))){a.state=RECOVER;a.timer=14;if(has(a,SLEFT)){a.x-=a.fz*.65f;a.z+=a.fx*.65f;}if(has(a,SRIGHT)){a.x+=a.fz*.65f;a.z-=a.fx*.65f;}}return;}
        if(a.state==RECOVER){if(--a.timer<=0)a.state=IDLE;return;}
        if(a.stun>0){if(--a.stun==0)a.state=a.ground()?IDLE:AIR;return;}
        if(a.attack!=null){
            if(a.ground()&&a.frame<=3&&"throw".equals(a.buffer.special)&&!a.attack.id.equals("throw")){a.buffer.consume();begin(i,"throw","");return;}
            a.frame++;Attack m=a.attack;
            if(m.id.equals("charge")&&a.frame>=m.start-4&&a.frame<m.start){a.x+=a.ax*.035f;a.z+=a.az*.035f;}
            if(a.frame>=m.start+m.active&&continueString(i))return;
            if(a.frame>=m.total()){a.attack=null;a.chain="";a.state=a.ground()?IDLE:AIR;}else return;
        }
        if(a.launched){a.state=AIR;return;}
        boolean crouch=has(a,DOWN)&&a.ground();
        if(a.buffer.dash&&a.ground()&&!crouch)a.dash=13;
        if(tap(a,JUMP)&&a.ground()&&!crouch){a.vy=5.4f;a.y=.015f;a.state=AIR;}
        if(a.ground()&&a.buffer.special!=null){String id=a.buffer.special;a.buffer.consume();begin(i,id,"");return;}
        int k=a.buffer.peek();
        if(a.ground()&&a.buffer.motion(tick,BACK,FWD)&&tick-Math.max(a.buffer.l,a.buffer.r)<3&&(k==LP||k==RP))return;
        if(k!=0){a.buffer.pop();if(k==SUPER){if(a.rage&&a.ground()){begin(i,"super","");return;}}
            else if(k==THROW){if(a.ground()){begin(i,"throw","");return;}}
            else {int n=limb(k);if(n>0){String s=""+n;String id=!a.ground()?"j"+s:crouch?"c"+s:a.dash>0?"d"+s:s;begin(i,id,id.equals(s)?s:"");return;}}}
        if(crouch){a.state=CROUCH;return;}
        float v=(has(a,FWD)?1:0)-(has(a,BACK)?1:0),s=(has(a,SLEFT)?1:0)-(has(a,SRIGHT)?1:0);
        if(!a.ground()){a.state=AIR;a.x+=a.fx*v*.025f;a.z+=a.fz*v*.025f;return;}
        if(a.dash>0&&!has(a,BACK))v=2.25f;
        if(has(a,GUARD)){v*=.3f;s*=.45f;}
        float speed=.050f*a.p.speed;a.x+=a.fx*v*speed-a.fz*s*speed*1.35f;a.z+=a.fz*v*speed+a.fx*s*speed*1.35f;
        a.state=has(a,GUARD)||has(a,BACK)?BLOCK:v!=0||s!=0?MOVE:IDLE;
    }
    boolean continueString(int i){Fighter a=f[i];if(a.chain.isEmpty()||a.chain.length()>=4||a.buffer.special!=null)return false;int n=limb(a.buffer.peek());if(n==0)return false;
        String next=a.chain+n;boolean prefix=false,complete=false;for(String s:STRINGS)if(s.startsWith(next)){prefix=true;if(s.equals(next))complete=true;}
        if(!prefix)return false;a.buffer.pop();begin(i,complete?next:""+n,next);return true;}
    void begin(int i,String id,String chain){Fighter a=f[i],b=f[1-i];a.attack=a.p.moves.get(id);a.frame=0;a.state=ATTACK;a.connected=false;a.chain=chain;a.boost=a.rage;a.dash=0;float d=len(b.x-a.x,b.z-a.z);if(d>.001f){a.ax=(b.x-a.x)/d;a.az=(b.z-a.z)/d;}else{a.ax=a.fx;a.az=a.fz;}a.fx=a.ax;a.fz=a.az;if(a.attack.superMove){a.energy=0;a.rage=false;emit("SUPER",i,1-i,0,a.attack.name);}emit("SWING",i,1-i,0,a.attack.name);}
    static final class Hit {int i,dmg;Attack m;float dx,dz;boolean block,escape,counter,air;}
    Hit evaluate(int i){Fighter a=f[i],b=f[1-i];Attack m=a.attack;if(m==null||a.connected||a.frame<m.start||a.frame>=m.start+m.active||b.state==KNOCK||b.state==RECOVER)return null;
        float x=b.x-a.x,z=b.z-a.z,d=len(x,z),fx=m.tracking&&d>.001f?x/d:a.ax,fz=m.tracking&&d>.001f?z/d:a.az;
        float front=x*fx+z*fz,side=Math.abs(-x*fz+z*fx);
        if(front<0||front>m.range*a.p.reach||side>m.width||b.y>a.y+1.30f||b.y+1.45f<a.y)return null;
        boolean air=!b.ground(),crouch=b.state==CROUCH||(b.attack==null&&(!b.disabled()||b.state==BLOCKSTUN)&&has(b,DOWN)&&!air);
        boolean guard=b.state==BLOCK||b.state==BLOCKSTUN||(b.attack==null&&!b.disabled()&&(has(b,BACK)||has(b,GUARD)));
        if(m.level==HIGH&&crouch||m.level==LOW&&air&&b.y>.25f||m.level==GRAB&&(air||crouch))return null;
        Hit h=new Hit();h.i=i;h.m=m;h.dx=fx;h.dz=fz;h.air=air;h.escape=m.level==GRAB&&(tap(b,THROW)||tap(b,LP|RP)||throwChord(b.held|b.press)&&(b.press&(LP|RP|LK|RK))!=0);
        h.block=!m.unblock&&m.level!=GRAB&&!air&&(m.level==LOW?crouch:!crouch&&guard);h.counter=!h.block&&b.attack!=null&&b.frame<b.attack.start;
        float scale=air&&b.launched?Math.max(.28f,1f-b.juggle*.16f):1;
        h.dmg=h.block||h.escape?0:Math.max(1,Math.round(m.damage*a.p.power*(a.boost?1.25f:1)*(h.counter?1.15f:1)*scale));a.connected=true;return h;}
    void apply(Hit h){int i=h.i,j=1-i;Fighter a=f[i],b=f[j];Attack m=h.m;
        if(h.escape){a.attack=null;a.chain="";a.stun=15;a.state=STUN;emit("BLOCK",j,i,0,"THROW ESCAPE");return;}
        if(h.block){b.attack=null;b.chain="";b.stun=m.blockStun;b.state=BLOCKSTUN;b.x+=h.dx*m.push*.5f;b.z+=h.dz*m.push*.5f;if(!m.superMove)gain(i,3);gain(j,5);emit("BLOCK",i,j,0,m.name);clamp(b);return;}
        b.hp=Math.max(0,b.hp-h.dmg);if(!m.superMove)gain(i,h.dmg*1.3f);gain(j,h.dmg*1.65f);
        if(a.comboTimer<=0)a.combo=a.comboDamage=0;a.combo++;a.comboDamage+=h.dmg;a.comboTimer=75;b.attack=null;b.chain="";b.buffer.consume();b.x+=h.dx*m.push;b.z+=h.dz*m.push;b.state=STUN;b.stun=m.stun;
        if(m.lift>0||h.air){b.launched=b.knockLand=true;b.y=Math.max(.04f,b.y);b.juggle=h.air?b.juggle+1:0;if(b.juggle<5)b.vy=Math.max(b.vy,m.lift>0?m.lift:2.2f-b.juggle*.22f);else b.vy=Math.min(b.vy,-2);emit("LAUNCH",i,j,h.dmg,"LAUNCH");}
        else if(m.knock){b.stun=0;b.state=KNOCK;b.timer=41;emit("KNOCK",i,j,h.dmg,"KNOCKDOWN");}
        if(len(b.x,b.z)>radius-.45f&&m.wall&&b.wallTimer==0&&!b.launched){b.state=STUN;b.stun=35;b.wallTimer=80;emit("WALL",i,j,0,"WALL SPLAT");}
        emit(h.counter?"COUNTER":"HIT",i,j,h.dmg,m.name);clamp(b);}
    void clamp(Fighter a){float d=len(a.x,a.z),r=radius-.42f;if(d>r){a.x*=r/d;a.z*=r/d;}}
    void separate(){Fighter a=f[0],b=f[1];float x=b.x-a.x,z=b.z-a.z,d=len(x,z);if(d<.76f&&Math.abs(a.y-b.y)<1.1f){float nx=d>.001f?x/d:1,nz=d>.001f?z/d:0,m=(.76f-d)*.5f;a.x-=nx*m;a.z-=nz*m;b.x+=nx*m;b.z+=nz*m;}clamp(a);clamp(b);}
    public static final class CPU {
        final Random rng;final int skill;int hold,cooldown,dir,follow,seqAt;String seq="";
        CPU(int d,long seed){skill=d;rng=new Random(seed);}
        int held,pressed;
        void choose(GameCore g,int i){held=pressed=0;Fighter a=g.f[i],b=g.f[1-i];if(g.phase!=FIGHT)return;
            if(a.disabled()||a.launched){seq="";if(a.state==KNOCK&&skill>1)pressed=JUMP;return;}
            if(a.attack!=null){if(seqAt<seq.length()&&g.tick>=follow){pressed=limbKey(seq.charAt(seqAt++)-'0');follow=g.tick+8;}return;}
            if(cooldown>0)cooldown--;float d=len(b.x-a.x,b.z-a.z);
            if(b.attack!=null&&b.frame<b.attack.start&&d<b.attack.range+.2f&&rng.nextDouble()<.015+.035*skill){hold=8+skill*2;dir=b.attack.unblock?(rng.nextBoolean()?SLEFT:SRIGHT):b.attack.level==LOW?DOWN:b.attack.level==HIGH&&skill>=3?DOWN:GUARD;held=dir;return;}
            if(hold>0){hold--;held=dir;return;}seq="";seqAt=0;
            if(d>1.58f*a.p.reach){dir=FWD;hold=5+rng.nextInt(8);held=dir;return;}
            if(cooldown>0){if(rng.nextDouble()<.15+.12*skill)held=GUARD;return;}
            cooldown=25-skill*4+rng.nextInt(11)+5;
            if(a.rage&&rng.nextDouble()<.3+skill*.08){pressed=SUPER;return;}
            if(skill>=2&&d<1.03f&&b.state==BLOCK&&rng.nextDouble()<.35){pressed=THROW;return;}
            if(rng.nextDouble()<.20+.12*skill){seq=STRINGS[rng.nextInt(STRINGS.length)];seqAt=1;follow=g.tick+6;pressed=limbKey(seq.charAt(0)-'0');return;}
            if(rng.nextDouble()<.15){hold=10;dir=rng.nextBoolean()?SLEFT:SRIGHT;held=dir;return;}pressed=limbKey(rng.nextInt(4)+1);
        }
    }
}
