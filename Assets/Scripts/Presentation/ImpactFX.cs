using UnityEngine;
using IronRift.Core;

namespace IronRift.View {
    public sealed class ImpactFX:MonoBehaviour {
        sealed class Shard{public Transform T;public Vector3 Velocity;public float Life;}
        readonly Shard[] pool=new Shard[80];int next;
        Material hot,cool,electric;
        public void Init(){
            hot=Geo.Mat(new Color(1,.64f,.12f),true);cool=Geo.Mat(new Color(.32f,.8f,1),true);electric=Geo.Mat(new Color(1,.22f,.13f),true);
            for(int i=0;i<pool.Length;i++){Transform t=Geo.Prism(transform,"Impact shard",Vector3.zero,new Vector3(.06f,.22f,.06f),hot);pool[i]=new Shard{T=t};t.gameObject.SetActive(false);}
        }
        public void Clear(){foreach(var s in pool)if(s!=null){s.Life=0;s.T.gameObject.SetActive(false);}}
        public void Burst(Vector3 p,bool block,bool power,int count=13){
            for(int i=0;i<count;i++){Shard s=pool[(next++)%pool.Length];s.T.gameObject.SetActive(true);s.T.position=p;
                s.T.GetComponent<Renderer>().sharedMaterial=block?cool:power?electric:hot;
                Vector3 dir=Random.onUnitSphere;dir.y=Mathf.Abs(dir.y)*.8f+.2f;s.Velocity=dir*Random.Range(2.5f,6f);s.Life=Random.Range(.17f,.36f);s.T.rotation=Quaternion.LookRotation(dir);s.T.localScale=new Vector3(.06f,power?.38f:.22f,.06f);}
        }
        void Update(){float dt=Time.unscaledDeltaTime;foreach(Shard s in pool)if(s!=null&&s.Life>0){s.Life-=dt;s.Velocity+=Vector3.down*10*dt;s.T.position+=s.Velocity*dt;if(s.Life<=0)s.T.gameObject.SetActive(false);}}
    }
}
