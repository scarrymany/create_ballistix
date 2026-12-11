"""Synthesises every Create: Ballistix sound (mono .ogg, procedurally, no samples).

Usage (repo root): python3 art/tools/gen_sounds.py   (needs numpy and ffmpeg with libvorbis)
Writes src/main/resources/assets/create_ballistix/sounds/*.ogg. Deterministic: fixed seeds.
"""
import os, subprocess, tempfile, wave
import numpy as np

SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "create_ballistix",
                   "sounds")


def t(sec):
    return np.arange(int(SR * sec)) / SR


def noise(sec, seed):
    return np.random.default_rng(seed).uniform(-1, 1, int(SR * sec))


def lowpass(x, cutoff):
    """One-pole low-pass; cutoff may be an array (time-varying)."""
    cutoff = np.broadcast_to(np.asarray(cutoff, dtype=float), x.shape)
    a = np.exp(-2 * np.pi * cutoff / SR)
    y = np.empty_like(x)
    prev = 0.0
    for i in range(len(x)):
        prev = (1 - a[i]) * x[i] + a[i] * prev
        y[i] = prev
    return y


def highpass(x, cutoff):
    return x - lowpass(x, cutoff)


def lp2(x, cutoff):
    return lowpass(lowpass(x, cutoff), cutoff)


def env(n, attack, release, total=None):
    total = total or n / SR
    tt = np.arange(n) / SR
    a = np.clip(tt / max(attack, 1e-4), 0, 1)
    r = np.clip((total - tt) / max(release, 1e-4), 0, 1)
    return a * r


def expdecay(n, tau):
    return np.exp(-np.arange(n) / SR / tau)


def norm(x, peak=0.9):
    m = np.max(np.abs(x)) or 1
    return x / m * peak


def loopable(x, fade=0.25):
    """Crossfades the tail into the head so the sound loops without a click."""
    f = int(SR * fade)
    head, tail = x[:f].copy(), x[-f:]
    w = np.linspace(0, 1, f)
    x = x[:-f].copy()
    x[:f] = head * w + tail * (1 - w)
    return x


def tone(freq, sec, phase=0.0):
    freq = np.broadcast_to(np.asarray(freq, dtype=float), (int(SR * sec),))
    return np.sin(2 * np.pi * np.cumsum(freq) / SR + phase)


def crackle(sec, rate, seed):
    rng = np.random.default_rng(seed)
    n = int(SR * sec)
    x = np.zeros(n)
    idx = rng.integers(0, n, int(rate * sec))
    x[idx] = rng.uniform(-1, 1, len(idx))
    return lowpass(x, 3000) * 6


# ----------------------------------------------------------------- sounds

def countdown_beep():
    s = tone(880, 0.14) * env(int(SR * 0.14), 0.005, 0.04)
    return norm(s + 0.3 * tone(1760, 0.14) * env(int(SR * 0.14), 0.005, 0.03), 0.6)


def countdown_final():
    a = tone(1320, 0.6) + 0.4 * tone(660, 0.6)
    return norm(a * env(len(a), 0.01, 0.2), 0.7)


def rumble(sec, seed, cut=180, crack=40):
    return lp2(noise(sec, seed), cut) * 3 + crackle(sec, crack, seed + 1) * 0.3


def ignition():
    sec = 3.0
    n = int(SR * sec)
    tt = t(sec)
    base = rumble(sec, 11, 220, 60)
    hiss = highpass(noise(sec, 12), 1500) * 0.25
    pop = np.zeros(n)
    pop[: int(SR * 0.08)] = noise(0.08, 13) * expdecay(int(SR * 0.08), 0.02)
    swell = np.clip(tt / 1.6, 0, 1) ** 1.5
    return norm((base + hiss) * swell * env(n, 0.01, 0.6) + pop * 0.8)


def engine_loop():
    sec = 3.25
    x = rumble(sec, 21, 260, 120) + highpass(noise(sec, 22), 2500) * 0.15 + lp2(noise(sec, 23), 60) * 4
    return norm(loopable(x), 0.85)


