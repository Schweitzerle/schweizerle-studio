package app.schweizerle.extension.beeper;

/**
 * The decors of the inbox as light and material. Every shader works in dp and draws either a row
 * around its profile picture or, with a picture radius of zero, the header above the list.
 */
final class DecorShaders {
    private DecorShaders() {
    }

    /** uBox: width, height, radius of the picture, 0. uMode: amount, seed 0..1, day, unread. */
    static final String COMMON = """
            uniform float4 uBox;
            uniform float2 uEye;
            uniform float4 uMode;
            uniform float3 uTone;
            uniform float3 uEcho;
            uniform float3 uBase;
            float hash(float2 p) {
                float3 q = fract(p.xyx * .1031);
                q += dot(q, q.yzx + 33.33);
                return fract((q.x + q.y) * q.z);
            }
            float noise(float2 p) {
                float2 i = floor(p), f = fract(p);
                f = f * f * (3. - 2. * f);
                return mix(mix(hash(i), hash(i + float2(1., 0.)), f.x),
                        mix(hash(i + float2(0., 1.)), hash(i + float2(1., 1.)), f.x), f.y);
            }
            float fbm(float2 p) {
                return .54 * noise(p) + .28 * noise(p * 2.1 + 7.) + .18 * noise(p * 4.3 + 19.);
            }
            half4 ink(float3 rgb, float a) {
                a = clamp(a, 0., 1.);
                return half4(clamp(rgb, 0., 1.) * a, a);
            }
            half4 over(half4 below, half4 above) {
                return above + below * (1. - above.a);
            }
            float3 vivid(float3 c, float s) {
                float3 out3 = max(mix(float3(dot(c, float3(.3, .59, .11))), c, s), 0.);
                return out3 / max(max(out3.r, max(out3.g, out3.b)), .001);
            }
            // The words of a row stay calm. Light gathers at the picture and at the far edge.
            float calm(float2 p) {
                if (uBox.z <= 0.) return smoothstep(.34, .60, p.x / uBox.x) * .9 + .1;
                float right = smoothstep(uBox.x - 96., uBox.x - 6., p.x);
                return 1. - .78 * smoothstep(uEye.x + uBox.z + 2., uEye.x + uBox.z + 46., p.x) * (1. - .55 * right);
            }
            // Light that would be cut off at the next row fades out before it.
            float fade(float2 p) {
                return uBox.z <= 0. ? 1. : smoothstep(-2., 13., p.y) * smoothstep(-2., 13., uBox.y - p.y);
            }
            float seedOf(float n) {
                return hash(float2(uMode.y * 91.7 + n * 3.1, n * 7.7 + 1.3));
            }
            """;

    /** A glass tube around the picture. It burns for unread chats and is only glass for the others. */
    static final String NEON = COMMON + """
            float bend(float2 p, out float end) {
                if (uBox.z <= 0.) {
                    float x = clamp(p.x, 20., uBox.x - 20.);
                    end = min(p.x - 20., uBox.x - 20. - p.x);
                    return length(p - float2(x, uBox.y - 8.));
                }
                float turn = 1.05 + .5 * seedOf(1.), open = .34, r = uBox.z + 4.6;
                float2 a = p - uEye, dir = float2(cos(turn), sin(turn));
                float2 q = float2(dot(a, dir), abs(dot(a, float2(-dir.y, dir.x))));
                float2 tip = r * float2(cos(open), sin(open));
                float angle = atan(q.y, q.x);
                end = (angle - open) * r;
                return angle < open ? length(q - tip) : abs(length(q) - r);
            }
            half4 main(float2 p) {
                float end, on = uBox.z <= 0. ? 1. : uMode.w, day = uMode.z;
                float d = bend(p, end);
                float run = uBox.z <= 0. ? p.x / uBox.x : clamp((p.y - uEye.y) / uBox.z * .5 + .5, 0., 1.);
                float3 gas = vivid(mix(uTone, uEcho, run), 2.1);
                float cap = smoothstep(4.6, 3.6, end);
                float halo = (.62 * exp(-d / 2.6) + .30 * exp(-d / 9.) + .13 * exp(-d / 30.)) * on * fade(p)
                        * smoothstep(-4., uBox.z <= 0. ? 70. : 12., end + (uBox.z <= 0. ? 0. : 5.));
                half4 c = ink(mix(gas, gas * .82, day), halo * mix(1., .72, day));
                float tube = smoothstep(2.05, 1.35, d);
                float3 off = mix(uBase, mix(float3(1.), float3(.25, .3, .36), day), .30);
                c = over(c, ink(mix(off, gas, on), tube * mix(.55, 1., on)));
                float core = smoothstep(1.35, .25, d) * on * (1. - cap);
                c = over(c, ink(mix(gas, float3(1.), .86 - .35 * day), core));
                // Unlit glass still catches the light of the room.
                float shine = smoothstep(.55, .1, abs(d - .75)) * smoothstep(.25, -.7, (p.y - uEye.y) / max(uBox.z, 1.));
                c = over(c, ink(float3(1.), shine * .38 * (1. - on)));
                c = over(c, ink(mix(uBase, float3(.36, .38, .42), .7), tube * cap));
                return c * clamp(uMode.x * 1.35, 0., 1.);
            }
            """;

