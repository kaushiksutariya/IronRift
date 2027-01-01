using UnityEngine;
using IronRift.Core;

namespace IronRift.View {
    public sealed class FighterModel : MonoBehaviour {
        Transform rig,hips,chest,head,la,ra,lf,rf,ll,rl,ls,rs,shadow;
        Transform[] aura=new Transform[12];
        Material baseMat,trim,skin,boots,hair,glow,shadowMat,electricMat;
        LineRenderer[] arcs=new LineRenderer[3];
        FighterProfile profile;
        public Vector3 HitPoint{get{return transform.position+Vector3.up*1.25f;}}
        Transform Joint(Transform parent,string name,Vector3 pos){return Geo.Node(parent,name,pos);}
        void Limb(Transform joint,string n,float width,float length,Material color){
            Geo.Prism(joint,n,new Vector3(0,-length/2,0),new Vector3(width,length,width),color);
        }
        public void Build(FighterProfile p,int slot){
            profile=p;
            baseMat=Geo.Mat(Geo.ColorOf(p.Primary));trim=Geo.Mat(Geo.ColorOf(p.Secondary));skin=Geo.Mat(Geo.ColorOf(p.Skin));boots=Geo.Mat(new Color(.075f,.08f,.105f));hair=Geo.Mat(new Color(.10f,.065f,.07f));
            glow=Geo.Mat(new Color(1,.12f,.075f),true);
            rig=Joint(transform,"Articulated model",Vector3.zero);rig.localScale=new Vector3(p.Build,p.Height,p.Build);
            hips=Joint(rig,"Hip pivot",new Vector3(0,.93f,0));
            Geo.Prism(hips,"Waist",new Vector3(0,.06f,0),new Vector3(.60f,.30f,.39f),baseMat);
            Geo.Box(hips,"Belt",new Vector3(0,.16f,0),new Vector3(.61f,.105f,.42f),boots);
            Geo.Box(hips,"Buckle",new Vector3(0,.16f,.23f),new Vector3(.14f,.09f,.07f),trim);
            chest=Joint(hips,"Chest",new Vector3(0,.22f,0));
            Geo.Prism(chest,"Jacket",new Vector3(0,.30f,0),new Vector3(.72f,.61f,.45f),baseMat);
            Geo.Box(chest,"Chest panel",new Vector3(0,.31f,.239f),new Vector3(.22f,.41f,.055f),trim);
            Geo.Box(chest,"Collar",new Vector3(0,.59f,0),new Vector3(.28f,.10f,.31f),trim);
            head=Joint(chest,"Neck",new Vector3(0,.60f,0));
            Geo.Prism(head,"Neck skin",new Vector3(0,.065f,0),new Vector3(.18f,.19f,.19f),skin);
            Geo.Prism(head,"Face",new Vector3(0,.28f,0),new Vector3(.37f,.42f,.33f),skin);
            Geo.Box(head,"Brow",new Vector3(0,.34f,.154f),new Vector3(.28f,.065f,.055f),hair);
            Geo.Box(head,"Eyes",new Vector3(0,.305f,.175f),new Vector3(.225f,.035f,.025f),trim);
            Geo.Prism(head,p.Id=="volt"?"Helmet":"Hair",new Vector3(0,.46f,-.02f),new Vector3(.40f,.17f,.36f),p.Id=="volt"?baseMat:hair);
            if(p.Id=="sable"||p.Id=="iris")Geo.Prism(head,"Hair tie",new Vector3(0,.24f,-.20f),new Vector3(.20f,.40f,.20f),hair);
            if(p.Id=="onyx")Geo.Box(head,"Visor",new Vector3(0,.31f,.19f),new Vector3(.36f,.09f,.06f),boots);
            la=Joint(chest,"Left shoulder",new Vector3(-.42f,.50f,0));ra=Joint(chest,"Right shoulder",new Vector3(.42f,.50f,0));
            Limb(la,"Upper arm L",.25f,.39f,baseMat);Limb(ra,"Upper arm R",.25f,.39f,baseMat);
            Geo.Prism(la,"Shoulder L",new Vector3(0,-.02f,0),new Vector3(.33f,.20f,.33f),trim);Geo.Prism(ra,"Shoulder R",new Vector3(0,-.02f,0),new Vector3(.33f,.20f,.33f),trim);
            lf=Joint(la,"Left elbow",new Vector3(0,-.39f,0));rf=Joint(ra,"Right elbow",new Vector3(0,-.39f,0));
            Limb(lf,"Forearm L",.20f,.32f,skin);Limb(rf,"Forearm R",.20f,.32f,skin);
            Geo.Prism(lf,"Glove L",new Vector3(0,-.35f,0),new Vector3(.26f,.22f,.27f),trim);
            Geo.Prism(rf,"Glove R",new Vector3(0,-.35f,0),new Vector3(.26f,.22f,.27f),trim);
            ll=Joint(hips,"Left hip",new Vector3(-.19f,-.08f,0));rl=Joint(hips,"Right hip",new Vector3(.19f,-.08f,0));
            Limb(ll,"Thigh L",.29f,.44f,baseMat);Limb(rl,"Thigh R",.29f,.44f,baseMat);
            ls=Joint(ll,"Left knee",new Vector3(0,-.43f,0));rs=Joint(rl,"Right knee",new Vector3(0,-.43f,0));
            Limb(ls,"Shin L",.245f,.36f,boots);Limb(rs,"Shin R",.245f,.36f,boots);
            Geo.Prism(ls,"Knee L",new Vector3(0,-.03f,.065f),new Vector3(.25f,.19f,.26f),trim);Geo.Prism(rs,"Knee R",new Vector3(0,-.03f,.065f),new Vector3(.25f,.19f,.26f),trim);
            Geo.Box(ls,"Foot L",new Vector3(0,-.36f,.105f),new Vector3(.27f,.16f,.39f),boots);
            Geo.Box(rs,"Foot R",new Vector3(0,-.36f,.105f),new Vector3(.27f,.16f,.39f),boots);
            shadowMat=Geo.Mat(new Color(.055f,.06f,.08f));
            shadow=Geo.Prism(transform,"Ground shadow",new Vector3(0,.024f,0),new Vector3(.93f,.02f,.74f),shadowMat);
            electricMat=Geo.Mat(new Color(.53f,.9f,1),true);
            for(int i=0;i<arcs.Length;i++){var n=Joint(transform,"Charge lightning",Vector3.zero);var line=n.gameObject.AddComponent<LineRenderer>();line.useWorldSpace=false;line.sharedMaterial=electricMat;line.startWidth=.035f;line.endWidth=.012f;line.positionCount=7;line.enabled=false;arcs[i]=line;}
            for(int i=0;i<aura.Length;i++){aura[i]=Geo.Prism(transform,"Rage fragment",Vector3.zero,new Vector3(.045f,.34f,.045f),glow);aura[i].gameObject.SetActive(false);}
        }
        static void Rot(Transform t,float x,float y=0,float z=0){t.localRotation=Quaternion.Euler(x,y,z);}
        public void Pose(Fighter f,int tick){
            transform.position=new Vector3(f.Position.X,0,f.Position.Z);
            Vector3 dir=new Vector3(f.Facing.X,0,f.Facing.Z);transform.rotation=Quaternion.LookRotation(dir);
            rig.localPosition=Vector3.up*f.Y;Rot(rig,0);
            float time=tick*.095f,bob=Mathf.Sin(time)*.025f;
            hips.localPosition=new Vector3(0,.93f+bob,0);Rot(hips,0);Rot(chest,-5,0,0);Rot(head,4);
            Rot(la,-30,0,10);Rot(ra,-34,0,-10);Rot(lf,-90);Rot(rf,-95);
            Rot(ll,-12);Rot(rl,10);Rot(ls,20);Rot(rs,8);
            if(f.State==FighterState.Move){float walk=Mathf.Sin(tick*.26f)*32;Rot(ll,walk);Rot(rl,-walk);Rot(ls,Mathf.Max(0,-walk));Rot(rs,Mathf.Max(0,walk));Rot(la,-30-walk*.5f,0,10);Rot(ra,-30+walk*.5f,0,-10);}
            if(f.State==FighterState.Crouch){hips.localPosition=Vector3.up*.55f;Rot(chest,18);Rot(ll,-53);Rot(rl,-51);Rot(ls,79);Rot(rs,78);Rot(la,-50);Rot(ra,-50);}
            if(f.State==FighterState.Guard||f.State==FighterState.Blockstun){Rot(la,-65,0,12);Rot(ra,-65,0,-12);Rot(lf,-113);Rot(rf,-113);}
            if(f.State==FighterState.Airborne||f.Launched){Rot(ll,-38);Rot(rl,28);Rot(ls,58);Rot(ra,-45);Rot(la,-55);}
            if(f.Current!=null){
                Move m=f.Current;float t=f.MoveFrame/(float)Mathf.Max(1,m.Startup);float strike=f.MoveFrame<m.Startup?Mathf.Lerp(-.30f,1,Mathf.SmoothStep(0,1,t)):f.MoveFrame<m.Startup+m.Active?1:Mathf.Lerp(1,0,(f.MoveFrame-m.Startup-m.Active)/(float)m.Recovery);
                Rot(chest,-5, m.Limb==1||m.Limb==3?-24*strike:24*strike);
                if(m.Limb==1||m.Limb==2){Transform a=m.Limb==1?la:ra,el=m.Limb==1?lf:rf;Rot(a,-30-62*strike,0,m.Limb==1?8:-8);Rot(el,-90*(1-Mathf.Max(0,strike)));if(m.Level==HitLevel.High)Rot(chest,-9,0,0);}
                else if(m.Limb==3||m.Limb==4){Transform a=m.Limb==3?ll:rl,k=m.Limb==3?ls:rs;Rot(a,-12-(m.Level==HitLevel.Low?38:86)*strike,0,m.Tracking?strike*20:0);Rot(k,Mathf.Max(0,25*(1-strike)));Rot(chest,15*strike);}
                else {Rot(la,-30-55*strike,0,20);Rot(ra,-30-55*strike,0,-20);Rot(lf,-70*(1-Mathf.Max(0,strike)));Rot(rf,-70*(1-Mathf.Max(0,strike)));Rot(chest,-15*strike);}
                if(m.Id=="launcher"){hips.localPosition=Vector3.up*(.8f+.13f*strike);Rot(ra,-35-100*strike);Rot(rf,-45*(1-Mathf.Max(0,strike)));}
                if(m.Id.StartsWith("c"))hips.localPosition=Vector3.up*.70f;
            }
            if(f.State==FighterState.Hitstun){Rot(chest,-28);Rot(head,-15);Rot(la,12,0,24);Rot(ra,18,0,-24);}
            if(f.State==FighterState.Knockdown){rig.localPosition=Vector3.up*.20f;Rot(rig,-88);Rot(la,10,0,35);Rot(ra,10,0,-35);}
            if(f.State==FighterState.Recover){float p=f.StateTicks/14f;rig.localPosition=Vector3.up*.12f*p;Rot(rig,-85*p);}
            for(int i=0;i<aura.Length;i++){
                bool on=f.Overdrive||f.Current!=null&&(f.Current.Unblockable||f.Current.Super);
                aura[i].gameObject.SetActive(on);
                if(on){float a=i*Mathf.PI*2/aura.Length+tick*.065f;float rad=.48f+.07f*Mathf.Sin(tick*.13f+i);aura[i].localPosition=new Vector3(Mathf.Cos(a)*rad,.28f+((tick*.037f+i*.19f)%1.7f)+f.Y,Mathf.Sin(a)*rad);aura[i].localRotation=Quaternion.Euler(12,a*Mathf.Rad2Deg,20);}
            }
            bool electric=f.Current!=null&&f.Current.Unblockable;
            for(int i=0;i<arcs.Length;i++){arcs[i].enabled=electric;if(electric){
                for(int j=0;j<7;j++){float phase=tick*1.7f+i*2.1f+j*.9f;float x=(i-1)*.39f+Mathf.Sin(phase)*.18f;float y=.72f+j*.18f+Mathf.Cos(phase*1.3f)*.12f;float z=.36f+Mathf.Sin(phase*.7f)*.23f;arcs[i].SetPosition(j,new Vector3(x,y+f.Y,z));}
            }}
            shadow.localScale=new Vector3(.93f/(1+f.Y*.4f),.02f,.74f/(1+f.Y*.4f));
        }
        void OnDestroy(){foreach(var m in new[]{baseMat,trim,skin,boots,hair,glow,shadowMat,electricMat})if(m!=null)Destroy(m);}
    }
}
