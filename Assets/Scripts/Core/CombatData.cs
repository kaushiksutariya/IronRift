using System;
using System.Collections.Generic;

namespace IronRift.Core {
    public enum HitLevel { High, Mid, Low, Throw }
    public enum Motion { None, QCF, BackForward }
    public enum FighterState { Idle, Move, Crouch, Guard, Attack, Airborne, Hitstun, Blockstun, Knockdown, Recover }
    public enum GameMode { Arcade, Story, Survival, Training, LocalVersus }
    public enum RoundPhase { Intro, Fighting, RoundEnd, MatchEnd }
    [Flags] public enum Keys { None=0, Forward=1, Back=2, Down=4, Jump=8, StepLeft=16, StepRight=32, Guard=64, P1=128, P2=256, K1=512, K2=1024, Super=2048, Throw=4096 }
    public struct V2 {
        public float X,Z;
        public V2(float x,float z){X=x;Z=z;}
        public float Length { get { return (float)Math.Sqrt(X*X+Z*Z); } }
        public V2 Unit { get { float l=Length; return l>.0001f?this*(1/l):new V2(1,0); } }
        public V2 Side { get { return new V2(-Z,X); } }
        public static V2 operator +(V2 a,V2 b){return new V2(a.X+b.X,a.Z+b.Z);}
        public static V2 operator -(V2 a,V2 b){return new V2(a.X-b.X,a.Z-b.Z);}
        public static V2 operator *(V2 a,float k){return new V2(a.X*k,a.Z*k);}
        public static float Dot(V2 a,V2 b){return a.X*b.X+a.Z*b.Z;}
    }
    public struct FrameInput {
        public Keys Held, Pressed;
        public FrameInput(Keys held,Keys pressed=Keys.None){Held=held;Pressed=pressed;}
        public bool Has(Keys k){return (Held&k)==k;}
        public bool Tap(Keys k){return (Pressed&k)==k;}
    }
    public sealed class Move {
        public readonly string Id,Name; public readonly int Limb, Startup,Active,Recovery,Damage,Hitstun,Blockstun,Cancel;
        public readonly HitLevel Level;
        public readonly float Range,Width,Push,Lift;
        public readonly bool Unblockable,Knockdown,Tracking,Super,Throw,Wall;
        public int Total {get{return Startup+Active+Recovery;}}
        public Move(string id,string name,int limb,HitLevel level,int startup,int active,int recovery,int damage,int stun,int block,float range,float width,float push=0.18f,float lift=0,bool knock=false,bool unblock=false,bool track=false,bool super=false,bool grab=false,bool wall=false,int cancel=0){
            Id=id;Name=name;Limb=limb;Level=level;Startup=startup;Active=active;Recovery=recovery;Damage=damage;Hitstun=stun;Blockstun=block;Range=range;Width=width;Push=push;Lift=lift;Knockdown=knock;Unblockable=unblock;Tracking=track;Super=super;Throw=grab;Wall=wall;Cancel=cancel==0?startup+active:cancel;
        }
    }
    public sealed class FighterProfile {
        public readonly string Id,Name,Style,Story,SuperName;
        public readonly int Primary,Secondary,Skin;
        public readonly float Speed,DamageScale,Reach,Height,Build;
        public readonly Dictionary<string,Move> Moves;
        public readonly string[] Strings={"112","344","1234","214","311","442","2314","412"};
        public FighterProfile(string id,string name,string style,string story,string super,int color,int accent,int skin,float speed,float damage,float reach,float height,float build){
            Id=id;Name=name;Style=style;Story=story;SuperName=super;Primary=color;Secondary=accent;Skin=skin;Speed=speed;DamageScale=damage;Reach=reach;Height=height;Build=build;Moves=MoveCatalog.Create(super,id);
        }
    }
    public sealed class StageProfile {
        public readonly string Name; public readonly float Radius; public readonly int Floor,Accent,Sky;
        public StageProfile(string name,float radius,int floor,int accent,int sky){Name=name;Radius=radius;Floor=floor;Accent=accent;Sky=sky;}
    }
    public static class Roster {
        public static readonly FighterProfile[] Fighters={
            new FighterProfile("kestrel","KESTREL","Kickboxing","A former rescue pilot enters the Rift to clear a debt.","Skybreak",0x205979,0xFFCB68,0xB57D50,1.05f,1f,1f,1.04f,1f),
            new FighterProfile("sable","SABLE","Close-quarters","A courier fights for the freedom of the lower city.","Nightfall",0x503B83,0x3DE7CD,0xA96A4A,1.18f,.91f,.96f,.95f,.86f),
            new FighterProfile("atlas","ATLAS","Power grappler","An industrial worker protects the last free district.","Faultline",0x9B3829,0xE4A455,0x82503B,.87f,1.14f,1.08f,1.12f,1.18f),
            new FighterProfile("volt","VOLT","Street martial arts","A mechanic searches for the source of the arena's power.","Arc Surge",0x344D35,0xD6FA38,0xC89578,1.12f,.97f,1f,1f,.93f),
            new FighterProfile("onyx","ONYX","Precision strikes","A wanderer tests the limits of discipline.","Iron Eclipse",0x292B39,0xEA6C51,0xC69A6F,1f,1.04f,1.04f,1.06f,1f),
            new FighterProfile("iris","IRIS","Acrobatic kicks","A rooftop athlete seeks a place among the champions.","Prism Crash",0xA02E5C,0x6CE6FF,0xD0A77D,1.15f,.93f,1.1f,.96f,.88f)
        };
        public static readonly StageProfile[] Stages={
            new StageProfile("FOUNDRY 09",7f,0x303643,0xFF9A48,0x111625),
            new StageProfile("NEON TRANSIT",7.8f,0x253C45,0x2CD5DA,0x102A3B),
            new StageProfile("EMBER COURT",6.5f,0x665346,0xFFD07A,0x3D263F)
        };
    }
    public static class MoveCatalog {
        static void Add(Dictionary<string,Move> d,Move m){d.Add(m.Id,m);}
        public static Dictionary<string,Move> Create(string super,string profile){
            var d=new Dictionary<string,Move>();
            // Frame values: startup, active, recovery. Units: 60 Hz frames.
            Add(d,new Move("1","Lead jab",1,HitLevel.High,10,3,13,6,15,8,1.55f,.43f));
            Add(d,new Move("2","Cross",2,HitLevel.Mid,13,3,17,9,19,10,1.7f,.45f));
            Add(d,new Move("3","Shin kick",3,HitLevel.Low,15,4,19,8,18,10,1.78f,.50f));
            Add(d,new Move("4","Round kick",4,HitLevel.High,17,4,22,12,23,13,1.95f,.83f,track:true));
            for(int i=1;i<=4;i++){
                Add(d,new Move("c"+i,i<3?"Rising fist":"Sweep",i,i<3?HitLevel.Mid:HitLevel.Low,12+i,3,18+i,7+i,20,12,1.55f+i*.1f,.52f,knock:i==4));
                Add(d,new Move("j"+i,i<3?"Air strike":"Flying kick",i,HitLevel.Mid,8+i,5,15+i,8+i,20,11,1.65f+i*.1f,.6f));
                Add(d,new Move("d"+i,i<3?"Dash strike":"Rush kick",i,HitLevel.Mid,12+i,4,18+i,9+i,23,12,1.9f+i*.11f,.48f,wall:i==4));
            }
            Add(d,new Move("112","Hammer end",2,HitLevel.Mid,12,4,21,13,25,13,1.9f,.53f,wall:true));
            Add(d,new Move("344","Crescent end",4,HitLevel.Mid,15,4,25,14,27,13,2.1f,.85f,knock:true,track:true));
            Add(d,new Move("1234","Rift finish",4,HitLevel.Mid,17,4,25,15,27,13,2.15f,.63f,knock:true,wall:true));
            Add(d,new Move("214","Pivot finisher",4,HitLevel.Low,15,4,23,11,24,13,1.95f,.7f,knock:true));
            Add(d,new Move("311","Body hook",1,HitLevel.Mid,12,3,20,11,24,12,1.7f,.53f));
            Add(d,new Move("442","Vault fist",2,HitLevel.Mid,14,4,22,13,26,13,1.85f,.55f,lift:3.5f));
            Add(d,new Move("2314","Breakline",4,HitLevel.Mid,19,4,26,15,27,14,2.1f,.62f,knock:true));
            Add(d,new Move("412","Hook finish",2,HitLevel.Mid,11,3,16,10,19,11,1.8f,.62f));
            Add(d,new Move("launcher","Heavy launcher",2,HitLevel.Mid,18,4,27,15,30,15,1.85f,.44f,lift:6.8f));
            Add(d,new Move("charge","Unblockable power charge",0,HitLevel.Mid,43,5,37,27,40,0,2.15f,.48f,push:.95f,knock:true,unblock:true,wall:true));
            Add(d,new Move("throw","Clinch",0,HitLevel.Throw,12,2,25,16,35,0,1.08f,.65f,push:.7f,knock:true,grab:true));
            // The shared four-limb system is extended with distinct signature supers.
            Move signature;
            switch(profile){
                case "sable": signature=new Move("super",super,1,HitLevel.High,17,5,28,29,36,15,2.25f,.70f,push:.85f,knock:true,track:true,super:true);break;
                case "atlas": signature=new Move("super",super,0,HitLevel.Throw,29,5,40,35,45,0,1.30f,.70f,push:1.3f,knock:true,super:true,grab:true,wall:true);break;
                case "volt": signature=new Move("super",super,0,HitLevel.Mid,36,6,39,29,40,0,2.50f,.50f,push:1.0f,knock:true,unblock:true,super:true,wall:true);break;
                case "onyx": signature=new Move("super",super,2,HitLevel.Mid,21,4,31,32,43,18,2.95f,.43f,push:1.4f,knock:true,super:true,wall:true);break;
                case "iris": signature=new Move("super",super,4,HitLevel.Mid,22,5,33,30,40,18,2.55f,.90f,push:.60f,lift:5.5f,track:true,super:true);break;
                default: signature=new Move("super",super,0,HitLevel.Mid,24,6,35,32,45,20,2.75f,.98f,push:1.2f,knock:true,track:true,super:true,wall:true);break;
            }
            Add(d,signature);
            return d;
        }
    }
    public static class MathX {
        public static float Clamp(float v,float lo,float hi){return Math.Max(lo,Math.Min(hi,v));}
        public static float MoveToward(float a,float b,float s){return a<b?Math.Min(a+s,b):Math.Max(a-s,b);}
        public static int Limb(Keys k){if((k&Keys.P1)!=0)return 1;if((k&Keys.P2)!=0)return 2;if((k&Keys.K1)!=0)return 3;if((k&Keys.K2)!=0)return 4;return 0;}
        public static Keys LimbKey(int n){return n==1?Keys.P1:n==2?Keys.P2:n==3?Keys.K1:Keys.K2;}
    }
}
