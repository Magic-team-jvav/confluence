#version 150

uniform sampler2D Source;
uniform sampler2D WideBloom;
uniform vec2 Direction;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    if (Direction == vec2(0.0)) {
        vec3 nearGlow = texture(Source, texCoord).rgb;
        vec3 farGlow = texture(WideBloom, texCoord).rgb;
        // 保留紧贴亮带的光晕，减弱容易盖住盘面纹理的外围泛光。
        fragColor = vec4(nearGlow * 0.30 + farGlow * 0.15, 0.0);
        return;
    }

    vec3 light = texture(Source, texCoord).rgb * 0.32;
    light += (texture(Source, texCoord + Direction * 1.4).rgb
    + texture(Source, texCoord - Direction * 1.4).rgb) * 0.24;
    light += (texture(Source, texCoord + Direction * 3.2).rgb
    + texture(Source, texCoord - Direction * 3.2).rgb) * 0.10;
    fragColor = vec4(light, 1.0);
}
