#version 150

#moj_import <fog.glsl>



uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 dropletPos;
in vec3 dropletShape; // x = headRadius, y = projectedTailLength, z = safePad
in float fade;
uniform int GlowOnly;

out vec4 fragColor;

// 圆润水滴有向距离场：头部为半径 r1 的圆球，切线平滑过渡到半径 r2 的细尖尾端（严格 C1 连续）。
float sdDroplet(vec2 p, float h, float r1, float r2) {
    vec2 q = vec2(abs(p.y), -p.x);
    if (h <= r1 - r2 + 1e-5) {
        return length(q) - r1;
    }
    float b = (r1 - r2) / h;
    float a = sqrt(max(0.0, 1.0 - b * b));
    float k = dot(q, vec2(-b, a));
    if (k < 0.0) {
        return length(q) - r1;
    }
    if (k > a * h) {
        return length(q - vec2(0.0, h)) - r2;
    }
    return dot(q, vec2(a, b)) - r1;
}

void main() {
    float r1 = max(dropletShape.x, 1e-5);
    float h = max(dropletShape.y, 0.0);
    float pad = max(dropletShape.z, r1);
    float r2 = r1 * 0.08;

    float dist = sdDroplet(dropletPos, h, r1, r2);
    float distGrad = fwidth(dist);


    float outerDist = max(dist, 0.0);

    // 严格在包围片边界（dist >= pad）以内平滑归零（值与导数均归零），杜绝任何方形/矩形轮廓
    float edgeT = clamp(1.0 - outerDist / (pad * 0.88), 0.0, 1.0);
    float edgeWindow = edgeT * edgeT * (3.0 - 2.0 * edgeT);
    edgeWindow *= edgeWindow;

    float aa = min(max(distGrad, r1 * 0.06), pad * 0.30);
    float body = (1.0 - smoothstep(-aa, aa, dist)) * (1.0 - smoothstep(pad * 0.55, pad * 0.88, outerDist));

    // 沿水滴轴向：0 为圆润头部中心，1 为拖尾尖端
    float alongT = clamp(-dropletPos.x / max(h, r1), 0.0, 1.0);
    float tailFade = mix(1.0, 0.22, alongT * alongT);

    // 球面圆润厚度与液滴中心高光
    float inside = clamp(-dist / r1, 0.0, 1.0);
    float dome = sqrt(clamp(inside * (2.0 - inside), 0.0, 1.0));
    float core = pow(dome, 1.65) * (1.0 - alongT * 0.58);

    // 贴合液滴曲面的柔和内层微光（大范围漫射辉光交由全屏 Lyra Bloom 无边界生成）
    float halo = exp(-outerDist / (r1 * 0.36)) * edgeWindow * (1.0 - body * 0.72) * 0.40 * tailFade * fade;
    float bodyAlpha = body * tailFade * fade * vertexColor.a;

    if (bodyAlpha < 0.002 && halo < 0.001) {
        discard;
    }

    vec3 baseRgb = vertexColor.rgb;
    vec3 bodyRgb = mix(baseRgb, vec3(1.0), core * 0.62) * (1.0 + core * 0.95);
    vec3 foggedBody = linear_fog(vec4(bodyRgb, 1.0), vertexDistance, FogStart, FogEnd, FogColor).rgb;
    float fogFactor = vertexDistance <= FogStart ? 0.0
            : (vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0);
    float fogVis = 1.0 - fogFactor * FogColor.a;

    vec3 hdrHalo = mix(baseRgb, vec3(1.0), 0.22) * (halo * 1.15 * fogVis);
    vec4 premul = vec4(foggedBody * bodyAlpha + hdrHalo, bodyAlpha);
    fragColor = GlowOnly == 0 ? premul : vec4(max(premul.rgb - vec3(0.22), vec3(0.0)) * 0.48, 0.0);
}