    /** A small planet circles the picture and pulls its trail behind it. The header holds the moon. */
    static final String ASTRAL = COMMON + """
            half4 orb(float2 q, float r, float2 sun, float3 color, float rough) {
                float l = length(q);
                float inside = smoothstep(r + .35, r - .35, l);
                float2 f = q / r;
                float3 n = float3(f, sqrt(max(0., 1. - dot(f, f))));
                float3 s = normalize(float3(sun, .18));
                float lit = smoothstep(-.10, .42, dot(n, s)) * rough + (1. - rough) * (.55 + .45 * dot(n, s));
                float relief = mix(1., .62 + .62 * fbm(q * 4.2 / r + 3.), rough);
                float3 rgb = color * (lit * relief) + color * mix(.085, .34, uMode.z) + float3(.03, .04, .08) * (1. - lit);
                return ink(rgb, inside);
            }
            float star(float2 p, float cell, float n) {
                float2 id = floor(p / cell), f = (fract(p / cell) - .5) * cell;
                float pick = hash(id + n + uMode.y * 57.);
                float2 at = (float2(hash(id + n + 4.), hash(id + n + 9.)) - .5) * cell * .7;
                float size = .30 + .75 * pow(hash(id + n + 2.), 5.);
                float2 q = f - at;
                float d = length(q);
                float ray = exp(-abs(q.x) * 5.) * exp(-abs(q.y) * .9) + exp(-abs(q.y) * 5.) * exp(-abs(q.x) * .9);
                return step(.60, pick) * (smoothstep(size + .35, size - .35, d) + .30 * exp(-d / (1.5 * size)) + .55 * ray * step(.86, size));
            }
            half4 main(float2 p) {
                float day = uMode.z;
                float3 gold = mix(float3(1., .85, .58), float3(.58, .36, .10), day);
                float3 tone = mix(vivid(uTone, 1.35), gold, .35);
                float2 a = p - uEye;
                bool head = uBox.z <= 0.;
                float cloud = fbm(p * .021 + uMode.y * 31.) * fbm(p * .045 + 9.);
                float reach = head ? .8 * smoothstep(0., 30., uBox.y - p.y) : exp(-max(length(a) - uBox.z, 0.) / 40.);
                half4 c = ink(mix(tone, uEcho, .5), cloud * .75 * fade(p) * reach * calm(p) * mix(1., .6, day));
                float field = star(p, 15., 0.) * .8 + star(p + 5., 27., 40.);
                c = over(c, ink(mix(gold, day > .5 ? gold : float3(1.), .45), field * calm(p) * mix(.95, .8, day)));
                if (head) {
                    float2 q = p - float2(uBox.x * .64, uBox.y * .54);
                    float d = length(q);
                    c = over(c, ink(gold, (.34 * exp(-max(d - 13., 0.) / 7.) + .10 * exp(-max(d - 13., 0.) / 30.) * smoothstep(0., 26., uBox.y - p.y)) * mix(1., .5, day)));
                    float2 tilt = float2(q.x * .966 + q.y * .259, q.y * .966 - q.x * .259);
                    float ring = abs(length(tilt / float2(52., 13.)) - 1.) * 13.;
                    float side = .5 + .5 * tilt.x / 52.;
                    if (tilt.y < 0.) c = over(c, ink(gold, smoothstep(.9, .15, ring) * .75 * side));
                    c = over(c, orb(q, 13., float2(-.86, -.35), mix(float3(1., .94, .82), gold, day * .75), 1.));
                    if (tilt.y >= 0.) c = over(c, ink(gold, smoothstep(.9, .15, ring) * .9 * side));
                    return c * uMode.x;
                }
                for (int i = 0; i < 2; i++) {
                    float k = float(i), turn = (seedOf(2. + k) - .5) * 1.1 + k * 1.35;
                    float2 axis = float2(uBox.z + 10. - 4. * k, uBox.z * (.42 + .22 * k));
                    float2 q = float2(a.x * cos(turn) + a.y * sin(turn), a.y * cos(turn) - a.x * sin(turn));
                    float e = length(q / axis), slope = length(q / (axis * axis));
                    float d = abs(e * (e - 1.) / max(slope, .001));
                    float angle = atan(q.y / axis.y, q.x / axis.x) / 6.28318, home = k < .5 ? .04 : .47;
                    float behind = fract(angle - home);
                    float trail = pow(1. - behind, 1.7);
                    float width = .28 + .75 * trail;
                    c = over(c, ink(mix(gold, tone, k * .7), smoothstep(width + .4, width - .25, d) * (.16 + .84 * trail)));
                    c = over(c, ink(gold, exp(-d / 2.4) * trail * .26));
                    float2 at = q - axis * float2(cos(home * 6.28318), sin(home * 6.28318));
                    float size = 3.1 - 1.2 * k;
                    c = over(c, ink(gold, .55 * exp(-length(at) / 3.4)));
                    c = over(c, orb(at, size, float2(.35, -.75), mix(gold, float3(1.), .45 * (1. - day)), 0.));
                }
                return c * uMode.x;
            }
            """;

