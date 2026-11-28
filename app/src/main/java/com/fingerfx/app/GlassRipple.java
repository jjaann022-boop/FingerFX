package com.fingerfx.app;

import android.annotation.TargetApi;
import android.graphics.*;

/**
 * Colourless water ripple: a few raised rings lit from the upper left. Only light and
 * shade are drawn, so whatever is on screen stays visible underneath.
 */
@TargetApi(33)
class GlassRipple {
    private static final String SRC =
        "uniform float2 origin; uniform float radius; uniform float time;\n" +
        "float ease(float v){ v=1.0-clamp(v,0.0,1.0); return 1.0-v*v*v; }\n" +
        // x = slope of one smooth ring-shaped bump, y = its height
        "float2 ring(float d, float at, float width){ float k=(d-at)/width; float g=exp(-k*k); return float2(-k*g*2.33, g); }\n" +
        "half4 main(float2 xy){\n" +
        "  float2 q=(xy-origin)/radius; float d=length(q);\n" +
        "  float2 dir=q/max(d,0.001);\n" +
        "  float a1=ease(time*1.15), a2=ease(time*1.15-0.12), a3=ease(time*1.15-0.27);\n" +
        "  float2 s=ring(d,1.05*a1,0.050+0.035*time)*step(0.001,a1)\n" +
        "        +ring(d,0.86*a2,0.040+0.030*time)*0.85*step(0.001,a2)\n" +
        "        +ring(d,0.62*a3,0.030+0.025*time)*0.55*step(0.001,a3);\n" +
        "  float facing=dot(dir,float2(-0.6,-0.8));\n" +
        "  float lit=s.x*(0.35+0.65*facing);\n" +
        "  float light=max(lit,0.0)*0.62+pow(max(abs(s.x),0.0001),4.0)*0.22+s.y*0.07;\n" +
        "  float shade=max(-lit,0.0)*0.34;\n" +
        "  float fade=smoothstep(0.0,0.05,time)*(1.0-smoothstep(0.45,1.0,time));\n" +
        "  light=clamp(light*fade,0.0,0.85); shade=clamp(shade*fade,0.0,0.5);\n" +
        "  float alpha=light+shade*(1.0-light);\n" +
        "  float3 rgb=float3(light)+float3(0.05,0.10,0.22)*shade*(1.0-light);\n" +
        "  return half4(half3(rgb),half(alpha));\n" +
        "}\n";

    private final RuntimeShader shader = new RuntimeShader(SRC);
    private final Paint paint = new Paint();

    void draw(Canvas c, float x, float y, float r, float t, float w, float h) {
        shader.setFloatUniform("origin", x, y);
        shader.setFloatUniform("radius", r);
        shader.setFloatUniform("time", t);
        paint.setShader(shader);
        c.drawRect(0, 0, w, h, paint);
    }
}
