#version 150

uniform sampler2D Sampler0;

uniform float uTime;
uniform vec2 uResolution;
uniform vec4 uTextBounds;
uniform int uMode;
uniform vec3 uColor1;
uniform vec3 uColor2;
uniform vec3 uColor3;

in vec2 texCoord0;

out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise2d(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float sampleMask(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return 0.0;
    return texture(Sampler0, vec2(uv.x, 1.0 - uv.y)).a;
}

float outlineMask(vec2 uv, vec2 px) {
    float a = 0.0;
    a = max(a, sampleMask(uv + vec2(px.x, 0.0)));
    a = max(a, sampleMask(uv - vec2(px.x, 0.0)));
    a = max(a, sampleMask(uv + vec2(0.0, px.y)));
    a = max(a, sampleMask(uv - vec2(0.0, px.y)));
    return a;
}

vec4 effectGravityLens(vec2 uv, vec2 px) {
    float t = uTime;
    // Oscillate black hole across text bounds (8s loop)
    float sweep = 0.5 - 0.5 * cos(t * 0.785398);
    float bx = mix(uTextBounds.x + 0.04, uTextBounds.z - 0.04, sweep);
    float by = mix(uTextBounds.y, uTextBounds.w, 0.5 + 0.14 * sin(t * 1.570796));
    vec2 bh = vec2(bx, by);

    float aspect = uResolution.x / max(uResolution.y, 1.0);
    vec2 delta = uv - bh;
    vec2 dAspect = vec2(delta.x * aspect, delta.y);
    float r = length(dAspect);

    float horizonR = 0.14;
    float lensStrength = 0.011;
    vec2 pull = (r > 0.001) ? (delta / max(r, 0.035)) * (lensStrength / (r + 0.045)) : vec2(0.0);
    vec2 sampleUv = uv + pull * vec2(1.0 / aspect, 1.0);

    float mask = sampleMask(sampleUv);
    float edge = outlineMask(sampleUv, px * 0.8);

    // Tilted accretion disk
    float tilt = -0.32;
    float cs = cos(tilt), sn = sin(tilt);
    vec2 rotD = vec2(dAspect.x * cs - dAspect.y * sn, dAspect.x * sn + dAspect.y * cs);
    vec2 diskCoord = vec2(rotD.x, rotD.y * 3.1);
    float diskR = length(diskCoord);
    float diskAng = atan(diskCoord.y, diskCoord.x);
    float swirl = noise2d(vec2(diskR * 18.0 - t * 3.5, diskAng * 2.5 + t * 2.0));
    float diskBand = smoothstep(0.11, 0.17, diskR) * (1.0 - smoothstep(0.28, 0.42, diskR));
    float doppler = 0.65 + 0.35 * cos(diskAng + 0.6);
    float diskAlpha = diskBand * (0.55 + 0.45 * swirl) * doppler;

    // Photon ring + outer glow
    float photonRing = exp(-pow((r - horizonR * 1.15) / 0.025, 2.0));
    float halo = exp(-r * 6.5) * 0.65;

    // Text color: warm/dimmed near black hole
    float nearHole = smoothstep(0.45, 0.12, r);
    vec3 textCol = mix(uColor1, uColor2, nearHole * 0.75);

    vec4 col = vec4(0.0);
    // Outer halo
    col.rgb += uColor3 * halo;
    col.a = max(col.a, halo * 0.8);

    // Back half of accretion disk (rotD.y < 0)
    if (rotD.y < 0.0 && r > horizonR) {
        vec3 dCol = mix(uColor3, uColor2, diskAlpha);
        col.rgb = mix(col.rgb, dCol, diskAlpha * 0.85);
        col.a = max(col.a, diskAlpha * 0.85);
    }

    // Lensed text outline + fill
    if (edge > 0.1 && mask < 0.5) {
        col.rgb = mix(col.rgb, vec3(0.06, 0.03, 0.12), edge * 0.9);
        col.a = max(col.a, edge * 0.9);
    }
    if (mask > 0.1) {
        col.rgb = mix(col.rgb, textCol, mask);
        col.a = max(col.a, mask);
    }

    // Event horizon black core
    float bhCore = 1.0 - smoothstep(horizonR - 0.015, horizonR + 0.01, r);
    col.rgb = mix(col.rgb, vec3(0.01, 0.0, 0.03), bhCore);
    col.a = max(col.a, bhCore);

    // Photon ring
    col.rgb += mix(uColor2, vec3(1.0), 0.65) * photonRing * 0.95;
    col.a = max(col.a, photonRing * 0.9);

    // Front half of accretion disk crossing over black hole
    if (rotD.y >= 0.0) {
        vec3 dCol = mix(uColor2, vec3(1.0), diskAlpha * 0.55);
        col.rgb = mix(col.rgb, dCol, diskAlpha * 0.9);
        col.a = max(col.a, diskAlpha * 0.9);
    }

    return clamp(col, 0.0, 1.0);
}

vec4 effectMelting(vec2 uv, vec2 px) {
    float t = uTime;
    // Droop lower half of text
    float textH = max(uTextBounds.w - uTextBounds.y, 0.01);
    float relY = clamp((uv.y - uTextBounds.y) / textH, 0.0, 1.0);
    float sway = sin(uv.x * 38.0 + t * 2.4) * px.y * 1.4 * relY * relY;
    float droop = relY * relY * px.y * 2.2 + sway;
    vec2 sampleUv = uv - vec2(0.0, droop);

    float mask = sampleMask(sampleUv);
    float upMask = sampleMask(sampleUv - vec2(0.0, px.y * 1.2));
    float dnMask = sampleMask(sampleUv + vec2(0.0, px.y * 1.2));
    float edge = outlineMask(sampleUv, px * 0.85);

    // Periodic molten beads swelling and dripping under text
    float drip = 0.0;
    float dripHeat = 0.0;
    float colIdx = floor(uv.x / (px.x * 5.0));
    float seed = hash12(vec2(colIdx, 7.0));
    if (seed > 0.35) {
        float period = 2.6 + seed * 1.6;
        float phase = fract(t / period + seed * 3.1);
        float cx = (colIdx + 0.5) * px.x * 5.0;
        // Check if text exists above this column
        float hasTextAbove = sampleMask(vec2(cx, mix(uTextBounds.y, uTextBounds.w, 0.72)));
        if (hasTextAbove > 0.2 && cx >= uTextBounds.x && cx <= uTextBounds.z) {
            float startY = uTextBounds.w - px.y * 1.0;
            float fallY = (phase < 0.55)
                ? startY + (phase / 0.55) * px.y * 2.5
                : startY + px.y * 2.5 + pow((phase - 0.55) / 0.45, 1.8) * px.y * 11.0;
            float aspect = uResolution.x / max(uResolution.y, 1.0);
            vec2 d = vec2((uv.x - cx) * aspect, (uv.y - fallY) * (phase < 0.55 ? 0.75 : 1.0));
            float r = length(d);
            float rad = (phase < 0.55) ? (0.04 + 0.04 * (phase / 0.55)) : 0.055 * (1.0 - (phase - 0.55) * 0.7);
            drip = 1.0 - smoothstep(rad * 0.6, rad, r);
            dripHeat = (phase < 0.55) ? 0.75 : max(0.1, 1.0 - (phase - 0.55) * 1.8);
        }
    }

    // Dross / slag noise on surface
    float dross = noise2d(vec2(uv.x * 45.0, uv.y * 45.0 - t * 1.2));
    float coreHeat = clamp(1.0 - relY * 0.55 - (1.0 - min(upMask, dnMask)) * 0.35 + (dross - 0.5) * 0.3, 0.0, 1.0);
    vec3 moltenCol = (coreHeat > 0.55)
        ? mix(uColor2, uColor1, (coreHeat - 0.55) / 0.45)
        : mix(uColor3, uColor2, coreHeat / 0.55);

    vec4 col = vec4(0.0);
    if (edge > 0.1 && mask < 0.5) {
        col.rgb = uColor3 * 0.35;
        col.a = edge * 0.9;
    }
    if (mask > 0.1) {
        col.rgb = mix(col.rgb, moltenCol, mask);
        col.a = max(col.a, mask);
    }
    if (drip > 0.05) {
        vec3 dripCol = mix(uColor3, uColor2, dripHeat);
        col.rgb = mix(col.rgb, dripCol, drip);
        col.a = max(col.a, drip);
    }

    return clamp(col, 0.0, 1.0);
}

vec4 effectArcPlasma(vec2 uv, vec2 px) {
    float t = uTime;
    float mask = sampleMask(uv);
    float edge = outlineMask(uv, px * 0.9);
    float halo = outlineMask(uv, px * 2.4) * 0.45;

    // Flowing Echoite base gradient
    float wave = 0.5 + 0.5 * sin(uv.x * 16.0 - t * 3.8 + uv.y * 6.0);
    vec3 baseCol = mix(uColor2, uColor1, wave * 0.65);

    // High-voltage plasma arc bolt snapping across the text at ~14 Hz
    float bucket = floor(t * 14.0);
    float arcY = mix(uTextBounds.y, uTextBounds.w, 0.2 + 0.6 * hash12(vec2(bucket, 13.0)));
    float jag = (noise2d(vec2(uv.x * 28.0 + bucket * 7.1, bucket * 3.7)) - 0.5) * 0.16;
    float distBolt = abs(uv.y - (arcY + jag));
    float boltActive = step(0.32, hash12(vec2(bucket, 91.0)));
    float bolt = boltActive * exp(-distBolt * 38.0) * step(uTextBounds.x - 0.04, uv.x) * step(uv.x, uTextBounds.z + 0.04);

    // Random electric sparks on strokes
    float spark = mask * step(0.91, hash12(vec2(floor(uv.x / (px.x * 2.0)), bucket + floor(uv.y / (px.y * 2.0)))));

    vec4 col = vec4(0.0);
    col.rgb += uColor3 * halo;
    col.a = max(col.a, halo * 0.75);

    if (edge > 0.1 && mask < 0.5) {
        col.rgb = mix(col.rgb, vec3(0.03, 0.09, 0.16), edge * 0.92);
        col.a = max(col.a, edge * 0.92);
    }
    if (mask > 0.1) {
        col.rgb = mix(col.rgb, baseCol, mask);
        col.a = max(col.a, mask);
    }

    col.rgb += mix(uColor2, vec3(1.0), 0.8) * (bolt * 0.85 + spark * 0.9);
    col.a = max(col.a, bolt * 0.75);

    return clamp(col, 0.0, 1.0);
}

void main() {
    vec2 px = 1.0 / max(uResolution, vec2(1.0));
    if (uMode == 0) {
        fragColor = effectGravityLens(texCoord0, px);
    } else if (uMode == 1) {
        fragColor = effectMelting(texCoord0, px);
    } else {
        fragColor = effectArcPlasma(texCoord0, px);
    }
}