    /** Sunlight on the sea floor: a net of bright lines where the waves focus it. */
    static final String REEF = COMMON + """
            // Distance to the borders of drifting cells. Waves focus the light along such borders.
            float net(float2 p) {
                float2 id = floor(p), f = fract(p);
                float first = 8., next = 8.;
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        float2 g = float2(float(x), float(y));
                        float h = hash(id + g + 11.) * 6.283;
                        float2 q = g + .5 + .42 * float2(cos(h), sin(h * 1.7 + 1.)) - f;
                        float d = dot(q, q);
                        if (d < first) { next = first; first = d; } else if (d < next) { next = d; }
                    }
                }
                return sqrt(next) - sqrt(first);
            }
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float3 sea = mix(float3(.30, .95, .92), float3(.0, .50, .58), day);
                sea = mix(sea, vivid(uTone, 1.2), .18);
                float2 q = float2(p.x * .040, p.y * .058) + float2(uMode.y * 40., 3.);
                q += .85 * float2(noise(p * .045), noise(p * .045 + 40.));
                float wide = net(q), thin = net(q * 1.7 + 5.), blue = net(q + .035);
                float light = .85 * exp(-wide * 15.) + .30 * exp(-wide * 4.5) + .35 * exp(-thin * 11.);
                float edge = .85 * exp(-blue * 13.) + .30 * exp(-blue * 4.);
                float depth = head ? smoothstep(uBox.y, 0., p.y) : .35 + .65 * p.y / uBox.y;
                float show = (head ? calm(p) : pow(calm(p), 1.5) * fade(p)) * depth * smoothstep(.22, .72, fbm(p * .020 + uMode.y * 9.)) * mix(1., .85, day);
                half4 c = ink(sea, (head ? .20 * (1. - p.y / uBox.y) : .15 * fade(p)) * calm(p));
                // The two offsets split the light a little, like water does.
                c = over(c, ink(mix(sea, float3(day > .5 ? sea : float3(1.)), .15), edge * show * .40));
                c = over(c, ink(mix(sea, float3(day > .5 ? sea * .8 : float3(1.)), .62), light * show * .74));
                if (head) {
                    float2 sun = p - float2(uBox.x * .74, -46.);
                    float angle = atan(sun.x, sun.y);
                    float shaft = pow(noise(float2(angle * 9. + 3., 1.)), 2.) + .5 * pow(noise(float2(angle * 23., 5.)), 3.);
                    c = over(c, ink(mix(sea, float3(1.), .5 * (1. - day)), shaft * .55 * calm(p) * (1. - .75 * p.y / uBox.y)));
                }
                return c * uMode.x;
            }
            """;

