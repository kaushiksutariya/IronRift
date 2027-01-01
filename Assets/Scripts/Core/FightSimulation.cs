using System;
using System.Collections.Generic;

namespace IronRift.Core {
    public enum CombatEventKind { Swing,Hit,Block,Whiff,Launch,Knockdown,Counter,Wall,Overdrive,Super,ThrowEscape,KO,RoundStart,RoundEnd }
    public struct CombatEvent {
        public CombatEventKind Kind;public int Actor,Target,Value;public string Label;
        public CombatEvent(CombatEventKind k,int a,int t,int v,string label){Kind=k;Actor=a;Target=t;Value=v;Label=label;}
    }
    public sealed class Fighter {
        public readonly FighterProfile Profile;
        public readonly InputBuffer Buffer=new InputBuffer();
        public V2 Position,Facing=new V2(1,0),AttackFacing;
        public float Y,VerticalVelocity,Energy;
        public int Health=100,StateTicks,MoveFrame,DashTicks,ComboHits,ComboDamage,ComboTimeout,JuggleHits,Hitstun,WallStun;
        public bool Overdrive,AttackBoost,Connected,HitGround,Launched,KnockOnLand;
        public FighterState State=FighterState.Idle;
        public Move Current;
        public string Chain="";
        public FrameInput Input;
        public Fighter(FighterProfile profile,V2 pos){Profile=profile;Position=pos;}
        public bool Grounded{get{return Y<=.001f&&!Launched;}}
        public bool Disabled{get{return State==FighterState.Hitstun||State==FighterState.Blockstun||State==FighterState.Knockdown||State==FighterState.Recover;}}
    }
    public sealed class FightSimulation {
        public const int TickRate=60;
        public readonly Fighter[] F;
        public readonly List<CombatEvent> Events=new List<CombatEvent>();
        public readonly StageProfile Stage;
        public readonly GameMode Mode;
        public readonly int RoundTarget,RoundSeconds;
        public readonly int[] Wins=new int[2];
        public RoundPhase Phase=RoundPhase.Intro;
        public int Tick,Remaining,PhaseTicks=100,Round=1,Winner=-1,LastRoundWinner=-1;
        public float ArenaRadius{get{return Stage.Radius;}}
        public FightSimulation(FighterProfile a,FighterProfile b,StageProfile stage,GameMode mode=GameMode.Arcade,int roundTarget=2,int roundSeconds=60){
            Stage=stage;Mode=mode;RoundTarget=roundTarget;RoundSeconds=roundSeconds;
            F=new[]{new Fighter(a,new V2(-1.25f,0)),new Fighter(b,new V2(1.25f,0))};
            ResetRound();
        }
        public void ResetRound(){
            for(int i=0;i<2;i++){
                Fighter f=F[i]; f.Position=new V2(i==0?-1.3f:1.3f,0);f.Facing=new V2(i==0?1:-1,0);f.AttackFacing=f.Facing;
                f.Health=100;f.Energy=0;f.Y=f.VerticalVelocity=0;f.Overdrive=f.AttackBoost=f.Connected=f.HitGround=f.Launched=f.KnockOnLand=false;
                f.State=FighterState.Idle;f.StateTicks=f.MoveFrame=f.DashTicks=f.ComboHits=f.ComboDamage=f.ComboTimeout=f.JuggleHits=f.Hitstun=f.WallStun=0;
                f.Current=null;f.Chain="";f.Input=new FrameInput();f.Buffer.Clear();
            }
            Remaining=RoundSeconds*TickRate;Phase=RoundPhase.Intro;PhaseTicks=100;LastRoundWinner=-1;
        }
        public void StartNow(){Phase=RoundPhase.Fighting;PhaseTicks=0;}
        void Emit(CombatEventKind k,int a,int t,int val=0,string label=""){Events.Add(new CombatEvent(k,a,t,val,label));}
        public void Step(FrameInput a,FrameInput b){
            Events.Clear();Tick++;
            if(Phase!=RoundPhase.Fighting){
                if(Phase==RoundPhase.MatchEnd)return;
                if(--PhaseTicks<=0){
                    if(Phase==RoundPhase.Intro){Phase=RoundPhase.Fighting;Emit(CombatEventKind.RoundStart,-1,-1);}
                    else if(Wins[0]>=RoundTarget||Wins[1]>=RoundTarget){Winner=Wins[0]>Wins[1]?0:1;Phase=RoundPhase.MatchEnd;}
                    else {Round++;ResetRound();}
                }
                return;
            }
            F[0].Input=a;F[1].Input=b;
            for(int i=0;i<2;i++){F[i].Buffer.Record(F[i].Input,Tick);if(F[i].Current==null)F[i].Facing=(F[1-i].Position-F[i].Position).Unit;}
            for(int i=0;i<2;i++)UpdateFighter(i);
            Separate();
            // Resolve both candidate hits before mutating either fighter so simultaneous trades work.
            HitResult h0=Evaluate(0),h1=Evaluate(1);
            if(h0.Valid)Apply(h0);if(h1.Valid)Apply(h1);
            if(Mode==GameMode.Training){
                if(F[0].Health<=0)F[0].Health=100;
                if(F[1].Health<=0)F[1].Health=100;
                return;
            }
            Remaining=Math.Max(0,Remaining-1);
            if(F[0].Health<=0||F[1].Health<=0||Remaining==0){
                LastRoundWinner=F[0].Health==F[1].Health?-1:F[0].Health>F[1].Health?0:1;
                if(LastRoundWinner>=0)Wins[LastRoundWinner]++;
                Phase=RoundPhase.RoundEnd;PhaseTicks=150;
                Emit(Remaining==0?CombatEventKind.RoundEnd:CombatEventKind.KO,LastRoundWinner,LastRoundWinner<0?-1:1-LastRoundWinner);
            }
        }
        void UpdateFighter(int i){
            Fighter f=F[i];Fighter o=F[1-i];
            if(f.ComboTimeout>0&&--f.ComboTimeout==0){f.ComboHits=0;f.ComboDamage=0;}
            if(f.DashTicks>0)f.DashTicks--;
            if(f.WallStun>0)f.WallStun--;
            if(f.Y>0||f.VerticalVelocity>0||f.Launched){
                f.VerticalVelocity-=.26f;f.Y+=f.VerticalVelocity/60f;
                if(f.Y<=0){f.Y=0;f.VerticalVelocity=0;bool fell=f.Launched||f.KnockOnLand;f.Launched=false;f.KnockOnLand=false;f.JuggleHits=0;
                    if(fell){f.Current=null;f.Chain="";f.Hitstun=0;f.State=FighterState.Knockdown;f.StateTicks=35;Emit(CombatEventKind.Knockdown,1-i,i);}
                    else if(f.Current==null&&f.State==FighterState.Airborne)f.State=FighterState.Idle;
                }
            }
            if(f.State==FighterState.Knockdown){
                if(--f.StateTicks<=0||f.StateTicks<13&&f.Input.Tap(Keys.Jump)){f.State=FighterState.Recover;f.StateTicks=14;
                    if(f.Input.Has(Keys.StepLeft))f.Position+=f.Facing.Side*.65f;if(f.Input.Has(Keys.StepRight))f.Position-=f.Facing.Side*.65f;}
                return;
            }
            if(f.State==FighterState.Recover){if(--f.StateTicks<=0)f.State=FighterState.Idle;return;}
            if(f.Hitstun>0){
                if(--f.Hitstun==0){f.State=f.Grounded?FighterState.Idle:FighterState.Airborne;}
                return;
            }
            if(f.Current!=null){
                f.MoveFrame++;
                if(f.Current.Id=="charge"&&f.MoveFrame>=f.Current.Startup-4&&f.MoveFrame<f.Current.Startup)f.Position+=f.AttackFacing*.035f;
                if(f.MoveFrame>=f.Current.Cancel&&TryContinue(i))return;
                if(f.MoveFrame>=f.Current.Total){if(!f.Connected)Emit(CombatEventKind.Whiff,i,1-i,0,f.Current.Name);f.Current=null;f.Chain="";f.State=f.Grounded?FighterState.Idle:FighterState.Airborne;}
                else return;
            }
            FrameInput input=f.Input;
            bool crouch=input.Has(Keys.Down)&&f.Grounded;
            if(f.Launched){f.State=FighterState.Airborne;return;}
            if(f.Buffer.Dash&&f.Grounded&&!crouch)f.DashTicks=13;
            if(input.Tap(Keys.Jump)&&f.Grounded&&!crouch){f.VerticalVelocity=5.4f;f.Y=.015f;f.State=FighterState.Airborne;}
            // Commands have priority over ordinary strikes.
            if(f.Grounded&&f.Buffer.Special!=null){string special=f.Buffer.Special;f.Buffer.ConsumeButtons();Begin(i,special,"");return;}
            Keys k;
            if(f.Grounded&&f.Buffer.MotionMatches(Motion.BackForward,Tick)&&f.Buffer.WaitingForPunchPair(Tick)&&f.Buffer.Peek(out k)&&(k==Keys.P1||k==Keys.P2))return;
            if(f.Buffer.Pop(out k)){
                if(k==Keys.Super){if(f.Overdrive&&f.Grounded){Begin(i,"super","");return;}}
                else if(k==Keys.Throw){if(f.Grounded){Begin(i,"throw","");return;}}
                else {
                    int limb=MathX.Limb(k);
                    if(limb>0){string n=limb.ToString();string id=!f.Grounded?"j"+n:crouch?"c"+n:f.DashTicks>0?"d"+n:n;
                        Begin(i,id,id==n?n:"");return;}
                }
            }
            float move=0,side=0;
            if(input.Has(Keys.Forward))move+=1;if(input.Has(Keys.Back))move-=1;
            if(input.Has(Keys.StepLeft))side+=1;if(input.Has(Keys.StepRight))side-=1;
            if(crouch){f.State=FighterState.Crouch;return;}
            if(!f.Grounded){f.State=FighterState.Airborne;f.Position+=f.Facing*move*.025f;return;}
            if(f.DashTicks>0&&!input.Has(Keys.Back))move=2.25f;
            float speed=.050f*f.Profile.Speed;
            if(input.Has(Keys.Guard)){move*=.3f;side*=.45f;}
            f.Position+=f.Facing*(move*speed)+f.Facing.Side*(side*speed*1.35f);
            f.State=input.Has(Keys.Guard)||input.Has(Keys.Back)?FighterState.Guard:(move!=0||side!=0)?FighterState.Move:FighterState.Idle;
        }
        bool TryContinue(int i){
            Fighter f=F[i]; if(f.Chain.Length==0||f.Chain.Length>=4||f.Buffer.Special!=null)return false;
            Keys k;if(!f.Buffer.Peek(out k))return false;
            int limb=MathX.Limb(k);
            if(limb==0)return false;
            string next=f.Chain+limb;bool prefix=false,complete=false;
            foreach(string combo in f.Profile.Strings){if(combo.StartsWith(next,StringComparison.Ordinal)){prefix=true;if(combo==next)complete=true;}}
            if(!prefix)return false;
            f.Buffer.Pop(out k);
            Begin(i,complete?next:limb.ToString(),next);return true;
        }
        void Begin(int i,string id,string chain){
            Fighter f=F[i]; f.Current=f.Profile.Moves[id];f.MoveFrame=0;f.State=FighterState.Attack;f.Connected=false;f.AttackFacing=(F[1-i].Position-f.Position).Unit;f.Facing=f.AttackFacing;f.Chain=chain;f.DashTicks=0;
            f.AttackBoost=f.Overdrive;
            if(f.Current.Super){f.Energy=0;f.Overdrive=false;Emit(CombatEventKind.Super,i,1-i,0,f.Current.Name);}
            Emit(CombatEventKind.Swing,i,1-i,0,f.Current.Name);
        }
        struct HitResult {
            public bool Valid,Blocked,Escaped,Counter,Air;public int A,B,Damage;public Move M; public V2 Dir;
        }
        HitResult Evaluate(int i){
            Fighter a=F[i],b=F[1-i]; Move m=a.Current;
            if(m==null||a.Connected||a.MoveFrame<m.Startup||a.MoveFrame>=m.Startup+m.Active)return new HitResult();
            if(b.State==FighterState.Knockdown||b.State==FighterState.Recover)return new HitResult();
            V2 delta=b.Position-a.Position;V2 dir=m.Tracking?delta.Unit:a.AttackFacing;
            float forward=V2.Dot(delta,dir),side=Math.Abs(V2.Dot(delta,dir.Side));
            if(forward<0||forward>m.Range*a.Profile.Reach||side>m.Width)return new HitResult();
            if(b.Y>a.Y+1.30f||b.Y+1.45f<a.Y)return new HitResult();
            bool air=!b.Grounded;
            bool crouch=b.State==FighterState.Crouch||(b.Current==null&&(!b.Disabled||b.State==FighterState.Blockstun)&&b.Input.Has(Keys.Down)&&!air);
            bool guard=b.State==FighterState.Guard||b.State==FighterState.Blockstun||(b.Current==null&&!b.Disabled&&(b.Input.Has(Keys.Back)||b.Input.Has(Keys.Guard)));
            if(m.Level==HitLevel.High&&crouch)return new HitResult();
            if(m.Level==HitLevel.Low&&air&&b.Y>.25f)return new HitResult();
            if(m.Throw&&(crouch||air))return new HitResult();
            bool escaped=m.Throw&&(b.Input.Tap(Keys.Throw)||b.Input.Tap(Keys.P1)&&b.Input.Tap(Keys.P2));
            bool blocked=!m.Unblockable&&!m.Throw&&!air&&(m.Level==HitLevel.Low?crouch:!crouch&&guard);
            bool counter=!blocked&&b.Current!=null&&b.MoveFrame<b.Current.Startup;
            float scale=air&&b.Launched?Math.Max(.28f,1f-b.JuggleHits*.16f):1f;
            int damage=Math.Max(1,(int)Math.Round(m.Damage*a.Profile.DamageScale*(a.AttackBoost?1.25f:1f)*(counter?1.15f:1f)*scale,MidpointRounding.AwayFromZero));
            if(blocked||escaped)damage=0;
            a.Connected=true;
            return new HitResult{Valid=true,A=i,B=1-i,M=m,Blocked=blocked,Escaped=escaped,Counter=counter,Air=air,Damage=damage,Dir=dir};
        }
        void Energy(int i,float amount){
            Fighter f=F[i];if(f.Overdrive)return;
            f.Energy=MathX.Clamp(f.Energy+amount,0,100);
            if(f.Energy>=100){f.Overdrive=true;Emit(CombatEventKind.Overdrive,i,1-i);}
        }
        public void SetEnergy(int i,float value){F[i].Energy=MathX.Clamp(value,0,100);F[i].Overdrive=F[i].Energy>=100;}
        void Apply(HitResult h){
            Fighter a=F[h.A],b=F[h.B];Move m=h.M;
            if(h.Escaped){a.Current=null;a.Chain="";a.Hitstun=15;a.State=FighterState.Hitstun;Emit(CombatEventKind.ThrowEscape,h.B,h.A);return;}
            if(h.Blocked){
                b.Current=null;b.Chain="";b.Hitstun=m.Blockstun;b.State=FighterState.Blockstun;b.Position+=h.Dir*(m.Push*.5f);
                if(!m.Super)Energy(h.A,3);Energy(h.B,5);Emit(CombatEventKind.Block,h.A,h.B,0,m.Name);return;
            }
            b.Health=Math.Max(0,b.Health-h.Damage);
            if(!m.Super)Energy(h.A,h.Damage*1.3f);Energy(h.B,h.Damage*1.65f);
            if(a.ComboTimeout<=0){a.ComboHits=0;a.ComboDamage=0;}
            a.ComboHits++;a.ComboDamage+=h.Damage;a.ComboTimeout=75;
            b.Current=null;b.Chain="";b.Buffer.ConsumeButtons();
            b.Position+=h.Dir*m.Push;
            b.Hitstun=m.Hitstun;b.State=FighterState.Hitstun;
            if(m.Lift>0||h.Air){
                b.Launched=true;b.KnockOnLand=true;b.Y=Math.Max(.04f,b.Y);
                b.JuggleHits=h.Air?b.JuggleHits+1:0;
                if(b.JuggleHits<5)b.VerticalVelocity=Math.Max(b.VerticalVelocity,m.Lift>0?m.Lift:2.2f-b.JuggleHits*.22f);
                else b.VerticalVelocity=Math.Min(b.VerticalVelocity,-2f);
                Emit(CombatEventKind.Launch,h.A,h.B,h.Damage,m.Name);
            }else if(m.Knockdown){b.Hitstun=0;b.State=FighterState.Knockdown;b.StateTicks=41;Emit(CombatEventKind.Knockdown,h.A,h.B,h.Damage,m.Name);}
            if(b.Position.Length>ArenaRadius-.45f&&m.Wall&&b.WallStun==0&&!b.Launched){
                b.Position=b.Position.Unit*(ArenaRadius-.45f);b.State=FighterState.Hitstun;b.Hitstun=35;b.WallStun=80;Emit(CombatEventKind.Wall,h.A,h.B);
            }
            Emit(h.Counter?CombatEventKind.Counter:CombatEventKind.Hit,h.A,h.B,h.Damage,m.Name);
            Clamp(b);
        }
        void Clamp(Fighter f){float limit=ArenaRadius-.42f;if(f.Position.Length>limit)f.Position=f.Position.Unit*limit;}
        void Separate(){
            Fighter a=F[0],b=F[1];V2 d=b.Position-a.Position;float l=d.Length;
            if(l<.76f&&Math.Abs(a.Y-b.Y)<1.1f){V2 x=d.Unit*((.76f-l)*.5f);a.Position-=x;b.Position+=x;}
            Clamp(a);Clamp(b);
        }
    }
}
