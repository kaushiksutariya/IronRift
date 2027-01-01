using System;
using System.Collections.Generic;

namespace IronRift.Core {
    public sealed class InputBuffer {
        struct Dir {public Keys Key;public int Tick;public Dir(Keys key,int tick){Key=key;Tick=tick;}}
        struct Button {public Keys Key;public int Tick;public Button(Keys key,int tick){Key=key;Tick=tick;}}
        readonly List<Dir> directions=new List<Dir>();
        readonly List<Button> buttons=new List<Button>();
        Keys previous; int previousForward=-1000, punch1=-1000,punch2=-1000;
        public string Special {get;private set;}
        int specialTick;
        public bool Dash {get;private set;}
        public bool PunchPair {get;private set;}
        public void Clear(){directions.Clear();buttons.Clear();previous=0;previousForward=punch1=punch2=-1000;Dash=PunchPair=false;Special=null;specialTick=0;}
        public void Record(FrameInput i,int tick){
            Dash=false;PunchPair=false;
            Keys d=i.Held&(Keys.Forward|Keys.Back|Keys.Down);
            if(d!=previous){
                if(d==Keys.Forward){Dash=tick-previousForward<=15;previousForward=tick;}
                directions.Add(new Dir(d,tick));previous=d;
            }
            // A tap and release between two simulation frames is still represented.
            if(i.Tap(Keys.Forward)&&d!=Keys.Forward){Dash=tick-previousForward<=15;previousForward=tick;directions.Add(new Dir(Keys.Forward,tick));}
            foreach(Keys k in new[]{Keys.P1,Keys.P2,Keys.K1,Keys.K2,Keys.Super,Keys.Throw})
                if(i.Tap(k)){buttons.Add(new Button(k,tick));if(k==Keys.P1)punch1=tick;if(k==Keys.P2)punch2=tick;}
            PunchPair=(i.Tap(Keys.P1)||i.Tap(Keys.P2))&&Math.Abs(punch1-punch2)<=3&&tick-Math.Max(punch1,punch2)<=3;
            directions.RemoveAll(x=>tick-x.Tick>26);buttons.RemoveAll(x=>tick-x.Tick>66);
            if(Special!=null&&tick-specialTick>24)Special=null;
            if(PunchPair&&MotionMatches(Motion.BackForward,tick)){Special="charge";specialTick=tick;}
            else if(i.Tap(Keys.P2)&&MotionMatches(Motion.QCF,tick)){Special="launcher";specialTick=tick;}
        }
        public bool MotionMatches(Motion m,int tick){
            Keys[] seq=m==Motion.QCF?new[]{Keys.Down,Keys.Down|Keys.Forward,Keys.Forward}:new[]{Keys.Back,Keys.Forward};
            int n=seq.Length-1;
            for(int i=directions.Count-1;i>=0&&n>=0;i--){
                if(tick-directions[i].Tick>23)break;
                if(directions[i].Key==seq[n])n--;
            }
            return n<0;
        }
        public bool Peek(out Keys k){if(buttons.Count==0){k=Keys.None;return false;}k=buttons[0].Key;return true;}
        public bool WaitingForPunchPair(int tick){return tick-Math.Max(punch1,punch2)<3;}
        public bool Pop(out Keys k){if(buttons.Count==0){k=Keys.None;return false;}k=buttons[0].Key;buttons.RemoveAt(0);return true;}
        public void PushFront(Keys k,int tick){buttons.Insert(0,new Button(k,tick));}
        public void ConsumeButtons(){buttons.Clear();Special=null;}
    }
}