    /** Snow that has settled: a drift along the lower edge and a cap on the picture. */
    static final String SNOW = COMMON + """
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float x = p.x + uMode.y * 400.;
                float tall = head ? 9. : 7.5;
                float line = uBox.y - (1.2 + tall * pow(noise(float2(x * .017, 2.)), 1.5) + 1.7 * noise(float2(x * .06, 8.)));
                line -= head ? 0. : 5. * exp(-pow((p.x - uEye.x + 4.) / 30., 2.));
                float drift = p.y - line;
                float slope = (noise(float2((x + 2.) * .06, 8.)) - noise(float2((x - 2.) * .06, 8.))) * 1.6
                        + (noise(float2((x + 2.) * .017, 2.)) - noise(float2((x - 2.) * .017, 2.))) * 3.5;
                float cap = -9., high = 0.;
                if (!head) {
                    float2 a = p - uEye;
                    float angle = atan(a.x, -a.y) + .16 * (seedOf(3.) - .5);
                    high = 5.2 * smoothstep(1.02, .25, abs(angle + .06 * sin(angle * 9. + uMode.y * 20.)))
                            * (.82 + .3 * noise(float2(angle * 4. + 9., uMode.y * 9.)));
                    cap = uBox.z + high - length(a);
                    if (length(a) < uBox.z - 3. || a.y > 0.) cap = -9.;
                }
                float body = max(drift, cap);
                float cover = smoothstep(-.35, .55, body);
                float3 shade = mix(float3(.52, .64, .84), float3(.66, .76, .90), day);
                float3 snow = mix(shade, float3(1.), smoothstep(4.2, .0, body) * .82 + .18 - .55 * clamp(slope, -.2, 1.));
                float grain = hash(floor(p * 3.) + 3.);
                snow += (grain - .5) * .07;
                float spark = step(.988, hash(floor(p * 1.6) + uMode.y * 9.)) * cover;
                half4 c = ink(mix(float3(.55, .72, 1.), float3(.30, .46, .70), day), exp(-max(-drift, 0.) / 9.) * .15);
                // A thin blue contour keeps the drift visible on a white page.
                c = over(c, ink(float3(.36, .50, .72), smoothstep(1.4, 0., abs(body + .2)) * .55 * day * max(smoothstep(.4, 1.8, high), step(cap, drift))));
                c = over(c, ink(snow, cover * .96));
                c = over(c, ink(float3(1.), spark * .9));
                float quiet = head ? 1. : 1. - .30 * smoothstep(uEye.x + 60., uEye.x + 130., p.x);
                return c * uMode.x * quiet;
            }
            """;

    /** Glowing coal below the row. It lights the picture from underneath. */
    static final String EMBER = COMMON + """
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float x = p.x + uMode.y * 300.;
                float heat = smoothstep(.20, .80, .5 + .27 * sin(x * .037) + .17 * sin(x * .083 + 2.) + .10 * sin(x * .191 + 5.));
                heat *= head ? 1. : 1. - .62 * smoothstep(uEye.x + 40., uEye.x + 150., p.x);
                float seam = uBox.y - 1.6 - 1.8 * noise(float2(x * .09, 7.)) - .9 * noise(float2(x * .31, 2.));
                float d = p.y - seam;
                float crack = exp(-abs(d) / (.45 + .75 * heat));
                float2 v = float2(x * .13 + p.y * .05, p.y * .21 - x * .03);
                v += .9 * float2(noise(v * 1.3), noise(v * 1.3 + 9.));
                float vein = pow(1. - abs(2. * fbm(v) - 1.), 11.) * smoothstep(11., 1., -d);
                float rise = exp(-max(-d, 0.) / (5. + 13. * heat));
                float smoke = .62 + .38 * fbm(float2(x * .03 + .05 * p.y, p.y * .05 + 2.));
                float3 deep = mix(float3(.86, .16, .05), float3(.80, .22, .05), day);
                float3 hot = mix(float3(1., .55, .16), float3(.95, .42, .06), day);
                half4 c = ink(deep, rise * (head ? 1. : smoothstep(0., 20., p.y)) * heat * smoke * mix(.62, .38, day));
                c = over(c, ink(mix(deep, hot, .6), vein * heat * .55));
                c = over(c, ink(mix(hot, float3(1., .93, .70), heat * crack * (1. - day)), crack * (.18 + .82 * heat)));
                if (!head) {
                    float2 a = p - uEye;
                    float ring = abs(length(a) - uBox.z - 1.6), low = smoothstep(-.15, 1., a.y / max(length(a), 1.));
                    c = over(c, ink(hot, (.75 * smoothstep(1.3, .2, ring) + .34 * exp(-ring / 3.2)) * low * (.45 + .55 * heat)));
                }
                return c * uMode.x;
            }
            """;

