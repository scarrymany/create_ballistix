"""Render the animated README art into docs/assets.

launch.gif        an ASCII terminal scene: countdown, launch, ballistic arc, impact, the title and a drone drop.
dependencies.gif  the mods Ballistix runs with as a Create drivetrain, each gear showing its mod's icon from the jars
                  Gradle has resolved.

Usage: python -I art/tools/gen_readme_art.py [repo_root]
Run `gradlew build` once first so the dependency jars are in the Gradle cache.
"""
import glob
import io
import math
import os
import random
import sys
import zipfile

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

FONT_CANDIDATES = [
    "C:/Windows/Fonts/CascadiaMono.ttf",
    "/usr/share/fonts/truetype/cascadia-code/CascadiaMono.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf",
    "/Library/Fonts/Menlo.ttc",
]
GRADLE_CACHE = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "modules-2", "files-2.1")

BG = (13, 17, 23)
CHROME = (22, 27, 34)
BORDER = (48, 54, 61)
DIM = (110, 118, 129)
TEXT = (201, 209, 217)
BRASS = (232, 178, 72)
COPPER = (205, 102, 64)
ANDESITE = (168, 163, 152)
STEEL = (120, 126, 136)
RED = (240, 76, 64)
GREEN = (86, 196, 98)
CYAN = (110, 200, 230)
EARTH = (96, 74, 52)
GRASS = (92, 140, 70)

FRAME_MS = 60


def find_font(size, weight=b"Regular"):
    for path in FONT_CANDIDATES:
        if os.path.exists(path):
            font = ImageFont.truetype(path, size)
            try:
                font.set_variation_by_name(weight)
            except OSError:
                pass
            return font
    sys.exit("no monospace font found; add one to FONT_CANDIDATES")


def mix(a, b, f):
    f = max(0.0, min(1.0, f))
    return tuple(round(a[i] + (b[i] - a[i]) * f) for i in range(3))


