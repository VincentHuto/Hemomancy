#version 150

// The Cortical Storm's cloud banks (revision 2): separate, torn banks of cloud hanging among the islands and round the
// brain, the weather inside a skull. Each bank is a bounded volume: the view ray is met with the bank's ellipsoid and
// a few samples are marched through it, front to back, stopping at the scene's depth. Density falls to nothing well
// inside the ellipsoid (its edge never shows), is thinned away where the island it hangs by stands, and eases out
// against terrain (the brain included) by the scene's depth. A bank is lit from the brain's direction, dimly from above, and by any flash near it; flash light
// grows with depth into the bank, so its near billows stand dark against a lit heart.
//
// The bank's values (camera-relative): column 0 its centre; 1 its radii and yaw; 2 the island it hangs by (centre at
// the island's top, and radius, 0 for none); 3 that island's depth, the bank's seed and kind.
//
// Drawn stylized, to sit with block art (owner, 2026-12-09): each bank is marched once per screen cell of CELL_LINES
// rows to the screen's height, so it reads as chunky pixels, and its light and opacity are posterized into a few flat
// bands. Terrain still cuts it per pixel. The client setting stylizedStormAndSmog turns it off, back to a smooth
// per-pixel march.

uniform sampler2D Sampler0;
uniform mat4 ProjMat;
uniform mat4 StormView;
uniform vec2 ScreenSize;
uniform float HemoTime;
// 1 draws it stylized, 0 smooth (client setting stylizedStormAndSmog).
uniform float Stylized;
uniform float StormPresence;
uniform float StormDetail;
// The brain's centre, camera-relative.
uniform vec3 BrainCentre;
// xyz camera-relative, w intensity already decayed.
uniform vec4 Flash0;
uniform vec4 Flash1;
uniform vec4 Flash2;
uniform vec4 Flash3;
uniform vec4 Flash4;
uniform vec4 Flash5;
uniform vec4 Flash6;
uniform vec4 Flash7;
uniform vec4 ColorModulator;

in vec3 rayPos;
flat in mat4 bank;
flat in float bankFade;

out vec4 fragColor;

#moj_import <hemomancy:noise/haze_noise.glsl>

const int STEPS_EXTRA = 2;
const int MAX_STEPS = 12;
const float EXTINCTION = 0.42;
const float HAZE_DENSITY = 0.0042;

// The cloud's pixel grid: about this many cells from the bottom of the screen to the top.
const float CELL_LINES = 270.0;
// Flat tone bands in the light, and opacity steps in the body.
const float TONE_BANDS = 5.0;
const float ALPHA_STEPS = 5.0;

const vec3 BODY = vec3(0.043, 0.031, 0.071);
const vec3 LIT_BILLOW = vec3(0.141, 0.106, 0.239);
const vec3 RIM = vec3(0.420, 0.310, 0.659);
const vec3 FLASH_CORE = vec3(1.0, 0.949, 0.902);
// How much light a flash casts into the cloud: a glow through it, not a strobe (owner, 2026-12-09).
const float FLASH_LIGHT = 0.4;
const vec3 FLASH_FALLOFF = vec3(0.780, 0.482, 1.0);
// The brain's own light: a soft violet from its direction, the quiet storm's light.
const vec3 NERVE_LIGHT = vec3(0.52, 0.40, 0.80);
// The air between here and far cloud: mid violet.
const vec3 HAZE = vec3(0.16, 0.125, 0.25);

// Rounded billows with creases between them: each octave folded about its middle.
float billowFbm3(vec3 p, int octaves) {
    float total = 0.0;
    float amp = 0.5;
    float norm = 0.0;
    for (int octave = 0; octave < 3; octave++) {
        if (octave >= octaves) break;
        total += amp * (1.0 - abs(valueNoise3(p) * 2.0 - 1.0));
        norm += amp;
        p = p * 2.13 + vec3(5.3, 1.7, 9.1);
        amp *= 0.5;
    }
    return total / norm;
}

vec4 flashAt(int index) {
    vec4 flash = Flash7;
    if (index == 0) flash = Flash0;
    else if (index == 1) flash = Flash1;
    else if (index == 2) flash = Flash2;
    else if (index == 3) flash = Flash3;
    else if (index == 4) flash = Flash4;
    else if (index == 5) flash = Flash5;
    else if (index == 6) flash = Flash6;
    return vec4(flash.xyz, flash.w * FLASH_LIGHT);
}