    /** A meadow at night. Blades of grass stand along the lower edge, two of them in the light. */
    static final String MEADOW = COMMON + """
            half4 blades(float2 p, float cell, float tall, float n, float3 dark3, float3 light, float2 lampA, float2 lampB) {
                half4 c = half4(0.);
                float up = uBox.y - p.y;
                for (int i = -2; i <= 2; i++) {
                    float id = floor(p.x / cell) + float(i);
                    float r = hash(float2(id + uMode.y * 77., n)), s = hash(float2(id, n + 5. + uMode.y));
                    float size = tall * (.35 + .75 * r * r + .35 * s);
                    float t = clamp(up / size, 0., 1.);
                    float root = (id + .2 + .6 * s) * cell, lean = (r - .5) * 1.5 * size * .62;
                    float x = root + lean * t * t;
                    float wide = (.95 + .55 * s) * (1. - t * t);
                    float in1 = smoothstep(wide + .32, wide - .32, abs(p.x - x)) * step(up, size);
                    float glow = exp(-length(p - lampA) / 13.) + .8 * exp(-length(p - lampB) / 13.);
                    float side = .6 + .4 * smoothstep(-wide, wide, (p.x - x) * sign(lampA.x - p.x));
                    c = over(c, ink(mix(dark3, light, clamp(glow * side * 1.15, 0., .9)) * (.72 + .4 * t), in1));
                }
                return c;
            }
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float3 lamp = mix(float3(.86, 1., .42), float3(.62, .66, .05), day);
                float3 leaf = mix(mix(uBase, float3(.16, .34, .22), .62), float3(.50, .66, .47), day);
                float2 a = head ? float2(uBox.x * (.44 + .1 * seedOf(1.)), uBox.y - 21.)
                        : uEye + float2((uBox.z + 9.) * (seedOf(1.) > .5 ? 1. : -1.), 6. + 10. * seedOf(2.));
                float2 b = float2(uBox.x * (head ? .80 : .86 + .1 * seedOf(4.)), uBox.y - (head ? 33. : 15. + 8. * seedOf(5.)));
                float da = length(p - a), db = length(p - b);
                float near = exp(-da / 9.) + .75 * exp(-db / 9.), far = exp(-da / 30.) + .7 * exp(-db / 30.);
                half4 c = ink(lamp, (near * .50 + far * .20 * (head ? 1. : smoothstep(0., 20., p.y))) * mix(1., .75, day));
                float field = head ? 1. : 1. - .72 * smoothstep(uEye.x + 24., uEye.x + 92., p.x) * (1. - smoothstep(uBox.x - 90., uBox.x - 10., p.x));
                float tall = (head ? 25. : 17.) * field;
                c = over(c, blades(p, 7.5, tall, 3., mix(leaf, uBase, .45), lamp, a, b) * mix(.8, .5, day));
                c = over(c, blades(p + 3., 5.4, tall * .78, 11., leaf, lamp, a, b) * mix(1., .62, day));
                float2 q = p - a, r = p - b;
                float core = smoothstep(1.9, .7, length(q * float2(1., 1.25))) + smoothstep(1.6, .6, length(r * float2(1., 1.25)));
                c = over(c, ink(mix(lamp, float3(1., 1., .86), .75 * (1. - day)), core));
                return c * uMode.x;
            }
            """;

    /** Light from the upper left on a surface whose height is in the tile. */
    private static final String RELIEF = """
            uniform shader uTile;
            float2 slope(float2 p) {
                return float2(uTile.eval(p + float2(.7, 0.)).r - uTile.eval(p - float2(.7, 0.)).r,
                        uTile.eval(p + float2(0., .7)).r - uTile.eval(p - float2(0., .7)).r);
            }
            float box(float2 p, float2 inset, float r) {
                float2 q = abs(p - .5 * uBox.xy) - .5 * uBox.xy + inset + r;
                return length(max(q, 0.)) + min(max(q.x, q.y), 0.) - r;
            }
            """;

