#version 150

// The smog boiling off Phlegethontic ichor: thin, churning, acrid black-red fumes over its pools and clinging to its
// falls, lit from below by the boiling blood. It is not weather: it lunges. Each patch leans and reaches toward a
// near viewer in sudden surges, as if it knew where they stood. Each patch is a bounded volume, marched a few steps up
// to the scene's depth (the Cortical Storm's box-and-march vertex stage feeds it).
//
// The patch's values (camera-relative): column 0 its centre and fade; 1 its half-extents and kind (0 pool, 1 fall);
// 2 the surface height it boils off (y) and its seed (z).
//
// Drawn stylized like the Cortical Storm (owner, 2026-12-09): marched once per screen cell of CELL_LINES rows to the
// screen's height, its light posterized into flat bands and its opacity into steps. Terrain still cuts it per pixel.
// The client setting stylizedStormAndSmog turns it off, back to a smooth per-pixel march.

uniform sampler2D Sampler0;
uniform mat4 ProjMat;
uniform mat4 StormView;
uniform vec2 ScreenSize;
uniform float HemoTime;
// 1 draws it stylized, 0 smooth (client setting stylizedStormAndSmog).
uniform float Stylized;
uniform vec4 ColorModulator;

in vec3 rayPos;
flat in mat4 bank;
flat in float bankFade;

out vec4 fragColor;

#moj_import <hemomancy:noise/haze_noise.glsl>

const int STEPS = 10;
// From inside the smog a ray marches at most this far, so the steps stay short and the fumes stay smooth.
const float MAX_MARCH = 14.0;
// Thin: even its thickest churn never quite hides what stands behind it.
const float EXTINCTION = 0.9;
const float MAX_ALPHA = 0.82;
// How far (blocks) the smog may lunge toward a near viewer; the renderer pads its box by as much.
const float REACH = 3.0;

// The smog's pixel grid (about this many cells from the bottom of the screen to the top), its flat tone bands and its
// opacity steps.
const float CELL_LINES = 270.0;
const float TONE_BANDS = 5.0;
const float ALPHA_STEPS = 5.0;

const vec3 SOOT = vec3(0.016, 0.006, 0.007);
const vec3 SMOKE = vec3(0.075, 0.022, 0.020);
const vec3 BLOOD_GLOW = vec3(0.62, 0.045, 0.025);
const vec3 EMBER = vec3(1.0, 0.30, 0.07);

// How high (blocks) a pool's smog may stand over its surface: the top of its box.
float poolTop() {
    return bank[0].y + bank[1].y - bank[2].y;
}

float seconds() {
    return HemoTime * 0.05;
}

