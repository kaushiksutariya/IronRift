package com.ironrift.nativegame;

import android.graphics.*;
import java.util.*;

/** A small genuine perspective-projected, faceted 3D renderer. No textures or copied models. */
final class Poly3D {
    static final class V {
        final float x,y,z;V(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
        V add(V b){return new V(x+b.x,y+b.y,z+b.z);}V sub(V b){return new V(x-b.x,y-b.y,z-b.z);}
        V mul(float v){return new V(x*v,y*v,z*v);}float dot(V b){return x*b.x+y*b.y+z*b.z;}
        V cross(V b){return new V(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x);}
        V unit(){float l=(float)Math.sqrt(dot(this));return l>.00001f?mul(1/l):new V(1,0,0);}
    }
    static final V UP=new V(0,1,0),LIGHT=new V(-.55f,.95f,-.4f).unit();
    static V v(float x,float y,float z){return new V(x,y,z);}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static final class Face {float depth;int count,color;final float[] xy=new float[16];}
    static final class Spark{V pos,velocity;int life,color;}
    final ArrayList<Face> faces=new ArrayList<>(2048);
    final ArrayList<Face> pool=new ArrayList<>(2048);
    final ArrayList<Spark> sparks=new ArrayList<>();
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path path=new Path();
    final Random rng=new Random(811);
    V camera=v(0,3,-7),right=v(1,0,0),up=UP,forward=v(0,0,1);
    int stage=-1;float cameraYawX=0,cameraYawZ=-1;
    boolean initialized;
    static int rgb(int c){return c|0xff000000;}
    static int tint(int c,float f){return Color.rgb(Math.min(255,(int)(((c>>16)&255)*f)),Math.min(255,(int)(((c>>8)&255)*f)),Math.min(255,(int)((c&255)*f)));}
    boolean project(V p,float[] dest,int offset){V d=p.sub(camera);float z=d.dot(forward);if(z<.35f)return false;
        float f=870/z;dest[offset]=640+d.dot(right)*f;dest[offset+1]=333-d.dot(up)*f;return true;}
    float depth(V p){return p.sub(camera).dot(forward);}
    void setCamera(GameCore g){
        GameCore.Fighter a=g.f[0],b=g.f[1];float x=(a.x+b.x)/2,z=(a.z+b.z)/2;
        float dx=b.x-a.x,dz=b.z-a.z,d=GameCore.len(dx,dz);if(d<.1f)d=.1f;
        float nx=dz/d,nz=-dx/d;
        if(!initialized){cameraYawX=nx;cameraYawZ=nz;initialized=true;}
        else{cameraYawX=mix(cameraYawX,nx,.14f);cameraYawZ=mix(cameraYawZ,nz,.14f);}
        float l=GameCore.len(cameraYawX,cameraYawZ);if(l<.05f){cameraYawX=nx;cameraYawZ=nz;l=1;}
        cameraYawX/=l;cameraYawZ/=l;
        float distance=GameCore.clamp(5.0f+d*.48f,5.85f,10.5f);
        V center=v(x,1.12f+(a.y+b.y)*.17f,z);
        camera=v(x+cameraYawX*distance,3.15f+(a.y+b.y)*.15f,z+cameraYawZ*distance);
        forward=center.sub(camera).unit();right=UP.cross(forward).unit();up=forward.cross(right).unit();
    }
    void face(int c,boolean lit,V... points){
        if(points.length>8||points.length<3)return;V n=points[1].sub(points[0]).cross(points[2].sub(points[0])).unit();
        V mid=v(0,0,0);for(V p:points)mid=mid.add(p);mid=mid.mul(1f/points.length);
        if(n.dot(camera.sub(mid))<=0)return;
        int i=faces.size();Face f=i<pool.size()?pool.get(i):new Face();if(i>=pool.size())pool.add(f);
        for(int j=0;j<points.length;j++)if(!project(points[j],f.xy,j*2))return;
        f.depth=depth(mid);f.count=points.length;f.color=lit?tint(c,.50f+.56f*Math.max(0,n.dot(LIGHT))):rgb(c);faces.add(f);
    }
    void box(V c,V x,V y,V z,float w,float h,float d,int co){
        V X=x.mul(w/2),Y=y.mul(h/2),Z=z.mul(d/2);V p0=c.sub(X).sub(Y).sub(Z),p1=c.add(X).sub(Y).sub(Z),p2=c.add(X).add(Y).sub(Z),p3=c.sub(X).add(Y).sub(Z);
        V p4=c.sub(X).sub(Y).add(Z),p5=c.add(X).sub(Y).add(Z),p6=c.add(X).add(Y).add(Z),p7=c.sub(X).add(Y).add(Z);
        face(co,true,p0,p3,p2,p1);face(co,true,p4,p5,p6,p7);face(co,true,p0,p4,p7,p3);face(co,true,p1,p2,p6,p5);face(co,true,p3,p7,p6,p2);face(co,true,p0,p1,p5,p4);
    }
    void box(float x,float y,float z,float w,float h,float d,int c){box(v(x,y,z),v(1,0,0),UP,v(0,0,1),w,h,d,c);}
    void prism(V bottom,V top,V across,float width,float depth,float topScale,int color){
        V axis=top.sub(bottom).unit();V x=across.sub(axis.mul(across.dot(axis))).unit(),z=x.cross(axis).unit();
        V[] low=new V[8],high=new V[8];
        for(int i=0;i<8;i++){float ang=(i+.5f)*(float)Math.PI/4;V r=x.mul((float)Math.cos(ang)*width*.54f).add(z.mul((float)Math.sin(ang)*depth*.54f));low[i]=bottom.add(r);high[i]=top.add(r.mul(topScale));}
        for(int i=0;i<8;i++){int j=(i+1)%8;face(color,true,low[i],high[i],high[j],low[j]);}
        // Ring winding is clockwise from above for x cross up = z.
        face(color,true,high[7],high[6],high[5],high[4],high[3],high[2],high[1],high[0]);
        face(color,true,low[0],low[1],low[2],low[3],low[4],low[5],low[6],low[7]);
    }
    void polyFloor(GameCore g){
        int[] main={0x3C4351,0x244C54,0x705340},alt={0x303744,0x1E3D47,0x5A4436},metal={0x464B57,0x263F4E,0x544247},accent={0xF09B47,0x3DE0D9,0xFFC97D};
        float rad=g.radius,cell=1.45f;
        // Original checker floor and perimeter strips.
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){float px=x*cell,pz=z*cell;if(GameCore.len(px,pz)>rad-.3f)continue;
            float h=cell*.498f;face((x+z)%2==0?main[g.stage]:alt[g.stage],true,v(px-h,0,pz-h),v(px-h,0,pz+h),v(px+h,0,pz+h),v(px+h,0,pz-h));}
        for(int i=0;i<24;i++){float a=(float)(i*Math.PI/12),sx=(float)Math.cos(a),sz=(float)Math.sin(a);V d=v(sx,0,sz),t=v(sz,0,-sx);
            box(d.mul(rad+.05f).add(v(0,.025f,0)),t,UP,d,rad*.266f,.15f,.18f,metal[g.stage]);
            box(d.mul(rad-.17f).add(v(0,.10f,0)),t,UP,d,rad*.20f,.045f,.09f,accent[g.stage]);
            if(i%4==0){V base=d.mul(rad+1.35f);prism(base,base.add(v(0,4.2f,0)),t,.75f,.75f,.83f,metal[g.stage]);box(base.add(v(0,3.8f,0)),t,UP,d,.94f,.24f,.94f,accent[g.stage]);}}
        // Background structures stay fixed in world space, even while the camera tracks sidesteps.
        for(int i=-4;i<=4;i++){float x=i*3.3f;
            if(g.stage==0){float h=4.6f+Math.abs(i%3)*1.2f;box(x,h/2-.5f,10.5f,2.65f,h,2.6f,0x333846);box(x,1.5f,9.16f,1.65f,1.05f,.07f,0xF39A40);box(x,6.1f,8.1f,.18f,.24f,5.2f,0x50505B);}
            else if(g.stage==1){box(x,1.25f,10.5f,3.05f,2.45f,2.2f,0x30434C);for(int n=-1;n<=1;n++)box(x+.90f*n,1.65f,9.36f,.67f,.65f,.1f,0x35B7C1);}
            else{prism(v(x,0,10.2f),v(x,4.05f,10.2f),v(1,0,0),.9f,.9f,.76f,0x6A5148);box(x,3.6f,10.2f,.75f,.4f,.75f,0xFFC06B);}
        }
        if(g.stage==1)box(0,4.05f,10.3f,30,.22f,4.7f,0x41555B);
        if(g.stage==2)for(int i=0;i<3;i++)box(0,.2f+i*.24f,8.5f+i*.65f,9,.3f,1.45f,0x79594D);
        for(int i=0;i<15;i++){float a=(float)(i*2*Math.PI/15),r=rad+13;float h=3+(i*7)%5;box((float)Math.sin(a)*r,h/2-1,(float)Math.cos(a)*r,3,h,3,0x151E2C);}
    }
    static final class Body {
        final GameCore.Fighter f;final V origin,side,front;
        final float tilt;
        Body(GameCore.Fighter f,float tilt){this.f=f;this.tilt=tilt;origin=v(f.x,f.y+(tilt>.5f?.20f:0),f.z);front=v(f.fx,0,f.fz);side=v(f.fz,0,-f.fx);}
        V p(float x,float y,float z){float a=tilt;float yy=y*(float)Math.cos(a)-z*(float)Math.sin(a),zz=y*(float)Math.sin(a)+z*(float)Math.cos(a);
            return origin.add(side.mul(x*f.p.build)).add(v(0,yy*f.p.height,0)).add(front.mul(zz*f.p.build));}
    }
    void model(GameCore.Fighter f,int tick){
        float tilt=f.state==GameCore.KNOCK?1.50f:f.state==GameCore.RECOVER?1.50f*f.timer/14f:f.state==GameCore.STUN?-.15f:0;
        Body b=new Body(f,tilt);GameCore.Profile p=f.p;int cloth=p.color,trim=p.accent,skin=p.skin,boot=0x252B36,hair=0x221D24;
        float bob=(float)Math.sin(tick*.12f)*.024f;
        float hip=.95f+bob,lean=0;
        if(f.state==GameCore.CROUCH){hip=.60f;lean=.13f;}
        float leftLeg=-.11f,rightLeg=.13f,leftKnee=.09f,rightKnee=.10f,leftArm=.24f,rightArm=.28f,leftElbow=.17f,rightElbow=.18f;
        float walk=f.state==GameCore.MOVE?(float)Math.sin(tick*.24f)*.27f:0;
        leftLeg+=walk;rightLeg-=walk;leftArm-=walk*.5f;rightArm+=walk*.5f;
        if(f.state==GameCore.BLOCK||f.state==GameCore.BLOCKSTUN){leftArm=.46f;rightArm=.46f;leftElbow=.34f;rightElbow=.34f;}
        if(f.state==GameCore.CROUCH){leftLeg=.25f;rightLeg=.23f;leftKnee=-.1f;rightKnee=-.1f;}
        if(f.state==GameCore.AIR||f.launched){leftLeg=.3f;rightLeg=-.15f;leftKnee=-.12f;rightKnee=.2f;}
        float strike=0,kl=0,kr=0,pl=0,pr=0,headY=0;
        if(f.attack!=null){GameCore.Attack m=f.attack;strike=f.frame<m.start?mix(-.18f,1f,f.frame/(float)m.start):f.frame<m.start+m.active?1f:mix(1,0,(f.frame-m.start-m.active)/(float)m.recovery);
            if(m.limb==1)pl=strike;else if(m.limb==2)pr=strike;else if(m.limb==3)kl=strike;else if(m.limb==4)kr=strike;else{pl=strike;pr=strike;}
            if(m.id.equals("launcher")){pr=strike;headY=.2f*strike;}
            if(m.id.startsWith("c"))hip=.72f;
            if(m.level==GameCore.LOW&&m.limb>=3){kl*=.8f;kr*=.8f;}
            lean=-.10f*Math.max(kl,kr)+.08f*Math.max(pl,pr);
        }
        V across=b.side;
        // Shadow is a floor polygon independent of height and pose.
        V[] shadow=new V[8];for(int i=0;i<8;i++){float a=(float)(i*Math.PI/4);shadow[i]=v(f.x+(float)Math.cos(a)*.46f,.014f,f.z+(float)Math.sin(a)*.36f);}
        face(0x19212C,false,shadow[7],shadow[6],shadow[5],shadow[4],shadow[3],shadow[2],shadow[1],shadow[0]);
        // Waist, jacket, layered chest plates and original helmet/head design.
        prism(b.p(0,hip-.12f,0),b.p(0,hip+.14f,0),across,.56f*p.build,.38f,1.06f,cloth);
        box(b.p(0,hip+.13f,.015f),b.side,UP,b.front,.59f*p.build,.085f,.43f,boot);
        box(b.p(0,hip+.13f,.246f),b.side,UP,b.front,.14f,.08f,.07f,trim);
        prism(b.p(0,hip+.15f,lean),b.p(0,hip+.76f,lean+.035f),across,.67f*p.build,.43f,.95f,cloth);
        if(tilt<.5f){box(b.p(0,hip+.43f,.252f+lean),b.side,UP,b.front,.22f,.39f,.04f,trim);box(b.p(0,hip+.70f,.10f+lean),b.side,UP,b.front,.28f,.08f,.32f,trim);}
        prism(b.p(0,hip+.72f,lean),b.p(0,hip+.87f,lean),across,.17f,.17f,1,skin);
        prism(b.p(0,hip+.83f+headY,lean),b.p(0,hip+1.25f+headY,lean),across,.39f,.36f,.87f,skin);
        prism(b.p(0,hip+1.15f+headY,lean-.025f),b.p(0,hip+1.30f+headY,lean-.025f),across,.42f,.39f,.72f,f.index==3?cloth:hair);
        if(tilt<.5f){box(b.p(0,hip+1.07f+headY,lean+.187f),b.side,UP,b.front,.28f,.065f,.04f,f.index==4?boot:hair);box(b.p(0,hip+1.065f+headY,lean+.213f),b.side,UP,b.front,.17f,.027f,.02f,trim);}
        if(f.index==1||f.index==5)prism(b.p(0,hip+.87f,lean-.22f),b.p(0,hip+1.15f,lean-.22f),across,.20f,.20f,.82f,hair);
        for(int i=0;i<2;i++){
            float sign=i==0?-1:1,k=i==0?kl:kr,punch=i==0?pl:pr,af=i==0?leftArm:rightArm,lf=i==0?leftLeg:rightLeg,kf=i==0?leftKnee:rightKnee;
            float shoulder=.40f,handForward=af+punch*.66f,handY=hip+.31f+punch*.31f;
            if(f.attack!=null&&f.attack.level==GameCore.HIGH)handY+=punch*.17f;
            if(f.attack!=null&&f.attack.id.equals("launcher"))handY+=punch*.45f;
            V sh=b.p(sign*shoulder,hip+.66f,lean),el=b.p(sign*(shoulder+.03f),hip+.39f+punch*.22f,lean+.12f+punch*.39f);
            V hand=b.p(sign*(shoulder-.06f),handY,lean+handForward);
            prism(el,sh,across,.24f,.23f,.92f,cloth);prism(b.p(sign*shoulder,hip+.56f,lean),b.p(sign*shoulder,hip+.76f,lean),across,.32f,.29f,.83f,trim);
            prism(hand,el,across,.19f,.19f,1.05f,skin);V glove=hand.add(hand.sub(el).unit().mul(.095f));prism(hand,glove.add(hand.sub(el).unit().mul(.095f)),across,.245f,.24f,.8f,trim);
            float kneeY=hip-.48f+k*.34f,footY=.09f+k*.76f;
            if(f.attack!=null&&f.attack.level==GameCore.LOW)footY=.09f+k*.17f;
            if(f.state==GameCore.CROUCH){footY=.08f;kneeY=.24f;}
            V h=b.p(sign*.19f,hip-.08f,0),kn=b.p(sign*.20f,kneeY,lf+k*.48f),foot=b.p(sign*.20f,footY,kf+k*.97f);
            prism(kn,h,across,.29f,.29f,.95f,cloth);prism(foot,kn,across,.24f,.24f,1.05f,boot);
            prism(kn,kn.add(v(0,.09f,0)),across,.25f,.28f,1,trim);
            V toe=b.p(sign*.20f,footY+.01f,kf+k*.97f+.13f);box(toe,b.side,UP,b.front,.25f,.16f,.38f,boot);
        }
        if(f.rage||f.attack!=null&&(f.attack.unblock||f.attack.superMove)){
            int c=f.attack!=null&&f.attack.unblock?0x8AF7FF:0xFF443A;
            for(int i=0;i<12;i++){float a=i*(float)Math.PI/6+tick*.08f,rad=.52f+.05f*(float)Math.sin(tick*.2+i);float y=.22f+((tick*.043f+i*.19f)%1.9f);
                V pos=v(f.x+(float)Math.cos(a)*rad,f.y+y,f.z+(float)Math.sin(a)*rad);prism(pos,pos.add(v(.035f,.20f,.035f)),across,.035f,.035f,.6f,c);}
        }
    }
    void burst(GameCore g,GameCore.Event e){
        if(e.target<0||!(e.kind.equals("HIT")||e.kind.equals("COUNTER")||e.kind.equals("BLOCK")))return;
        GameCore.Fighter f=g.f[e.target];int c=e.kind.equals("BLOCK")?0x63DBFF:e.label.equals("POWER CHARGE")?0xB4F4FF:0xFFD170;
        int count=e.label.equals("POWER CHARGE")?24:12;
        for(int i=0;i<count&&sparks.size()<110;i++){Spark s=new Spark();s.pos=v(f.x,.95f+f.y,f.z);s.velocity=v(rng.nextFloat()*5-2.5f,1+rng.nextFloat()*3,rng.nextFloat()*5-2.5f);s.life=14+rng.nextInt(10);s.color=c;sparks.add(s);}
    }
    void tickSparks(){Iterator<Spark> it=sparks.iterator();while(it.hasNext()){Spark s=it.next();s.pos=s.pos.add(s.velocity.mul(1/60f));s.velocity=s.velocity.add(v(0,-.16f,0));if(--s.life<=0)it.remove();}}
    void draw(Canvas c,GameCore game){
        if(!initialized||stage!=game.stage){stage=game.stage;initialized=false;sparks.clear();}
        setCamera(game);faces.clear();
        int[] top={0x101625,0x071A30,0x30213A},bottom={0x704D41,0x174C5B,0xAD6247};
        paint.setShader(new LinearGradient(0,0,0,720,rgb(top[stage]),rgb(bottom[stage]),Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,paint);paint.setShader(null);
        // Atmospheric horizon streaks and a distant luminous disk on the sunset arena.
        if(stage==2){paint.setColor(0xffD6A75F);c.drawCircle(1030,160,87,paint);}
        polyFloor(game);model(game.f[0],game.tick);model(game.f[1],game.tick);
        Collections.sort(faces,(a,b)->Float.compare(b.depth,a.depth));
        for(Face f:faces){path.reset();path.moveTo(f.xy[0],f.xy[1]);for(int i=1;i<f.count;i++)path.lineTo(f.xy[i*2],f.xy[i*2+1]);path.close();paint.setColor(f.color);paint.setStyle(Paint.Style.FILL);c.drawPath(path,paint);}
        float[] q=new float[4];paint.setStrokeWidth(3);
        for(Spark s:sparks){if(project(s.pos,q,0)&&project(s.pos.sub(s.velocity.mul(.037f)),q,2)){paint.setColor(rgb(s.color));c.drawLine(q[0],q[1],q[2],q[3],paint);paint.setColor(0xfffff4d5);c.drawCircle(q[0],q[1],2.3f,paint);}}
        // Short jagged cyan electrical paths during charge, intentionally independent of audio.
        for(GameCore.Fighter f:game.f)if(f.attack!=null&&f.attack.unblock){for(int i=0;i<3;i++){boolean previous=false;float px=0,py=0;paint.setColor(0xffA4EDFF);for(int j=0;j<7;j++){float t=game.tick*.93f+j*2.2f+i;V pos=v(f.x+(float)Math.sin(t)*.37f+(i-1)*.21f,f.y+.49f+j*.25f,f.z+(float)Math.cos(t*1.16)*.39f);if(project(pos,q,0)){if(previous)c.drawLine(px,py,q[0],q[1],paint);px=q[0];py=q[1];previous=true;}else previous=false;}}}
    }
}