    /** Handmade paper: torn edges with a bright fibre rim, resting on a soft shadow. */
    static final String PAPER = COMMON + RELIEF + """
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float2 s = p + uMode.y * 200.;
                float tear = 1.7 * (noise(s * .13) - .5) + 1.5 * (noise(s * .42 + 5.) - .5) + .9 * (noise(s * 1.3) - .5);
                float d = head ? p.y - uBox.y + 7. : box(p, float2(8., 4.), 5.);
                float shadow = head ? d : box(p - float2(.6, 2.2), float2(8., 4.), 5.);
                float edge = d + tear, inner = d + tear * .55 + .5 + 2.1 * pow(noise(s * .17 + 3.), 1.6);
                float3 sheet = mix(mix(uBase, float3(.98, .90, .78), .115), float3(.995, .975, .935), day);
                sheet = mix(sheet, uTone, .07);
                float light = dot(slope(s * 1.), float2(-.62, -.78));
                float cloud = fbm(s * .035) - .5;
                float3 rgb = sheet * (1. + light * mix(1.15, .42, day) + cloud * mix(.26, .05, day));
                float3 fibre = mix(mix(uBase, float3(1., .95, .86), .27), float3(1.), day);
                half4 c = ink(float3(.0, .0, .02), smoothstep(6.5, -2., shadow) * mix(.44, .20, day));
                c = over(c, ink(fibre * (1. + light * .6), smoothstep(.45, -.45, edge)));
                c = over(c, ink(rgb, smoothstep(.5, -.5, inner)));
                return c * uMode.x;
            }
            """;

    /** Pressed wool with the picture sewn on. Every stitch is a thread with its own light and shadow. */
    static final String FELT = COMMON + RELIEF + """
            half4 main(float2 p) {
                float day = uMode.z;
                bool head = uBox.z <= 0.;
                float d = head ? p.y - uBox.y + 5. : box(p, float2(7., 3.5), 13.);
                float shadow = head ? d : box(p - float2(0., 1.8), float2(7., 3.5), 13.);
                float2 s = p + uMode.y * 160.;
                float fuzz = (noise(s * 1.9) - .5) * 1.5 + (noise(s * .8) - .5) * .7;
                float light = dot(slope(s), float2(-.6, -.8));
                float3 wool = mix(uBase, vivid(uTone, 1.1), mix(.24, .30, day));
                float fibre = uTile.eval(s * .55).r + .7 * uTile.eval(s.yx * .83 + 40.).r - .85;
                float3 rgb = wool * (1. + light * mix(.42, .20, day) + fibre * mix(.85, .34, day) + (fbm(s * .07) - .5) * mix(.30, .10, day));
                // The edge rolls away from the light.
                rgb *= 1. - .26 * smoothstep(-5., 0., d);
                half4 c = ink(float3(0.), smoothstep(5.5, -1.5, shadow) * mix(.42, .18, day));
                c = over(c, ink(rgb, smoothstep(.7, -.7, d + fuzz)));
                float3 yarn = mix(mix(uTone, float3(1.), .55), vivid(uTone, 1.2) * .62, day);
                float id;
                float2 q;
                if (head) {
                    id = clamp(floor(p.x / 8.4), 2., floor((uBox.x - 16.) / 8.4) - 1.);
                    q = p - float2((id + .5) * 8.4, uBox.y - 11.);
                } else {
                    // A seam around the picture, where it never meets the text.
                    float2 a = p - uEye;
                    float ring = uBox.z + 4.2, count = floor(6.28318 * ring / 8.4), part = 6.28318 / count;
                    id = floor(atan(a.y, a.x) / part);
                    float turn = (id + .5) * part;
                    q = float2(a.y * cos(turn) - a.x * sin(turn), ring - a.x * cos(turn) - a.y * sin(turn));
                }
                q.y += .35 * (hash(float2(id, uMode.y)) - .5);
                q = float2(q.x + q.y * .16, q.y - q.x * .10);
                float along = clamp(q.x, -2.3, 2.3), away = length(q - float2(along, 0.));
                float under = length(q - float2(along, 0.) - float2(.5, 1.1));
                c = over(c, ink(float3(0.), smoothstep(1.8, .3, under) * .50 * smoothstep(.7, -.7, d)));
                float twist = .5 + .5 * sin((q.x * 1.3 + q.y * 2.2) * 3.2);
                float round1 = sqrt(max(0., 1. - pow(away / 1.05, 2.))) * (.72 - .38 * q.y);
                c = over(c, ink(yarn * (.42 + .72 * round1) * (.86 + .2 * twist), smoothstep(1.15, .75, away)));
                return c * uMode.x;
            }
            """;
}
