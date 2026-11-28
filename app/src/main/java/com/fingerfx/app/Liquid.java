package com.fingerfx.app;

import android.annotation.TargetApi;
import android.graphics.*;

/** سائل مضيء: مسافة مشوّهة بضجيج متحرك مع حواف لامعة */
@TargetApi(33)
class Liquid {
    private static final String SRC =
        "uniform float2 origin; uniform float radius; uniform float time; uniform float fade;\n" +
        "uniform float rainbow; layout(color) uniform half4 colorA; layout(color) uniform half4 colorB;\n" +
        "float hash(float2 p){ return fract(sin(dot(p,float2(127.1,311.7)))*43758.5453); }\n" +
        "float noise(float2 p){ float2 i=floor(p); float2 f=fract(p); f=f*f*(3.0-2.0*f);\n" +
        "  return mix(mix(hash(i),hash(i+float2(1,0)),f.x), mix(hash(i+float2(0,1)),hash(i+float2(1,1)),f.x), f.y); }\n" +
        "half4 main(float2 xy){\n" +
        "  float2 q=(xy-origin)/radius; float s=time*3.0;\n" +
        "  float2 w=float2(noise(q*2.6+float2(s,0.0)), noise(q*2.6+float2(5.2,-s)))-0.5;\n" +
        "  float2 z=q+w*0.55; float dist=length(z);\n" +
        "  float front=1.25*(1.0-pow(1.0-time,3.0));\n" +
        "  float body=1.0-smoothstep(front-0.18,front,dist);\n" +
        "  float k=(dist-front+0.07)*13.0; float rim=exp(-k*k);\n" +
        "  float n=noise(z*4.2-float2(s*0.8,s*0.5));\n" +
        "  float veins=pow(1.0-abs(n*2.0-1.0),5.0);\n" +
        "  float3 base=mix(float3(colorA.rgb),float3(colorB.rgb),clamp(n*1.4-0.2,0.0,1.0));\n" +
        "  if(rainbow>0.5) base=0.55+0.45*cos(6.2831*(dist*0.8-time+n*0.35)+float3(0.0,2.09,4.18));\n" +
        "  float3 rgb=mix(base,float3(1.0),clamp(rim*0.7+veins*body*0.55,0.0,1.0));\n" +
        "  float a=clamp(body*(0.22+0.35*dist/max(front,0.01)+0.3*veins)+rim*0.85,0.0,0.94)*fade;\n" +
        "  return half4(half3(rgb*a),half(a));\n" +
        "}\n";

    private final RuntimeShader shader = new RuntimeShader(SRC);
    private final Paint paint = new Paint();

    void draw(Canvas c, float x, float y, float r, float t, float fade, int a, int b, boolean rainbow, float w, float h) {
        shader.setFloatUniform("origin", x, y);
        shader.setFloatUniform("radius", r);
        shader.setFloatUniform("time", t);
        shader.setFloatUniform("fade", fade);
        shader.setFloatUniform("rainbow", rainbow ? 1f : 0f);
        shader.setColorUniform("colorA", a);
        shader.setColorUniform("colorB", b);
        paint.setShader(shader);
        c.drawRect(0, 0, w, h, paint);
    }
}
