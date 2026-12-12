#version 150

uniform sampler2D Source;
// xy 是起波点，z 从 0 到 1 铺满变色画面，从 1 到 2 恢复原色。
uniform vec3 Wave;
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
    float edge = 0.0;
    if (Interior.z > 0.0) {
        // 保留准星周围的视野，越靠近边缘，远景越向球心方向弯曲。
        vec2 scale = size / min(size.x, size.y);
        vec2 center = Interior.xy * 0.065;
        vec2 p = (texCoord - 0.5) * scale - center;
        float radius = length(p);
        float outer = max(radius - Lens.x, 0.0);
        float bend = mix(Bend.x, Bend.y, Interior.z);
        float stretch = outer - atan(outer * bend) / bend;
        uv -= p * (Interior.z * stretch / max(radius, 0.001)) / scale;
        edge = smoothstep(Lens.x, Lens.y, radius) * Interior.z;
    }
    vec4 scene = texture(Source, clamp(uv, 0.5 / size, 1.0 - 0.5 / size));
    float weight = restoring ? 1.0 - coverage : coverage;
    float rim = 1.0 - smoothstep(4.0, 6.0, abs(front));
    vec3 color = mix(scene.rgb, shiftHue(scene.rgb), weight);
    color *= 1.0 - Lens.z * edge;
    fragColor = vec4(mix(color, vec3(1.0), rim), scene.a);
}
