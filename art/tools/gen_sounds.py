"""Synthesises every Create: Ballistix sound (mono .ogg, procedurally, no samples, nothing recorded or copied).

Usage (repo root): python3 art/tools/gen_sounds.py   (needs numpy and ffmpeg with libvorbis)
Writes src/main/resources/assets/create_ballistix/sounds/*.ogg. Deterministic: fixed seeds.
"""
import os, subprocess, sys, tempfile, wave
import numpy as np

SR = 44100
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


# ----------------------------------------------------------------- spectral tools (zero-phase, FFT)

def fft_filter(x, gain):
    n = len(x)
    size = 1 << int(np.ceil(np.log2(n * 2)))
    f = np.fft.rfftfreq(size, 1 / SR)
    return np.fft.irfft(np.fft.rfft(x, size) * gain(f), size)[:n]


def lp_f(x, fc, order=2):
    return fft_filter(x, lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * order)))


def hp_f(x, fc, order=2):
    return fft_filter(x, lambda f: 1 / np.sqrt(1 + (fc / np.maximum(f, 1e-3)) ** (2 * order)))


def colored(sec, seed, slope):
    """Noise with a 1/f^slope power spectrum: 1 pink, 2 brown."""
    return norm(fft_filter(noise(sec, seed), lambda f: 1 / np.maximum(f, 20) ** (slope / 2)), 1)


def convolve(x, ir):
    n = len(x) + len(ir) - 1
    size = 1 << int(np.ceil(np.log2(n)))
    return np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:n]


def outdoor(x, seed, tail=2.5, cutoff=1800, wet=0.5, echoes=((0.32, 0.35), (0.75, 0.22), (1.4, 0.12))):
    """Open-air reverb: a diffuse low-passed tail plus a few late echoes off terrain, each duller than the last."""
    n = int(SR * tail)
    ir = lp_f(noise(tail, seed), cutoff) * expdecay(n, tail / 5)
    ir[: int(SR * 0.04)] = 0
    ir = ir / (np.sqrt(np.sum(ir ** 2)) or 1)
    y = np.concatenate([x, np.zeros(n)])
    r = convolve(x, ir)
    y[: len(r)] += r * wet * 8
    for delay, gain in echoes:
        d = int(SR * delay)
        e = lp_f(np.concatenate([np.zeros(d), x]), cutoff * 0.5 / (1 + delay))[: len(y)]
        y[: len(e)] += e * gain
    return y


def softclip(x, drive=2.0):
    return np.tanh(x * drive) / np.tanh(drive)


def wobble(sec, seed, rate, depth):
    """Slow random loudness change (turbulence), mean 1."""
    m = lp_f(noise(sec, seed), rate, 2)
    m = m / (np.max(np.abs(m)) or 1)
    return 1 + depth * m


def rocket_crackle(sec, rate, seed, bright=4500):
    """Supersonic exhaust crackle: sparse, mostly positive steep pressure spikes with heavy-tailed sizes."""
    rng = np.random.default_rng(seed)
    n = int(SR * sec)
    x = np.zeros(n)
    k = int(rate * sec)
    idx = rng.integers(0, n - 64, k)
    amp = rng.pareto(2.2, k) + 0.2
    pulse = np.concatenate([np.linspace(0, 1, 3), np.exp(-np.arange(40) / 6.0) * 1.0 - 0.25 * np.exp(-np.arange(40) / 14.0)])
    for i, a in zip(idx, amp):
        x[i:i + len(pulse)] += pulse * a
    return lp_f(x - np.mean(x), bright, 1)


def loud(x, rms=0.28, drive=1.0, peak=0.9):
    """Brings a dense sound up to a set loudness and rounds off the spikes that stick out above it."""
    r = np.sqrt(np.mean(x ** 2)) or 1
    return norm(softclip(x / r * rms, drive), peak)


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


