package app.schweizerle.extension.beeper;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.os.SystemClock;

/** Light ribbons shared by the chat and the studio. */
public final class Opal {
    public static final String SCENE = "opal";
    static final String LIGHT =
            "uniform float uPhase, uLight;\n"
            + "float3 opal(float2 uv, float t) {\n"
            + "    float2 p = uv - .5;\n"
            + "    float x = p.x + .21 * sin(t) - .52 * p.y;\n"
            + "    float y = p.y + .08 * cos(t);\n"
            + "    float a = y + .24 * sin(3.35*x + .45*sin(t)) + .09*x;\n"
            + "    float b = y - .42 + .6*x*x + .13*cos(3.*x + t);\n"
            + "    float k = .5 + .5 * sin(4.*x + .55*cos(t));\n"
            + "    float3 blue = float3(.13,.49,.79);\n"
            + "    float3 pearl = mix(float3(.29,.82,.83),float3(.86,.59,.9),k);\n"
            + "    float3 dusk = mix(float3(.035,.07,.155),float3(.16,.095,.24),k);\n"
            + "    float3 col = dusk + blue*.42*(1.-smoothstep(.0,.48,abs(a+.08)));\n"
            + "    float w = .032 + .16*k;\n"
            + "    float fold = smoothstep(-.003,.003,a) * (1.-smoothstep(.0,w,a));\n"
            + "    float glow = (1.-smoothstep(.0,.055,abs(a)));\n"
            + "    col += pearl * (.39*fold+.105*glow);\n"
            + "    float fillet = a-.005-.025*k;\n"
            + "    col += pearl * .32*(1.-smoothstep(.0,.002,abs(fillet))) * k;\n"
            + "    float f = b - .15*a;\n"
            + "    float rim = (1.-smoothstep(.0,.008,abs(f)));\n"
            + "    float3 copper = mix(float3(.94,.51,.39),pearl,k);\n"
            + "    float curve = (1.-smoothstep(.0,.23,abs(f))) * smoothstep(-.007,.014,f);\n"
            + "    col = mix(col, dusk, .68*smoothstep(-.02,.04,f));\n"
            + "    col += copper * (.31*curve+.16*rim);\n"
            + "    float far = a+.48-.24*x;\n"
            + "    col += pearl * .22*smoothstep(-.005,.0,far)*(1.-smoothstep(.0,.24,far));\n"
            + "    return col;\n"
            + "}\n";
    static final String SOURCE = LIGHT
            + "uniform float2 iResolution,uWindow; uniform float iTime, uDay; uniform float3 uBase;\n"
            + "half4 main(float2 p) {\n"
            + "    p.y += uWindow.y - iResolution.y;\n"
            + "    float2 uv = p/max(uWindow,float2(1));\n"
            + "    float3 film = opal(uv,uPhase+0.*iTime);\n"
            // By day the ribbons are pigment on paper: each takes its complement away from the base.
            + "    float3 glow = max(film-float3(.075,.082,.17),float3(0));\n"
            + "    float3 pastel = uBase - 1.25*(max(glow.r,max(glow.g,glow.b))-glow) - .05*glow;\n"
            + "    film = mix(film,clamp(pastel,0.,1.),uDay);\n"
            + "    float grain = fract(52.982 * fract(dot(p,float2(.06711,.00584))))-.5;\n"
            + "    return half4(mix(uBase,film+.022*grain,uLight),1);\n"
            + "}";

    private final RuntimeShader shader = new RuntimeShader(SOURCE);
    private final Paint brush = new Paint();

    static void light(RuntimeShader target, float strength, boolean drift) {
        target.setFloatUniform("uPhase", Landscape.motion(drift)
                ? (float) ((SystemClock.uptimeMillis() % 36000L) * (2 * Math.PI / 36000)) : 0f);
        target.setFloatUniform("uLight", strength);
    }

    static void uniforms(RuntimeShader target, float w, float h, int base, float opacity, boolean drift) {
        light(target, opacity, drift);
        target.setFloatUniform("uWindow",w,h);
        target.setFloatUniform("uDay",SchemeColors.isDark(base) ? 0f : 1f);
        target.setFloatUniform("uBase",Color.red(base)/255f,Color.green(base)/255f,Color.blue(base)/255f);
    }

    public void draw(Canvas canvas, float w, float h, int base, float opacity, boolean motion) {
        shader.setFloatUniform("iResolution",w,h);
        shader.setFloatUniform("iTime",0f);
        uniforms(shader,w,h,base,opacity,motion);
        brush.setShader(shader);
        canvas.drawRect(0,0,w,h,brush);
    }
}
