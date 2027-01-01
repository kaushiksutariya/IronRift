using System;

namespace IronRift.Core {
    public sealed class ComputerOpponent {
        readonly Random rng;
        readonly int skill;
        int hold, cooldown, followAt, sequenceIndex;
        Keys direction;
        string sequence="";
        public ComputerOpponent(int difficulty,int seed){skill=Math.Max(0,Math.Min(4,difficulty));rng=new Random(seed);}
        public FrameInput Choose(FightSimulation sim,int i){
            Fighter a=sim.F[i],b=sim.F[1-i];
            if(sim.Phase!=RoundPhase.Fighting)return new FrameInput();
            if(a.Disabled||a.Launched){sequence="";return new FrameInput(Keys.None,a.State==FighterState.Knockdown&&skill>1?Keys.Jump:Keys.None);}
            if(a.Current!=null){
                if(sequenceIndex<sequence.Length&&sim.Tick>=followAt){
                    Keys k=MathX.LimbKey(sequence[sequenceIndex++]-'0');followAt=sim.Tick+8;return new FrameInput(Keys.None,k);
                }
                return new FrameInput();
            }
            if(cooldown>0)cooldown--;
            float dist=(b.Position-a.Position).Length;
            if(b.Current!=null&&b.MoveFrame<b.Current.Startup&&dist<b.Current.Range+.2f&&rng.NextDouble()<.015+.035*skill){
                hold=8+skill*2;
                direction=b.Current.Unblockable?(rng.Next(2)==0?Keys.StepLeft:Keys.StepRight):b.Current.Level==HitLevel.Low?Keys.Down:b.Current.Level==HitLevel.High&&skill>=3?Keys.Down:Keys.Guard;
                return new FrameInput(direction);
            }
            if(hold>0){hold--;return new FrameInput(direction);}
            sequence="";sequenceIndex=0;
            if(dist>1.62f*a.Profile.Reach){direction=Keys.Forward;hold=5+rng.Next(8);return new FrameInput(direction);}
            if(cooldown>0)return new FrameInput(rng.NextDouble()<.15+.12*skill?Keys.Guard:Keys.None);
            cooldown=25-skill*4+rng.Next(5,16);
            if(a.Overdrive&&rng.NextDouble()<.3+skill*.08)return new FrameInput(Keys.None,Keys.Super);
            if(skill>=2&&dist<1.03f&&b.State==FighterState.Guard&&rng.NextDouble()<.35)return new FrameInput(Keys.None,Keys.Throw);
            if(rng.NextDouble()<.20+.12*skill){
                sequence=a.Profile.Strings[rng.Next(a.Profile.Strings.Length)];sequenceIndex=1;followAt=sim.Tick+6;
                return new FrameInput(Keys.None,MathX.LimbKey(sequence[0]-'0'));
            }
            if(rng.NextDouble()<.15){hold=10;direction=rng.Next(2)==0?Keys.StepLeft:Keys.StepRight;return new FrameInput(direction);}
            return new FrameInput(Keys.None,MathX.LimbKey(rng.Next(1,5)));
        }
    }
}
