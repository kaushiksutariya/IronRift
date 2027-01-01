using System;
using UnityEngine;
using IronRift.Core;

namespace IronRift.View {
    public sealed class IronRiftGame : MonoBehaviour {
        static IronRiftGame instance;
        RetroWorld world;ArcadeAudio audioFx;ArcadeInput input=new ArcadeInput();
        FightSimulation sim;ComputerOpponent ai;
        enum ScreenMode { Title,Select,Combat,Help,Result,Settings }
        ScreenMode screen=ScreenMode.Title,returnScreen;
        GameMode mode=GameMode.Arcade;
        int p1,p2=1,stage,difficulty=2,series,trainingDummy,totalWins;
        bool paused,recorded,retro=true,showControls=true;
        float volume=.8f,acc,messageTime;
        string message="",lastMove="";int lastFrame;
        GUIStyle title,heading,body,small,center,button,labelRight;
        Texture2D white;
        readonly Color ink=new Color(.035f,.054f,.08f,.94f),panel=new Color(.055f,.085f,.125f,.92f),gold=new Color(1,.76f,.37f),blue=new Color(.32f,.83f,.92f),red=new Color(.98f,.23f,.18f),muted=new Color(.67f,.74f,.82f);
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Bootstrap(){if(instance!=null)return;var scene=new GameObject("IRON RIFT — Arcade runtime");instance=scene.AddComponent<IronRiftGame>();}
        void Awake(){
            instance=this;Application.targetFrameRate=60;QualitySettings.vSyncCount=0;Screen.sleepTimeout=SleepTimeout.NeverSleep;
            if(Application.isMobilePlatform){Screen.orientation=ScreenOrientation.LandscapeLeft;Input.multiTouchEnabled=true;}
            Screen.autorotateToPortrait=false;Screen.autorotateToPortraitUpsideDown=false;
            difficulty=Mathf.Clamp(PlayerPrefs.GetInt("ir.difficulty",2),0,4);volume=PlayerPrefs.GetFloat("ir.volume",.8f);totalWins=PlayerPrefs.GetInt("ir.wins",0);retro=PlayerPrefs.GetInt("ir.retro",1)==1;
            world=gameObject.AddComponent<RetroWorld>();world.Init();audioFx=gameObject.AddComponent<ArcadeAudio>();audioFx.Init();audioFx.Volume(volume);
            Preview();
        }
        void Preview(){sim=new FightSimulation(Roster.Fighters[p1],Roster.Fighters[p2],Roster.Stages[stage]);world.Build(sim);}
        void NewFight(int carry=100){
            sim=new FightSimulation(Roster.Fighters[p1],Roster.Fighters[p2],Roster.Stages[stage],mode,(mode==GameMode.Survival||mode==GameMode.Training)?1:2);
            if(mode==GameMode.Survival)sim.F[0].Health=carry;
            if(mode==GameMode.Training)sim.StartNow();
            ai=new ComputerOpponent(Mathf.Clamp(difficulty+series/3,0,4),417+series*113+p2);world.Build(sim);
            input.Clear();acc=0;paused=false;recorded=false;message="";messageTime=0;lastMove="";screen=ScreenMode.Combat;
        }
        void Update(){
            if(screen==ScreenMode.Combat){
                if(Input.GetKeyDown(KeyCode.Escape)){paused=!paused;input.Clear();}
                Vector3 right=world.Cam.transform.right;
                bool r1=Vector3.Dot(new Vector3(sim.F[0].Facing.X,0,sim.F[0].Facing.Z),right)>0,r2=Vector3.Dot(new Vector3(sim.F[1].Facing.X,0,sim.F[1].Facing.Z),right)>0;
                input.Sample(mode==GameMode.LocalVersus,r1,r2,!paused&&sim.Phase==RoundPhase.Fighting);
                if(!paused){
                    acc+=Mathf.Min(.1f,Time.unscaledDeltaTime);
                    int steps=0;
                    while(acc>=1f/60&&steps++<6){
                        acc-=1f/60;
                        FrameInput a=input.ConsumeA(),b;
                        if(mode==GameMode.LocalVersus)b=input.ConsumeB();
                        else if(mode==GameMode.Training&&trainingDummy!=3)b=new FrameInput(trainingDummy==1?Keys.Guard:trainingDummy==2?Keys.Down:Keys.None);
                        else b=ai.Choose(sim,1);
                        sim.Step(a,b);ProcessEvents();
                        if(sim.Phase==RoundPhase.MatchEnd){Finish();break;}
                    }
                    if(messageTime>0)messageTime-=Time.unscaledDeltaTime;
                }
                world.Track(sim);
            }else if(screen==ScreenMode.Title||screen==ScreenMode.Select||screen==ScreenMode.Help||screen==ScreenMode.Settings)world.Track(sim);
        }
        void ProcessEvents(){
            foreach(CombatEvent e in sim.Events){
                switch(e.Kind){
                    case CombatEventKind.Swing:
                        audioFx.Swing();if(e.Actor==0){lastMove=e.Label;lastFrame=0;}break;
                    case CombatEventKind.Hit:case CombatEventKind.Counter:
                        bool power=e.Label=="Unblockable power charge"||e.Label==sim.F[e.Actor].Profile.SuperName;
                        audioFx.Hit(power);world.Effects.Burst(world.Models[e.Target].HitPoint+Vector3.up*sim.F[e.Target].Y,false,power,power?26:13);
                        if(e.Kind==CombatEventKind.Counter){Flash("COUNTER HIT",.7f);}break;
                    case CombatEventKind.Block:audioFx.Guard();world.Effects.Burst(world.Models[e.Target].HitPoint,true,false,9);if(e.Actor==0)Flash("BLOCKED",.45f);break;
                    case CombatEventKind.Launch:Flash("LAUNCH!",.85f);break;
                    case CombatEventKind.Wall:Flash("WALL SPLAT",.8f);break;
                    case CombatEventKind.ThrowEscape:Flash("THROW ESCAPE",.8f);audioFx.Guard();break;
                    case CombatEventKind.Overdrive:Flash((e.Actor==0?"P1":"P2")+" OVERDRIVE",1.1f);audioFx.Round();break;
                    case CombatEventKind.Super:Flash(e.Label.ToUpperInvariant(),.9f);world.Effects.Burst(world.Models[e.Actor].HitPoint,false,true,22);break;
                    case CombatEventKind.RoundStart:Flash("FIGHT!",.7f);audioFx.Round();break;
                    case CombatEventKind.KO:case CombatEventKind.RoundEnd:audioFx.Round();break;
                }
            }
            if(sim.F[0].Current!=null)lastFrame=sim.F[0].MoveFrame;
        }
        void Flash(string s,float seconds){message=s;messageTime=seconds;}
        void Finish(){
            if(recorded)return;recorded=true;
            if(sim.Winner==0&&mode!=GameMode.Training){totalWins++;PlayerPrefs.SetInt("ir.wins",totalWins);PlayerPrefs.Save();}
            screen=ScreenMode.Result;
        }
        void NextFight(){
            int carry=mode==GameMode.Survival?Mathf.Min(100,sim.F[0].Health+18):100;
            series++;p2=(p2+1)%Roster.Fighters.Length;if(p2==p1)p2=(p2+1)%Roster.Fighters.Length;stage=(stage+1)%Roster.Stages.Length;NewFight(carry);
        }
        void OnApplicationPause(bool value){if(value&&screen==ScreenMode.Combat){paused=true;input.Clear();}}
        void OnDestroy(){if(instance==this)instance=null;}
        void InitGUI(){
            if(title!=null)return;
            white=Texture2D.whiteTexture;
            title=Style(83,FontStyle.Bold,TextAnchor.MiddleLeft,Color.white);
            heading=Style(36,FontStyle.Bold,TextAnchor.MiddleLeft,Color.white);
            body=Style(25,FontStyle.Normal,TextAnchor.MiddleLeft,Color.white);
            small=Style(18,FontStyle.Normal,TextAnchor.MiddleLeft,muted);
            center=Style(26,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white);
            labelRight=Style(27,FontStyle.Bold,TextAnchor.MiddleRight,Color.white);
            button=Style(24,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white);
        }
        GUIStyle Style(int size,FontStyle style,TextAnchor align,Color color){
            var s=new GUIStyle(GUI.skin.label){fontSize=size,fontStyle=style,alignment=align,wordWrap=false};s.normal.textColor=color;return s;
        }
        void RectColor(Rect r,Color c){Color old=GUI.color;GUI.color=c;GUI.DrawTexture(r,white);GUI.color=old;}
        void Border(Rect r,Color c,float edge=2){RectColor(new Rect(r.x,r.y,r.width,edge),c);RectColor(new Rect(r.x,r.yMax-edge,r.width,edge),c);RectColor(new Rect(r.x,r.y,edge,r.height),c);RectColor(new Rect(r.xMax-edge,r.y,edge,r.height),c);}
        void Txt(Rect r,string s,GUIStyle style,Color? tint=null){Color old=GUI.contentColor;GUI.contentColor=tint??Color.white;GUI.Label(r,s,style);GUI.contentColor=old;}
        bool Btn(Rect r,string s,bool selected=false,bool enabled=true){
            RectColor(r,selected?new Color(.18f,.33f,.40f,.97f):new Color(.11f,.17f,.23f,.95f));Border(r,selected?gold:new Color(.34f,.43f,.51f),selected?3:1);
            Color old=GUI.contentColor;GUI.contentColor=enabled?Color.white:muted*.65f;
            bool result=GUI.Button(r,s,button);GUI.contentColor=old;return enabled&&result;
        }
        void OnGUI(){
            InitGUI();GUI.matrix=Matrix4x4.TRS(Vector3.zero,Quaternion.identity,new Vector3(Screen.width/1280f,Screen.height/720f,1));
            if(world!=null&&world.PixelTarget!=null){world.PixelTarget.filterMode=retro?FilterMode.Point:FilterMode.Bilinear;GUI.DrawTexture(new Rect(0,0,1280,720),world.PixelTarget,ScaleMode.StretchToFill,false);}
            if(retro)for(int y=0;y<720;y+=5)RectColor(new Rect(0,y,1280,1),new Color(0,0,0,.085f));
            switch(screen){case ScreenMode.Title:Title();break;case ScreenMode.Select:Select();break;case ScreenMode.Combat:HUD();break;case ScreenMode.Result:Result();break;case ScreenMode.Help:Help();break;case ScreenMode.Settings:Settings();break;}
        }
        void Title(){
            RectColor(new Rect(0,0,620,720),ink);RectColor(new Rect(52,92,6,246),gold);
            Txt(new Rect(76,88,530,48),"NEON DISTRICT / COMBAT LEAGUE",small,blue);
            Txt(new Rect(71,128,530,112),"IRON RIFT",title);
            Txt(new Rect(78,230,510,55),"3D ARCADE FIGHTER",heading,gold);
            Txt(new Rect(78,298,510,44),"Six fighters. One arena. No retreat.",body);
            if(Btn(new Rect(78,382,460,66),"PLAY",true)){screen=ScreenMode.Select;}
            if(Btn(new Rect(78,462,222,54),"HOW TO PLAY")){returnScreen=ScreenMode.Title;screen=ScreenMode.Help;}
            if(Btn(new Rect(312,462,226,54),"SETTINGS")){returnScreen=ScreenMode.Title;screen=ScreenMode.Settings;}
            Txt(new Rect(78,568,510,32),"MATCH WINS  "+totalWins,body,blue);
            Txt(new Rect(78,647,510,30),"OFFLINE  •  ORIGINAL RETRO 3D  •  V0.1",small);
        }
        void Select(){
            RectColor(new Rect(0,0,1280,720),new Color(.025f,.046f,.07f,.79f));
            Txt(new Rect(36,17,800,52),"SELECT FIGHTERS",heading);
            if(Btn(new Rect(1140,20,106,46),"BACK")){screen=ScreenMode.Title;return;}
            Txt(new Rect(40,85,215,35),"PLAYER ONE",body,blue);Txt(new Rect(655,85,250,35),mode==GameMode.LocalVersus?"PLAYER TWO":"OPPONENT",body,gold);
            for(int i=0;i<Roster.Fighters.Length;i++){
                var f=Roster.Fighters[i];
                Rect left=new Rect(40+(i%3)*190,129+(i/3)*94,176,82),right=new Rect(655+(i%3)*190,129+(i/3)*94,176,82);
                if(FighterCard(left,f,p1==i)){p1=i;Preview();}
                if(FighterCard(right,f,p2==i)){p2=i;Preview();}
            }
            var a=Roster.Fighters[p1];var b=Roster.Fighters[p2];
            Txt(new Rect(40,315,560,38),a.Name+"  /  "+a.Style,body);Txt(new Rect(655,315,560,38),b.Name+"  /  "+b.Style,body);
            Txt(new Rect(40,354,560,35),"SPEED "+a.Speed.ToString("0.00")+"   POWER "+a.DamageScale.ToString("0.00")+"   REACH "+a.Reach.ToString("0.00"),small);
            Txt(new Rect(655,354,560,35),"SPEED "+b.Speed.ToString("0.00")+"   POWER "+b.DamageScale.ToString("0.00")+"   REACH "+b.Reach.ToString("0.00"),small);
            Txt(new Rect(40,404,500,37),"MODE",body,blue);
            string[] modes={"ARCADE","STORY","SURVIVAL","TRAINING","LOCAL VS"};
            for(int i=0;i<5;i++)if(Btn(new Rect(40+i*237,446,222,48),modes[i],(int)mode==i))mode=(GameMode)i;
            Txt(new Rect(40,506,500,32),"STAGE",body);
            for(int i=0;i<3;i++)if(Btn(new Rect(40+i*239,543,229,48),Roster.Stages[i].Name,stage==i)){stage=i;Preview();}
            if(Btn(new Rect(775,543,465,48),"AI: "+DifficultyName(difficulty)))difficulty=(difficulty+1)%5;
            if(mode==GameMode.Story)Txt(new Rect(40,604,860,42),a.Story,small);
            else Txt(new Rect(40,604,860,42),mode==GameMode.LocalVersus?"Two touch zones or two keyboard layouts.":mode==GameMode.Survival?"One round per rival; recover 18 HP after a win.":"Win two rounds. Choose your rival and stage.",small);
            if(Btn(new Rect(920,625,320,60),"BEGIN FIGHT",true)){series=0;PlayerPrefs.SetInt("ir.difficulty",difficulty);NewFight();}
        }
        bool FighterCard(Rect r,FighterProfile f,bool active){
            bool result=Btn(r,"",active);
            RectColor(new Rect(r.x+10,r.y+9,31,r.height-18),Geo.ColorOf(f.Primary));RectColor(new Rect(r.x+10,r.y+9,31,8),Geo.ColorOf(f.Secondary));
            Txt(new Rect(r.x+49,r.y+2,r.width-52,40),f.Name,body);Txt(new Rect(r.x+49,r.y+42,r.width-48,24),f.Id.ToUpperInvariant(),small);
            return result;
        }
        string DifficultyName(int n){return new[]{"ROOKIE","EASY","NORMAL","HARD","MASTER"}[n];}
        void Bar(Rect r,float value,Color color,bool reverse=false){
            RectColor(r,new Color(.025f,.035f,.05f,.92f));float w=(r.width-6)*Mathf.Clamp01(value/100);RectColor(new Rect(reverse?r.xMax-3-w:r.x+3,r.y+3,w,r.height-6),color);Border(r,new Color(.54f,.62f,.68f),2);
        }
        void HUD(){
            Fighter a=sim.F[0],b=sim.F[1];
            RectColor(new Rect(0,0,1280,128),new Color(.025f,.045f,.065f,.70f));
            Txt(new Rect(37,10,490,33),a.Profile.Name,heading,blue);Txt(new Rect(753,10,490,33),b.Profile.Name,labelRight,gold);
            Bar(new Rect(38,51,509,37),a.Health,a.Health<=25?red:gold);Bar(new Rect(733,51,509,37),b.Health,b.Health<=25?red:gold,true);
            Txt(new Rect(48,53,90,31),a.Health+" HP",center);Txt(new Rect(1140,53,92,31),b.Health+" HP",center);
            Bar(new Rect(38,94,350,15),a.Energy,a.Overdrive?red:blue);Bar(new Rect(892,94,350,15),b.Energy,b.Overdrive?red:blue,true);
            Txt(new Rect(399,88,155,30),a.Overdrive?"OVERDRIVE":Mathf.RoundToInt(a.Energy)+"% ENERGY",small,a.Overdrive?red:blue);
            Txt(new Rect(726,88,164,30),b.Overdrive?"OVERDRIVE":Mathf.RoundToInt(b.Energy)+"% ENERGY",small,b.Overdrive?red:blue);
            RectColor(new Rect(559,25,162,90),ink);Border(new Rect(559,25,162,90),gold);
            Txt(new Rect(559,23,162,59),mode==GameMode.Training?"∞":Mathf.CeilToInt(sim.Remaining/60f).ToString("00"),Style(48,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white));
            Txt(new Rect(559,82,162,30),"ROUND "+sim.Round,small,gold);
            for(int n=0;n<sim.RoundTarget;n++){RectColor(new Rect(38+n*22,116,16,9),sim.Wins[0]>n?gold:muted*.45f);RectColor(new Rect(1226-n*22,116,16,9),sim.Wins[1]>n?gold:muted*.45f);}
            Txt(new Rect(29,138,390,28),sim.Stage.Name,small);
            if(Btn(new Rect(1153,135,91,42),"II")){paused=true;input.Clear();}
            if(a.ComboHits>=2)Txt(new Rect(34,176,350,44),a.ComboHits+" HITS  /  "+a.ComboDamage+" DMG",heading,blue);
            if(b.ComboHits>=2)Txt(new Rect(876,176,370,44),b.ComboHits+" HITS  /  "+b.ComboDamage+" DMG",labelRight,gold);
            if(sim.Phase==RoundPhase.Intro)Banner("ROUND "+sim.Round);
            else if(sim.Phase==RoundPhase.RoundEnd)Banner(sim.LastRoundWinner<0?"DRAW":sim.Remaining==0?"TIME UP":"K.O.");
            else if(messageTime>0)Banner(message);
            if(mode==GameMode.Training){
                RectColor(new Rect(20,217,320,174),panel);
                Txt(new Rect(34,222,300,28),"TRAINING / FRAME DATA",small,blue);
                Txt(new Rect(34,250,292,33),lastMove,body);
                var m=a.Current;
                Txt(new Rect(34,285,292,29),m!=null?"S "+m.Startup+"  A "+m.Active+"  R "+m.Recovery+"  F "+lastFrame:"Ready",small);
                if(Btn(new Rect(34,326,145,43),new[]{"IDLE","GUARD","CROUCH","CPU"}[trainingDummy]))trainingDummy=(trainingDummy+1)%4;
                if(Btn(new Rect(187,326,137,43),"ENERGY"))sim.SetEnergy(0,100);
                if(Btn(new Rect(34,397,290,40),"RESET TRAINING")){sim.ResetRound();sim.StartNow();input.Clear();}
            }
            if(showControls&&!paused)DrawControls(mode==GameMode.LocalVersus);
            if(paused)Pause();
        }
        void Banner(string s){RectColor(new Rect(0,283,1280,83),new Color(.025f,.04f,.06f,.59f));Txt(new Rect(0,276,1280,92),s,Style(57,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white),gold);}
        void Control(Rect r,string name,bool down,Color accent){
            RectColor(r,down?new Color(accent.r,accent.g,accent.b,.63f):new Color(.035f,.06f,.09f,.70f));Border(r,accent,2);Txt(r,name,center);
        }
        void Pad(Rect r,Keys held){
            RectColor(r,new Color(.035f,.06f,.09f,.66f));Border(r,muted,2);
            float w=r.width/3,h=r.height/3;
            Control(new Rect(r.x+w,r.y,w,h),"J",(held&Keys.Jump)!=0,muted);
            Control(new Rect(r.x,r.y+h,w,h),"B",(held&Keys.Back)!=0,blue);
            Control(new Rect(r.x+w*2,r.y+h,w,h),"F",(held&Keys.Forward)!=0,blue);
            Control(new Rect(r.x+w,r.y+h*2,w,h),"D",(held&Keys.Down)!=0,blue);
            Txt(new Rect(r.x+w,r.y+h,w,h),"•",center);
            Txt(new Rect(r.x+w*2,r.y+h*2,w,h),"DF",small);
            Txt(new Rect(r.x,r.y+h*2,w,h),"DB",small);
        }
        void DrawControls(bool local){
            if(local){
                for(int i=0;i<2;i++){
                    Keys k=i==0?input.HeldA:input.HeldB;Pad(ArcadeInput.LocalRect(i,0),k);
                    for(int n=1;n<=4;n++)Control(ArcadeInput.LocalRect(i,n),n.ToString(),(k&MathX.LimbKey(n))!=0,n<=2?blue:gold);
                    string[] names={"S←","S→","G","J","R","T"};Keys[] keys={Keys.StepLeft,Keys.StepRight,Keys.Guard,Keys.Jump,Keys.Super,Keys.Throw};
                    for(int n=0;n<6;n++)Control(ArcadeInput.LocalRect(i,n+5),names[n],(k&keys[n])!=0,n==4?red:muted);
                }return;
            }
            Keys held=input.HeldA;Pad(ArcadeInput.Dpad,held);
            string[] attacks={"1  LP","2  RP","3  LK","4  RK"};
            for(int i=0;i<4;i++)Control(ArcadeInput.Buttons[i],attacks[i],(held&MathX.LimbKey(i+1))!=0,i<2?blue:gold);
            Control(ArcadeInput.StepA,"S←",(held&Keys.StepLeft)!=0,muted);Control(ArcadeInput.StepB,"S→",(held&Keys.StepRight)!=0,muted);
            Control(ArcadeInput.Jump,"J",(held&Keys.Jump)!=0,blue);Control(ArcadeInput.Guard,"G",(held&Keys.Guard)!=0,blue);
            Control(ArcadeInput.Super,"R",(held&Keys.Super)!=0,sim.F[0].Overdrive?red:muted);Control(ArcadeInput.Throw,"T",(held&Keys.Throw)!=0,muted);
        }
        void Pause(){
            RectColor(new Rect(0,0,1280,720),new Color(0,0,0,.66f));Rect r=new Rect(410,167,460,380);RectColor(r,ink);Border(r,gold);
            Txt(new Rect(450,181,380,68),"PAUSED",Style(42,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white));
            if(Btn(new Rect(460,265,360,53),"RESUME",true)){paused=false;input.Clear();}
            if(Btn(new Rect(460,333,360,53),"MOVE LIST")){returnScreen=ScreenMode.Combat;screen=ScreenMode.Help;}
            if(Btn(new Rect(460,401,360,53),"RESTART"))NewFight();
            if(Btn(new Rect(460,466,360,53),"EXIT TO SELECTION")){paused=false;screen=ScreenMode.Select;Preview();}
        }
        void Result(){
            RectColor(new Rect(0,0,1280,720),new Color(.02f,.035f,.055f,.85f));string winner=sim.Winner==0?sim.F[0].Profile.Name:sim.F[1].Profile.Name;
            Txt(new Rect(60,85,1160,110),winner+" WINS",Style(74,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white),gold);
            Txt(new Rect(60,202,1160,55),sim.Wins[0]+"  —  "+sim.Wins[1],Style(39,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white));
            bool advance=sim.Winner==0&&(mode==GameMode.Survival||(mode==GameMode.Arcade||mode==GameMode.Story)&&series<4);
            Txt(new Rect(60,284,1160,55),advance?"RIVAL DEFEATED  /  STAGE "+(series+1):mode==GameMode.Arcade&&sim.Winner==0?"ARCADE CHAMPION":mode==GameMode.Story&&sim.Winner==0?"THE RIFT IS YOURS":"MATCH COMPLETE",Style(30,FontStyle.Bold,TextAnchor.MiddleCenter,Color.white),blue);
            if(advance&&Btn(new Rect(440,375,400,62),"NEXT RIVAL",true)){NextFight();return;}
            if(Btn(new Rect(440,450,400,62),"REMATCH",!advance)){series=0;NewFight();}
            if(Btn(new Rect(440,525,400,62),"FIGHTER SELECT")){screen=ScreenMode.Select;Preview();}
        }
        void Help(){
            RectColor(new Rect(0,0,1280,720),ink);Txt(new Rect(44,30,1080,62),"HOW TO PLAY",heading,gold);
            if(Btn(new Rect(1135,30,105,48),"BACK")){screen=returnScreen;return;}
            string[] lines={"F / B  Move forward or back relative to opponent. Tap F twice to dash.","D  Crouch: block low, duck high. B / G  Guard high and mid.","J  Jump  •  S← / S→  sidestep linear attacks  •  T  Throw.","1 / 2  Left / right punch   3 / 4  Left / right kick","D → DF → F + 2  Heavy launcher (juggle your rival).","B → F + 1+2  Unblockable electric power charge.","R  Super, available at 100% energy. Overdrive boosts damage 25%.","Dial strings: 1,1,2  /  3,4,4  /  1,2,3,4  /  2,1,4","3,1,1  /  4,4,2  /  2,3,1,4  /  4,1,2. Press in sequence during attacks.","Keyboard P1: WASD, 1–4, Q/E, G, R, T, Space. P2: arrows, numpad 1–7/9.","Training shows frame data. Local VS uses split multi-touch controls."};
            for(int i=0;i<lines.Length;i++)Txt(new Rect(48,105+i*50,1184,46),lines[i],body,i==4||i==5?gold:Color.white);
        }
        void Settings(){
            RectColor(new Rect(0,0,1280,720),ink);Txt(new Rect(46,30,1100,60),"SETTINGS",heading,gold);
            if(Btn(new Rect(1135,30,105,48),"BACK")){StoreSettings();screen=returnScreen;return;}
            Txt(new Rect(48,135,420,50),"AI DIFFICULTY",body);if(Btn(new Rect(510,135,340,53),DifficultyName(difficulty)))difficulty=(difficulty+1)%5;
            Txt(new Rect(48,215,420,50),"RETRO PIXEL FILTER",body);if(Btn(new Rect(510,215,340,53),retro?"ON":"OFF"))retro=!retro;
            Txt(new Rect(48,295,420,50),"TOUCH CONTROL DISPLAY",body);if(Btn(new Rect(510,295,340,53),showControls?"ON":"OFF"))showControls=!showControls;
            Txt(new Rect(48,375,420,50),"SOUND EFFECTS",body);volume=GUI.HorizontalSlider(new Rect(510,390,340,32),volume,0,1);audioFx.Volume(volume);
            Txt(new Rect(48,455,420,50),"TOTAL MATCH WINS",body);Txt(new Rect(510,455,340,53),totalWins.ToString(),heading);
            Txt(new Rect(48,624,1000,42),"Progress and settings stay on this device. No account or network connection.",small);
        }
        void StoreSettings(){PlayerPrefs.SetInt("ir.difficulty",difficulty);PlayerPrefs.SetInt("ir.retro",retro?1:0);PlayerPrefs.SetFloat("ir.volume",volume);PlayerPrefs.Save();}
    }
}
