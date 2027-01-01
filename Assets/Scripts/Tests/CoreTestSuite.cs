using System;
using System.Collections.Generic;
using System.Text;
using IronRift.Core;

namespace IronRift.Tests {
    // No test package needed: shared by the Unity menu and the .NET CLI/CI.
    public static class CoreTestSuite {
        static void Assert(bool condition,string message){if(!condition)throw new Exception(message);}
        static FightSimulation New(GameMode mode=GameMode.Training,int rounds=2,int seconds=60){
            var s=new FightSimulation(Roster.Fighters[0],Roster.Fighters[0],Roster.Stages[0],mode,rounds,seconds);
            s.StartNow();s.F[0].Position=new V2(-.60f,0);s.F[1].Position=new V2(.60f,0);return s;
        }
        static FrameInput Held(Keys k){return new FrameInput(k);}
        static FrameInput Tap(Keys k,Keys held=Keys.None){return new FrameInput(held,k);}
        static void Wait(FightSimulation s,int n,Keys a=Keys.None,Keys b=Keys.None){for(int i=0;i<n;i++)s.Step(Held(a),Held(b));}
        static void Attack(FightSimulation s,Keys k,Keys defender=Keys.None,int frames=30){
            s.Step(Tap(k),Held(defender));Wait(s,frames,Keys.None,defender);
        }
        static void ForceAttack(FightSimulation s,string id,int actor=0){
            var f=s.F[actor];var o=s.F[1-actor];f.Current=f.Profile.Moves[id];f.State=FighterState.Attack;f.MoveFrame=f.Current.Startup-1;f.Connected=false;f.AttackFacing=(o.Position-f.Position).Unit;f.AttackBoost=f.Overdrive;
        }
        public static string Run(){
            var tests=new List<KeyValuePair<string,Action>>();
            Action<string,Action> test=(n,a)=>tests.Add(new KeyValuePair<string,Action>(n,a));
            test("Roster / valid frame data",()=>{
                Assert(Roster.Fighters.Length==6&&Roster.Stages.Length==3,"Roster or stages missing");
                Assert(Roster.Fighters[1].Moves["super"].Level==HitLevel.High&&Roster.Fighters[2].Moves["super"].Throw&&Roster.Fighters[3].Moves["super"].Unblockable&&Roster.Fighters[5].Moves["super"].Lift>0,"Signature supers missing");
                foreach(var p in Roster.Fighters){Assert(p.Moves.Count==28,"Expected 28 moves");Assert(p.Strings.Length==8,"Expected 8 strings");
                    foreach(var m in p.Moves.Values)Assert(m.Startup>0&&m.Active>0&&m.Recovery>0&&m.Damage>0&&m.Cancel>=m.Startup+m.Active,"Invalid frame data "+m.Id");
                    foreach(var str in p.Strings)Assert(p.Moves.ContainsKey(str),"Missing finisher "+str);}
            });
            test("Forward and back movement",()=>{var s=New();s.F[0].Position=new V2(-2,0);float x=s.F[0].Position.X;Wait(s,8,Keys.Forward);Assert(s.F[0].Position.X>x,"Forward failed");x=s.F[0].Position.X;Wait(s,8,Keys.Back);Assert(s.F[0].Position.X<x,"Back failed");});
            test("Double-tap forward dash",()=>{var s=New();s.F[0].Position=new V2(-3,0);s.Step(new FrameInput(Keys.Forward,Keys.Forward),new FrameInput());Wait(s,2);float x=s.F[0].Position.X;s.Step(new FrameInput(Keys.Forward,Keys.Forward),new FrameInput());Assert(s.F[0].DashTicks>0&&s.F[0].Position.X-x>.08f,"Dash not recognized");});
            test("Body collision & arena boundary",()=>{var s=New();Wait(s,25,Keys.Forward,Keys.Forward);Assert((s.F[0].Position-s.F[1].Position).Length>=.74f,"Bodies overlap");s.F[0].Position=new V2(-100,0);Wait(s,1);Assert(s.F[0].Position.Length<s.ArenaRadius,"Arena clamp failed");});
            test("Jump and land",()=>{var s=New();s.Step(Tap(Keys.Jump),new FrameInput());Wait(s,10);Assert(s.F[0].Y>.1f,"Jump didn't rise");Wait(s,65);Assert(s.F[0].Grounded,"Jump didn't land");});
            test("Startup / active / single hit",()=>{var s=New();s.Step(Tap(Keys.P1),new FrameInput());Wait(s,9);Assert(s.F[1].Health==100,"Startup produced damage");Wait(s,1);Assert(s.F[1].Health==94,"Active frame didn't hit");Wait(s,8);Assert(s.F[1].Health==94,"Repeated hit");Wait(s,20);Assert(s.F[0].Current==null,"Recovery failed");});
            test("Distinct four-limb move mapping",()=>{for(int i=1;i<=4;i++){var s=New();s.Step(Tap(MathX.LimbKey(i)),new FrameInput());Assert(s.F[0].Current.Limb==i,"Wrong limb "+i);}});
            test("Standing high and mid guard",()=>{foreach(var k in new[]{Keys.P1,Keys.P2}){var s=New();Attack(s,k,Keys.Guard);Assert(s.F[1].Health==100,"Guard damage");}});
            test("Crouch blocks low and ducks high",()=>{foreach(var k in new[]{Keys.P1,Keys.K1}){var s=New();Attack(s,k,Keys.Down);Assert(s.F[1].Health==100,"Crouch defense failed");}});
            test("Mid punishes crouch",()=>{var s=New();Attack(s,Keys.P2,Keys.Down);Assert(s.F[1].Health<100,"Mid failed against crouch");});
            test("Low beats standing guard",()=>{var s=New();Attack(s,Keys.K1,Keys.Guard);Assert(s.F[1].Health<100,"Standing guard blocked low");});
            test("Jump evades low",()=>{var s=New();s.Step(Tap(Keys.K1),Tap(Keys.Jump));Wait(s,20);Assert(s.F[1].Health==100,"Low hit airborne fighter");});
            test("Sidestep avoids locked linear hitbox",()=>{var s=New();s.Step(Tap(Keys.P1),new FrameInput());Wait(s,17,Keys.None,Keys.StepLeft);Assert(Math.Abs(s.F[1].Position.Z)>.4f&&s.F[1].Health==100,"Sidestep failed");});
            test("Tracking attack reaches lateral defender",()=>{var s=New();s.Step(Tap(Keys.K2),new FrameInput());Wait(s,17,Keys.None,Keys.StepLeft);Assert(s.F[1].Health<100,"Tracking attack missed lateral target");});
            test("Three-hit dial string 112",()=>{var s=New();s.Step(Tap(Keys.P1),new FrameInput());s.Step(Tap(Keys.P1),new FrameInput());s.Step(Tap(Keys.P2),new FrameInput());Wait(s,49);Assert(s.F[0].ComboHits==3&&s.F[1].Health<80,"Three-hit string failed");});
            test("Four-hit dial string 1234",()=>{var s=New();foreach(var k in new[]{Keys.P1,Keys.P2,Keys.K1,Keys.K2})s.Step(Tap(k),new FrameInput());Wait(s,64);Assert(s.F[0].ComboHits==4,"Four-hit string failed");});
            test("Directional buffer QCF launcher",()=>{var s=New();s.Step(Held(Keys.Down),new FrameInput());s.Step(Held(Keys.Down|Keys.Forward),new FrameInput());s.Step(Tap(Keys.P2,Keys.Forward),new FrameInput());Assert(s.F[0].Current.Id=="launcher","QCF failed");Wait(s,18);Assert(s.F[1].Launched&&s.F[1].Y>0,"Launch didn't lift opponent");});
            test("Airborne juggle scaling",()=>{var s=New();s.F[1].Y=.4f;s.F[1].Launched=true;s.F[1].JuggleHits=3;ForceAttack(s,"2");Wait(s,1);Assert(s.F[1].Health>91&&s.F[1].Health<100&&s.F[1].JuggleHits==4,"Juggle scaling failed");});
            test("Unblockable charge with staggered punch chord",()=>{var s=New();s.Step(Held(Keys.Back),Held(Keys.Guard));s.Step(Tap(Keys.P1,Keys.Forward),Held(Keys.Guard));s.Step(Tap(Keys.P2,Keys.Forward),Held(Keys.Guard));Assert(s.F[0].Current.Id=="charge","Charge command failed");Wait(s,42,Keys.None,Keys.Guard);Assert(s.F[1].Health==100,"Charge startup was not long enough");Wait(s,2,Keys.None,Keys.Guard);Assert(s.F[1].Health==73,"Unblockable failed");});
            test("Counter bonus",()=>{var s=New();s.Step(Tap(Keys.P1),Tap(Keys.K2));Wait(s,10);Assert(s.F[1].Health==93,"Counter hit bonus not applied");});
            test("Energy gained on both sides",()=>{var s=New();Attack(s,Keys.P2);Assert(s.F[0].Energy>0&&s.F[1].Energy>0,"Energy gain failed");});
            test("Energy reaches overdrive on hit",()=>{var s=New();s.SetEnergy(0,99);s.SetEnergy(1,99);Attack(s,Keys.P1);Assert(s.F[0].Overdrive&&s.F[1].Overdrive&&s.F[0].Energy==100&&s.F[1].Energy==100,"Overdrive activation failed");});
            test("Overdrive damage bonus rounds 6 × 1.25 to 8",()=>{var s=New();s.SetEnergy(0,100);Attack(s,Keys.P1);Assert(s.F[1].Health==92,"Rage damage failed");});
            test("Super locked, then unlocked and consumes energy",()=>{var s=New();s.Step(Tap(Keys.Super),new FrameInput());Assert(s.F[0].Current==null,"Super unlocked early");s.SetEnergy(0,100);s.Step(Tap(Keys.Super),new FrameInput());Assert(s.F[0].Current.Id=="super"&&s.F[0].Energy==0&&!s.F[0].Overdrive,"Super spend failed");Wait(s,25);Assert(s.F[1].Health==60&&s.F[0].Energy==0,"Super damage or recharge failed");});
            test("Throw beats standing guard, escape works",()=>{var s=New();s.F[0].Position=new V2(-.45f,0);s.F[1].Position=new V2(.45f,0);Attack(s,Keys.Throw,Keys.Guard,14);Assert(s.F[1].Health==84,"Throw failed");s=New();s.F[0].Position=new V2(-.45f,0);s.F[1].Position=new V2(.45f,0);ForceAttack(s,"throw");s.Step(new FrameInput(),Tap(Keys.Throw));Assert(s.F[1].Health==100,"Throw escape failed");});
            test("Knockdown and get-up",()=>{var s=New();ForceAttack(s,"344");Wait(s,1);Assert(s.F[1].State==FighterState.Knockdown,"No knockdown");Wait(s,56);Assert(s.F[1].State!=FighterState.Knockdown&&s.F[1].State!=FighterState.Recover,"Get-up failed");});
            test("Wall splat",()=>{var s=New();s.F[0].Position=new V2(5.0f,0);s.F[1].Position=new V2(6.5f,0);ForceAttack(s,"112");Wait(s,1);Assert(s.F[1].WallStun>0&&s.F[1].Position.Length<s.ArenaRadius,"Wall reaction failed");});
            test("Simultaneous trade",()=>{var s=New();ForceAttack(s,"1",0);ForceAttack(s,"1",1);Wait(s,1);Assert(s.F[0].Health==94&&s.F[1].Health==94,"Trade not simultaneous");});
            test("Best-of-three KO and match result",()=>{var s=New(GameMode.Arcade);for(int n=0;n<2;n++){s.F[0].Position=new V2(-.6f,0);s.F[1].Position=new V2(.6f,0);s.F[1].Health=6;Attack(s,Keys.P1,Keys.None,10);Assert(s.Phase==RoundPhase.RoundEnd&&s.Wins[0]==n+1,"KO round score");Wait(s,150);if(n==0)Wait(s,100);}Assert(s.Phase==RoundPhase.MatchEnd&&s.Winner==0,"Match result failed");});
            test("Timeout and draw",()=>{var s=New(GameMode.Arcade,1,1);s.F[1].Health=70;Wait(s,60);Assert(s.LastRoundWinner==0&&s.Wins[0]==1,"Timeout scoring");s=New(GameMode.Arcade,1,1);Wait(s,60);Assert(s.LastRoundWinner==-1&&s.Wins[0]==0&&s.Wins[1]==0,"Tie scoring");});
            test("Training restores depleted HP and freezes clock",()=>{var s=New();s.F[1].Health=6;Attack(s,Keys.P1);Assert(s.F[1].Health==100&&s.Remaining==3600&&s.Phase==RoundPhase.Fighting,"Training rules failed");});
            test("All five AI levels fight and stay within bounds",()=>{for(int n=0;n<5;n++){var s=New(GameMode.Training);var ai=new ComputerOpponent(n,100+n);var other=new ComputerOpponent(2,200+n);bool dealt=false;for(int i=0;i<1200;i++){s.Step(other.Choose(s,0),ai.Choose(s,1));if(s.F[0].Health<100||s.F[1].Health<100)dealt=true;Assert(s.F[0].Position.Length<=s.ArenaRadius&&s.F[1].Position.Length<=s.ArenaRadius,"AI left arena");}Assert(dealt,"AI never landed a hit at level "+n);}});
            var output=new StringBuilder();int passed=0;var failures=new List<string>();
            foreach(var t in tests){try{t.Value();passed++;output.AppendLine("PASS  "+t.Key);}catch(Exception e){output.AppendLine("FAIL  "+t.Key+": "+e.Message);failures.Add(t.Key);}}
            output.AppendLine(passed+"/"+tests.Count+" tests passed.");
            if(failures.Count>0)throw new Exception(output.ToString());
            return output.ToString();
        }
    }
}
