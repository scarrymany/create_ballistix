#version 150

// Analogue 5.8 GHz FPV video: a soft, slightly smeared picture that loses colour, grows grain and tears into
// shifted lines as the link weakens, jolts on hits and blasts, and gives way to snow when the signal is gone.
// Noise and Snow are 0..1 from DroneFeed; Tear is a short-lived jolt; Clock is seconds since connecting.
// Vision picks the camera mode: 0 day, 1 night (amplified green), 2 thermal (cold grey world, white-hot outlines).

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;

uniform float Noise;
uniform float Tear;
uniform float Snow;
uniform float Clock;
uniform float Vision;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

const float VIDEO_LINES = 480.0;
const vec3 LUMA = vec3(0.299, 0.587, 0.114);

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

void main() {
    float t = Clock;
    vec2 uv = texCoord;

    // a hard jolt makes the frame lose vertical sync for a moment
    uv.y = fract(uv.y + Tear * Tear * 0.2 * sin(t * 9.0));

    // whole lines slip sideways, more and wider the worse the link
    float row = floor(uv.y * VIDEO_LINES);
    float rowNoise = hash(vec2(row, floor(t * 60.0)));
    float slipping = step(1.0 - (Noise * 0.3 + Tear * 0.7), rowNoise);
    uv.x += (rowNoise - 0.5) * (Tear * 0.08 + Noise * 0.015) * slipping;
    uv.x += sin(uv.y * 40.0 + t * 4.0) * 0.0012 * Noise;

    // chroma bleeds sideways and the picture is a little soft, as analogue video is
    float bleed = 0.0012 + Noise * 0.004 + Tear * 0.012;
    vec3 col;
    col.r = texture(DiffuseSampler, vec2(uv.x + bleed, uv.y)).r;
    col.g = texture(DiffuseSampler, uv).g;
    col.b = texture(DiffuseSampler, vec2(uv.x - bleed, uv.y)).b;
    vec2 smear = vec2(oneTexel.x * 1.5, 0.0);
    vec3 soft = (texture(DiffuseSampler, uv + smear).rgb + texture(DiffuseSampler, uv - smear).rgb) * 0.5;
    col = mix(col, soft, 0.3);

    // colour goes first when the signal drops
    col = mix(col, vec3(dot(col, LUMA)), clamp(Noise * 1.2, 0.0, 0.85));

    float luma = dot(col, LUMA);
    if (Vision > 0.5 && Vision < 1.5) {
        // image intensifier: lifts the dark hard, flattens the highlights, all in phosphor green with heavy grain
        float lifted = pow(clamp(luma, 0.0, 1.0), 0.4) * 1.15;
        col = vec3(0.18, 1.0, 0.32) * lifted;
    } else if (Vision > 1.5) {
        // thermal: the world is cold and dim; the glowing outlines of living things stay bright white
        float hot = smoothstep(0.86, 0.97, min(col.r, min(col.g, col.b)));
        col = vec3(luma * 0.45 + 0.05);
        col = mix(col, vec3(1.0), hot);
    }

    // grain, and white sparkles on a weak link
    vec2 px = floor(texCoord * InSize / 2.0);
    float grain = hash(px + fract(t * 13.7) * 100.0);
    col += (grain - 0.5) * (0.05 + Noise * 0.55 + (Vision > 0.5 && Vision < 1.5 ? 0.12 : 0.0));
    float sparkle = step(1.0 - Noise * Noise * 0.08, hash(px * 1.3 + vec2(t, -t)));
    col = mix(col, vec3(1.0), sparkle * 0.8);

    // scanlines, a dark band rolling through on a poor signal, and the lens vignette
    col *= 0.95 + 0.05 * sin(texCoord.y * InSize.y * 3.14159);
    float band = smoothstep(0.0, 0.08, abs(fract(texCoord.y * 0.5 - t * 0.35) - 0.5));
    col *= mix(1.0, 0.7 + 0.3 * band, Noise);
    vec2 v = texCoord - 0.5;
    col *= 1.0 - dot(v, v) * 0.55;

    // no lock at all: snow with faint line structure
    float snow = hash(px * 0.7 + vec2(t * 91.0, t * 37.0));
    float lineNoise = hash(vec2(row, floor(t * 30.0)));
    col = mix(col, vec3(snow * 0.8 + lineNoise * 0.15), Snow);

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