# ----------------------------------------------------------------- launch, flight and impact, second pass
# Each sound is built from what makes the real one recognisable: the crackle of a supersonic exhaust, the steep
# front of a blast wave, the way distance strips the high end and stretches a boom into rolling thunder.

def ignition():
    """Igniter pop, the whoomph of the propellant catching, then the roar swelling to full thrust (4.5 s);
    the engine loop takes over from there."""
    sec = 4.5
    n = int(SR * sec)
    tt = t(sec)
    pop = np.zeros(n)
    m = int(SR * 0.05)
    pop[:m] = hp_f(noise(0.05, 201), 800) * expdecay(m, 0.008)
    w0 = int(SR * 0.18)
    whoomph = np.zeros(n)
    whoomph[w0:] = (lp_f(noise(sec - w0 / SR, 202), 160, 2) * 3
                    + tone(55 * np.exp(-tt[: n - w0] / 0.5) + 32, sec - w0 / SR) * 0.8) * expdecay(n - w0, 0.45)
    swell = np.clip((tt - 0.3) / 2.2, 0, 1) ** 1.6
    roar = (colored(sec, 203, 1.4) * 0.8 + rocket_crackle(sec, 260, 204) * 0.35 * np.clip((tt - 1.0) / 2, 0, 1)
            + lp_f(noise(sec, 205), 70, 2) * 2.5) * wobble(sec, 206, 6, 0.35)
    x = pop * 0.9 + whoomph * 0.9 + roar * swell
    x = outdoor(x, 207, tail=1.8, cutoff=2200, wet=0.25)
    return norm(softclip(x / (np.max(np.abs(x)) or 1) * 1.4, 1.5) * env(len(x), 0.001, 0.4), 0.92)


def engine_loop():
    """Close to the engine: a broadband roar with the tearing crackle on top and a heavy low end (4 s loop)."""
    sec = 4.4
    roar = colored(sec, 211, 1.3) * 0.9
    crack = rocket_crackle(sec, 340, 212) * 0.45
    low = lp_f(noise(sec, 213), 65, 2) * 3.0
    x = (roar + low) * wobble(sec, 214, 4, 0.3) + crack * wobble(sec, 215, 2, 0.5)
    return loud(loopable(x, 0.4), 0.45, 1.6)


def engine_far():
    """The same engine a few hundred blocks away: only the rumble and the low part of the crackle get there,
    rising and falling as the air moves (6 s loop)."""
    sec = 6.5
    rum = lp_f(colored(sec, 221, 1.8), 220, 2) * 2
    crack = lp_f(rocket_crackle(sec, 220, 222), 500, 2) * 0.8
    x = (rum + crack) * wobble(sec, 223, 0.7, 0.45)
    return loud(loopable(x, 0.6), 0.4, 1.4, 0.85)


def solid_motor_loop():
    """A solid motor: harsher and denser crackle than the liquid engine, more hiss (4 s loop)."""
    sec = 4.4
    roar = colored(sec, 231, 1.1) * 0.8
    crack = rocket_crackle(sec, 700, 232, 6000) * 0.55
    low = lp_f(noise(sec, 233), 80, 2) * 2.2
    hiss = hp_f(noise(sec, 234), 3000) * 0.12
    x = (roar + low + hiss) * wobble(sec, 235, 5, 0.25) + crack
    return loud(loopable(x, 0.4), 0.45, 1.8)


def blast(sec, seed, cut0=9000, cut1=180, tau=0.7, sub=1.0, roll=0.4):
    """The body of a detonation: a steep front, a noise burst whose top end falls away fast, a sub-bass thump that
    sinks in pitch, and slow rolling turbulence in the tail."""
    n = int(SR * sec)
    tt = t(sec)
    cutoff = cut1 + (cut0 - cut1) * np.exp(-tt / 0.12)
    body = lowpass(lowpass(noise(sec, seed), cutoff), cutoff) * expdecay(n, tau) * 5
    body *= wobble(sec, seed + 1, 7, roll)
    thump = tone(70 * np.exp(-tt / 0.35) + 24, sec) * expdecay(n, tau * 1.1) * sub
    rumble = lp_f(noise(sec, seed + 2), 90, 2) * expdecay(n, tau * 2) * 3 * sub
    front = np.zeros(n)
    k = int(SR * 0.006)
    front[:k] = np.linspace(1, -0.6, k)          # the N-wave of the shock front
    return body + thump + rumble + front * 2.5