def save_gif(frames, path, durations):
    """Quantizes every frame to one shared palette so colours do not flicker between frames."""
    sample = Image.new("RGB", (frames[0].width, frames[0].height * 4))
    for i, k in enumerate((0, len(frames) // 3, 2 * len(frames) // 3, len(frames) - 1)):
        sample.paste(frames[k], (0, i * frames[0].height))
    palette = sample.quantize(colors=255, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    out = [f.quantize(palette=palette, dither=Image.Dither.NONE) for f in frames]
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out[0].save(path, save_all=True, append_images=out[1:], duration=durations, loop=0, optimize=True, disposal=1)
    print(f"{os.path.relpath(path)}: {len(out)} frames, {os.path.getsize(path) // 1024} KiB")


# ---------------------------------------------------------------------------------------------------------------------
# launch.gif

COLS, ROWS = 96, 30
CELL_W, CELL_H = 9, 19
PAD = 18
BAR_H = 34

GROUND = 26
PAD_X = 22
DOCK_X = 42
TARGET_X = 80
DROP_X = 64

ROCKET = [
    "    ^    ",
    "   / \\   ",
    "  /   \\  ",
    "  |   |  ",
    "  | o |  ",
    "  |___|  ",
    "  |   |  ",
    "  | B |  ",
    "  | X |  ",
    "  |===|  ",
    " /|   |\\ ",
    "/_|___|_\\",
    "  /___\\  ",
]
ROCKET_REST_Y = GROUND - 1 - len(ROCKET)

BUNKER = ["  .--.  ", " /____\\ ", "|[]  []|"]
CRATER = ["        ", "  .  ,  ", "\\_.__._/"]
PARACHUTE = [" .-'''-. ", "/_______\\", " \\  |  / ", "  \\ | /  "]
TITLE_SMALL = "C R E A T E :"
BLOCK = "\u2588"
SUBTITLE = "rockets  //  guidance  //  shockwaves  //  drones"

T_TYPE, T_COUNT, T_IGNITE, T_LIFT = 0, 44, 74, 90
T_ARC, T_IMPACT = 128, 150
T_TITLE, T_DRONE = 186, 214
T_FADE = 336
FADE_LEN = 12
APEX = 1240
TOTAL = T_FADE + FADE_LEN


def figlet(text):
    try:
        import pyfiglet
    except ModuleNotFoundError:
        sys.exit("pip install pyfiglet (only this script needs it)")
    return [line for line in pyfiglet.figlet_format(text, font="ansi_shadow").rstrip("\n").split("\n") if line.strip()]


class Grid:
    def __init__(self):
        self.cells = {}

    def put(self, x, y, text, color):
        x, y = math.floor(x + 0.5), math.floor(y + 0.5)
        for i, ch in enumerate(text):
            if ch != " " and 0 <= x + i < COLS and 0 <= y < ROWS:
                self.cells[(x + i, y)] = (ch, color)

    def clear(self, x, y, w, h):
        for cx in range(x, x + w):
            for cy in range(y, y + h):
                self.cells.pop((cx, cy), None)

    def sprite(self, x, y, rows, color_of):
        x, y = math.floor(x + 0.5), math.floor(y + 0.5)
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != " ":
                    self.put(x + dx, y + dy, ch, color_of(dx, dy, ch))


class Particle:
    __slots__ = ("x", "y", "vx", "vy", "age", "life", "gravity", "kind")

    def __init__(self, x, y, vx, vy, life, gravity=0.0, kind="smoke"):
        self.x, self.y, self.vx, self.vy = x, y, vx, vy
        self.age, self.life, self.gravity, self.kind = 0, life, gravity, kind

    def step(self):
        self.x += self.vx
        self.y += self.vy
        self.vy += self.gravity
        if self.kind == "smoke":
            self.vx *= 0.93
            self.vy *= 0.96
        self.age += 1
        return self.age < self.life and self.y < GROUND + 0.5


SMOKE_CHARS = "@Oo:."
DEBRIS_CHARS = ".,'`"


def draw_particle(g, p):
    f = p.age / p.life
    if p.kind == "smoke":
        g.put(p.x, p.y, SMOKE_CHARS[min(4, int(f * 5))], mix((210, 210, 214), (52, 58, 68), f))
    elif p.kind == "trail":
        g.put(p.x, p.y, "*+:."[min(3, int(f * 4))], mix((255, 196, 90), (90, 70, 60), f))
    else:
        g.put(p.x, p.y, DEBRIS_CHARS[p.age % 4], mix((255, 170, 70), STEEL, f))


def rocket_color(dx, dy, ch):
    if dy <= 2:
        return COPPER
    if ch in "BX=":
        return BRASS
    if ch == "o":
        return CYAN
    if dy >= 10:
        return RED if dy < 12 else STEEL
    return ANDESITE


def flame(g, x_center, y, length, rng):
    colors = [(255, 246, 200), (255, 212, 96), (255, 150, 48), (228, 86, 34), (150, 60, 40), (90, 50, 40)]
    for k in range(length):
        half = 1 if k < 2 else 0
        for dx in range(-half, half + 1):
            if rng.random() < 0.85:
                g.put(x_center + dx, y + k, rng.choice("#%*^'"), colors[min(len(colors) - 1, k)])


def arc_point(u):
    """The ballistic path from the pad to the target: it leaves the top of the screen and comes back down."""
    x = PAD_X + (TARGET_X - PAD_X) * u
    y = ROCKET_REST_Y + (GROUND - 1 - ROCKET_REST_Y) * u - 88 * u * (1 - u)
    return x, y


def arc_re_entry():
    u = 0.5
    while arc_point(u)[1] < 0:
        u += 0.002
    return u


HUD_LINES = [
    "+- LAUNCH CONTROL ---------+",
    "| TARGET    x 1840  z -312 |",
    "| WARHEAD   HE   power 6   |",
    "| T/W       1.42       ok  |",
    "| RANGE     1871 blk   ok  |",
    "| STATUS                   |",
    "+--------------------------+",
]
HUD_X, HUD_Y = 35, 1
HUD_LABEL_END = 11


def hud(g, t, status, status_color):
    """The launch controller panel, typed in line by line, then a live status line."""
    shown = (t - T_TYPE) * 6
    for i, line in enumerate(HUD_LINES):
        visible = max(0, min(len(line), shown - i * 14))
        for x, ch in enumerate(line[:visible]):
            if ch in "+-|" and (i in (0, len(HUD_LINES) - 1) or x in (0, len(line) - 1)):
                color = DIM
            elif x < HUD_LABEL_END:
                color = DIM
            else:
                color = TEXT
            g.put(HUD_X + x, HUD_Y + i, ch, color)
        if visible == len(line) and "ok" in line:
            g.put(HUD_X + line.index("ok"), HUD_Y + i, "ok", GREEN)
    if shown >= (len(HUD_LINES) - 1) * 14 + len(HUD_LINES[-1]):
        g.put(HUD_X + HUD_LABEL_END + 1, HUD_Y + 5, status, status_color)


def render_frame(g, title, fade, font):
    w = PAD * 2 + COLS * CELL_W
    h = BAR_H + PAD * 2 + ROWS * CELL_H
    img = Image.new("RGB", (w, h), BG)
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, w - 1, BAR_H), fill=CHROME)
    d.line((0, BAR_H, w, BAR_H), fill=BORDER)
    d.rectangle((0, 0, w - 1, h - 1), outline=BORDER)
    for i, c in enumerate(((255, 95, 86), (255, 189, 46), (39, 201, 63))):
        cx = 18 + i * 20
        d.ellipse((cx - 6, BAR_H // 2 - 6, cx + 6, BAR_H // 2 + 6), fill=c)
    tw = font.getlength(title)
    d.text(((w - tw) / 2, BAR_H / 2), title, font=font, fill=DIM, anchor="lm")
    for (x, y), (ch, color) in g.cells.items():
        if ch == BLOCK:
            left, top = PAD + x * CELL_W, BAR_H + PAD + y * CELL_H
            d.rectangle((left, top, left + CELL_W - 1, top + CELL_H - 1), fill=mix(BG, color, fade))
            continue
        d.text((PAD + x * CELL_W, BAR_H + PAD + y * CELL_H + CELL_H - 5), ch, font=font,
               fill=mix(BG, color, fade), anchor="ls")
    return img


def scenery(g, t, crater, rng_static):
    for x in range(COLS):
        g.put(x, GROUND, "_", GRASS)
    for (x, y), ch in rng_static.items():
        g.put(x, y, ch, EARTH if y > GROUND else (58, 66, 80))
    for dy in range(8, GROUND - 1):
        g.put(PAD_X - 10, dy, "|" + ("/" if dy % 2 else "\\") + "|", STEEL)
    g.put(PAD_X - 10, 7, "/^\\", STEEL)
    g.put(PAD_X - 10, 6, " *", RED if (t // 8) % 2 else (110, 40, 40))
    cog = "+" if (t // 3) % 2 else "x"
    g.put(PAD_X - 8, GROUND - 1, "[=(" + cog + ")=========(" + cog + ")=]", ANDESITE)
    g.put(PAD_X - 5, GROUND - 1, cog, BRASS)
    g.put(PAD_X + 7, GROUND - 1, cog, BRASS)
    g.put(DOCK_X - 3, GROUND - 1, "[=====]", ANDESITE)
    g.put(DOCK_X - 2, GROUND - 1, "/\\/\\/", BRASS)
    g.sprite(TARGET_X - 4, GROUND - 3, CRATER if crater else BUNKER, lambda dx, dy, ch: STEEL if crater else ANDESITE)


def drone(g, x, y, t, carrying):
    rotor = "~=~" if t % 2 else "=~="
    g.put(x - 4, y, rotor + "   " + rotor, STEEL)
    g.put(x - 2, y + 1, "\\[", ANDESITE)
    g.put(x, y + 1, "o", RED if (t // 4) % 2 else (120, 40, 40))
    g.put(x + 1, y + 1, "]/", ANDESITE)
    if carrying:
        crate(g, x, y + 2)


def crate(g, x, y):
    g.put(x - 1, y, "[", (176, 132, 86))
    g.put(x, y, "#", (214, 172, 112))
    g.put(x + 1, y, "]", (176, 132, 86))


def build_launch(path):
    font = find_font(15)
    bar_font = find_font(13)
    rng = random.Random(7)
    title_rows = figlet("BALLISTIX")
    title_w = max(len(r) for r in title_rows)
    title_x = (COLS - title_w) // 2
    title_y = 4
    reveal = {}
    for dy, row in enumerate(title_rows):
        for dx, ch in enumerate(row):
            if ch != " ":
                reveal[(dx, dy)] = T_TITLE + rng.randint(0, 18) + dx // 6

    static = {}
    for x in range(COLS):
        for y in (GROUND + 1, GROUND + 2, GROUND + 3):
            if rng.random() < 0.28:
                static[(x, y)] = rng.choice(".,'`")
    while len(static) < 80:
        x, y = rng.randrange(COLS), rng.randrange(0, 16)
        if not (14 <= x <= 82 and y >= 2):
            static[(x, y)] = rng.choice("..+")

    particles = []
    entry_u = arc_re_entry()
    trail = []
    frames = []
    crater = False
    drop_y = None
    chute_open = 0.0
    landed_chute = False

    for t in range(TOTAL):
        g = Grid()
        scenery(g, t, crater, static)

        # predicted path, drawn during the countdown and erased by the title
        if T_TYPE + 18 <= t < T_TITLE:
            steps = min(1.0, (t - T_TYPE - 18) / 24)
            n = 140
            for i in range(int(n * steps) + 1):
                x, y = arc_point(i / n)
                if y >= 0 and i % 2 == 0:
                    g.put(x, y, ".", (88, 74, 46))
            if t < T_IMPACT:
                g.put(TARGET_X - 1, GROUND - 6, "[X]", RED if (t // 5) % 2 else (130, 40, 36))
                g.put(TARGET_X - 1, GROUND - 7, "TGT", DIM)

        # rocket
        if t < T_LIFT:
            ry = ROCKET_REST_Y
        else:
            ry = ROCKET_REST_Y - 0.5 * 0.07 * (t - T_LIFT) ** 2
        if ry > -len(ROCKET):
            g.sprite(PAD_X - 4, ry, ROCKET, rocket_color)
            if t < T_IGNITE:
                for arm in (ROCKET_REST_Y + 3, ROCKET_REST_Y + 8):
                    g.put(PAD_X - 7, arm, "===", STEEL)
            if t >= T_IGNITE:
                length = 1 + min(5, (t - T_IGNITE) // 3) + rng.randint(0, 1)
                flame(g, PAD_X, ry + len(ROCKET), length, rng)
                spawn = 4 if t < T_LIFT + 14 else 1
                for _ in range(spawn):
                    if t < T_LIFT + 14:
                        side = rng.choice((-1, 1))
                        particles.append(Particle(PAD_X + side * rng.uniform(2, 5), GROUND - 1 - rng.random(),
                                                  side * rng.uniform(0.6, 1.6), -rng.uniform(0.02, 0.12),
                                                  rng.randint(18, 34)))
                    particles.append(Particle(PAD_X + rng.uniform(-1, 1), ry + len(ROCKET) + 4,
                                              rng.uniform(-0.15, 0.15), rng.uniform(-0.05, 0.05),
                                              rng.randint(14, 26)))

        # descending branch of the arc
        if T_ARC <= t < T_IMPACT:
            u = entry_u + (1 - entry_u) * (t - T_ARC) / (T_IMPACT - T_ARC)
            x, y = arc_point(u)
            px, py = arc_point(max(0.0, u - 0.01))
            slope = (y - py) / max(1e-6, x - px)
            trail.append((x, y))
            for i, (tx, ty) in enumerate(trail[-7:-1]):
                particles.append(Particle(tx, ty, 0, 0, 7 - i % 3, kind="trail"))
            g.put(x, y, "V" if slope > 1.4 else ("\\" if slope > 0.5 else ">"), (255, 236, 200))

        # impact
        if t == T_IMPACT:
            crater = True
            for _ in range(26):
                particles.append(Particle(TARGET_X + rng.uniform(-2, 2), GROUND - 2, rng.uniform(-1.9, 1.9),
                                          -rng.uniform(0.7, 1.5), rng.randint(18, 30), gravity=0.11, kind="debris"))
        if T_IMPACT <= t < T_IMPACT + 16:
            age = t - T_IMPACT
            r = 1.2 + age * 0.55
            core = [(255, 255, 240), (255, 230, 140), (255, 168, 64), (230, 92, 40), (160, 70, 50)]
            for dy in range(-int(r) - 1, 2):
                for dx in range(-int(r * 2.2) - 1, int(r * 2.2) + 2):
                    dist = math.hypot(dx / 2.2, dy) / max(r, 0.1)
                    if dist <= 1 and rng.random() < 0.9 - age * 0.04:
                        shade = core[min(4, int(dist * 2 + age / 4))]
                        g.put(TARGET_X + dx, GROUND - 2 + dy, rng.choice("@#%*") if dist < 0.6 else "*", shade)
            ring = age * 3.4
            for side in (-1, 1):
                gx = TARGET_X + side * ring
                for k in range(3):
                    g.put(gx - side * k, GROUND, "~", mix((255, 220, 150), GRASS, k / 3 + age / 20))
            if age > 5:
                for _ in range(3):
                    particles.append(Particle(TARGET_X + rng.uniform(-2, 2), GROUND - 3, rng.uniform(-0.25, 0.25),
                                              -rng.uniform(0.35, 0.6), rng.randint(26, 40)))

        # HUD
        if t < T_TITLE:
            if t < T_COUNT:
                hud(g, t, "ARMED", GREEN)
            elif t < T_IGNITE:
                hud(g, t, f"T-{3 - (t - T_COUNT) * 3 // (T_IGNITE - T_COUNT)}", BRASS)
            elif t < T_LIFT:
                hud(g, t, "IGNITION", (255, 170, 70))
            elif t < T_IMPACT:
                if t < T_ARC:
                    alt = int(APEX * ((t - T_LIFT) / (T_ARC - T_LIFT)) ** 1.5)
                else:
                    alt = int(APEX * (1 - ((t - T_ARC) / (T_IMPACT - T_ARC)) ** 1.2))
                hud(g, t, "LIFTOFF" if t < T_LIFT + 12 else f"ALT {alt:>4}", CYAN)
            else:
                hud(g, t, "IMPACT", RED)

        # title
        if t >= T_TITLE:
            g.put((COLS - len(TITLE_SMALL)) // 2, title_y - 2, TITLE_SMALL[:t - T_TITLE], ANDESITE)
            sweep = (t - T_TITLE - 30) * 1.6
            for (dx, dy), at in reveal.items():
                if t < at:
                    if t >= at - 10:
                        g.put(title_x + dx, title_y + dy, rng.choice("░▒▓"), (70, 78, 90))
                    continue
                ch = title_rows[dy][dx]
                base = mix(BRASS, COPPER, dx / title_w)
                if ch != BLOCK:
                    base = mix(BG, base, 0.45)
                glow = max(0.0, 1 - abs(dx - sweep) / 6)
                g.put(title_x + dx, title_y + dy, ch, mix(base, (255, 244, 214), glow * 0.8))
            typed = SUBTITLE[:max(0, (t - T_TITLE - 22) * 2)]
            g.put((COLS - len(SUBTITLE)) // 2, title_y + len(title_rows) + 1, typed, TEXT)
            version = "v1.1.0   Minecraft 1.21.1   NeoForge 21.1.219   Create 6.0.10"
            if t >= T_TITLE + 48:
                g.put((COLS - len(version)) // 2, title_y + len(title_rows) + 2, version, DIM)

        # drone: take off from the dock, drop the package, come back and land
        fly_row = 15
        if t < T_DRONE:
            drone(g, DOCK_X, GROUND - 4, t, carrying=True)
        else:
            k = t - T_DRONE
            out_x = DOCK_X + min(DROP_X - DOCK_X, max(0, (k - 10) * 1.2))
            if k < 10:
                pos = (DOCK_X, GROUND - 4 - (GROUND - 4 - fly_row) * k / 10)
            elif out_x < DROP_X:
                pos = (out_x, fly_row)
            elif k < 10 + (DROP_X - DOCK_X) / 1.2 + 8:
                pos = (DROP_X, fly_row)
            else:
                back = k - (10 + (DROP_X - DOCK_X) / 1.2 + 8)
                bx = DROP_X - min(DROP_X - DOCK_X, back * 1.2)
                if bx > DOCK_X:
                    pos = (bx, fly_row)
                else:
                    descent = back - (DROP_X - DOCK_X) / 1.2
                    pos = (DOCK_X, min(GROUND - 4, fly_row + descent * 0.8))
            if drop_y is None and pos[0] >= DROP_X and k > 10:
                drop_y = fly_row + 2.0
            drone(g, pos[0], pos[1], t, carrying=drop_y is None)

        if drop_y is not None:
            if drop_y < GROUND - 1:
                falling_for = drop_y - (fly_row + 2)
                drop_y += 0.7 if falling_for < 2 else 0.26
                chute_open = min(1.0, max(0.0, (falling_for - 1.5) / 2.5))
            else:
                drop_y = GROUND - 1
                landed_chute = True
            cy = int(round(drop_y))
            crate(g, DROP_X, cy)
            red = (232, 56, 48)
            if landed_chute:
                g.put(DROP_X + 2, cy, "_.-~~-._", mix(red, (120, 40, 40), 0.3))
            elif chute_open > 0:
                rows = PARACHUTE if chute_open >= 1 else ["  .-^-.  ", "  \\ | /  "]
                top = cy - len(rows)
                g.sprite(DROP_X - 4, top, rows,
                         lambda dx, dy, ch: (238, 238, 238) if ch in "|\\/" and dy >= len(rows) - 2 else red)

        alive = []
        for p in particles:
            if p.step():
                draw_particle(g, p)
                alive.append(p)
        particles = alive

        if t < FADE_LEN:
            fade = t / FADE_LEN
        elif t >= T_FADE:
            fade = 1 - (t - T_FADE) / FADE_LEN
        else:
            fade = 1.0
        frames.append(render_frame(g, "ballistix@create: ~/launch-control", fade, bar_font))

    durations = [FRAME_MS] * len(frames)
    durations[T_FADE - 1] = 1400
    save_gif(frames, path, durations)


# ---------------------------------------------------------------------------------------------------------------------
# dependencies.gif

# The mods Ballistix runs with, drawn as a Create drivetrain: the brass gears of the required mods mesh into one train
# that turns the copper Ballistix gear, and the steel gears of the optional mods hook onto it one by one.

DEP_W, DEP_H = 900, 470
DEP_SS = 2                    # frames are drawn at 2x and scaled down
DEP_FRAME_MS = 60
GEAR_MODULE = 6               # pitch radius = module * teeth / 2
GEAR_ADD, GEAR_DED = 1.0 * GEAR_MODULE, 1.25 * GEAR_MODULE
GEAR_SLIDE = 8                # frames a gear takes to slide into mesh
GEAR_SPIN_UP = 10             # frames the train takes to reach full speed
GEAR_OMEGA = math.radians(3.6)  # turn of the Minecraft gear per frame
MOVING_COLOURS = 64           # palette for the turning gears; the still parts get the rest
GRID = (30, 36, 44)

DEP_FONTS = {
    "Regular": FONT_CANDIDATES,
    "Bold": FONT_CANDIDATES[:2] + ["/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"] + FONT_CANDIDATES[3:],
}
_dep_fonts = {}


def dep_font(size, weight="Regular"):
    key = (size, weight)
    if key not in _dep_fonts:
        for path in DEP_FONTS[weight]:
            if os.path.exists(path):
                font = ImageFont.truetype(path, size)
                try:
                    font.set_variation_by_name(weight)
                except OSError:
                    pass
                _dep_fonts[key] = font
                break
        else:
            sys.exit("no monospace font found; add one to FONT_CANDIDATES")
    return _dep_fonts[key]


def shade(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c)


def ease_out(x):
    x = max(0.0, min(1.0, x))
    return 1 - (1 - x) ** 3


def smooth(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def faded(img, a):
    if a >= 1:
        return img
    img = img.copy()
    img.putalpha(img.getchannel("A").point(lambda v, a=a: int(v * a)))
    return img


# ---- icons ----------------------------------------------------------------------------------------------------------

def jar_entry(artifact_glob, entry):
    for jar in sorted(glob.glob(os.path.join(GRADLE_CACHE, "**", artifact_glob), recursive=True)):
        if jar.endswith("-sources.jar"):
            continue
        with zipfile.ZipFile(jar) as z:
            if entry in z.namelist():
                return Image.open(io.BytesIO(z.read(entry))).convert("RGBA")
    return None


def neoforge_fox():
    logo = jar_entry("neoforge-*-universal.jar", "neoforged_logo.png")
    if logo is None:
        root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "build", "moddev", "artifacts")
        for jar in glob.glob(os.path.join(root, "neoforge-*.jar")):
            with zipfile.ZipFile(jar) as z:
                if "neoforged_logo.png" in z.namelist():
                    logo = Image.open(io.BytesIO(z.read("neoforged_logo.png"))).convert("RGBA")
                    break
    return None if logo is None else logo.crop((162, 20, 238, 96))


def minecraft_icon():
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "build", "moddev", "artifacts")
    for jar in glob.glob(os.path.join(root, "*client-extra*.jar")):
        with zipfile.ZipFile(jar) as z:
            return Image.open(io.BytesIO(z.read("pack.png"))).convert("RGBA")
    return None


def dependency_icons(root):
    """Each mod's own icon from the jars Gradle resolved; a gear without one shows the mod's initials instead."""
    logo = os.path.join(root, "src", "main", "resources", "logo.png")
    return {
        "minecraft": minecraft_icon(),
        "neoforge": neoforge_fox(),
        "create": jar_entry("create-1.21.1-*-slim.jar", "icon.png"),
        "ballistix": Image.open(logo).convert("RGBA") if os.path.exists(logo) else None,
    }


# ---- gears ----------------------------------------------------------------------------------------------------------

class Gear:
    def __init__(self, key, teeth, color, hub_r, holes):
        self.key, self.z, self.color, self.hub_r, self.holes = key, teeth, color, hub_r, holes
        self.r = GEAR_MODULE * teeth / 2
        self.x = self.y = 0.0
        self.parent = None
        self.phi = 0.0
        self.sprite = self.hub = self.light = self.shadow = None

    def place(self, parent, angle_deg):
        self.parent, self.phi = parent, math.radians(angle_deg)
        d = parent.r + self.r
        self.x = parent.x + d * math.cos(self.phi)
        self.y = parent.y + d * math.sin(self.phi)
        return self

    def angle(self, drive):
        """Angle of tooth 0 when the first gear of the train stands at `drive`; meshed teeth always interleave."""
        if self.parent is None:
            return drive
        p = self.parent.angle(drive)
        return self.phi + math.pi + math.pi / self.z - (self.parent.z / self.z) * (p - self.phi)


def gear_outline(z, r, scale, steps=6):
    ra, rd = (r + GEAR_ADD) * scale, (r - GEAR_DED) * scale
    pitch = 2 * math.pi / z
    root_w, tip_w = pitch * 0.30, pitch * 0.17
    pts = []

    def at(rr, a):
        pts.append((rr * math.cos(a), rr * math.sin(a)))

    for k in range(z):
        c = k * pitch
        for i in range(steps + 1):
            at(rd, c - pitch / 2 + (pitch / 2 - root_w) * i / steps)
        for i in range(steps + 1):
            u = i / steps
            at(rd + (ra - rd) * smooth(u), c - root_w + (root_w - tip_w) * u)
        for i in range(steps + 1):
            at(ra, c - tip_w + 2 * tip_w * i / steps)
        for i in range(steps + 1):
            u = i / steps
            at(rd + (ra - rd) * smooth(1 - u), c + tip_w + (root_w - tip_w) * u)
        for i in range(steps + 1):
            at(rd, c + root_w + (pitch / 2 - root_w) * i / steps)
    return pts


def render_gear(g):
    """The turning part of a gear at angle 0, drawn at 4x the frame scale and reduced for clean edges."""
    big = 4 * DEP_SS
    half = math.ceil((g.r + GEAR_ADD + 2) * big)
    img = Image.new("RGBA", (2 * half, 2 * half), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = g.color
    edge, web, deep = shade(c, 0.55), shade(c, 0.42), shade(c, 0.30)

    d.polygon([(half + x, half + y) for x, y in gear_outline(g.z, g.r, big)], fill=edge + (255,))
    d.polygon([(half + x * 0.985, half + y * 0.985) for x, y in gear_outline(g.z, g.r - 0.35, big)], fill=c + (255,))

    def disc(radius, fill):
        rr = radius * big
        d.ellipse((half - rr, half - rr, half + rr, half + rr), fill=fill)

    rim = g.r - GEAR_DED - 0.11 * g.r
    disc(rim, edge + (255,))
    disc(rim - 1.2, web + (255,))
    if g.holes:
        hole_at, hole_r = (rim + g.hub_r) / 2, (rim - g.hub_r) * 0.30
        for k in range(g.holes):
            a = 2 * math.pi * k / g.holes
            hx, hy, rr = half + hole_at * big * math.cos(a), half + hole_at * big * math.sin(a), hole_r * big
            d.ellipse((hx - rr, hy - rr, hx + rr, hy + rr), fill=deep + (255,), outline=edge + (255,), width=big)
    else:
        for k in range(g.z):
            a = 2 * math.pi * (k + 0.5) / g.z
            r0, r1 = (g.hub_r + 2.5) * big, (rim - 2.5) * big
            d.line((half + r0 * math.cos(a), half + r0 * math.sin(a), half + r1 * math.cos(a), half + r1 * math.sin(a)),
                   fill=shade(c, 0.36) + (255,), width=big)
    disc(g.hub_r + 3, edge + (255,))
    size = round(2 * half / 4)
    return img.resize((size, size), Image.LANCZOS)


def round_mask(img):
    mask = Image.new("L", (img.width * 4, img.height * 4), 0)
    ImageDraw.Draw(mask).ellipse((2, 2, img.width * 4 - 3, img.height * 4 - 3), fill=255)
    out = img.copy()
    out.putalpha(ImageChops.multiply(img.getchannel("A"), mask.resize(img.size, Image.LANCZOS)))
    return out


def render_hub(g, icon, initials, accent):
    """The part that stays still: a dark plate in the middle with the mod's icon or initials."""
    big = 4 * DEP_SS
    rr = g.hub_r * big
    side = math.ceil(rr * 2 + 4)
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    o = side / 2
    ImageDraw.Draw(img).ellipse((o - rr, o - rr, o + rr, o + rr), fill=CHROME + (255,),
                                outline=shade(g.color, 0.8) + (255,), width=round(1.5 * big))
    img = img.resize((round(side / 4), round(side / 4)), Image.LANCZOS)
    o = img.width / 2
    if icon is not None:
        n = round(2 * (g.hub_r - 3) * DEP_SS)
        img.alpha_composite(round_mask(icon.resize((n, n), Image.LANCZOS)), (round(o - n / 2), round(o - n / 2)))
    else:
        f = dep_font((15 if len(initials) > 2 else 17) * DEP_SS, "Bold")
        ImageDraw.Draw(img).text((o, o + DEP_SS), initials, font=f, fill=accent + (255,), anchor="mm")
    return img


def lit(g, spr):
    """Light from above that stays put while the gear turns: brighter on top, darker underneath."""
    if g.light is None:
        n = spr.width
        g.light = Image.linear_gradient("L").resize((n, n)).point(lambda v: int(255 * (1.10 - 0.30 * v / 255) / 1.10))
    rgb = Image.eval(spr.convert("RGB"), lambda v: min(255, int(v * 1.10)))
    out = Image.composite(rgb, Image.new("RGB", rgb.size), g.light)
    out.putalpha(spr.getchannel("A"))
    return out


def gear_shadow(g):
    if g.shadow is None:
        rr, pad = (g.r + GEAR_ADD * 0.6) * DEP_SS, 14 * DEP_SS
        side = int(2 * (rr + pad))
        alpha = Image.new("L", (side, side), 0)
        ImageDraw.Draw(alpha).ellipse((pad, pad, side - pad, side - pad), fill=150)
        g.shadow = Image.new("RGBA", (side, side), (0, 0, 0, 255))
        g.shadow.putalpha(alpha.filter(ImageFilter.GaussianBlur(6 * DEP_SS)))
    return g.shadow


# ---- scene ----------------------------------------------------------------------------------------------------------

DEP_LABELS = {
    "minecraft": ("Minecraft", "1.21.1", "the game", "above"),
    "neoforge": ("NeoForge", "21.1.219+", "mod loader", "below"),
    "create": ("Create", "6.0.10+ (6.0.x)", "bundles Ponder + Flywheel", "above"),
    "ballistix": ("Create: Ballistix", "1.1.0", "this mod", "below-left"),
    "jei": ("JEI", "recipe viewer", None, "right"),
    "emi": ("EMI", "recipe viewer", None, "right"),
    "jade": ("Jade", "block tooltips", None, "right"),
    "cct": ("CC: Tweaked", "Lua API", None, "right"),
}
DEP_FOOTER = "brass = required  ·  steel = optional, Ballistix hooks into whichever of these is installed"


def build_drivetrain(icons):
    mc = Gear("minecraft", 20, BRASS, 36, 0)
    nf = Gear("neoforge", 20, BRASS, 36, 0)
    cr = Gear("create", 24, BRASS, 36, 6)
    bx = Gear("ballistix", 30, COPPER, 47, 6)
    bx.x, bx.y = 560, 238
    cr.place(bx, 194)
    nf.place(cr, 160)
    mc.place(nf, 200)
    # laid out from Ballistix outwards, but driven from Minecraft, so the angles are worked out from mc onwards
    mc.parent = None
    for child, parent in ((nf, mc), (cr, nf), (bx, cr)):
        child.parent, child.phi = parent, math.atan2(child.y - parent.y, child.x - parent.x)
    optional = [Gear(key, 12, STEEL, 22, 0).place(bx, angle)
                for key, angle in (("jei", -63), ("emi", -21), ("jade", 21), ("cct", 63))]
    required = [mc, nf, cr, bx]
    initials = {"minecraft": "MC", "neoforge": "NF", "create": "C", "ballistix": "B",
                "jei": "JEI", "emi": "EMI", "jade": "J", "cct": "CC"}
    for g in required + optional:
        g.sprite = render_gear(g)
        g.hub = render_hub(g, icons.get(g.key), initials[g.key], CYAN if g in optional else BRASS)
    return required, optional


def draw_label(d, g, alpha, tick, accent):
    name, value, note, side = DEP_LABELS[g.key]
    name_font = dep_font(15, "Bold")
    lines = [(name, name_font, TEXT, 20), (value, dep_font(13), accent, 18)]
    if note:
        lines.append((note, dep_font(12), DIM, 17))
    width = max(f.getlength(t) for t, f, _, _ in lines) + (22 if tick is not None else 0)
    total = sum(h for *_, h in lines)
    reach = g.r + GEAR_ADD + 12
    x0, y0 = {
        "above": (g.x - width / 2, g.y - reach - total + 2),
        "below": (g.x - width / 2, g.y + reach - 2),
        "below-left": (g.x + 6 - width, g.y + reach - 2),
        "right": (g.x + reach, g.y - total / 2),
    }[side]
    y = y0
    for text, f, color, h in lines:
        d.text((x0, y), text, font=f, fill=mix(BG, color, alpha))
        y += h
    if tick:
        d.text((x0 + name_font.getlength(name) + 8, y0 + 1), "✓", font=name_font, fill=mix(BG, GREEN, min(alpha, tick)))


def dep_chrome(img):
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, DEP_W - 1, BAR_H), fill=CHROME)
    d.line((0, BAR_H, DEP_W, BAR_H), fill=BORDER)
    d.rectangle((0, 0, DEP_W - 1, DEP_H - 1), outline=BORDER)
    for i, c in enumerate(((255, 95, 86), (255, 189, 46), (39, 201, 63))):
        cx = 18 + i * 20
        d.ellipse((cx - 6, BAR_H // 2 - 6, cx + 6, BAR_H // 2 + 6), fill=c)
    title, f = "ballistix@create: ~/dependencies", dep_font(13)
    d.text(((DEP_W - f.getlength(title)) / 2, BAR_H / 2), title, font=f, fill=DIM, anchor="lm")


def drivetrain_frame(gears, optional, drive, vis, footer):
    """vis[key] = (alpha, dx, dy, label_alpha, tick); returns the frame and a mask of the pixels that turn."""
    big = Image.new("RGBA", (DEP_W * DEP_SS, DEP_H * DEP_SS), BG + (255,))
    shown = [g for g in gears if g.key in vis and vis[g.key][0] > 0]
    for g in shown:
        a, dx, dy, _, _ = vis[g.key]
        sh = faded(gear_shadow(g), a)
        big.alpha_composite(sh, (round((g.x + dx + 3) * DEP_SS - sh.width / 2),
                                 round((g.y + dy + 7) * DEP_SS - sh.height / 2)))
    for g in shown:
        a, dx, dy, _, _ = vis[g.key]
        spr = faded(lit(g, g.sprite.rotate(-math.degrees(g.angle(drive)), resample=Image.BICUBIC)), a)
        hub = faded(g.hub, a)
        cx, cy = (g.x + dx) * DEP_SS, (g.y + dy) * DEP_SS
        big.alpha_composite(spr, (round(cx - spr.width / 2), round(cy - spr.height / 2)))
        big.alpha_composite(hub, (round(cx - hub.width / 2), round(cy - hub.height / 2)))
    img = big.resize((DEP_W, DEP_H), Image.LANCZOS).convert("RGB")
    px = img.load()
    for y in range(BAR_H + 14, DEP_H - 6, 22):
        for x in range(14, DEP_W - 6, 22):
            if px[x, y] == BG:
                px[x, y] = GRID
    dep_chrome(img)
    d = ImageDraw.Draw(img)
    for g in gears:
        if g.key in vis and vis[g.key][3] > 0:
            accent = CYAN if g in optional else (COPPER if g.key == "ballistix" else BRASS)
            draw_label(d, g, vis[g.key][3], vis[g.key][4], accent)
    if footer > 0:
        d.text((24, DEP_H - 26), DEP_FOOTER, font=dep_font(12), fill=mix(BG, DIM, footer))

    moving = Image.new("L", (DEP_W, DEP_H), 0)
    md = ImageDraw.Draw(moving)
    for g in shown:
        _, dx, dy, _, _ = vis[g.key]
        r = g.r + GEAR_ADD + 2
        md.ellipse((g.x + dx - r, g.y + dy - r, g.x + dx + r, g.y + dy + r), fill=255)
    for g in shown:
        a, dx, dy, _, _ = vis[g.key]
        if a >= 1 and abs(dx) + abs(dy) < 0.5:
            h = g.hub_r - 1
            md.ellipse((g.x - h, g.y - h, g.x + h, g.y + h), fill=0)
    return img, moving


def save_drivetrain_gif(frames, masks, path, durations, samples):
    """Turning gears get a small palette of their own, since they change in every frame; icons and text keep a rich
    one. Pixels that match the frame before are written as transparent, which is most of every frame."""
    w, h = frames[0].size
    moving_sample = Image.new("RGB", (w, h * len(samples)), BG)
    still_sample = Image.new("RGB", (w, h * len(samples)), BG)
    for i, k in enumerate(samples):
        moving_sample.paste(frames[k], (0, i * h), masks[k])
        still_sample.paste(frames[k], (0, i * h), ImageChops.invert(masks[k]))

    def palette_of(img, n):
        return img.quantize(colors=n, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).getpalette()[:3 * n]

    moving_pal = palette_of(moving_sample, MOVING_COLOURS)
    still_pal = palette_of(still_sample, 255 - MOVING_COLOURS)
    full = Image.new("P", (1, 1))
    full.putpalette(moving_pal + still_pal + [0, 0, 0] * (256 - (len(moving_pal) + len(still_pal)) // 3))
    moving_only = Image.new("P", (1, 1))
    moving_only.putpalette(moving_pal + [255, 0, 255] * (256 - MOVING_COLOURS))
    TRANSPARENT = 255
    indexed = []
    for f, m in zip(frames, masks):
        a = f.quantize(palette=moving_only, dither=Image.Dither.NONE)
        b = f.quantize(palette=full, dither=Image.Dither.NONE)
        indexed.append(Image.composite(a, b, m))
    out = [indexed[0]]
    for prev, cur in zip(indexed, indexed[1:]):
        before, now = (Image.frombytes("L", cur.size, im.tobytes()) for im in (prev, cur))
        same = ImageChops.difference(before, now).point(lambda v: 255 if v == 0 else 0)
        frame = cur.copy()
        frame.paste(TRANSPARENT, mask=same)
        out.append(frame)
    for f in out:
        f.info["transparency"] = TRANSPARENT
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out[0].save(path, save_all=True, append_images=out[1:], duration=durations, loop=0, optimize=False,
                disposal=1, transparency=TRANSPARENT)
    print(f"{os.path.relpath(path)}: {len(out)} frames, {os.path.getsize(path) // 1024} KiB")


def build_dependencies(path, icons):
    required, optional = build_drivetrain(icons)
    gears = required + optional
    arrive = {"minecraft": 12, "neoforge": 26, "create": 39, "ballistix": 53}
    for i, g in enumerate(optional):
        arrive[g.key] = 68 + i * 8
    spin_at = 15
    footer_at = arrive[optional[-1].key] + 6
    hold_end = footer_at + 48
    total = hold_end + 10

    drive, frames, masks = 0.0, [], []
    for t in range(total):
        drive += GEAR_OMEGA * smooth((t - spin_at) / GEAR_SPIN_UP)
        vis = {}
        for g in gears:
            k = t - (arrive[g.key] - GEAR_SLIDE)
            if k < 0:
                continue
            # a gear slides in along the line from the gear it meshes with, the train's first gear from the left
            ux, uy = (-1.0, 0.0) if g.parent is None else (math.cos(g.phi), math.sin(g.phi))
            dist = 44 * (1 - ease_out(k / GEAR_SLIDE))
            tick = None
            if g in required and g.key != "ballistix":
                tick = smooth((t - (spin_at if g.parent is None else arrive[g.key])) / 4)
            vis[g.key] = (min(1.0, k / 6), ux * dist, uy * dist, smooth((t - arrive[g.key] + 4) / 8), tick)
        img, moving = drivetrain_frame(gears, optional, drive, vis, smooth((t - footer_at) / 8))
        fade = smooth(t / 6) if t < 6 else (1 - smooth((t - hold_end) / 10) if t >= hold_end else 1.0)
        if fade < 1:
            img = Image.blend(Image.new("RGB", img.size, BG), img, fade)
            moving = Image.new("L", img.size, 255)
        frames.append(img)
        masks.append(moving)
    save_drivetrain_gif(frames, masks, path, [DEP_FRAME_MS] * len(frames),
                        [hold_end - 1, hold_end - 40, arrive["ballistix"], arrive[optional[1].key]])


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
    assets = os.path.join(root, "docs", "assets")
    build_launch(os.path.join(assets, "launch.gif"))
    build_dependencies(os.path.join(assets, "dependencies.gif"), dependency_icons(root))


if __name__ == "__main__":
    main()