// A camera-relative point in the bank's own frame, in blocks, turned by its yaw.
vec3 toBank(vec3 p) {
    vec3 d = p - bank[0].xyz;
    float c = cos(bank[1].w);
    float s = sin(bank[1].w);
    return vec3(d.x * c + d.z * s, d.y, -d.x * s + d.z * c);
}

// The bank's density at a point, with how deep in it the point lies (0 at its bound, 1 at its heart) and the point's
// height in the bank (-1 base, 1 top).
float bankDensity(vec3 p, bool fine, out float inner, out float height) {
    vec3 local = toBank(p);
    vec3 u = local / bank[1].xyz;
    height = u.y;
    if (bank[3].z > 8.5) {
        // The haze: a faint, slowly stirring murk thickest round the brain, nothing at its bound.
        vec3 q = local * 0.012 + vec3(HemoTime * 0.0006, 0.0, HemoTime * 0.0004);
        float stir = 0.55 + 0.9 * fbm3(q, 2);
        float edge = 1.0 - smoothstep(0.45, 1.0, length(u));
        inner = 0.0;
        return HAZE_DENSITY * stir * edge;
    }
    vec3 n = local + vec3(bank[3].y * 13.7, bank[3].y * 7.3, bank[3].y * 3.1);
    float size = min(min(bank[1].x, bank[1].z), bank[1].y * 2.2);
    vec3 drift = vec3(HemoTime * 0.004, HemoTime * 0.002, 0.0);
    // The shape is warped so a bank breaks into a few lobes with gaps between them and an irregular outline.
    vec3 wq = n * (1.1 / size) + drift * 0.05;
    vec3 warp = vec3(valueNoise3(wq), valueNoise3(wq + vec3(19.1, 3.7, 5.3)), valueNoise3(wq + vec3(37.7, 11.3, 2.9)))
            - 0.5;
    vec3 w = u + warp * vec3(0.9, 0.55, 0.9);
    // Flat-ish dark bases: the lower half is squashed, so the bottom reads level and the top swells.
    float r = length(vec3(w.x, w.y < 0.0 ? w.y * 1.7 : w.y * 0.9, w.z));
    // Big heads, small heads on them (mostly on the shoulders and top), a torn rim and shreds trailing off it.
    float lobes = billowFbm3(n * (1.7 / size) + drift * 0.1, 2);
    float heads = billowFbm3(n * (4.8 / size) + drift * 0.2, fine ? 3 : 2);
    float top = smoothstep(-0.3, 0.5, u.y);
    // The body is drawn well inside the bank's bound, so its noisy outline, not the bound, is what shows.
    float field = (0.62 - r) * 1.5 + (lobes - 0.55) * 1.0 + (heads - 0.55) * 0.45 * (0.35 + 0.65 * top);
    if (fine) {
        // Shreds drawn out along the bank's length, strongest where it thins to nothing.
        float shred = fbm3(n * vec3(0.05, 0.22, 0.12) + drift, 2) / 0.75;
        field += (shred - 0.5) * 0.8 * (1.0 - smoothstep(0.0, 0.3, field));
    }
    inner = clamp(field * 1.4, 0.0, 1.0);
    float density = smoothstep(0.0, 0.32, field);
    // A level base: below it the bank ends in a soft, slightly ragged floor.
    density *= smoothstep(-0.62, -0.4, u.y + (lobes - 0.55) * 0.25);
    // Nothing reaches the bound, however the noise falls.
    float bound = length(vec3(u.x, u.y < 0.0 ? u.y * 1.2 : u.y, u.z));
    density *= 1.0 - smoothstep(0.8, 0.98, bound);
    // A wisp is thin all through.
    if (bank[3].z > 1.5 && bank[3].z < 2.5) density *= 0.55;
    // No cloud where the island it hangs by stands.
    if (bank[2].w > 0.0) {
        vec3 rel = p - bank[2].xyz;
        float beyond = length(rel.xz) - bank[2].w * 1.2;
        float below = -rel.y - bank[3].x;
        float above = rel.y - 3.0;
        float clear = max(beyond, max(below, above));
        density *= smoothstep(-2.0, 7.0, clear);
    }
    // The brain is left to the depth fade below, which eases cloud out against its real surface: an ellipsoid round
    // it would cut a visible halo.
    return density;
}