def explosion_crack():
    """The first instant of a close blast: a whip-like supersonic crack, heard only near the blast (0.7 s)."""
    sec = 0.7
    n = int(SR * sec)
    x = np.zeros(n)
    k = int(SR * 0.004)
    x[:k] = np.linspace(1, -1, k)
    x += hp_f(noise(sec, 241), 1500) * expdecay(n, 0.025) * 0.9
    x = outdoor(x, 242, tail=0.6, cutoff=5000, wet=0.2, echoes=((0.09, 0.3),))
    return norm(x, 0.95)


def near(seed):
    sec = 4.5
    n = int(SR * sec)
    x = blast(sec, seed, tau=0.65 + (seed % 3) * 0.08)
    debris_tail = rocket_crackle(sec, 50, seed + 5, 3000) * np.clip((t(sec) - 0.25) / 0.3, 0, 1) * expdecay(n, 1.2) * 0.6
    x = outdoor(x + debris_tail, seed + 6, tail=3.0, cutoff=2000, wet=0.45)
    return norm(softclip(x / (np.max(np.abs(x)) or 1) * 1.6, 2.2), 0.95)


def explosion_near():
    return near(251)


def explosion_near_2():
    return near(262)


def explosion_near_3():
    return near(273)


def far(seed):
    """Past ~96 blocks: no crack, a softened onset, the low end and a long roll of echoes (7 s)."""
    sec = 7.0
    n = int(SR * sec)
    x = blast(sec, seed, cut0=900, cut1=110, tau=1.1, sub=1.3, roll=0.6)
    x = lp_f(x, 350, 2) * env(n, 0.03, 1.5)
    x = outdoor(x, seed + 3, tail=4.5, cutoff=400, wet=0.7,
                echoes=((0.6, 0.45), (1.3, 0.35), (2.2, 0.25), (3.4, 0.15)))
    return norm(x, 0.9)


def explosion_far():
    return far(281)


def explosion_far_2():
    return far(292)


def explosion_distant():
    """Very far: a dull thud and rolling thunder, barely above the wind (9 s)."""
    sec = 9.0
    n = int(SR * sec)
    x = lp_f(blast(sec, 301, cut0=300, cut1=60, tau=1.8, sub=1.5, roll=0.8), 150, 3) * env(n, 0.12, 3.0)
    x = outdoor(x, 302, tail=5.0, cutoff=200, wet=0.9,
                echoes=((1.1, 0.5), (2.4, 0.4), (3.9, 0.3), (5.5, 0.2)))
    return norm(x, 0.85)


def shockwave():
    """The blast wave passing: a pressure thump, then the rush of air pulled back behind it (2 s)."""
    sec = 2.0
    n = int(SR * sec)
    thump = blast(sec, 311, cut0=1500, cut1=70, tau=0.2, roll=0.2)
    rush = lp_f(noise(sec, 312), 1200) * np.clip((t(sec) - 0.15) / 0.3, 0, 1) * expdecay(n, 0.6) * 0.8
    return norm(thump + rush * wobble(sec, 313, 10, 0.5))