// The ray's span inside the padded ellipsoid; x > y when it misses.
vec2 patchSpan(vec3 rd) {
    vec3 radii = bank[1].xyz + vec3(REACH);
    vec3 o = -bank[0].xyz / radii;
    vec3 d = rd / radii;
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

// How hard the patch is reaching for the viewer right now: sudden surges, stronger the nearer they stand.
float aggression(float seed, float t) {
    vec3 centre = bank[0].xyz;
    float gap = length(centre) - max(bank[1].x, bank[1].z);
    float near = 1.0 - smoothstep(3.0, 24.0, gap);
    float beat = 0.5 + 0.5 * sin(t * 1.7 + seed * 0.37);
    float surge = pow(beat, 7.0);
    float twitch = pow(0.5 + 0.5 * sin(t * 4.3 + seed), 12.0) * 0.4;
    return near * (0.35 + 0.65 * surge) + (surge + twitch) * 0.18;
}

// The smog's density at a camera-relative point, and its height over the boiling surface.
float smog(vec3 p, float t, float seed, float reach, bool fine, out float height) {
    vec3 centre = bank[0].xyz;
    vec3 radii = bank[1].xyz;
    bool fall = bank[1].w > 0.5;
    height = p.y - bank[2].y;
    // It leans toward the viewer: what is drawn here is the smog that stood a little further from them, so the
    // whole patch reaches out, its upper reaches most.
    vec3 toViewer = normalize(-centre + vec3(0.0, 0.001, 0.0));
    float lift = fall ? 1.0 : clamp(height / max(radii.y * 1.6, 1.0), 0.0, 1.0);
    vec3 q = p - centre - toViewer * reach * REACH * (0.35 + 0.65 * lift);

    vec3 u = q / radii;
    float envelope;
    if (fall) {
        // Clinging to the fall: a ragged column, thickest at its foot where the blood crashes.
        float across = length(u.xz);
        envelope = (1.0 - smoothstep(0.35, 1.0, across)) * (1.0 - smoothstep(0.8, 1.0, abs(u.y)));
        envelope *= 0.6 + 0.4 * smoothstep(0.6, -0.9, u.y);
    } else {
        // Boiling off the pool: a low haze hugging the surface, torn but never above its top (the box's top, at most
        // a block and a half over the blood), nothing below the blood.
        float across = length(u.xz);
        float cap = poolTop();
        envelope = (1.0 - smoothstep(0.45, 1.0, across)) * smoothstep(-0.3, 0.15, height)
                * (1.0 - smoothstep(cap * 0.55, cap, height));
    }
    if (envelope <= 0.001) return 0.0;

    // Churn: a fast, turning warp under ridged noise drawn upward, so the fumes roll, split and claw.
    vec3 s = vec3(seed * 1.31, seed * 0.77, seed * 2.03);
    vec3 rise = vec3(0.0, fall ? t * 1.6 : -t * 1.1, 0.0);
    vec3 wq = q * 0.28 + s + vec3(t * 0.21, -t * 0.35, t * 0.17);
    vec3 warp = vec3(valueNoise3(wq), valueNoise3(wq + vec3(13.1, 7.7, 3.3)), valueNoise3(wq + vec3(5.9, 21.3, 11.7)))
            - 0.5;
    vec3 cq = q * vec3(0.55, 0.32, 0.55) + warp * (2.6 + 1.6 * reach) + rise + s;
    float ridge = 1.0 - abs(valueNoise3(cq) * 2.0 - 1.0);
    float claws = ridge * ridge * ridge;
    float body = fbm3(cq * 0.6 + vec3(0.0, t * 0.2, 0.0), fine ? 3 : 2);
    if (fine) {
        float fine2 = 1.0 - abs(valueNoise3(cq * 2.3 + warp * 3.0) * 2.0 - 1.0);
        claws *= 0.55 + 0.75 * fine2;
    }
    // Thin between the claws: torn gaps open and close as it churns.
    float field = claws * 1.25 + (body - 0.45) * 0.9;
    // A pool's fumes thin as they rise, but the claws carry them higher: torn fingers, not a flat sheet.
    float climb = fall ? 1.0 : exp(-max(height, 0.0) / max(poolTop() * (0.25 + 0.7 * claws), 0.25));
    return envelope * climb * smoothstep(0.12, 0.7, field) * (0.85 + 0.7 * reach);
}

void main() {
    float fade = bankFade;
    if (fade <= 0.002) discard;
    // The view ray through the centre of this pixel's cell, so a whole cell shows one sample of smog.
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
    vec2 span = patchSpan(rd);
    float tNear = max(span.x, 0.05);
    // The march is laid out by the cell's own depth, so every pixel of a cell samples the same points (laid out by
    // each pixel's depth, rows over a grazing surface fell on different bands and striped); each pixel's own depth
    // only cuts it short.
    float pixelScene = sceneDistance(gl_FragCoord.xy);
    float cellScene = stylized ? sceneDistance(cellPos) : pixelScene;
    if (pixelScene <= tNear) discard;
    float tFar = min(min(span.y, cellScene), tNear + MAX_MARCH);
    if (tFar <= tNear) discard;

    float t = seconds();
    float seed = bank[2].z;
    float reach = aggression(seed, t);
    float dt = (tFar - tNear) / float(STEPS);
    // Stylized, one march offset for every cell: a scattered one flips neighbouring cells between bands into a
    // speckle. Smooth, a light per-pixel offset hides the steps.
    float jitter = stylized ? 0.5 : 0.5 + 0.22 * (hash13(vec3(gl_FragCoord.xy, fract(HemoTime * 0.013) * 89.0)) - 0.5);
    float sceneT = tFar;

    float transmit = 1.0;
    vec3 gathered = vec3(0.0);
    for (int i = 0; i < STEPS; i++) {
        float at = tNear + (float(i) + jitter) * dt;
        if (at > pixelScene) break;
        vec3 p = rd * at;
        float height;
        float density = smog(p, t, seed, reach, i < STEPS - 3, height);
        // Eases out against whatever stands in it, so no hard line shows where the fumes meet rock.
        density *= smoothstep(0.0, 1.5, sceneT - at);
        if (density < 0.003) continue;

        // Lit from below by the boiling blood, dark and sooty above; embers flare in the thickest claws near the
        // surface, and the whole patch flushes red as it surges.
        // A pool's haze is low, so its glow and soot bands are drawn in proportion to it.
        bool fall = bank[1].w > 0.5;
        float glowFall = exp(-max(height, 0.0) / (fall ? 1.1 : max(poolTop() * 0.3, 0.3)));
        float flicker = 0.75 + 0.25 * sin(t * 9.0 + p.x * 0.7 + p.z * 0.5) * sin(t * 6.1 + p.y);
        vec3 colour = mix(SMOKE, SOOT, smoothstep(0.0, fall ? 2.5 : poolTop() * 0.75, height));
        colour += BLOOD_GLOW * glowFall * flicker * (0.35 + 0.5 * reach);
        float ember = smoothstep(0.62, 0.9, density) * glowFall;
        colour += EMBER * ember * 0.6 * flicker;

        float absorb = 1.0 - exp(-density * EXTINCTION * dt);
        gathered += transmit * absorb * colour;
        transmit *= 1.0 - absorb;
        if (transmit < 0.05) break;
    }
    float alpha = min(1.0 - transmit, MAX_ALPHA);
    if (alpha <= 0.004) discard;
    vec3 colour = gathered / max(1.0 - transmit, 1.0e-4);
    // Posterized: the light falls into flat bands (counted on its square root; the lowest is black soot), and the
    // fumes into a few opacity steps with a hard edge.
    if (stylized) {
        float tone = max(max(colour.r, colour.g), colour.b);
        float banded = floor(sqrt(tone) * TONE_BANDS + 0.5) / TONE_BANDS;
        colour *= banded * banded / max(tone, 1.0e-4);
        alpha = floor(alpha * ALPHA_STEPS + 0.35) / ALPHA_STEPS;
        if (alpha <= 0.0) discard;
    }
    fragColor = vec4(colour, alpha * fade) * ColorModulator;
}
