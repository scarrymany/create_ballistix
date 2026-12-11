"""Fluids, particles, GUI sheets, the designator scope overlay and the mod logo."""
import math

from PIL import ImageDraw

from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def fluid(ramp, still_frames=16, viscous=False):
    """Animated still (16 px frames) and flow (32 px frames) sheets in the style of Create's fluids."""
    n = len(ramp)
    still = new(16, 16 * still_frames)
    for f in range(still_frames):
        ph = f / still_frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                v = math.sin((x + y * 0.5) * 0.8 + ph) + math.sin((y - x * 0.3) * 0.9 - ph * (1 if viscous else 2))
                v = (v + 2) / 4
                i = 2 + int(v * (n - 4))
                put(still, x, y + 16 * f, ramp[i])
    flow = new(32, 32 * still_frames)
    for f in range(still_frames):
        for y in range(32):
            for x in range(32):
                yy = (y - f * 2) % 32
                v = math.sin(x * 0.4 + yy * 0.2) * 0.5 + math.sin(yy * 0.6 + x * 0.1) * 0.5
                v = (v + 1) / 2
                i = 2 + int(v * (n - 4))
                put(flow, x, y + 32 * f, ramp[i])
    meta = {"animation": {"frametime": 3 if viscous else 2, "interpolate": True}}
    return still, flow, meta


def puff(r, cols, alpha=255, seed=0, frame=0, frames=4):
    """Soft round particle sprite (8x8) that thins out over its frames."""
    img = new(8, 8)
    rad = 3.6 - frame * 0.25
    rr = rng(seed + frame)
    for y in range(8):
        for x in range(8):
            d = math.hypot(x - 3.5, y - 3.5)
            if d > rad:
                continue
            k = d / rad
            c = cols[0] if k < .35 else cols[1] if k < .7 else cols[2]
            if rr.random() < 0.12 * frame:
                continue
            a = int(alpha * (1 - frame / (frames + 1)))
            put(img, x, y, c[:3] + (a,))
    return img


def particles():
    g, p, nit, t = R.glow, R.prop, R.nit, R.tun
    # smoke, dust and the fireball use vanilla's soft sprites, tinted (tools/res_misc.py VANILLA_SPRITES)
    sets = {
        "plume_fire": [g[6], g[5], g[3]],
    }
    for name, cols in sets.items():
        for f in range(4):
            reg(f"particle/{name}_{f}", puff(3, cols, 230 if "smoke" in name or "dust" in name else 255,
                                             hash(name) % 97, f))
    for name, cols in (("spark", [g[6], g[5], g[4]]), ("ember", [g[5], g[3], g[1]]),
                       ("shock_diamond", [(255, 255, 255, 255), g[6], g[5]]),
                       ("curing_glow", [g[5], g[4], g[2]])):
        for f in range(2):
            img = new(8, 8)
            s = 1 if f else 2
            rect(img, 4 - s, 4 - s, 3 + s, 3 + s, cols[2])
            rect(img, 3, 3, 4, 4, cols[1])
            put(img, 3, 3, cols[0])
            if name == "shock_diamond":
                img = new(8, 8)
                for i in range(4):
                    put(img, 3 - i + 0, 3 - (3 - i), cols[2])
                ImageDraw.Draw(img).polygon([(3.5, 0), (7, 3.5), (3.5, 7), (0, 3.5)], fill=cols[1 + f])
                put(img, 3, 3, cols[0])
                put(img, 4, 4, cols[0])
            reg(f"particle/{name}_{f}", img)


def gui_panel(w, h, title_h=18):
    d, t, b = R.dur, R.tun, R.brass
    img = new(256, 256)
    rect(img, 0, 0, w - 1, h - 1, d[3])
    frame(img, 0, 0, w - 1, h - 1, d[1], d[0])
    frame(img, 1, 1, w - 2, h - 2, d[7], d[2])
    frame(img, 2, 2, w - 3, h - 3, d[5], d[3])
    rect(img, 3, 3, w - 4, title_h, d[4])
    hline(img, 3, w - 4, title_h + 1, d[1])
    for (x, y) in ((5, 5), (w - 7, 5), (5, h - 7), (w - 7, h - 7)):
        put(img, x, y, d[8])
        put(img, x + 1, y + 1, d[1])
    return img


