#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec2 ribbon;
in vec4 tint;
out vec4 fragColor;

float gaussian(float x, float width) {
    float t = x / width;
    return exp(-t * t);
}

// 在弧长和截面坐标中生成随光流漂移的星尘，避免逐帧随机闪烁。
float dust(vec2 uv) {
    vec2 cell = floor(uv);
    vec2 seed = fract(sin(mat2(51.7, 17.3, 91.6, 47.1) * cell) * 4375.42);
    vec2 delta = fract(uv) - (0.18 + seed * 0.64);
    return smoothstep(0.54, 0.97, seed.x) * exp(-dot(delta, delta) * 115.0);
}

// 光丝连续弯曲，分层速度不同，避免整段光束同步闪动。
float fibers(float x, float y, float t) {
    float a = sin(x * 1.43 - t) * 0.24 + sin(2.83 * x + t * 0.76) * 0.095;
    float b = cos(x * 0.87 + t * 0.41) * 0.39 - 0.14 * sin(x * 1.9 - t);
    float c = sin(0.65 * x - t * 0.82) * 0.53 + 0.12 * cos(x * 3.1);
    float aa = min(0.09, fwidth(y) * 0.55);
    return gaussian(y - a, 0.036 + aa) + 0.65 * gaussian(y - b, 0.023 + aa)
    + 0.46 * gaussian(y - c, 0.018 + aa);
}

void main() {
    int style = int(floor(ribbon.y * 0.25 + 0.5));
    float side = ribbon.y - float(style) * 4.0;
    float x = ribbon.x;
    if (style == 8) {
        float radius = length(vec2(x, side));
        fragColor = vec4(0.045, 0.028, 0.085, tint.a * exp(-5.5 * radius * radius)) * ColorModulator;
        return;
    }
    float r = style >= 5 && style <= 7 ? length(vec2(x, side)) : abs(side);
    float time = GameTime * 1200.0;
    vec3 color = tint.rgb;
    float alpha;
    float chord = sqrt(max(0.0, 1.0 - r * r));
    if (style == 7) {
        float a = atan(side, x);
        float corona = 0.69 + 0.018 * sin(a * 9.0 + time) + 0.009 * sin(a * 17.0 - time * 1.7);
        float arc = gaussian(r - corona, 0.024);
        float light = 0.55 + 0.45 * sin(7.0 * a + 1.7 * time);
        alpha = (0.30 * arc + 0.52 * gaussian(r - 0.69, 0.17)) * light
        + 0.46 * dust(vec2(19.0 * a + time, r * 14.0)) * gaussian(r - 0.7, 0.14);
        color = mix(color, vec3(1.0, 0.98, 0.88), arc);
    } else if (style == 6 || style == 5) {
        color = mix(color, vec3(1.0, 0.99, 0.93), gaussian(r, 0.32));
        alpha = 0.45 * gaussian(r, 0.56) + 0.32 * gaussian(r, 0.21) + 0.36 * dust(vec2(x, side) * 9.0);
    } else if (style == 4) {
        float pulse = gaussian(x - mod(time * 14.0, 48.0), 2.6);
        alpha = (0.38 + 0.32 * pulse) * gaussian(r, 0.19) + 0.09 * gaussian(r, 0.54);
        alpha *= smoothstep(0.0, 0.85, x) * (1.0 - 0.75 * smoothstep(9.0, 32.0, x));
    } else {
        float flow = (style <= 1 ? -1.0 : 1.0) * time;
        float mote = dust(vec2(x * 1.75 - flow * 2.4, side * 3.4 + 0.32 * sin(x - flow)));
        float core;
        if (style == 3) {
            float spread = 0.08 + 0.86 * (1.0 - smoothstep(0.1, 2.32, x));
            core = gaussian(r, 0.045 + spread * 0.18);
            float light = fibers(x * 1.8, side / spread, time * 2.2);
            alpha = (core * 0.89 + gaussian(r, spread) * 0.29 + light * 0.41)
            * smoothstep(0.0, 1.52, x) * (1.0 - smoothstep(2.07, 2.32, x));
        } else if (style == 2) {
            float wind = 0.075 * sin(0.93 * x - time) + 0.04 * sin(2.3 * x + time);
            float y = side + wind;
            float strands = fibers(x * 0.60, y, time * 1.35);
            float haze = 0.45 + 0.13 * sin(x * 0.78 - time * 1.4 + 5.0 * y)
            + 0.09 * cos(11.0 * y - 0.32 * x + time);
            core = 0.36 * gaussian(side, 0.16) + 0.26 * strands;
            color = mix(vec3(1.0, 0.62, 0.40), color, gaussian(y, 0.75));
            alpha = 1.0 - exp(-chord * (0.48 * core + haze * gaussian(y, 0.46) + 0.17 * strands));
            alpha += 0.53 * mote * gaussian(y, 0.82);
            alpha *= smoothstep(1.4, 4.25, x);
        } else {
            float strands = fibers(x, side, flow * 2.7);
            core = gaussian(r, 0.17);
            if (style == 1) {
                vec3 spectrum = 0.53 + 0.47 * cos(vec3(0.0, 4.19, 2.09) + x * 0.59 + side * 2.2 - time);
                color = mix(color, spectrum, 0.68);
                core = gaussian(side - 0.24 * sin(x * 0.89 + time), 0.27);
            }
            alpha = 0.24 * core + 0.24 * gaussian(r, 0.55) + 0.37 * strands + 0.55 * mote;
            // 弹头沿轨迹切线聚光，后方一格内平滑衔接原拖尾。
            float head = 1.0 - smoothstep(0.0, 1.0, x);
            float heat = gaussian(r, 0.22) * gaussian(x, x < 0.0 ? 0.19 : 0.58);
            core = mix(core, heat * 0.65, head);
            color = mix(color, tint.rgb, head);
            alpha = mix(alpha, 0.65 * heat + 0.37 * gaussian(r, 0.43), head);
            alpha *= smoothstep(-0.46, -0.02, x);
            mote *= 1.0 - head;
        }
        color = mix(color, vec3(1.0, 0.985, 0.96), min(1.0, core * 0.91 + mote));
    }
    alpha *= 1.0 - smoothstep(0.76, 1.0, r);
    fragColor = vec4(color, min(1.0, alpha) * tint.a) * ColorModulator;
}
