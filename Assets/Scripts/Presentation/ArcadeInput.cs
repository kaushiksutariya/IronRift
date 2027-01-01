using UnityEngine;
using IronRift.Core;

namespace IronRift.View {
    public sealed class ArcadeInput {
        public const float W=1280,H=720;
        public static Rect Dpad = new Rect(32,474,210,210);
        public static Rect[] Buttons = {new Rect(1024,477,84,84),new Rect(1120,477,84,84),new Rect(1024,573,84,84),new Rect(1120,573,84,84)};
        public static Rect StepA=new Rect(265,596,68,66),StepB=new Rect(340,596,68,66),Jump=new Rect(265,510,68,66),Guard=new Rect(340,510,68,66),Super=new Rect(930,574,80,76),Throw=new Rect(930,477,80,76);
        Keys lastA,lastB,queuedA,queuedB,heldA,heldB;
        static Keys Key(KeyCode key,Keys val){return Input.GetKey(key)?val:Keys.None;}
        static Keys Press(KeyCode key,Keys val){return Input.GetKeyDown(key)?val:Keys.None;}
        public Keys HeldA{get{return heldA;}} public Keys HeldB{get{return heldB;}}
        public static Vector2 BasePoint(Vector2 screen){return new Vector2(screen.x/Screen.width*W,(Screen.height-screen.y)/Screen.height*H);}
        public static Rect LocalRect(int player,int item){
            float x=player*640;
            if(item==0)return new Rect(x+16,528,160,160);
            if(item>=1&&item<=4)return new Rect(x+201+((item-1)%2)*75,528+((item-1)/2)*75,65,65);
            return new Rect(x+360+((item-5)%3)*84,528+((item-5)/3)*75,75,65);
        }
        static Keys LocalTouch(Vector2 p,int i){
            Rect pad=LocalRect(i,0);
            if(pad.Contains(p)){Vector2 d=p-pad.center;Keys k=0;if(d.x>25)k|=Keys.Forward;if(d.x<-25)k|=Keys.Back;if(d.y>25)k|=Keys.Down;if(d.y<-40)k|=Keys.Jump;return k;}
            for(int n=1;n<=4;n++)if(LocalRect(i,n).Contains(p))return MathX.LimbKey(n);
            Keys[] extra={Keys.StepLeft,Keys.StepRight,Keys.Guard,Keys.Jump,Keys.Super,Keys.Throw};
            for(int n=0;n<extra.Length;n++)if(LocalRect(i,n+5).Contains(p))return extra[n];
            return 0;
        }
        void ApplyTouch(Vector2 p,bool local){if(local){int i=p.x>=640?1:0;if(i==0)heldA|=LocalTouch(p,0);else heldB|=LocalTouch(p,1);}else heldA|=TouchKeys(p);}
        static Keys TouchKeys(Vector2 p){
            if(Dpad.Contains(p)){
                Vector2 d=p-Dpad.center;Keys k=0;
                if(d.x>35)k|=Keys.Forward;if(d.x<-35)k|=Keys.Back;if(d.y>35)k|=Keys.Down;if(d.y<-55)k|=Keys.Jump;
                return k;
            }
            for(int i=0;i<4;i++)if(Buttons[i].Contains(p))return MathX.LimbKey(i+1);
            if(StepA.Contains(p))return Keys.StepLeft;if(StepB.Contains(p))return Keys.StepRight;if(Jump.Contains(p))return Keys.Jump;
            if(Guard.Contains(p))return Keys.Guard;if(Super.Contains(p))return Keys.Super;if(Throw.Contains(p))return Keys.Throw;
            return 0;
        }
        static Keys ReadA(bool facingRight){
            return Key(facingRight?KeyCode.D:KeyCode.A,Keys.Forward)|Key(facingRight?KeyCode.A:KeyCode.D,Keys.Back)|Key(KeyCode.S,Keys.Down)|Key(KeyCode.W,Keys.Jump)|Key(KeyCode.Space,Keys.Jump)|Key(KeyCode.Q,Keys.StepLeft)|Key(KeyCode.E,Keys.StepRight)|Key(KeyCode.G,Keys.Guard)|Key(KeyCode.Alpha1,Keys.P1)|Key(KeyCode.Alpha2,Keys.P2)|Key(KeyCode.Alpha3,Keys.K1)|Key(KeyCode.Alpha4,Keys.K2)|Key(KeyCode.R,Keys.Super)|Key(KeyCode.T,Keys.Throw);
        }
        static Keys ReadB(bool facingRight){
            return Key(facingRight?KeyCode.RightArrow:KeyCode.LeftArrow,Keys.Forward)|Key(facingRight?KeyCode.LeftArrow:KeyCode.RightArrow,Keys.Back)|Key(KeyCode.DownArrow,Keys.Down)|Key(KeyCode.UpArrow,Keys.Jump)|Key(KeyCode.Keypad7,Keys.StepLeft)|Key(KeyCode.Keypad9,Keys.StepRight)|Key(KeyCode.Keypad0,Keys.Guard)|Key(KeyCode.Keypad1,Keys.P1)|Key(KeyCode.Keypad2,Keys.P2)|Key(KeyCode.Keypad3,Keys.K1)|Key(KeyCode.Keypad4,Keys.K2)|Key(KeyCode.Keypad5,Keys.Super)|Key(KeyCode.Keypad6,Keys.Throw);
        }
        public void Sample(bool local,bool rightA,bool rightB,bool combatEnabled){
            heldA=combatEnabled?ReadA(rightA):0;heldB=combatEnabled&&local?ReadB(rightB):0;
            if(combatEnabled){
                foreach(Touch t in Input.touches)if(t.phase!=TouchPhase.Ended&&t.phase!=TouchPhase.Canceled)ApplyTouch(BasePoint(t.position),local);
                if(Input.touchCount==0&&Input.GetMouseButton(0))ApplyTouch(BasePoint(Input.mousePosition),local);
            }
            queuedA|=heldA&~lastA;queuedB|=heldB&~lastB;lastA=heldA;lastB=heldB;
        }
        public FrameInput ConsumeA(){var f=new FrameInput(heldA,queuedA);queuedA=0;return f;}
        public FrameInput ConsumeB(){var f=new FrameInput(heldB,queuedB);queuedB=0;return f;}
        public void Clear(){lastA=lastB=queuedA=queuedB=heldA=heldB=0;}
    }
}
