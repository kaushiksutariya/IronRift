Shader "IronRift/RetroGlow" {
    Properties { _Color ("Glow", Color) = (1,.3,.1,1) }
    SubShader {
        Tags {"RenderType"="Opaque"}
        Pass {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            fixed4 _Color;
            struct V { float4 vertex:POSITION; };
            struct F { float4 pos:SV_POSITION; };
            F vert(V v) { F o; o.pos=UnityObjectToClipPos(v.vertex); return o; }
            fixed4 frag(F i):SV_Target { return _Color; }
            ENDCG
        }
    }
}