def screen_area(img, x0, y0, x1, y1):
    c, t = R.circ, R.tun
    rect(img, x0, y0, x1, y1, c[0])
    frame(img, x0 - 1, y0 - 1, x1 + 1, y1 + 1, t[1], R.dur[6])
    for y in range(y0 + 1, y1, 2):  # scanlines
        hline(img, x0, x1, y, (12, 34, 27, 255))


def guis():
    img = gui_panel(220, 166)
    screen_area(img, 7, 21, 212, 98)
    rect(img, 7, 104, 108, 158, R.dur[2])  # countdown box
    frame(img, 7, 104, 108, 158, R.dur[1], R.dur[5])
    hazard(img, 112, 103, 211, 105)
    reg("gui/launch_controller", img)
    img = gui_panel(256, 190)
    for slot in range(8):
        y = 24 + slot * 19
        rect(img, 18, y, 247, y + 17, R.dur[2] if slot % 2 else R.dur[3])
    screen_area(img, 6, 24, 15, 174)
    reg("gui/targeting_computer", img)
    img = gui_panel(256, 200)
    screen_area(img, 8, 23, 165, 180)  # sky map
    rect(img, 172, 23, 248, 113, R.dur[2])  # track list
    frame(img, 171, 22, 249, 114, R.dur[1], R.dur[5])
    for row in range(1, 8):
        hline(img, 173, 247, 23 + row * 11, R.dur[3])
    rect(img, 191, 140, 229, 155, R.dur[2])  # zone readout
    frame(img, 190, 139, 230, 156, R.dur[1], R.dur[5])
    hazard(img, 172, 180, 248, 182)
    reg("gui/air_defence_console", img)


def scope():
    img = new(256, 256, (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    d.ellipse((8, 8, 247, 247), fill=(0, 0, 0, 0))
    d.ellipse((8, 8, 247, 247), outline=(20, 24, 30, 255), width=6)
    red = R.red[5]
    for (x0, y0, x1, y1) in ((127, 30, 128, 110), (127, 146, 128, 226), (30, 127, 110, 128), (146, 127, 226, 128)):
        d.rectangle((x0, y0, x1, y1), fill=(10, 10, 10, 220))
    for i in range(1, 6):  # range ticks
        d.rectangle((122, 128 + i * 16, 133, 128 + i * 16), fill=(10, 10, 10, 220))
    d.rectangle((126, 126, 129, 129), fill=red)
    reg("misc/designator_scope", img)


def logo():
    img = new(128, 128, (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    du, r, g = R.dur, R.red, R.glow
    # rocket silhouette over a launch arc
    d.ellipse((6, 6, 121, 121), fill=R.tun[2], outline=du[6], width=4)
    d.arc((18, 30, 150, 170), 200, 280, fill=R.hy[3], width=5)
    d.polygon([(64, 14), (78, 36), (50, 36)], fill=r[4])
    d.rectangle((50, 36, 78, 88), fill=du[5])
    d.rectangle((50, 36, 55, 88), fill=du[7])
    d.rectangle((73, 36, 78, 88), fill=du[3])
    d.rectangle((50, 52, 78, 58), fill=r[4])
    d.polygon([(50, 70), (36, 92), (50, 88)], fill=r[3])
    d.polygon([(78, 70), (92, 92), (78, 88)], fill=r[3])
    d.polygon([(54, 88), (74, 88), (64, 118)], fill=g[4])
    d.polygon([(58, 88), (70, 88), (64, 108)], fill=g[6])
    reg("_logo", img)


def build():
    s, f, m = fluid(R.fuel)
    reg("block/rocket_fuel_still", s, m)
    reg("block/rocket_fuel_flow", f, m)
    s, f, m = fluid(R.prop, viscous=True)
    reg("block/propellant_slurry_still", s, m)
    reg("block/propellant_slurry_flow", f, m)
    particles()
    guis()
    scope()
    logo()
