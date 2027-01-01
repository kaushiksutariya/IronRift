using UnityEngine;

namespace IronRift.View {
    // Original synthesized one-shot effects (not music); no asset downloads or audio permissions.
    public sealed class ArcadeAudio:MonoBehaviour {
        AudioSource source;
        AudioClip punch,block,swish,heavy,round;
        public void Init(){
            source=gameObject.AddComponent<AudioSource>();source.playOnAwake=false;source.spatialBlend=0;
            punch=Make("Impact",.19f,95,.65f,800,1);block=Make("Guard",.13f,270,.40f,1800,2);swish=Make("Swing",.13f,450,.15f,900,3);heavy=Make("Power impact",.46f,51,.8f,650,4);round=Make("Round cue",.30f,660,.12f,0,5);
        }
        static AudioClip Make(string n,float duration,float f,float noise,float sweep,int seed){
            const int sampleRate=22050;int length=(int)(duration*sampleRate);var data=new float[length];var rng=new System.Random(seed);float phase=0;
            for(int i=0;i<length;i++){float t=i/(float)sampleRate;float age=t/duration;phase+=2*Mathf.PI*(f+sweep*Mathf.Exp(-t*22))/sampleRate;
                float env=Mathf.Min(1,t*140)*Mathf.Pow(1-age,2.8f);
                data[i]=Mathf.Clamp((Mathf.Sin(phase)*.56f+(float)(rng.NextDouble()*2-1)*noise)*env,-.95f,.95f);}
            var clip=AudioClip.Create(n,length,1,sampleRate,false);clip.SetData(data,0);return clip;
        }
        public void Swing(){source.PlayOneShot(swish,.22f);}public void Hit(bool power){source.PlayOneShot(power?heavy:punch,.65f);}public void Guard(){source.PlayOneShot(block,.58f);}public void Round(){source.PlayOneShot(round,.6f);}
        public void Volume(float v){source.volume=v;}
    }
}