// The ray's span inside the bank's ellipsoid; x > y when it misses.
vec2 bankSpan(vec3 rd) {
    vec3 o = toBank(vec3(0.0)) / bank[1].xyz;
    float c = cos(bank[1].w);
    float s = sin(bank[1].w);
    vec3 d = vec3(rd.x * c + rd.z * s, rd.y, -rd.x * s + rd.z * c) / bank[1].xyz;
    float a = dot(d, d);
    float b = dot(o, d);
    float k = dot(o, o) - 1.0;
    float h = b * b - a * k;
    if (h < 0.0) return vec2(1.0, -1.0);
    h = sqrt(h);
    return vec2((-b - h) / a, (-b + h) / a);
}

// How far the scene stands at a screen position, from the depth copy.
float sceneDistance(vec2 fragPos) {
    vec2 uv = fragPos / ScreenSize;
    float depth = texture(Sampler0, uv).r;
    if (depth >= 1.0) return 1.0e6;
    vec4 view = inverse(ProjMat) * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return length(view.xyz / view.w);
}

void main() {
    float shownFade = bankFade * StormPresence;
    if (shownFade <= 0.002) discard;
    // The view ray through the centre of this pixel's cell, so a whole cell shows one sample of cloud.
    // Smooth (the client setting off): each pixel marches its own ray.
    bool stylized = Stylized > 0.5;
    vec2 cellPos = gl_FragCoord.xy;
    vec3 rd = normalize(rayPos);
    if (stylized) {
        float cell = max(1.0, floor(ScreenSize.y / CELL_LINES + 0.5));
        cellPos = (floor(gl_FragCoord.xy / cell) + 0.5) * cell;
        vec4 viewRay = inverse(ProjMat) * vec4(cellPos / ScreenSize * 2.0 - 1.0, 1.0, 1.0);
        vec3 cellRay = normalize((inverse(StormView) * vec4(viewRay.xyz / viewRay.w, 0.0)).xyz);
        if (dot(cellRay, rayPos) > 0.0) rd = cellRay;
    }
    vec2 span = bankSpan(rd);
    float tNear = max(span.x, 0.05);
    // The march is laid out by the cell's own depth, so every pixel of a cell samples the same points; each pixel's
    // own depth only cuts it short.
    float pixelScene = sceneDistance(gl_FragCoord.xy);
    float cellScene = stylized ? sceneDistance(cellPos) : pixelScene;
    if (pixelScene <= tNear) discard;
    float tFar = min(span.y, cellScene);
    if (tFar <= tNear) discard;

    int steps = clamp(int(StormDetail + 0.5), 3, 8) + STEPS_EXTRA;
    float dt = (tFar - tNear) / float(steps);
    // Stylized, one march offset for every cell: a scattered one flipped neighbouring cells between bands into a
    // speckle. Smooth, a light, unpatterned per-pixel offset hides the steps.
    float jitter = stylized ? 0.5 : 0.5 + 0.35 * (hash13(vec3(gl_FragCoord.xy, fract(HemoTime * 0.01) * 97.0)) - 0.5);
    float sceneT = tFar;
    vec3 toBrainDir = normalize(BrainCentre - bank[0].xyz);
    float brainGap = length(BrainCentre - bank[0].xyz);
    float brainLight = 1.0 / (1.0 + brainGap * brainGap / (320.0 * 320.0));
    float transmit = 1.0;
    vec3 gathered = vec3(0.0);
    for (int i = 0; i < MAX_STEPS; i++) {
        if (i >= steps) break;
        float t = tNear + (float(i) + jitter) * dt;
        if (t > pixelScene) break;
        vec3 p = rd * t;
        float inner;
        float height;
        float density = bankDensity(p, i < steps - 2, inner, height);
        // Cloud eases out against terrain, so no hard line shows where it meets an island.
        density *= smoothstep(0.0, 5.0, span.y > sceneT ? sceneT - t : 1.0e3);
        if (bank[3].z > 8.5) {
            // The haze is lit only by the brain and the flashes: never black, never more than a veil.
            float glow = 1.0 / (1.0 + dot(BrainCentre - p, BrainCentre - p) / (260.0 * 260.0));
            float flashHaze = 0.0;
            for (int f = 0; f < 8; f++) {
                vec4 flash = flashAt(f);
                if (flash.w <= 0.001) continue;
                flashHaze += flash.w * exp(-length(flash.xyz - p) / 70.0);
            }
            vec3 hazeColour = HAZE * (0.7 + 1.1 * glow) + FLASH_FALLOFF * flashHaze * 0.5;
            float hazeAbsorb = 1.0 - exp(-density * dt);
            gathered += transmit * hazeAbsorb * hazeColour;
            transmit *= 1.0 - hazeAbsorb;
            continue;
        }
        if (density < 0.004) continue;

        // Light: the brain's from its side, a dim light from above, and the flashes near it.
        vec3 keyDir = toBrainDir * brainLight + vec3(0.0, 0.3, 0.0);
        float flashLight = 0.0;
        for (int f = 0; f < 8; f++) {
            vec4 flash = flashAt(f);
            if (flash.w <= 0.001) continue;
            vec3 toFlash = flash.xyz - p;
            float gap = dot(toFlash, toFlash);
            float close = flash.w * 2.2 / (1.0 + gap / (28.0 * 28.0));
            float halo = flash.w * 0.4 * exp(-sqrt(gap) / 90.0);
            flashLight += close + halo;
            keyDir += normalize(toFlash) * close * 4.0;
        }
        keyDir = normalize(keyDir);
        float innerShade;
        float heightShade;
        float blocker = bankDensity(p + keyDir * max(4.0, bank[1].y * 0.4), false, innerShade, heightShade);
        float shade = exp(-blocker * 2.2);
        // The bank's skin is lighter than its heart; its base is dark, its shoulders lit.
        float skin = 1.0 - inner;
        float lift = smoothstep(-0.8, 0.6, height);
        float within = 0.12 + 0.88 * smoothstep(0.1, 0.6, inner);

        // A dark storm body: light lives only on the skin that faces it, so each bank has a lit edge and a black heart.
        float edgeLight = shade * skin * skin;
        vec3 colour = BODY * (0.45 + 0.4 * lift);
        colour += LIT_BILLOW * (0.1 + 0.5 * lift) * edgeLight;
        colour += NERVE_LIGHT * brainLight * edgeLight * 1.5;
        colour += RIM * edgeLight * skin * lift * 0.9;
        vec3 flashColour = mix(FLASH_FALLOFF, FLASH_CORE, clamp(flashLight * 0.3, 0.0, 0.5));
        colour += flashColour * flashLight * (0.3 + 0.7 * shade) * within;

        float absorb = 1.0 - exp(-density * EXTINCTION * dt);
        gathered += transmit * absorb * colour;
        transmit *= 1.0 - absorb;
        if (transmit < 0.02) break;
    }
    float alpha = 1.0 - transmit;
    if (alpha <= 0.004) discard;
    vec3 colour = gathered / alpha;
    // A soft shoulder: bright light rolls off toward pale lilac and never clips to a flat white patch.
    float bright = max(max(colour.r, colour.g), colour.b);
    colour *= (1.0 - exp(-1.15 * bright)) / max(bright * 1.15, 1.0e-4) * 1.08;
    // Far banks sink into the violet haze, so they sit in the space instead of on it.
    float haze = bank[3].z > 8.5 ? 0.0 : (1.0 - exp(-tNear / 300.0)) * 0.7;
    colour = mix(colour, HAZE, haze);
    // Far banks thin as well as pale, so a distant one never stands as a flat dark cut-out.
    alpha *= 1.0 - 0.55 * haze;
    if (stylized && bank[3].z <= 8.5) {
        // Posterized: the light falls into flat bands (counted on its square root, so the dark body keeps steps of
        // its own), and the body into a few opacity steps with a hard outline.
        float tone = max(max(colour.r, colour.g), colour.b);
        float banded = max(floor(sqrt(tone) * TONE_BANDS + 0.5), 1.0) / TONE_BANDS;
        colour *= banded * banded / max(tone, 1.0e-4);
        alpha = floor(alpha * ALPHA_STEPS + 0.35) / ALPHA_STEPS;
        if (alpha <= 0.0) discard;
    }
    fragColor = vec4(colour, alpha * shownFade) * ColorModulator;
}