def solid_motor_loop():
    sec = 3.25
    x = rumble(sec, 31, 420, 400) + highpass(noise(sec, 32), 1800) * 0.3 + crackle(sec, 900, 33) * 0.4
    return norm(loopable(x), 0.85)


def staging():
    sec = 1.2
    n = int(SR * sec)
    bang = lp2(noise(sec, 41), 900) * expdecay(n, 0.06) * 3
    hiss = highpass(noise(sec, 42), 2000) * expdecay(n, 0.4) * 0.4
    clank = (tone(420, sec) + 0.6 * tone(1130, sec)) * expdecay(n, 0.08) * 0.3
    return norm(bang + hiss + clank)


def whistle():
    sec = 2.6
    tt = t(sec)
    f = 1900 - 1100 * (tt / sec) ** 1.3
    w = tone(f, sec) * 0.7 + lowpass(noise(sec, 51), 4000) * 0.15
    return norm(w * env(len(w), 0.6, 0.15), 0.7)


def boom(sec, seed, cut0, cut1, tau, crack=0.0):
    n = int(SR * sec)
    tt = t(sec)
    cutoff = cut1 + (cut0 - cut1) * np.exp(-tt / 0.15)
    body = lowpass(lowpass(noise(sec, seed), cutoff), cutoff) * expdecay(n, tau) * 4
    sub = tone(45 * np.exp(-tt / 1.2) + 28, sec) * expdecay(n, tau * 0.8)
    x = body + sub * 0.8
    if crack:
        c = noise(0.05, seed + 7) * expdecay(int(SR * 0.05), 0.01)
        x[: len(c)] += c * crack
    return x


def explosion_near():
    x = boom(4.0, 61, 5000, 160, 0.9, crack=1.5) + crackle(4.0, 80, 62) * expdecay(int(SR * 4), 1.2) * 0.4
    return norm(x)


def explosion_near_2():
    x = boom(4.0, 63, 4500, 140, 1.0, crack=1.2) + crackle(4.0, 60, 64) * expdecay(int(SR * 4), 1.4) * 0.5
    return norm(x)


def explosion_far():
    sec = 5.0
    x = boom(sec, 71, 600, 90, 1.4)
    echo = np.zeros_like(x)
    d = int(SR * 0.35)
    echo[d:] = x[:-d] * 0.45
    return norm(lowpass(x + echo, 400), 0.8)


def shockwave():
    sec = 1.6
    n = int(SR * sec)
    thump = boom(sec, 81, 1200, 70, 0.25)
    rush = lowpass(noise(sec, 82), 1500) * env(n, 0.05, 1.2) * 0.6
    return norm(thump + rush)


def debris():
    sec = 1.4
    rng = np.random.default_rng(91)
    n = int(SR * sec)
    x = np.zeros(n)
    for _ in range(26):
        at = int(rng.uniform(0, 0.9) * SR)
        f = rng.uniform(300, 2200)
        ln = int(SR * 0.08)
        seg = (np.sin(2 * np.pi * f * np.arange(ln) / SR) * 0.4 + rng.uniform(-1, 1, ln)) * expdecay(ln, 0.012)
        x[at:at + ln] += seg[: max(0, min(ln, n - at))] * rng.uniform(0.3, 1)
    return norm(lowpass(x, 5000) * env(n, 0.001, 0.4))


def siren():
    sec = 4.0
    tt = t(sec)
    f = 520 + 380 * (0.5 - 0.5 * np.cos(2 * np.pi * tt / 2.0))
    x = tone(f, sec) + 0.35 * tone(f * 2, sec) + 0.15 * tone(f * 3, sec)
    return norm(x * env(len(x), 0.05, 0.05), 0.75)


def caster_pour():
    sec = 1.6
    n = int(SR * sec)
    rng = np.random.default_rng(101)
    x = lowpass(noise(sec, 102), 700) * 1.5
    for _ in range(14):
        at = int(rng.uniform(0, 1.4) * SR)
        ln = int(SR * 0.06)
        f = rng.uniform(180, 420)
        blob = np.sin(2 * np.pi * (f + 600 * np.arange(ln) / ln) * np.arange(ln) / SR) * expdecay(ln, 0.02)
        x[at:at + ln] += blob[: max(0, min(ln, n - at))] * 0.8
    return norm(x * env(n, 0.05, 0.3), 0.7)


