package com.ironrift.nativegame;
import static com.ironrift.nativegame.GameCore.*;

/** Console-style multi-touch layout. Coordinates are in the 1280 x 720 design space. */
final class ControlLayout {
    static float padX(boolean local,int p){return local?p*640+104:151;}
    static float padY(boolean local){return local?603:575;}
    static float padRadius(boolean local){return local?83:110;}
    static float faceX(boolean local,int p){return local?p*640+489:1117;}
    static float faceY(boolean local){return local?603:575;}
    static float faceSpread(boolean local){return local?55:81;}
    static float faceRadius(boolean local){return local?34:43;}
    static float burstX(boolean local,int p){return local?p*640+328:934;}
    static float burstY(boolean local){return local?614:637;}
    static float burstRadius(boolean local){return local?42:49;}
    static float actionX(boolean local,int p,int n){return faceX(local,p)+(n==0?-faceSpread(local):n==3?faceSpread(local):0);}
    static float actionY(boolean local,int n){return faceY(local)+(n==1?-faceSpread(local):n==2?faceSpread(local):0);}
    static boolean circle(float x,float y,float cx,float cy,float r){return (x-cx)*(x-cx)+(y-cy)*(y-cy)<=r*r;}
    static int at(float x,float y,boolean local,int player){
        float dx=x-padX(local,player),dy=y-padY(local),r=padRadius(local);
        if(Math.abs(dx)<=r&&Math.abs(dy)<=r){
            float dead=r*.27f;boolean left=dx<-dead,right=dx>dead,up=dy<-dead,down=dy>dead;
            int horizontal=player==0?(right?FWD:left?BACK:0):(left?FWD:right?BACK:0);
            if(up&&horizontal!=0)return left?SLEFT:SRIGHT; // upper diagonals evade into or out of the camera plane
            if(up)return JUMP;
            return horizontal|(down?DOWN:0);
        }
        // Nearest circular face button wins; no overlap.
        for(int i=0;i<4;i++)if(circle(x,y,actionX(local,player,i),actionY(local,i),faceRadius(local)))return limbKey(i+1);
        if(circle(x,y,burstX(local,player),burstY(local),burstRadius(local)))return SUPER;
        return 0;
    }
    static int combine(int state,int p) {
        if((state&JUMP)!=0&&(state&(FWD|BACK))!=0){
            boolean left=p==0?(state&BACK)!=0:(state&FWD)!=0;
            state=(state&~(JUMP|FWD|BACK))|(left?SLEFT:SRIGHT);
        }
        return state;
    }
}
