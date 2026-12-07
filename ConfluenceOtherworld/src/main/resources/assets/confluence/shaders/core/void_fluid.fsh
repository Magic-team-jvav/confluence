#version 150
#moj_import <fog.glsl>
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float NoiseTime;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 worldPosition;
in float vertexDistance;
out vec4 fragColor;

vec3 gradient(vec3 cell) {
    cell = mod(cell, 289.0);
    vec3 h = fract(cell * vec3(0.1031,0.1030,0.0973));
    h += dot(h,h.yxz+33.33);
    h = fract((h.xxy+h.yzz)*h.zyx);
    return normalize(h * 2.0 - 1.0 + vec3(0.0001));
}
float perlin(vec3 p) {
    vec3 c = floor(p), f = fract(p);
    vec3 w = f*f*f*(f*(f*6.0-15.0)+10.0);
    float n = 0.0;
    for (int z=0;z<2;z++) for(int y=0;y<2;y++) for(int x=0;x<2;x++) {
        vec3 offset = vec3(x,y,z);
        vec3 weight = mix(1.0-w,w,offset);
        n += dot(gradient(c+offset), f-offset) * weight.x*weight.y*weight.z;
    }
    return n * 1.7;
}
float field(vec3 p) {
    float value=0.0, amplitude=0.5;
    p *= 0.03125;
    for(int octave=0;octave<5;octave++) {
        value += perlin(p) * amplitude;
        p = p*2.0 + vec3(17.0,31.0,47.0);
        amplitude *= 0.5;
    }
    return value / 0.96875;
}
vec3 blueShift(vec3 color, float amount) {
    // HSV rotation preserves value/saturation and leaves black exactly black.
    vec4 k = vec4(0.0,-1.0/3.0,2.0/3.0,-1.0);
    vec4 p = mix(vec4(color.bg,k.wz),vec4(color.gb,k.xy),step(color.b,color.g));
    vec4 q = mix(vec4(p.xyw,color.r),vec4(color.r,p.yzx),step(p.x,color.r));
    float d = q.x-min(q.w,q.y);
    vec3 hsv = vec3(abs(q.z+(q.w-q.y)/(6.0*d+1e-10)),d/(q.x+1e-10),q.x);
    hsv.x = fract(hsv.x-amount);
    vec3 rgb = clamp(abs(fract(hsv.xxx+vec3(0.0,2.0/3.0,1.0/3.0))*6.0-3.0)-1.0,0.0,1.0);
    return hsv.z*mix(vec3(1.0),rgb,hsv.y);
}
void main() {
    // Same domain-warped 3D-field approach as the former CPU renderer; time displaces Y.
    vec3 p = worldPosition * 3.0;
    float warp = field(vec3(p.x, NoiseTime*4.0, p.z));
    float noise = field(vec3(p.x, p.y + warp*30.0, p.z));
    float brightness = clamp(0.75 + noise*0.8, 0.12, 1.0);
    vec3 color = texture(Sampler0,texCoord0).rgb * vertexColor.rgb * ColorModulator.rgb;
    float hueField = field(p+vec3(83.0,NoiseTime*1.2,131.0));
    color = blueShift(color,0.035*clamp(0.5+hueField,0.0,1.0));
    // Opaque black mixing: change RGB only, never the liquid's coverage or alpha.
    fragColor = linear_fog(vec4(mix(vec3(0.0), color, brightness),1.0), vertexDistance, FogStart, FogEnd, FogColor);
}