def rubble(seed, sec=2.2, hits=40):
    """Rubble coming down: dull thuds of large pieces and a patter of small ones (2.2 s)."""
    rng = np.random.default_rng(seed)
    n = int(SR * sec)
    x = np.zeros(n)
    for _ in range(hits):
        at = int(rng.beta(1.5, 3) * (sec - 0.3) * SR)
        size = rng.pareto(2.5) + 0.3
        ln = int(SR * (0.04 + 0.05 * min(size, 2)))
        f = rng.uniform(90, 500) / (0.6 + size)
        seg = (np.sin(2 * np.pi * f * np.arange(ln) / SR) * 0.6 + lp_f(rng.uniform(-1, 1, ln), 2500 / (0.5 + size)))
        seg *= expdecay(ln, 0.01 + 0.012 * min(size, 2))
        end = min(n, at + ln)
        x[at:end] += seg[: end - at] * min(size, 2.5)
    patter = rocket_crackle(sec, 120, seed + 1, 3500) * np.clip(1 - t(sec) / sec, 0, 1) * 0.3
    x = outdoor(x + patter, seed + 2, tail=0.8, cutoff=3000, wet=0.25)
    return norm(x * env(len(x), 0.002, 0.3), 0.85)


def debris():
    return rubble(321)


def debris_2():
    return rubble(332, hits=55)


def fire_crackle():
    """A burning crater: soft roar of flame with pops of burning wood and stone (3 s, played over and over)."""
    sec = 3.0
    n = int(SR * sec)
    flame = lp_f(colored(sec, 341, 1.2), 900, 2) * wobble(sec, 342, 3, 0.6) * 0.6
    pops = rocket_crackle(sec, 25, 343, 5000) * 0.9
    return loud((flame + pops) * env(n, 0.3, 0.6), 0.3, 1.3, 0.7)


def drone_rotor():
    """Four small motors and props (2.5 s loop): the blade-pass whine of each prop at a slightly different speed,
    so they beat against each other, its harmonics, and the hiss of the prop wash."""
    sec = 2.5
    n = int(SR * sec)
    whine = np.zeros(n)
    for i, f in enumerate((178, 183, 189, 194)):
        drift = 1 + 0.01 * np.sin(2 * np.pi * (0.4 + i * 0.13) * t(sec) + i)
        for k, a in ((1, 1.0), (2, 0.45), (3, 0.25), (5, 0.08)):
            whine += a * tone(f * k * drift, sec, phase=i * 1.3 + k)
    wash = hp_f(lp_f(colored(sec, 611, 0.8), 3500, 2), 250, 2) * wobble(sec, 612, 6, 0.3)
    x = norm(whine, 0.5) + norm(wash, 0.35)
    return norm(loopable(x, 0.3), 0.75)


def drone_feed_static():
    """Analogue video receiver with a weak signal (3 s loop): broadband hiss, the buzz of the line sync and
    scattered crackle."""
    sec = 3.0
    hiss = hp_f(lp_f(noise(sec, 621), 7000, 2), 300, 2) * wobble(sec, 622, 8, 0.35)
    buzz = sum(a * tone(60 * k, sec) for k, a in ((1, 0.5), (2, 0.3), (3, 0.25), (5, 0.12)))
    x = norm(hiss, 0.6) + norm(buzz, 0.12) + crackle(sec, 40, 623) * 0.25
    return norm(loopable(x, 0.3), 0.7)


def drone_battery_low():
    """Two short piezo beeps, as flight controllers sound on a low battery."""
    sec = 0.5
    n = int(SR * sec)
    gate = ((t(sec) % 0.25) < 0.09).astype(float)
    x = np.sign(tone(2700, sec)) * 0.6 + tone(2700, sec) * 0.4
    return norm(lp_f(x * gate, 6000, 2) * env(n, 0.002, 0.05), 0.45)


def interceptor_launch():
    """A small solid motor lighting on the rail: a hard bang, a tearing roar that drops in pitch as the missile
    leaves, and the hiss of its exhaust going away (1.8 s)."""
    sec = 1.8
    n = int(SR * sec)
    tt = t(sec)
    bang = blast(sec, 711, cut0=7000, cut1=400, tau=0.08, sub=0.4, roll=0.2)
    cutoff = 600 + 5000 * np.exp(-tt / 0.5)
    roar = lowpass(lowpass(noise(sec, 712), cutoff), cutoff) * np.clip(tt / 0.03, 0, 1) * expdecay(n, 0.45) * 4
    roar *= wobble(sec, 713, 25, 0.4)
    crackle_ = rocket_crackle(sec, 90, 714, 5000) * expdecay(n, 0.35) * 0.7
    x = outdoor(bang * 0.6 + roar + crackle_, 715, tail=1.2, cutoff=3000, wet=0.3, echoes=((0.25, 0.3), (0.6, 0.15)))
    return norm(softclip(x / (np.max(np.abs(x)) or 1) * 1.4, 1.8), 0.9)


