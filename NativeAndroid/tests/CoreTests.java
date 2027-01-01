package com.ironrift.nativegame;
import static com.ironrift.nativegame.GameCore.*;
import java.util.*;
public final class CoreTests {
    static int pass=0,fail=0;
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void test(String n,Runnable r){try{r.run();pass++;System.out.println("PASS  "+n);}catch(Throwable t){fail++;System.out.println("FAIL  "+n+": "+t.getMessage());}}
    static GameCore make(){GameCore g=new GameCore(0,0,0,TRAINING);g.f[0].x=-.6f;g.f[1].x=.6f;return g;}
    static void wait(GameCore g,int n,int a,int b){for(int i=0;i<n;i++)g.step(a,0,b,0);}
    static void wait(GameCore g,int n){wait(g,n,0,0);}
    static void strike(GameCore g,int k,int guard,int t){g.step(0,k,guard,0);wait(g,t,0,guard);}
    static void force(GameCore g,int i,String id){Fighter a=g.f[i],b=g.f[1-i];a.attack=a.p.moves.get(id);a.frame=a.attack.start-1;a.state=ATTACK;a.connected=false;a.ax=(b.x-a.x)/len(b.x-a.x,b.z-a.z);a.az=(b.z-a.z)/len(b.x-a.x,b.z-a.z);a.boost=a.rage;}
    public static void main(String[] args){
        test("All 6 profiles have 28 valid attacks and 8 preset strings",()->{check(ROSTER.length==6&&STAGES.length==3,"roster/stages");for(Profile p:ROSTER){check(p.moves.size()==28,"count");for(String s:STRINGS)check(p.moves.containsKey(s),"missing "+s);for(Attack a:p.moves.values())check(a.start>0&&a.active>0&&a.recovery>0&&a.damage>0,"frame data");}});
        test("Forward and backward movement",()->{GameCore g=make();g.f[0].x=-2;float x=g.f[0].x;wait(g,8,FWD,0);check(g.f[0].x>x,"forward");x=g.f[0].x;wait(g,8,BACK,0);check(g.f[0].x<x,"back");});
        test("Double tap forward dash",()->{GameCore g=make();g.f[0].x=-3;g.step(FWD,FWD,0,0);wait(g,2);float x=g.f[0].x;g.step(FWD,FWD,0,0);check(g.f[0].dash>0&&g.f[0].x-x>.08,"dash");});
        test("Body separation and stage boundary",()->{GameCore g=make();wait(g,30,FWD,FWD);check(len(g.f[0].x-g.f[1].x,g.f[0].z-g.f[1].z)>=.74,"overlap");g.f[0].x=-80;wait(g,1);check(len(g.f[0].x,g.f[0].z)<g.radius,"radius");});
        test("Jump and landing",()->{GameCore g=make();g.step(0,JUMP,0,0);wait(g,10);check(g.f[0].y>.1,"jump");wait(g,65);check(g.f[0].ground(),"land");});
        test("Four limb button mapping",()->{for(int i=1;i<=4;i++){GameCore g=make();g.step(0,limbKey(i),0,0);check(g.f[0].attack.limb==i,"limb");}});
        test("Startup / active / recovery single impact",()->{GameCore g=make();g.step(0,LP,0,0);wait(g,9);check(g.f[1].hp==100,"startup");wait(g,1);check(g.f[1].hp==94,"active");wait(g,9);check(g.f[1].hp==94,"double hit");wait(g,15);check(g.f[0].attack==null,"recovery");});
        test("Standing guard defends high and mid",()->{for(int k:new int[]{LP,RP}){GameCore g=make();strike(g,k,GUARD,32);check(g.f[1].hp==100,"block");}});
        test("Crouch ducks high and blocks low",()->{for(int k:new int[]{LP,LK}){GameCore g=make();strike(g,k,DOWN,32);check(g.f[1].hp==100,"crouch");}});
        test("Mid hits crouch, low hits standing block",()->{GameCore g=make();strike(g,RP,DOWN,30);check(g.f[1].hp<100,"mid");g=make();strike(g,LK,GUARD,30);check(g.f[1].hp<100,"low");});
        test("Jump avoids low",()->{GameCore g=make();g.step(0,LK,0,JUMP);wait(g,20);check(g.f[1].hp==100,"jump low");});
        test("Sidestep dodges linear jab",()->{GameCore g=make();g.step(0,LP,0,0);wait(g,17,0,SLEFT);check(Math.abs(g.f[1].z)>.4f&&g.f[1].hp==100,"sidestep");});
        test("Tracking kick catches sidestep",()->{GameCore g=make();g.step(0,RK,0,0);wait(g,17,0,SLEFT);check(g.f[1].hp<100,"tracking");});
        test("Three-hit 112 dial string",()->{GameCore g=make();g.step(0,LP,0,0);g.step(0,LP,0,0);g.step(0,RP,0,0);wait(g,49);check(g.f[0].combo==3&&g.f[1].hp<80,"112: "+g.f[0].combo);});
        test("Four-hit 1234 dial string",()->{GameCore g=make();for(int k:new int[]{LP,RP,LK,RK})g.step(0,k,0,0);wait(g,64);check(g.f[0].combo==4,"1234: "+g.f[0].combo);});
        test("Quarter-circle launcher",()->{GameCore g=make();g.step(DOWN,0,0,0);g.step(DOWN|FWD,0,0,0);g.step(FWD,RP,0,0);check(g.f[0].attack.id.equals("launcher"),"motion");wait(g,18);check(g.f[1].launched&&g.f[1].y>0,"launch");});
        test("Airborne juggle scaling",()->{GameCore g=make();g.f[1].y=.4f;g.f[1].launched=true;g.f[1].juggle=3;force(g,0,"2");wait(g,1);check(g.f[1].hp>91&&g.f[1].hp<100&&g.f[1].juggle==4,"juggle");});
        test("Back-forward two-punch unblockable charge",()->{GameCore g=make();g.step(BACK,0,GUARD,0);g.step(FWD,LP,GUARD,0);g.step(FWD,RP,GUARD,0);check(g.f[0].attack.id.equals("charge"),"command");wait(g,42,0,GUARD);check(g.f[1].hp==100,"timing");wait(g,2,0,GUARD);check(g.f[1].hp==73,"charge damage "+g.f[1].hp);});
        test("Counter damage bonus",()->{GameCore g=make();g.step(0,LP,0,RK);wait(g,10);check(g.f[1].hp==93,"counter");});
        test("Energy charges for attacker and defender",()->{GameCore g=make();strike(g,RP,0,30);check(g.f[0].energy>0&&g.f[1].energy>0,"energy");});
        test("Overdrive activation clamps at 100",()->{GameCore g=make();g.energy(0,99);g.energy(1,99);strike(g,LP,0,30);check(g.f[0].rage&&g.f[1].rage&&g.f[0].energy==100,"rage");});
        test("Overdrive 25 percent damage modifier",()->{GameCore g=make();g.energy(0,100);strike(g,LP,0,20);check(g.f[1].hp==92,"rage damage");});
        test("Super unlocks, consumes meter, deals boosted damage",()->{GameCore g=make();g.step(0,SUPER,0,0);check(g.f[0].attack==null,"early super");g.energy(0,100);g.step(0,SUPER,0,0);check(g.f[0].attack.id.equals("super")&&!g.f[0].rage&&g.f[0].energy==0,"spend");wait(g,25);check(g.f[1].hp==60&&g.f[0].energy==0,"super damage");});
        test("Grab beats guard, throw escape",()->{GameCore g=make();g.f[0].x=-.45f;g.f[1].x=.45f;strike(g,THROW,GUARD,14);check(g.f[1].hp==84,"throw");g=make();g.f[0].x=-.45f;g.f[1].x=.45f;force(g,0,"throw");g.step(0,0,0,THROW);check(g.f[1].hp==100,"escape");});
        test("Knockdown, recovery and getup",()->{GameCore g=make();force(g,0,"344");wait(g,1);check(g.f[1].state==KNOCK,"knock");wait(g,56);check(g.f[1].state!=KNOCK&&g.f[1].state!=RECOVER,"recovery");});
        test("Wall splat and clamp",()->{GameCore g=make();g.f[0].x=5;g.f[1].x=6.5f;force(g,0,"112");wait(g,1);check(g.f[1].wallTimer>0&&g.f[1].x<g.radius,"wall");});
        test("Simultaneous trade",()->{GameCore g=make();force(g,0,"1");force(g,1,"1");wait(g,1);check(g.f[0].hp==94&&g.f[1].hp==94,"trade");});
        test("Best-of-three and match result",()->{GameCore g=new GameCore(0,0,0,ARCADE);g.start();for(int r=0;r<2;r++){g.f[0].x=-.6f;g.f[1].x=.6f;g.f[1].hp=6;strike(g,LP,0,10);check(g.phase==ROUND_END&&g.wins[0]==r+1,"KO round");wait(g,135);if(r==0)wait(g,90);}check(g.phase==MATCH_END&&g.winner==0,"winner");});
        test("Timeout winner and draw",()->{GameCore g=new GameCore(0,0,0,ARCADE);g.start();g.remaining=1;g.f[1].hp=77;wait(g,1);check(g.lastRound==0,"time winner");g=new GameCore(0,0,0,ARCADE);g.start();g.remaining=1;wait(g,1);check(g.lastRound==-1,"draw");});
        test("Training restores depleted HP and freezes clock",()->{GameCore g=make();g.f[1].hp=6;strike(g,LP,0,12);check(g.f[1].hp==100&&g.remaining==3600&&g.phase==FIGHT,"training");});
        test("Five AI difficulties simulate safely",()->{for(int i=0;i<5;i++){GameCore g=make();CPU a=new CPU(i,100+i),b=new CPU(2,200+i);boolean dealt=false;for(int n=0;n<1200;n++){a.choose(g,0);b.choose(g,1);g.step(a.held,a.pressed,b.held,b.pressed);if(g.f[0].hp<100||g.f[1].hp<100)dealt=true;check(len(g.f[0].x,g.f[0].z)<=g.radius&&len(g.f[1].x,g.f[1].z)<=g.radius,"AI outside");}check(dealt,"AI no hit "+i);}});
        test("Console four-way pad and diagonals",()->{float x=ControlLayout.padX(false,0),y=ControlLayout.padY(false),d=70;check(ControlLayout.at(x-d,y,false,0)==BACK,"left");check(ControlLayout.at(x+d,y,false,0)==FWD,"right");check(ControlLayout.at(x,y-d,false,0)==JUMP,"up");check(ControlLayout.at(x,y+d,false,0)==DOWN,"down");check(ControlLayout.at(x+d,y+d,false,0)==(DOWN|FWD),"quarter circle diagonal");check(ControlLayout.at(x-d,y-d,false,0)==SLEFT,"sidestep");});
        test("All four touch actions and separate Burst",()->{for(int i=0;i<4;i++)check(ControlLayout.at(ControlLayout.actionX(false,0,i),ControlLayout.actionY(false,i),false,0)==limbKey(i+1),"button "+i);check(ControlLayout.at(ControlLayout.burstX(false,0),ControlLayout.burstY(false),false,0)==SUPER,"burst");});
        test("Local second player uses mirrored forward",()->{float x=ControlLayout.padX(true,1),y=ControlLayout.padY(true);check(ControlLayout.at(x-55,y,true,1)==FWD,"left");check(ControlLayout.at(x+55,y,true,1)==BACK,"right");check(ControlLayout.combine(JUMP|FWD,1)==SLEFT,"touch chord sidestep");});
        test("Two-limb throw chord and sequential input",()->{GameCore g=make();g.step(LP|LK,LP|LK,0,0);check(g.f[0].attack.id.equals("throw"),"simultaneous");g=make();g.step(RP,RP,0,0);g.step(RP|RK,RK,0,0);check(g.f[0].attack.id.equals("throw"),"staggered");});
        System.out.println("RESULT "+pass+" PASSED, "+fail+" FAILED");if(fail>0)System.exit(1);
    }
}
