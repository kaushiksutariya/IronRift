using System;
using UnityEngine;
using IronRift.Core;
using UObj=UnityEngine.Object;

namespace IronRift.View {
    public static class Geo {
        static Mesh wedge;
        public static Color ColorOf(int c){return new Color(((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f);}
        public static Material Mat(Color c,bool glow=false){
            Shader shader=Resources.Load<Shader>(glow?"IronRift/RetroGlow":"IronRift/RetroLit");
            if(shader==null)shader=Shader.Find(glow?"Unlit/Color":"Standard");
            if(shader==null)shader=Shader.Find("Diffuse");
            var m=new Material(shader);m.color=c;
            if(m.HasProperty("_Glossiness"))m.SetFloat("_Glossiness",.12f);
            if(m.HasProperty("_Metallic"))m.SetFloat("_Metallic",.06f);
            return m;
        }
        public static Transform Node(Transform parent,string name,Vector3 p){
            var g=new GameObject(name);g.transform.SetParent(parent,false);g.transform.localPosition=p;return g.transform;
        }
        public static Transform Box(Transform parent,string name,Vector3 p,Vector3 scale,Material m){
            var g=GameObject.CreatePrimitive(PrimitiveType.Cube);g.name=name;g.transform.SetParent(parent,false);g.transform.localPosition=p;g.transform.localScale=scale;
            UObj.Destroy(g.GetComponent<Collider>());g.GetComponent<Renderer>().sharedMaterial=m;return g.transform;
        }
        public static Transform Prism(Transform parent,string name,Vector3 p,Vector3 scale,Material m){
            if(wedge==null){
                var v=new System.Collections.Generic.List<Vector3>();var t=new System.Collections.Generic.List<int>();
                Vector3[] a=new Vector3[8],b=new Vector3[8];
                for(int i=0;i<8;i++){
                    float q=(i+.5f)*Mathf.PI/4; a[i]=new Vector3(Mathf.Cos(q)*.53f,-.5f,Mathf.Sin(q)*.53f);
                    b[i]=new Vector3(a[i].x*.84f,.5f,a[i].z*.84f);
                }
                Action<Vector3,Vector3,Vector3> tri=(x,y,z)=>{int n=v.Count;v.Add(x);v.Add(y);v.Add(z);t.Add(n);t.Add(n+1);t.Add(n+2);};
                for(int i=0;i<8;i++){int n=(i+1)%8;tri(a[i],b[i],b[n]);tri(a[i],b[n],a[n]);tri(Vector3.down*.5f,a[i],a[n]);tri(Vector3.up*.5f,b[n],b[i]);}
                wedge=new Mesh{name="Faceted octagonal prism"};wedge.SetVertices(v);wedge.SetTriangles(t,0);wedge.RecalculateNormals();wedge.RecalculateBounds();
            }
            Transform g=Node(parent,name,p);g.localScale=scale;g.gameObject.AddComponent<MeshFilter>().sharedMesh=wedge;g.gameObject.AddComponent<MeshRenderer>().sharedMaterial=m;return g;
        }
    }
    public sealed class RetroWorld : MonoBehaviour {
        Transform stage;
        public Camera Cam{get;private set;}
        public RenderTexture PixelTarget{get;private set;}
        public FighterModel[] Models{get;private set;}
        public ImpactFX Effects{get;private set;}
        Light key,fill;
        Material[] stageMats;
        public bool Retro=true;
        public void Init(){
            var display=Geo.Node(transform,"Screen compositor",Vector3.zero).gameObject.AddComponent<Camera>();display.cullingMask=0;display.clearFlags=CameraClearFlags.SolidColor;display.backgroundColor=Color.black;display.depth=-100;
            var c=Geo.Node(transform,"Combat camera",new Vector3(0,3,-6));Cam=c.gameObject.AddComponent<Camera>();
            Cam.clearFlags=CameraClearFlags.SolidColor;Cam.fieldOfView=49;Cam.nearClipPlane=.1f;Cam.farClipPlane=65;Cam.allowHDR=false;Cam.allowMSAA=false;
            c.gameObject.AddComponent<AudioListener>();
            key=Geo.Node(transform,"Amber key",Vector3.zero).gameObject.AddComponent<Light>();key.type=LightType.Directional;key.color=new Color(1,.79f,.58f);key.intensity=1.22f;key.transform.rotation=Quaternion.Euler(48,-35,0);key.shadows=LightShadows.Hard;
            fill=Geo.Node(transform,"Blue rim",Vector3.zero).gameObject.AddComponent<Light>();fill.type=LightType.Directional;fill.color=new Color(.38f,.72f,1);fill.intensity=.72f;fill.transform.rotation=Quaternion.Euler(30,150,0);
            RenderSettings.ambientMode=UnityEngine.Rendering.AmbientMode.Flat;RenderSettings.ambientLight=new Color(.46f,.43f,.52f);
            QualitySettings.shadowResolution=ShadowResolution.Low;QualitySettings.shadowDistance=18;
            PixelTarget=new RenderTexture(640,360,24,RenderTextureFormat.ARGB32){filterMode=FilterMode.Point,name="Retro 640x360"};PixelTarget.Create();Cam.targetTexture=PixelTarget;
            Effects=gameObject.AddComponent<ImpactFX>();Effects.Init();
        }
        public void Build(FightSimulation sim){
            if(stage!=null){stage.gameObject.SetActive(false);Destroy(stage.gameObject);}
            if(stageMats!=null)foreach(var m in stageMats)Destroy(m);
            if(Models!=null)foreach(var m in Models){m.gameObject.SetActive(false);Destroy(m.gameObject);}
            Effects.Clear();
            stage=Geo.Node(transform,sim.Stage.Name,Vector3.zero);
            var p=sim.Stage;float r=p.Radius;
            Material floor=Geo.Mat(Geo.ColorOf(p.Floor)), dark=Geo.Mat(Geo.ColorOf(p.Floor)*.70f),metal=Geo.Mat(new Color(.12f,.15f,.19f)),accent=Geo.Mat(Geo.ColorOf(p.Accent),true),black=Geo.Mat(new Color(.05f,.067f,.09f));
            stageMats=new[]{floor,dark,metal,accent,black};
            Cam.backgroundColor=Geo.ColorOf(p.Sky);
            RenderSettings.fog=true;RenderSettings.fogColor=Cam.backgroundColor;RenderSettings.fogMode=FogMode.Linear;RenderSettings.fogStartDistance=13;RenderSettings.fogEndDistance=38;
            Geo.Prism(stage,"Arena slab",new Vector3(0,-.23f,0),new Vector3(r*2.25f,.44f,r*2.25f),floor);
            // Checker panels, raised ring and angular hazard lights.
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)if(new Vector2(x,z).magnitude<4.2f)
                Geo.Box(stage,"Floor panel",new Vector3(x*r/4.8f,.006f,z*r/4.8f),new Vector3(r/4.9f,.025f,r/4.9f),(x+z)%2==0?floor:dark);
            for(int n=0;n<24;n++){
                float a=n*Mathf.PI*2/24;
                Vector3 d=new Vector3(Mathf.Cos(a),0,Mathf.Sin(a));Vector3 at=d*(r+.02f);
                var rail=Geo.Box(stage,"Arena boundary",at+Vector3.up*.09f,new Vector3(r*.26f,.17f,.16f),metal);rail.rotation=Quaternion.LookRotation(d);
                var mark=Geo.Box(stage,"Boundary lamp",d*(r-.13f)+Vector3.up*.16f,new Vector3(r*.20f,.06f,.09f),accent);mark.rotation=rail.rotation;
                if(n%3==0){
                    var pillar=Geo.Prism(stage,"Pillar",d*(r+1.35f)+Vector3.up*1.85f,new Vector3(.75f,4.1f,.75f),metal);
                    Geo.Box(stage,"Pillar beacon",pillar.position-stage.position+Vector3.up*1.55f,new Vector3(.94f,.22f,.94f),accent);
                }
            }
            if(p.Name=="FOUNDRY 09"){
                for(int i=0;i<7;i++){
                    float x=-10+i*3.4f;float h=4+(i%3)*1.2f;
                    Geo.Box(stage,"Foundry furnace",new Vector3(x,h/2-1,10),new Vector3(2.6f,h,2.8f),black);
                    Geo.Box(stage,"Furnace slit",new Vector3(x,1.25f,8.56f),new Vector3(1.65f,1.2f,.07f),accent);
                    Geo.Box(stage,"Overhead beam",new Vector3(x,6.2f,7),new Vector3(.16f,.25f,6),metal);
                }
            }else if(p.Name=="NEON TRANSIT"){
                Geo.Box(stage,"Rail deck",new Vector3(0,-.6f,10),new Vector3(28,.6f,3),metal);
                for(int i=-4;i<=4;i++){Geo.Box(stage,"Train car",new Vector3(i*3.2f,1.1f,10),new Vector3(3,2.6f,2.35f),black);
                    for(int j=-1;j<=1;j++)Geo.Box(stage,"Train window",new Vector3(i*3.2f+j*.92f,1.63f,8.8f),new Vector3(.73f,.63f,.08f),accent);}
                Geo.Box(stage,"Transit canopy",new Vector3(0,4.1f,10),new Vector3(29,.24f,5),metal);
            }else{
                for(int i=-5;i<=5;i++){float x=i*2.2f;Geo.Prism(stage,"Court obelisk",new Vector3(x,1.9f,9.3f),new Vector3(.9f,4.1f,.9f),dark);
                    Geo.Box(stage,"Lantern",new Vector3(x,3.7f,9.3f),new Vector3(.65f,.32f,.65f),accent);}
                for(int i=0;i<3;i++)Geo.Box(stage,"Court stair",new Vector3(0,.15f+i*.24f,8.2f+i*.58f),new Vector3(9,.30f,1.5f),floor);
            }
            for(int i=0;i<20;i++){
                float a=i*Mathf.PI/10;Vector3 d=new Vector3(Mathf.Cos(a),0,Mathf.Sin(a));float h=3+((i*7)%5);
                Geo.Box(stage,"Distant skyline",d*(r+12)+Vector3.up*(h/2),new Vector3(2.5f,h,2.5f),black);
            }
            Models=new FighterModel[2];
            for(int i=0;i<2;i++){var model=Geo.Node(transform,sim.F[i].Profile.Name,Vector3.zero).gameObject.AddComponent<FighterModel>();model.Build(sim.F[i].Profile,i);Models[i]=model;model.Pose(sim.F[i],sim.Tick);}
            Track(sim,true);
        }
        public void Track(FightSimulation sim,bool snap=false){
            if(Models==null)return;
            for(int i=0;i<2;i++)Models[i].Pose(sim.F[i],sim.Tick);
            var a=sim.F[0].Position;var b=sim.F[1].Position;
            Vector3 center=new Vector3((a.X+b.X)*.5f,1.15f+(sim.F[0].Y+sim.F[1].Y)*.22f,(a.Z+b.Z)*.5f);
            V2 axis=(b-a).Unit;Vector3 side=new Vector3(axis.Z,0,-axis.X);
            float distance=Mathf.Clamp(5.35f+(b-a).Length*.55f,5.8f,12f);
            Vector3 target=center+side*distance+Vector3.up*1.6f;
            float smooth=snap?1:1-Mathf.Exp(-Time.unscaledDeltaTime*8);
            Cam.transform.position=Vector3.Lerp(Cam.transform.position,target,smooth);
            Cam.transform.rotation=Quaternion.Slerp(Cam.transform.rotation,Quaternion.LookRotation(center-Cam.transform.position),smooth);
        }
        void OnDestroy(){if(stageMats!=null)foreach(var m in stageMats)Destroy(m);if(PixelTarget!=null){PixelTarget.Release();Destroy(PixelTarget);}}
    }
}
