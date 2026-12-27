#version 150
uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;
uniform float GameTime;
uniform vec4 ColorModulator;
uniform mat4 ProjMat;
in vec2 texCoord0;
in vec3 viewPosition;
flat in vec3 diskNormal;
flat in float effectWeight;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
    vec2 c = floor(p), w = fract(p);
    w = w * w * (3.0 - 2.0 * w);
    return mix(mix(hash(c), hash(c + vec2(1, 0)), w.x),
               mix(hash(c + vec2(0, 1)), hash(c + vec2(1, 1)), w.x), w.y);
}
// 以黑洞阴影半径为尺度。远处偏折随距离衰减，临近阴影边缘时加快弯曲。
vec2 lensDeflection(vec2 p) {
    float r = max(length(p), 0.46);
    float ratio = 0.46 / r;
    float angle = -log(max(1.0 - ratio, 0.025)) - 0.23 * ratio;
    return p / r * angle * (1.0 - smoothstep(1.5, 3.8, r));
}

// 从黑洞中心平面分别向相机和远处积分。远侧采样沿偏折方向前进，近侧按从近到远合成。
vec4 directDisk(vec2 p, vec3 normal, vec3 diskX, vec3 diskY, float time, vec3 direction, bool emission) {
    const float outerRadius = 4.65;
    const float halfHeight = 0.12;
    bool farSide = direction.z < 0.0;
    vec3 origin = vec3(p, 0.0);
    float projection = dot(origin, direction);
    float high = sqrt(max(0.0, projection * projection + outerRadius * outerRadius - dot(p, p))) - projection;
    float low = 0.0;
    float planeOffset = dot(origin, normal);
    float slope = dot(direction, normal);
    if (abs(slope) > 0.0001) {
        vec2 slab = (vec2(-halfHeight, halfHeight) - planeOffset) / slope;
        low = max(low, min(slab.x, slab.y));
        high = min(high, max(slab.x, slab.y));
    } else if (abs(planeOffset) > halfHeight) return vec4(0.0);
    if (!farSide) low = max(low, sqrt(max(0.0, 0.46 * 0.46 - dot(p, p))));
    if (high <= low) return vec4(0.0);
    vec3 color = vec3(0.0);
    float transmittance = 1.0;
    // 只在实际穿过薄盘的区间积分。按区间长度重新分配步长，减少采样时保持总光程。
    vec2 orbitOrigin = vec2(dot(origin, diskX), dot(origin, diskY));
    vec2 orbitSlope = vec2(dot(direction, diskX), dot(direction, diskY));
    int samples = emission ? 8 : 12;
    float stepSize = (high - low) / float(samples);
    // 掠视时视线会沿薄盘走得很远，限制累积亮度以保留远端的渐隐。
    float grazing = mix(0.43, 1.0, smoothstep(0.0, 0.26, abs(normal.z)));
    for (int i = 0; i < samples; ++i) {
        float travel = (float(i) + 0.5) * stepSize;
        float d = farSide ? low + travel : high - travel;
        float height = planeOffset + d * slope;
        vec2 orbit = orbitOrigin + d * orbitSlope;
        float radius = length(orbit);
        float edge = smoothstep(0.44, 0.61, radius) * (1.0 - smoothstep(1.25, outerRadius, radius));
        // 内盘的远侧已由弯曲光线积分，交界处平滑过渡，避免叠画。
        if (farSide) edge *= smoothstep(0.85, 1.51, radius);
        if (edge <= 0.0) continue;
        float phase = atan(orbit.y, orbit.x) - time + 1.8 * log(1.0 + radius);
        vec2 flow = vec2(cos(phase), sin(phase));
        float ripple = noise(flow * 5.0 + radius * 4.0);
        float threads = noise(flow * 7.0 + (radius * 32.0 + ripple * 1.8) * vec2(0.65, 0.76));
        float finer = noise(flow * 14.0 + (radius * 51.0 + ripple * 2.3) * vec2(-0.8, 0.6));
        float streak = smoothstep(0.24, 0.81, 0.65 * threads + 0.35 * finer);

        float outer = smoothstep(0.8, 3.7, radius);
        float spine = height / mix(0.031, 0.038, outer);
        float dust = (height - (ripple - 0.5) * 0.035) / mix(0.052, 0.11, outer);
        float spiral = 0.68 + 0.32 * cos(2.0 * phase + ripple);
        float ridge = exp(-spine * spine) * (0.28 + 0.72 * streak) * spiral;
        float haze = exp(-2.0 * dust * dust) * 0.10 * streak;
        float opacity = 1.0 - exp(-stepSize * edge * (ridge + haze) * (18.0 * grazing) * (1.0 - 0.72 * outer));
        vec3 gas = mix(vec3(0.92, 0.61, 0.36), vec3(1.0, 0.96, 0.87),
                       1.0 - smoothstep(0.8, 4.0, radius));
        color += transmittance * opacity * gas;
        transmittance *= 1.0 - opacity;
        if (transmittance < 0.002) break;
    }
    return vec4(color, 1.0 - transmittance);
}