def lathe_cut():
    sec = 1.2
    n = int(SR * sec)
    tt = t(sec)
    f = 2300 + 60 * np.sin(2 * np.pi * 7 * tt)
    x = tone(f, sec) * 0.4 + tone(f * 1.51, sec) * 0.2 + highpass(noise(sec, 111), 3000) * 0.5
    return norm(x * env(n, 0.03, 0.25), 0.6)


def curing_hiss():
    sec = 1.3
    n = int(SR * sec)
    return norm(highpass(noise(sec, 121), 2500) * env(n, 0.02, 1.0), 0.5)


def hatch_move():
    sec = 1.6
    n = int(SR * sec)
    grind = lowpass(noise(sec, 131), 300) * (1 + 0.5 * np.sin(2 * np.pi * 13 * t(sec)))
    clank = (tone(160, sec) + tone(410, sec) * 0.5) * expdecay(n, 0.15) * 0.3
    return norm((grind * 2 + clank) * env(n, 0.1, 0.3), 0.7)


def radar_ping():
    sec = 0.9
    n = int(SR * sec)
    x = tone(1480, sec) * expdecay(n, 0.18) + tone(2960, sec) * expdecay(n, 0.05) * 0.2
    return norm(x * env(n, 0.003, 0.05), 0.5)


def clank(sec, seed, freqs, tau):
    n = int(SR * sec)
    x = sum(tone(f, sec) * a for f, a in freqs) * expdecay(n, tau)
    x[: int(SR * 0.02)] += noise(0.02, seed) * 0.8
    return x


def clamp_release():
    return norm(clank(0.8, 141, [(310, 1), (870, 0.6), (1530, 0.3)], 0.12) +
                lowpass(noise(0.8, 142), 900) * expdecay(int(SR * 0.8), 0.05))


def umbilical_detach():
    sec = 1.1
    n = int(SR * sec)
    pssh = highpass(noise(sec, 151), 1200) * env(n, 0.01, 0.8) * 0.8
    k = clank(sec, 152, [(520, 1), (1240, 0.5)], 0.06)
    return norm(pssh + k * 0.7)


def designator_mark():
    sec = 0.25
    a = tone(1200, 0.1) * env(int(SR * 0.1), 0.003, 0.03)
    b = tone(1800, 0.15) * env(int(SR * 0.15), 0.003, 0.05)
    return norm(np.concatenate([a, b]), 0.5)


SOUNDS = {
    "countdown_beep": [countdown_beep], "countdown_final": [countdown_final], "ignition": [ignition],
    "engine_loop": [engine_loop], "solid_motor_loop": [solid_motor_loop], "staging": [staging],
    "whistle": [whistle], "explosion_near": [explosion_near, explosion_near_2], "explosion_far": [explosion_far],
    "shockwave": [shockwave], "debris": [debris], "siren": [siren], "caster_pour": [caster_pour],
    "lathe_cut": [lathe_cut], "curing_hiss": [curing_hiss], "hatch_move": [hatch_move], "radar_ping": [radar_ping],
    "clamp_release": [clamp_release], "umbilical_detach": [umbilical_detach], "designator_mark": [designator_mark],
}


def files_for(name):
    fns = SOUNDS[name]
    return [name if i == 0 else f"{name}_{i + 1}" for i in range(len(fns))]


def write_ogg(path, x):
    pcm = (np.clip(x, -1, 1) * 32000).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wav = tmp.name
    with wave.open(wav, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", path],
                   check=True)
    os.remove(wav)


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, fns in SOUNDS.items():
        for fn, fname in zip(fns, files_for(name)):
            write_ogg(os.path.join(OUT, fname + ".ogg"), fn())
    print(sum(len(v) for v in SOUNDS.values()), "sounds written")


if __name__ == "__main__":
    main()
