#version 150

#moj_import <fog.glsl>

// Spilled blood lying on a surface (ground blood, stage 1). Its outline comes from its seed: broad lobes round the
// edge, a ragged rim at world scale and a spatter of droplets thrown past it. Its age decides the look: wet blood is
// glossy and mirrors the sky, thin and bright at the edge and deep where it pools; tacky blood has lost its gloss,
// darkened and skinned over, darkest in a ring where the edge dried first; a dry pool is a brown crust broken into
// plates whose cracks show the ground, flaking away at the end of its life. A creature's blood properties tint it.

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float HemoTime;
uniform vec3 ViewUp;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightColor;
in vec2 plane;
in vec3 viewPos;
in vec3 viewNormal;
flat in vec3 poolData;

out vec4 fragColor;

float poolHash(vec2 q, float seed) {
    return fract(sin(dot(q, vec2(41.37, 289.13)) + seed * 7.123) * 24634.6345);
}

float poolNoise(vec2 q, float seed) {
    vec2 cell = floor(q);
    vec2 f = fract(q);
    vec2 w = f * f * (3.0 - 2.0 * f);
    return mix(mix(poolHash(cell, seed), poolHash(cell + vec2(1.0, 0.0), seed), w.x),
            mix(poolHash(cell + vec2(0.0, 1.0), seed), poolHash(cell + vec2(1.0, 1.0), seed), w.x), w.y);
}

float poolFbm(vec2 q, float seed) {
    float total = 0.0;
    float amplitude = 0.5;
    mat2 turn = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        total += poolNoise(q, seed) * amplitude;
        q = turn * q * 2.07 + vec2(3.17, -1.29);
        amplitude *= 0.5;
    }
    return total;
}

// The nearest and second nearest plate centres of a dry crust: x the distance to the nearest, y to the second.
vec2 poolPlates(vec2 q, float seed) {
    vec2 cell = floor(q);
    vec2 f = fract(q);
    float first = 8.0;
    float second = 8.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 id = vec2(float(x), float(y));
            vec2 centre = id + 0.15 + 0.7 * vec2(poolHash(cell + id, seed + 11.0), poolHash(cell + id, seed + 23.0));
            float d = length(centre - f);
            if (d < first) {
                second = first;
                first = d;
            } else if (d < second) {
                second = d;
            }
        }
    }
    return vec2(first, second);
}

// Droplets thrown past the edge: how much of one covers q, 0 to 1.
float poolSpatter(vec2 q, float rim, float seed) {
    const float SIZE = 0.16;
    vec2 cell = floor(q / SIZE);
    float cover = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 id = cell + vec2(float(x), float(y));
            vec2 centre = (id + 0.2 + 0.6 * vec2(poolHash(id, seed + 31.0), poolHash(id, seed + 37.0))) * SIZE;
            float outward = length(centre) / rim;
            // Most droplets lie just past the edge, fewer further out; none inside the pool.
            float chance = smoothstep(0.92, 1.0, outward) * (1.0 - smoothstep(1.05, 1.45, outward)) * 0.45;
            if (poolHash(id, seed + 41.0) > chance) continue;
            float size = SIZE * mix(0.14, 0.34, poolHash(id, seed + 43.0)) * mix(1.0, 0.6, smoothstep(1.0, 1.4, outward));
            float d = length(q - centre);
            cover = max(cover, smoothstep(size, size * 0.6, d));
        }
    }
    return cover;
}