void main() {
    gl_FragDepth = gl_FragCoord.z;
    if (texCoord0.x >= 32.0) {
        vec2 uv = texCoord0 - vec2(32.0, 0.0);
        float distanceFromRing = abs(length(uv * 2.0 - 1.0) - 0.83);
        float edge = 1.0 - smoothstep(0.016, 0.041, distanceFromRing);
        float halo = 1.0 - smoothstep(0.02, 0.15, distanceFromRing);
        float opacity = (edge * 0.76 + halo * 0.24) * effectWeight;
        if (opacity < 0.005) discard;
        vec3 gold = mix(vec3(1.0, 0.58, 0.22), vec3(1.0, 0.97, 0.82), edge);
        fragColor = vec4(gold, opacity);
        return;
    }
    bool split = texCoord0.x >= 16.0;
    float splitOffset = split ? 16.0 : 0.0;
    float channel = texCoord0.x - splitOffset;
    bool emissionPass = channel >= 8.0;
    float pass = emissionPass ? 8.0 : 0.0;
    bool forming = channel - pass >= 4.0;
    if (forming) pass += 4.0;
    bool corePass = channel - pass >= 2.0;
    vec2 uv = texCoord0 - vec2(splitOffset + pass + (corePass ? 2.0 : 0.0), 0.0);
    vec2 diskPosition = (uv * 2.0 - 1.0) * (corePass ? 0.54 : 4.8);
    // 将盘面坐标换算为屏幕像素，保留相机翻转方向。
    mat2 pixelToDisk = mat2(dFdx(diskPosition), dFdy(diskPosition));
    // 由同一屏幕像素在视空间和盘面上的跨度求出实际绘制半径，包含近景缩放。
    float viewRadius = length(dFdx(viewPosition)) / length(pixelToDisk[0]);
    // 网格跟随球心，黑核直径约 40 个色块。远处不足一个屏幕像素时恢复原始采样。
    float pixel = length(pixelToDisk[0]) * (emissionPass ? 0.5 : 1.0);
    float cell = min(0.023, 6.0 * pixel);
    float strength = smoothstep(1.0, 2.0, cell / pixel);
    vec2 snap = ((floor(diskPosition / cell) + 0.5) * cell - diskPosition) * strength;
    diskPosition += snap;
    if (length(diskPosition) > 4.72) discard;
    vec2 p = diskPosition;
    bool inSeam = false;
    // 锯缝随同一颗黑洞进入劈开状态，核心两侧轻微分离，盘缘保持连续。
    if (split && length(p) < 0.68) {
        float seam = p.x + 0.24 * p.y;
        float gap = 0.046 * smoothstep(0.0, 1.0, effectWeight) * (1.0 - smoothstep(0.45, 0.68, length(p)));
        inSeam = abs(seam) < gap;
        if (!inSeam) p.x -= sign(seam) * gap;
    }
    // 每秒旋转 1.5 圈。先取周期内的相位，避免累计时间拉伸噪声。
    float collapse = split || forming ? 0.0 : effectWeight;
    float birth = forming ? effectWeight : 1.0;
    float gravity = smoothstep(0.0, 0.44, birth);
    if (forming && gravity == 0.0) discard;
    float growth = smoothstep(0.16, 0.94, birth);
    float horizon = 0.46 * growth * (1.0 + 0.065 * sin(3.14159265 * smoothstep(0.78, 1.0, birth)));
    // 外盘先向内卷，亮环随后收紧。额外转角随坍缩加速，切换阶段时保持连续。
    float infall = smoothstep(0.0, 0.83, collapse);
    float r = length(p), t = 6.2831853 * (fract(GameTime * 1800.0) + 3.0 * collapse * collapse);
    float blur = max(pixel, 0.001);
    float core = growth > 0.0 ? 1.0 - smoothstep(horizon - blur, horizon + blur, r) : 0.0;
    // 黑核按前半球写深度，前盘在同一遍着色。软边、吸积盘和泛光均不写深度。
    if (!emissionPass && corePass != (core >= 1.0)) discard;
    if (r < horizon) {
        float height = sqrt(horizon * horizon - r * r) * viewRadius;
        vec4 front = ProjMat * vec4(viewPosition.xy, viewPosition.z + height, 1.0);
        gl_FragDepth = clamp(front.z / front.w * 0.5 + 0.5, 0.0, 1.0);
    }
    if (inSeam) {
        fragColor = vec4(vec3(0.0), 1.0);
        return;
    }
    // 沿弯曲的视线累计穿过气体层的长度，分别绘制前盘和远侧盘像。
    vec3 pos = vec3(diskPosition * 1.49, 2.5);
    vec3 ray = vec3(0.0, 0.0, -1.0);
    vec3 normal = diskNormal;
    vec3 basisAxis = abs(normal.z) < 0.98 ? vec3(0, 0, 1) : vec3(0, 1, 0);
    vec3 diskX = normalize(cross(normal, basisAxis));
    vec3 diskY = cross(diskX, normal);
    vec3 radiance = vec3(0.0);
    float transmission = 1.0;
    for (int i = 0; i < 56 && core < 1.0 && r < 1.62; ++i) {
        float distance2 = dot(pos, pos);
        if (distance2 < 0.035 || pos.z < -2.5) break;
        float projection = dot(pos, ray);
        // 光线离开内盘外缘并继续向外时，后续采样的密度都为零。
        if (projection >= 0.0 && distance2 >= 1.51 * 1.51) break;
        float distanceToCore = sqrt(distance2);
        float stepSize = clamp(distanceToCore * 0.12, 0.025, 0.28);
        vec3 lateral = pos - ray * projection;
        ray = normalize(ray - lateral * (0.36 * stepSize / (distance2 * distanceToCore)));
        vec3 start = pos;
        pos += ray * stepSize;
        // 远侧盘只在 z < 0.05 发光，前半程保留偏折，不计算尘带噪声。
        if (min(start.z, pos.z) >= 0.05) continue;
        float a = dot(start, normal), b = dot(pos, normal);
        float thickness = 0.065;
        if (min(a, b) < thickness && max(a, b) > -thickness) {
            float slope = abs(a - b);
            float inside = slope < 0.00001 ? 1.0 : clamp((min(max(a, b), thickness) - max(min(a, b), -thickness)) / slope, 0.0, 1.0);
            vec3 hit = mix(start, pos, slope < 0.00001 ? 0.5 : clamp(a / (a - b), 0.0, 1.0));
            float radius = length(hit);
            float density = smoothstep(0.49, 0.62, radius) * (1.0 - smoothstep(0.70, 1.51, radius));
            density *= (1.0 - smoothstep(-0.26, 0.05, hit.z)) * (1.0 - smoothstep(1.35, 1.62, r));
            if (density <= 0.0) continue;
            vec3 tangent = normalize(cross(normal, hit));
            float approaching = dot(-ray, tangent);
            float boost = 1.0 + 0.45 * approaching / sqrt(max(radius, 0.49));
            float azimuth = atan(dot(hit, diskY), dot(hit, diskX));
            float phase = azimuth - t + 1.8 * log(1.0 + radius);
            vec2 orbit = vec2(cos(phase), sin(phase));
            float cloud = noise(orbit * 4.0 + radius * 5.0);
            float grain = noise(vec2(radius * 31.0 + cloud * 2.0, orbit.y * 3.0));
            float band = 1.0 - exp(-inside * stepSize * density * (3.0 + 5.0 * grain + 3.0 * cloud));
            radiance += transmission * band * boost * mix(vec3(0.97, 0.65, 0.38), vec3(1.0, 0.95, 0.85), band);
            transmission *= 1.0 - band;
        }
    }
    // 近侧尘带盖在远侧弧像上。核心遮挡背后的盘面，只让前景尘气跨过。
    vec2 deflection = lensDeflection(diskPosition) * gravity;
    float diskScale = 1.0 - 0.72 * infall;
    vec2 diskSample = diskPosition / diskScale;
    if (core < 1.0) {
        vec4 farDisk = directDisk(diskSample, normal, diskX, diskY, t, normalize(vec3(-deflection, -1.0)), emissionPass);
        radiance += transmission * farDisk.rgb;
        transmission *= 1.0 - farDisk.a;
    }
    vec4 foreground = directDisk(diskSample, normal, diskX, diskY, t, vec3(0.0, 0.0, 1.0), emissionPass);
    radiance = foreground.rgb + (1.0 - foreground.a) * radiance * (1.0 - core);
    transmission *= 1.0 - foreground.a;
    float ring = 0.25 * growth * exp(-abs(r - horizon) / max(blur, 0.006));
    radiance += vec3(1.0, 0.74, 0.46) * ring;
    // 落入内盘的气体在视界外积亮，最后随黑核一同消失。
    float rim = infall * exp(-abs(r - mix(0.85, 0.48, infall)) / 0.09);
    radiance += rim * vec3(1.0, 0.88, 0.64);
    ring += rim;
    float compression = smoothstep(0.65, 1.0, collapse);
    radiance += vec3(1.0, 0.92, 0.74) * core * compression * 1.8;
    if (forming) {
        // 光丝先卷向掌心，内盘亮起后再向外展开。
        float disk = smoothstep(0.32, 0.98, birth) * (1.0 - smoothstep(0.2 + 4.6 * birth, 0.65 + 4.6 * birth, r));
        float phase = atan(p.y, p.x) + 2.4 * log(0.05 + r) + birth * 7.0;
        float filament = pow(max(0.0, cos(phase * 5.0)), 36.0) * gravity * (1.0 - smoothstep(0.48, 0.94, birth));
        filament *= (1.0 - core) * (1.0 - smoothstep(0.35, 1.75, r)) * 0.42;
        radiance = radiance * disk + vec3(1.0, 0.63, 0.31) * filament;
        transmission = mix(1.0, transmission, disk);
        ring = ring * disk + filament;
    }
    float alpha = max(core, clamp(1.0 - transmission + ring, 0.0, 1.0));
    // 偏折跨过中心时出现倒像。分裂时仍共用同一条光轴，只有背景参与扭曲。
    if (!emissionPass && core < 1.0 && length(diskPosition) < 3.8) {
        vec2 size = vec2(textureSize(SceneColor, 0));
        const float backgroundDistance = 2.7;
        // 只在透镜偏折明显的区域对齐背景采样，避免外缘出现方形滤镜边界。
        float lens = smoothstep(0.0, 0.04, length(deflection));
        vec2 offset = inverse(pixelToDisk) * (deflection * backgroundDistance - snap * lens);
        vec2 src = (gl_FragCoord.xy - offset) / size;
        vec2 edge = min(src, 1.0 - src);
        // 屏幕外没有可用的远景，倒像逐渐隐入阴影，避免突然切回未偏折的地平线。
        float weight = gravity * smoothstep(0.0, 0.085, min(edge.x, edge.y));
        float shadow = gravity * (1.0 - smoothstep(0.58, 1.32, length(diskPosition))) * (1.0 - weight);
        // 前景既不能被卷入倒像，也不能被偏折后的远景覆盖。
        if ((weight > 0.0 || shadow > 0.0) && (weight == 0.0 || texture(SceneDepth, src).r >= gl_FragCoord.z)
        && texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r >= gl_FragDepth) {
            vec3 background = texture(SceneColor, clamp(src, 0.0, 1.0)).rgb;
            vec3 light = min(radiance, vec3(alpha));
            vec3 color = light + background * (1.0 - alpha) * weight;
            float coverage = alpha + (1.0 - alpha) * (weight + shadow);
            fragColor = vec4(color / coverage, coverage) * ColorModulator;
            return;
        }
    }
    if (alpha < 0.008) discard;
    if (emissionPass) {
        float brightness = max(radiance.r, max(radiance.g, radiance.b));
        fragColor = vec4(clamp(radiance * smoothstep(0.26, 0.95, brightness), 0.0, 1.0), 1.0);
        return;
    }
    vec3 diskColor = clamp(radiance / alpha, 0.0, 1.0);
    fragColor = vec4(diskColor, alpha) * ColorModulator;
}
