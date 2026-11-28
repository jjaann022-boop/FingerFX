package com.fingerfx.app;

import android.annotation.TargetApi;
import android.graphics.*;

/** Water surface: a wave train leaves the sensor and is lit from the side like a real surface. */
@TargetApi(33)
class Water {
    private static final String SRC =
        "uniform float2 origin; uniform float radius; uniform float time; uniform float fade;\n" +
        "layout(color) uniform half4 tint;\n" +
        "float hash(float2 p){ return fract(sin(dot(p,float2(127.1,311.7)))*43758.5453); }\n" +
        "float noise(float2 p){ float2 i=floor(p); float2 f=fract(p); f=f*f*(3.0-2.0*f);\n" +
        "  return mix(mix(hash(i),hash(i+float2(1.0,0.0)),f.x), mix(hash(i+float2(0.0,1.0)),hash(i+float2(1.0,1.0)),f.x), f.y); }\n" +
        "half4 main(float2 xy){\n" +
        "  float2 q=(xy-origin)/radius;\n" +
        "  float2 w=float2(noise(q*3.0+float2(time*2.0,0.0)), noise(q*3.0+float2(7.3,-time*2.0)))-0.5;\n" +
        "  float d=length(q+w*0.13);\n" +
        "  float front=1.5*(1.0-pow(1.0-time,2.2));\n" +
        "  float behind=front-d;\n" +
        "  float env=smoothstep(-0.04,0.07,behind)*exp(-max(behind,0.0)*2.3);\n" +
        "  float phase=behind*38.0+noise(q*5.0-time*3.0)*1.6;\n" +
        "  float height=sin(phase)*env;\n" +
        "  float slope=cos(phase)*env;\n" +
        "  float2 dir=q/max(length(q),0.001);\n" +
        "  float3 n=normalize(float3(dir*slope*1.5+w*env*0.9,1.0));\n" +
        "  float light=max(dot(n,normalize(float3(-0.45,-0.55,0.7))),0.0);\n" +
        "  float spec=pow(max(light,0.0001),24.0);\n" +
        "  float caustic=pow(max(1.0-abs(noise(q*7.0+w*2.0+time*2.5)*2.0-1.0),0.0001),7.0)*env;\n" +
        "  float crest=pow(max(height,0.0001),2.0);\n" +
        "  float3 deep=float3(tint.rgb)*0.35;\n" +
        "  float3 rgb=mix(deep,float3(tint.rgb),clamp(light*0.9+height*0.35,0.0,1.0));\n" +
        "  rgb=mix(rgb,float3(1.0),clamp(spec*0.85+caustic*0.5+crest*0.3,0.0,1.0));\n" +
        "  float a=env*(0.22+0.44*abs(slope))+spec*env*0.65+caustic*0.4+crest*0.25;\n" +
        "  a=clamp(a,0.0,0.9)*fade;\n" +
        "  return half4(half3(rgb*a),half(a));\n" +
        "}\n";

    private final RuntimeShader shader = new RuntimeShader(SRC);
    private final Paint paint = new Paint();

    void draw(Canvas c, float x, float y, float r, float t, float fade, int color, float w, float h) {
        shader.setFloatUniform("origin", x, y);
        shader.setFloatUniform("radius", r);
        shader.setFloatUniform("time", t);
        shader.setFloatUniform("fade", fade);
        shader.setColorUniform("tint", color);
        paint.setShader(shader);
        c.drawRect(0, 0, w, h, paint);
    }
}
