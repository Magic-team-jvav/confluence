#version 150

uniform sampler2D Source;
uniform sampler2D History;
// 黑洞年龄（秒）、入界冲击强度、帧间隔（刻）。
uniform vec3 Flow;
// 外围累计转角、相邻帧转角、当前黑洞的坍缩进度。
uniform vec3 Orbit;
// xy 是起波点，z 从 0 到 1 铺满变色画面，从 1 到 2 恢复原色。
uniform vec3 Wave;
// xy 为球心，z 为投影半径，w 为坍缩和余辉进度。
uniform vec4 Finale;
// xy 为球心在相机左右、上下方向的偏移，z 为近景强度。
uniform vec3 Interior;
uniform vec3 Lens;
uniform vec2 Bend;
in vec2 texCoord;
out vec4 fragColor;

vec3 shiftHue(vec3 rgb) {
    float n = max(rgb.r, max(rgb.g, rgb.b));
    if (n == 0.0) return rgb;
    float low = min(rgb.r, min(rgb.g, rgb.b));
    vec3 opposite = vec3(n + low) - rgb;
    float value = n < 0.5 ? n * 1.5 : n + (1.0 - n) * 0.5;
    return opposite * (value / n);
}

void main() {
    // 按像素算距离，宽屏下仍是正圆。最远的角落也被覆盖后才开始第二圈。
    vec2 size = vec2(textureSize(Source, 0));
    vec2 delta = (texCoord - Wave.xy) * size;
    float distanceFromCenter = length(delta);
    float reach = length(max(Wave.xy, 1.0 - Wave.xy) * size);
    // 白边按帧缓冲像素计算，两侧各占 5 像素。
    float width = 6.0;
    bool restoring = Wave.z > 1.0;
    float phase = clamp(restoring ? Wave.z - 1.0 : Wave.z, 0.0, 1.0);
    float front = mix(-width, reach + width, phase) - distanceFromCenter;
    float coverage = smoothstep(-width, width, front);
    float crest = 4.0 * coverage * (1.0 - coverage);
    vec2 axis = delta / max(distanceFromCenter, 1.0);
    vec2 uv = texCoord - axis * crest * width * 0.48 / size;
    vec2 border = 0.5 / size;
    vec2 radial = (texCoord - Finale.xy) * size / size.y;
    float radius = length(radial) / max(Finale.z, 0.001);
    float charge = smoothstep(0.48, 0.99, Finale.w);
    float release = max(0.0, Finale.w - 1.0);
    float fade = (1.0 - release) * (1.0 - release);
    float arc = (radius - (0.02 + 1.55 * (1.0 - pow(1.0 - release, 3.0)))) / (0.025 + 0.14 * release);
    float shock = step(1.0, Finale.w) * exp(-arc * arc) * fade;
    uv -= radial / max(length(radial), 0.001) * size.y / size * shock * Finale.z * 0.032;
    vec4 scene;
    if (Interior.z > 0.0) {
        vec2 scale = size / min(size.x, size.y);
        vec2 p = (texCoord - 0.5) * scale - Interior.xy * 0.065;
        float r = length(p);
        float outer = max(r - Lens.x, 0.0);
        float depth = Interior.z;
        float edge = smoothstep(Lens.x, Lens.y, r);
        float pull = smoothstep(Lens.x, 0.49, r) * depth;
        float bend = mix(Bend.x, Bend.y, depth);
        float stretch = outer - atan(outer * bend) / bend;
        vec2 tangent = vec2(-p.y, p.x);
        scene = texture(Source, clamp(uv, border, 1.0 - border));
        if (outer > 0.0) {
            // 稳定期只有外围缓慢流动，局部弯曲随半径变化。
            float curl = 0.09 * sin(Flow.x * 1.4 - outer * 8.0);
            float spin = Orbit.x + outer * (1.45 + curl + Orbit.z);
            vec2 orbit = p * cos(spin) + tangent * sin(spin);
            vec2 across = vec2(-orbit.y, orbit.x);
            float compression = depth * stretch / r + Flow.y * 0.24 * smoothstep(Lens.x, 0.4, r);
            float radiusScale = (1.0 - compression) * (1.0 + 0.48 * Orbit.z * Orbit.z);
            uv += (orbit * radiusScale - p) / scale;
            vec4 rotating = texture(Source, clamp(uv, border, 1.0 - border));
            scene = mix(scene, rotating, clamp(pull, 0.0, 1.0));
            // 每条轨迹单独计时，每次闪过都换一个起点。宽度按像素计算，避免外圈张成扇形。
            float angle = atan(orbit.y, orbit.x) - r * 0.38;
            float lane = angle * (32.0 / 6.2831853);
            float id = mod(floor(lane), 32.0);
            float seed = fract(sin(id * 73.19 + 1.2) * 1531.37);
            float clock = Flow.x / (2.1 + seed * 0.8) + seed * 7.0;
            float jitter = fract(sin(id * 31.7 + floor(clock) * 5.13) * 4375.8);
            float age = fract(clock) * (2.1 + seed * 0.8) / 0.16;
            float ray = 0.0;
            if (age < 1.0) {
                float pixels = abs(fract(lane) - (0.18 + 0.64 * jitter)) * r * min(size.x, size.y) * (6.2831853 / 32.0);
                float frontRadius = mix(0.54 + 0.36 * jitter, 0.24, age);
                float tail = (r - frontRadius) / (0.10 + 0.08 * seed);
                float flash = smoothstep(0.0, 0.14, age) * (1.0 - smoothstep(0.62, 1.0, age));
                ray = flash * smoothstep(-0.08, 0.0, tail) * (1.0 - smoothstep(0.0, 1.0, tail))
                * (exp(-pixels * pixels * 1.7) + 0.09 * exp(-pixels * pixels * 0.16));
            }
            vec3 trail = vec3(0.0);
            for (int i = 1; i <= 6; ++i) {
                float t = float(i) / 6.0;
                vec2 path = (orbit + across * (0.3 + t * 0.33)) * t * (0.18 + Flow.y * 0.1);
                vec3 sampleColor = texture(Source, clamp(uv - path / scale, border, 1.0 - border)).rgb;
                trail += sampleColor * (1.0 - 0.7 * t);
            }
            vec3 redshift = vec3(1.0, 0.50, 0.32);
            scene.rgb *= mix(vec3(1.0), redshift * (1.0 - Lens.z), edge * depth);
            scene.rgb += pull * (trail * 0.14 * mix(vec3(1.0), redshift, edge)
            + ray * vec3(0.86, 0.42, 0.25) * (0.36 + 0.24 * Flow.y));
            // 从场景亮部提取暖色炫光，避开准星附近。
            float glare = 0.0;
            for (int i = -3; i <= 3; ++i) {
                float x = float(i);
                vec2 at = uv + vec2(x * 0.014, 0.0) / scale;
                vec3 bright = texture(Source, clamp(at, border, 1.0 - border)).rgb;
                glare += smoothstep(0.42, 1.0, max(bright.r, max(bright.g, bright.b))) / (1.0 + x * x);
            }
            vec3 glow = vec3(1.0, 0.65, 0.36) * min(0.48, glare * 0.11);
            scene.rgb += (1.0 - clamp(scene.rgb, 0.0, 1.0)) * glow * pull * (1.0 + Flow.y);
            if (Wave.z >= 2.0 && Flow.z > 0.0 && Flow.z < 2.0) {
                vec2 drift = (p * (0.012 + Orbit.z * 0.035) * Flow.z + tangent * Orbit.y) / scale;
                vec3 echo = texture(History, clamp(texCoord + drift, border, 1.0 - border)).rgb;
                scene.rgb = mix(scene.rgb, max(scene.rgb, echo), pull * exp(-1.2 * Flow.z));
            }
        }
    } else {
        scene = texture(Source, clamp(uv, border, 1.0 - border));
    }
    float weight = restoring ? 1.0 - coverage : coverage;
    float rim = 1.0 - smoothstep(4.0, 6.0, abs(front));
    vec3 color = mix(scene.rgb, shiftHue(scene.rgb), weight);
    if (Finale.z > 0.0) {
        // 亮点停留期间收窄光芒，爆炸后只留下逐渐消散的暖色余辉。
        float point = exp(-radius * 46.0) + 0.32 * exp(-radius * 9.0);
        float flare = exp(-abs(radial.y) * 300.0 / Finale.z - radius * 6.0);
        float heat = charge * fade * (point + 0.55 * flare);
        heat += shock * 0.8 + step(1.0, Finale.w) * fade * 0.4 * exp(-radius * 2.8);
        color += (1.0 - clamp(color, 0.0, 1.0)) * vec3(1.0, 0.84, 0.57) * min(heat, 1.0);
    }
    fragColor = vec4(mix(color, vec3(1.0), rim), scene.a);
}