void main() {
    float seed = poolData.x;
    float radius = max(poolData.y, 0.03);
    float phase = poolData.z;
    vec2 p = plane;
    float dist = length(p);
    vec2 heading = p / max(dist, 0.0001);

    // The outline: broad lobes round the edge from the seed, and a ragged rim at the scale of the world.
    float lobes = poolFbm(heading * 1.35 + vec2(seed * 0.731, seed * 0.217), seed) - 0.5;
    float ragged = poolFbm(p * 4.5, seed + 5.0) - 0.5;
    float rim = radius * (1.0 + 0.45 * lobes + 0.16 * ragged);
    float d = dist / max(rim, 0.01);
    float body = 1.0 - smoothstep(0.95, 1.0, d);
    float spatter = phase < 2.6 ? poolSpatter(p, rim, seed) : 0.0;
    float shape = max(body, spatter);
    if (shape < 0.01) {
        discard;
    }
    // How deep the blood stands: deepest inside, thin at the edge and in the droplets.
    float depth = max(clamp((1.0 - d) * 1.6, 0.0, 1.0) * body, spatter * 0.12);

    float wet = 1.0 - smoothstep(0.92, 1.06, phase);
    float dry = smoothstep(1.92, 2.08, phase);
    float tacky = clamp(1.0 - wet - dry, 0.0, 1.0);
    float fresh = 1.0 - smoothstep(0.0, 0.02, phase);
    float drying = clamp(phase - 1.0, 0.0, 1.0);

    // Wet: thin bright red at the edge, deep and nearly black where it pools, slowly marbled.
    float marble = poolFbm(p * 2.6 + vec2(HemoTime * 0.0015, -HemoTime * 0.001), seed + 7.0);
    vec3 wetColor = mix(vec3(0.46, 0.022, 0.036), vec3(0.24, 0.005, 0.018), smoothstep(0.0, 0.5, depth));
    wetColor *= 0.88 + 0.24 * marble;
    wetColor += vec3(0.14, 0.0, 0.008) * fresh;

    // Tacky: the gloss is gone and the colour has darkened; a skin wrinkles over it and the edge, dried first, is darkest.
    float skin = poolFbm(p * 13.0, seed + 9.0);
    vec3 tackyColor = mix(vec3(0.30, 0.040, 0.040), vec3(0.20, 0.022, 0.026), smoothstep(0.0, 0.4, depth));
    tackyColor *= mix(1.0, 0.82, drying);
    tackyColor *= 0.82 + 0.36 * skin;
    tackyColor *= 1.0 - 0.35 * exp(-pow((d - 0.9) / 0.07, 2.0));

    // Dry: a brown crust cracked into plates; the cracks show the ground, the plates' edges curl up and catch light.
    vec2 plates = poolPlates(p * 6.5, seed + 13.0);
    float edge = plates.y - plates.x;
    float crack = 1.0 - smoothstep(0.035, 0.10, edge);
    float curl = smoothstep(0.10, 0.18, edge) * (1.0 - smoothstep(0.18, 0.34, edge));
    float flake = poolFbm(p * 9.0, seed + 17.0);
    vec3 dryColor = mix(vec3(0.20, 0.060, 0.045), vec3(0.32, 0.105, 0.070), flake);
    dryColor = mix(dryColor, vec3(0.42, 0.16, 0.11), curl * 0.45);
    dryColor = mix(dryColor, vec3(0.06, 0.018, 0.016), crack);

    vec3 color = wetColor * wet + tackyColor * tacky + dryColor * dry;

    // The creature's blood properties tint it, keeping its lightness.
    float lightness = dot(color, vec3(0.30, 0.59, 0.11));
    color = mix(color, vertexColor.rgb * lightness * 3.0, vertexColor.a);

    // Lit by the world where it lies.
    color *= lightColor.rgb;

    // Sheen: wet blood mirrors the sky, its surface rippled a little; tacky keeps a trace of it, dry none.
    vec3 ray = normalize(viewPos);
    vec3 n = normalize(viewNormal);
    vec3 across = normalize(cross(n, abs(n.y) > 0.9 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0)));
    vec3 along = cross(n, across);
    float e = 0.05;
    vec2 flow = vec2(HemoTime * 0.002);
    float h0 = poolFbm(p * 3.0 + flow, seed + 19.0);
    float hx = poolFbm(p * 3.0 + vec2(e, 0.0) + flow, seed + 19.0);
    float hy = poolFbm(p * 3.0 + vec2(0.0, e) + flow, seed + 19.0);
    vec3 surface = normalize(n + (across * (h0 - hx) + along * (h0 - hy)) * 2.4);
    vec3 bounce = reflect(ray, surface);
    float facing = clamp(dot(-ray, surface), 0.0, 1.0);
    float fresnel = 0.05 + 0.95 * pow(1.0 - facing, 5.0);
    float skyward = dot(bounce, normalize(ViewUp));
    vec3 sky = mix(vec3(0.10, 0.07, 0.08), vec3(0.78, 0.74, 0.80), smoothstep(-0.2, 0.8, skyward));
    float gloss = wet + tacky * 0.12 * (1.0 - drying);
    float light = max(max(lightColor.r, lightColor.g), lightColor.b);
    color = mix(color, sky * light, clamp(fresnel * 0.6, 0.0, 1.0) * gloss * smoothstep(0.0, 0.08, depth + spatter));
    // Highlights where the rippled surface turns the sky toward the eye: glossy streaks that drift slowly.
    vec3 half_ = normalize(normalize(ViewUp) - ray);
    // A broad soft sheen over the whole surface, and small sharp glints off its finer ripples.
    float fine0 = poolFbm(p * 9.0 - flow * 1.7, seed + 29.0);
    float fineX = poolFbm(p * 9.0 + vec2(e, 0.0) - flow * 1.7, seed + 29.0);
    float fineY = poolFbm(p * 9.0 + vec2(0.0, e) - flow * 1.7, seed + 29.0);
    vec3 ripple = normalize(surface + (across * (fine0 - fineX) + along * (fine0 - fineY)) * 4.0);
    float sheen = pow(max(dot(surface, half_), 0.0), 10.0) * 0.30;
    float glint = smoothstep(0.991, 0.999, dot(ripple, half_)) * 0.55 + pow(max(skyward, 0.0), 40.0) * 0.5;
    color += vec3(1.0, 0.80, 0.80) * (sheen + glint) * gloss * light * smoothstep(0.05, 0.3, depth);
    // The wet rim stands up in a thin meniscus that catches a little light.
    color += vec3(0.12, 0.01, 0.015) * exp(-pow((d - 0.92) / 0.04, 2.0)) * body * wet * light;

    float alpha = wet * mix(0.62, 0.96, smoothstep(0.0, 0.25, depth)) + tacky * 0.95
            + dry * (0.9 - 0.55 * crack * smoothstep(2.0, 2.4, phase));
    // The crust flakes away at the end of its life.
    float flaking = smoothstep(2.6, 3.0, phase);
    alpha *= 1.0 - smoothstep(flake - 0.25, flake + 0.05, flaking * 1.2);
    alpha *= shape;
    if (alpha < 0.004) {
        discard;
    }
    fragColor = linear_fog(vec4(color * ColorModulator.rgb, alpha * ColorModulator.a), vertexDistance, FogStart, FogEnd, FogColor);
}