def intercept_burst():
    """A warhead hit high in the air: a sharp double crack, then thunder rolling across the sky with nothing
    close by to echo from (4 s)."""
    sec = 4.0
    n = int(SR * sec)
    x = np.zeros(n)
    for at, amp in ((0, 1.0), (int(SR * 0.05), 0.6)):
        k = int(SR * 0.004)
        x[at:at + k] += np.linspace(amp, -amp, k)
    x += hp_f(noise(sec, 721), 1200) * expdecay(n, 0.04) * 0.8
    body = lp_f(blast(sec, 722, cut0=2500, cut1=120, tau=0.9, sub=0.9, roll=0.7), 1200, 2)
    x = outdoor(x * 0.8 + body, 723, tail=3.0, cutoff=700, wet=0.6,
                echoes=((0.5, 0.35), (1.2, 0.25), (2.1, 0.15)))
    return norm(x * env(len(x), 0.001, 1.2), 0.9)


def decoy_flare():
    """A flare punched out of its tube: a pop and a bright fizzing hiss that burns down (1.2 s)."""
    sec = 1.2
    n = int(SR * sec)
    pop = np.zeros(n)
    k = int(SR * 0.003)
    pop[:k] = np.linspace(1, -1, k)
    pop += lp_f(noise(sec, 731), 2500) * expdecay(n, 0.02)
    fizz = hp_f(noise(sec, 732), 2500) * wobble(sec, 733, 30, 0.5) * np.clip((t(sec) - 0.02) / 0.05, 0, 1)
    fizz *= expdecay(n, 0.5) * 0.5
    fizz += crackle(sec, 60, 734) * expdecay(n, 0.4) * 0.3
    return norm((pop * 0.8 + fizz) * env(n, 0.001, 0.2), 0.7)


SOUNDS = {
    "countdown_beep": [countdown_beep], "countdown_final": [countdown_final], "ignition": [ignition],
    "engine_loop": [engine_loop], "solid_motor_loop": [solid_motor_loop], "staging": [staging],
    "whistle": [whistle], "explosion_near": [explosion_near, explosion_near_2, explosion_near_3],
    "explosion_far": [explosion_far, explosion_far_2], "explosion_distant": [explosion_distant],
    "explosion_crack": [explosion_crack], "engine_far": [engine_far], "fire_crackle": [fire_crackle],
    "shockwave": [shockwave], "debris": [debris, debris_2], "siren": [siren], "caster_pour": [caster_pour],
    "lathe_cut": [lathe_cut], "curing_hiss": [curing_hiss], "hatch_move": [hatch_move], "radar_ping": [radar_ping],
    "clamp_release": [clamp_release], "umbilical_detach": [umbilical_detach], "designator_mark": [designator_mark],
    "drone_rotor": [drone_rotor], "drone_feed_static": [drone_feed_static], "drone_battery_low": [drone_battery_low],
    "interceptor_launch": [interceptor_launch], "intercept_burst": [intercept_burst], "decoy_flare": [decoy_flare],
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
    only = set(sys.argv[1:])  # sound names to regenerate; all when none are given
    for name, fns in SOUNDS.items():
        if only and name not in only:
            continue
        for fn, fname in zip(fns, files_for(name)):
            write_ogg(os.path.join(OUT, fname + ".ogg"), fn())
    print(sum(len(v) for v in SOUNDS.values()), "sounds written")


if __name__ == "__main__":
    main()
