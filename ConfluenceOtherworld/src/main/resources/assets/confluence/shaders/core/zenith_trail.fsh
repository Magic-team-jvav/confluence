#version 150

#moj_import <fog.glsl>



uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
uniform int GlowOnly;

out vec4 fragColor;

float fogVisibility() {
    float fogFactor = vertexDistance <= FogStart ? 0.0
            : (vertexDistance < FogEnd ? smoothstep(FogStart, FogEnd, vertexDistance) : 1.0);
    return 1.0 - fogFactor * FogColor.a;
}

void main() {
    vec2 dUv = fwidth(texCoord0);

    // 剑身保留方块图集 UV；程序化拖尾将 U 偏移 -2，程序化闪光将 U 偏移 +2。
    if (texCoord0.x < -0.5) {
        // 参考 Summoner 泰拉棱镜拖尾：柔化剑尖外缘 + 1 - 0.5u - 0.5v 渐变绸带主体 + HDR 剑尖棱镜高光带
        float u = clamp(texCoord0.x + 2.0, 0.0, 1.0);
        float v = clamp(texCoord0.y, 0.0, 1.0);

        float tipFeather = smoothstep(0.0, 0.032, u);
        float baseFeather = 1.0 - smoothstep(0.68, 1.0, u);
        float bodyGrad = clamp(1.0 - 0.5 * u - 0.5 * v, 0.0, 1.0);
        float bodyAlpha = tipFeather * baseFeather * bodyGrad * vertexColor.a * 0.56;

        // 紧贴剑尖内侧的锐利高光带：随尾部收窄自然展宽占比，并用屏幕像素导数保底避免远距闪烁消失
        float stripStart = 0.008;
        float stripWidth = max(mix(0.085, 0.42, v * v), dUv.x * 2.5);
        float hu = (u - stripStart) / max(stripWidth, 0.001);
        float stripProfile = smoothstep(0.0, 0.14, hu) * (1.0 - smoothstep(0.55, 1.0, hu))
                * clamp(1.0 - 0.5 * hu - 0.5 * v, 0.0, 1.0);
        float skirt = exp(-max(u - 0.025, 0.0) / 0.14) * tipFeather * (1.0 - v * 0.72);
        float highlightWeight = (stripProfile * 0.52 + skirt * 0.14) * vertexColor.a;

        if (bodyAlpha < 0.001 && highlightWeight < 0.001) {
            discard;
        }

        vec3 baseRgb = vertexColor.rgb * ColorModulator.rgb;
        // 靠剑尖侧略微提亮，确保深蓝/暗紫等饱和色剑体在昼夜下都呈现晶莹的能量丝带感
        vec3 ribbonRgb = mix(baseRgb, vec3(1.0), 0.16 * (1.0 - u));
        vec3 foggedBody = linear_fog(vec4(ribbonRgb, 1.0), vertexDistance, FogStart, FogEnd, FogColor).rgb;
        vec3 highlightRgb = mix(baseRgb, vec3(1.0), 0.48);
        vec3 hdrHighlight = highlightRgb * (highlightWeight * 3.1 * fogVisibility());
        vec4 premul = vec4(foggedBody * bodyAlpha + hdrHighlight, bodyAlpha);
        fragColor = GlowOnly == 0 ? premul : vec4(max(premul.rgb - vec3(0.22), vec3(0.0)) * 0.48, 0.0);
        return;
    }

    if (texCoord0.x > 1.5) {
        // 程序化尖锐十字星芒末端闪光：在物理等比例坐标（匹配 w=2.0 / h=0.7）下构造内凹四芒星与细针双臂
        const float FLASH_ASPECT = 2.0 / 0.7;
        vec2 p = (vec2(texCoord0.x - 2.0, texCoord0.y) - 0.5) * 2.0;
        float ax = abs(p.x);
        float ay = abs(p.y);
        float qx = ax * FLASH_ASPECT;
        float qy = ay;
        float qr = length(vec2(qx, qy));

        float pixelSize = max(dUv.x * 2.0 * FLASH_ASPECT, dUv.y * 2.0);
        float hThick = max(mix(0.082, 0.008, pow(ax, 0.52)), pixelSize * 0.65);
        float hFade = pow(max(0.0, 1.0 - ax), 1.55) * (1.0 - smoothstep(0.82, 0.98, ax));
        float hBeam = exp(-pow(qy / hThick, 1.35)) * hFade;

        float vThick = max(mix(0.090, 0.009, pow(ay, 0.52)), pixelSize * 0.65);
        float vFade = pow(max(0.0, 1.0 - ay), 1.35) * (1.0 - smoothstep(0.82, 0.98, ay));
        float vBeam = exp(-pow(qx / vThick, 1.35)) * vFade;

        float core = exp(-qr * qr * 32.0);
        float pinch = exp(-(qx * qy) * 90.0) * exp(-qr * 4.2);
        float boxFade = (1.0 - smoothstep(0.82, 0.98, ax)) * (1.0 - smoothstep(0.82, 0.98, ay));

        float raw = (hBeam * 1.15 + vBeam * 1.15 + pinch * 0.45 + core * 0.95) * boxFade;
        float intensity = raw * vertexColor.a;
        if (intensity < 0.002) {
            discard;
        }
        float alpha = clamp(intensity, 0.0, 1.0);
        float whiteHot = clamp(core * 0.85 + (hBeam + vBeam) * 0.35, 0.0, 1.0);
        vec3 baseRgb = vertexColor.rgb * ColorModulator.rgb;
        vec3 starRgb = mix(baseRgb, vec3(1.0), whiteHot);
        vec3 foggedStar = linear_fog(vec4(starRgb, 1.0), vertexDistance, FogStart, FogEnd, FogColor).rgb;
        vec3 hdrStar = foggedStar * alpha + starRgb * (max(intensity - 0.55, 0.0) * 0.95 * fogVisibility());
        vec4 premul = vec4(hdrStar, alpha);
        fragColor = GlowOnly == 0 ? premul : vec4(max(premul.rgb - vec3(0.22), vec3(0.0)) * 0.48, 0.0);
        return;
    }

    discard;
}
