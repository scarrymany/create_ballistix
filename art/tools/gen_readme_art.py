"""Render the animated README art into docs/assets.

launch.gif        an ASCII terminal scene: countdown, launch, ballistic arc, impact, the title and a drone drop.
dependencies.gif  the mods Ballistix runs with, using each mod's own icon from the jars Gradle has resolved.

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

from PIL import Image, ImageDraw, ImageFont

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

DEP_W, DEP_H = 904, 424
CARD_H = 92
ICON = 60
BADGE_TOP_RIGHT, BADGE_UNDER_TEXT = "required", "optional"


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


def monogram(text, color):
    img = Image.new("RGBA", (ICON, ICON), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((2, 2, ICON - 3, ICON - 3), radius=12, fill=(32, 38, 48), outline=color, width=2)
    font = find_font(20 if len(text) < 3 else 16, b"Bold")
    d.text((ICON / 2, ICON / 2), text, font=font, fill=color, anchor="mm")
    return img


def fit_icon(img, fallback_text, color, size=ICON):
    """Scales a mod icon to a square tile: pixel art stays sharp, painted icons are smoothed."""
    if img is None:
        return monogram(fallback_text, color).resize((size, size), Image.LANCZOS)
    return img.resize((size, size), Image.NEAREST if img.width < 100 else Image.LANCZOS)


def dependency_cards():
    required = [
        ("Minecraft", "1.21.1", "the game", minecraft_icon(), "MC"),
        ("NeoForge", "21.1.219+", "mod loader", neoforge_fox(), "NF"),
        ("Create", "6.0.10+  (6.0.x)", "bundles Ponder, Flywheel",
         jar_entry("create-1.21.1-*-slim.jar", "icon.png"), "C"),
    ]
    optional = [
        ("JEI", "recipe viewer", jar_entry("jei-1.21.1-neoforge-*.jar", "jei-icon.png"), "JEI"),
        ("EMI", "recipe viewer", jar_entry("emi-neoforge-*.jar", "icon.png"), "EMI"),
        ("Jade", "block tooltips", jar_entry("jade-*.jar", "icon.png"), "J"),
        ("CC: Tweaked", "Lua API", jar_entry("cc-tweaked-1.21.1-forge-*.jar", "pack.png"), "CC"),
    ]
    extras = [jar_entry("ponder-neoforge-*.jar", "logo.png"), jar_entry("flywheel-neoforge-1.21.1-*.jar", "logo.png")]
    return required, optional, extras


def rounded_card(size, accent, radius=12):
    card = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=CHROME + (255,), outline=BORDER + (255,))
    d.rounded_rectangle((0, 10, 3, size[1] - 11), radius=2, fill=accent + (255,))
    return card


def build_required_card(name, version, note, icon, mono, extras, width):
    card = rounded_card((width, CARD_H), BRASS)
    card.alpha_composite(fit_icon(icon, mono, BRASS), (18, (CARD_H - ICON) // 2))
    d = ImageDraw.Draw(card)
    d.text((92, 14), name, font=find_font(19, b"Bold"), fill=TEXT)
    d.text((92, 42), version, font=find_font(14), fill=BRASS)
    d.text((92, 64), note, font=find_font(12), fill=DIM)
    if name == "Create":
        for i, extra in enumerate(e for e in extras if e is not None):
            card.alpha_composite(extra.resize((22, 22), Image.LANCZOS), (width - 106 + i * 26, 12))
    return card


def build_optional_card(name, note, icon, mono, width):
    card = rounded_card((width, CARD_H), CYAN)
    card.alpha_composite(fit_icon(icon, mono, CYAN, 48), (16, (CARD_H - 48) // 2))
    d = ImageDraw.Draw(card)
    d.text((76, 14), name, font=find_font(16, b"Bold"), fill=TEXT)
    d.text((76, 38), note, font=find_font(12), fill=DIM)
    return card


def draw_badge(d, card_x, card_y, card_w, kind, text, color, font):
    w = font.getlength(text)
    if kind == BADGE_TOP_RIGHT:
        x, y = card_x + card_w - 16 - w, card_y + 14
    else:
        x, y = card_x + 76, card_y + 60
    if text in "|/-\\":
        d.text((x, y), text, font=font, fill=DIM)
        return
    d.rounded_rectangle((x - 6, y - 3, x + w + 6, y + 16), radius=4, outline=color)
    d.text((x, y), text, font=font, fill=color)


def build_dependencies(path):
    required, optional, extras = dependency_cards()
    margin, gap = 28, 16
    req_w = (DEP_W - 2 * margin - 2 * gap) // 3
    opt_w = (DEP_W - 2 * margin - 3 * gap) // 4
    cards = []
    y_req, y_opt = 100, 270
    for i, (name, version, note, icon, mono) in enumerate(required):
        cards.append((build_required_card(name, version, note, icon, mono, extras, req_w),
                      margin + i * (req_w + gap), y_req, BADGE_TOP_RIGHT))
    for i, (name, note, icon, mono) in enumerate(optional):
        cards.append((build_optional_card(name, note, icon, mono, opt_w), margin + i * (opt_w + gap), y_opt, BADGE_UNDER_TEXT))

    head_font, label_font, cmd_font = find_font(15, b"Bold"), find_font(12, b"Bold"), find_font(14)
    command = "$ ./gradlew dependencies --mod create_ballistix"
    spinner = "|/-\\"
    appear_at = [30 + i * 9 for i in range(len(cards))]
    check_at = [a + 10 for a in appear_at]
    hold_end = check_at[-1] + 70
    total = hold_end + 10

    frames = []
    for t in range(total):
        img = Image.new("RGBA", (DEP_W, DEP_H), BG + (255,))
        d = ImageDraw.Draw(img)
        d.rectangle((0, 0, DEP_W - 1, DEP_H - 1), outline=BORDER)
        typed = command[:max(0, t * 2)]
        d.text((margin, 26), typed, font=cmd_font, fill=TEXT)
        if t < len(command) // 2 + 6 and (t // 4) % 2 == 0:
            cx = margin + cmd_font.getlength(typed)
            d.rectangle((cx + 2, 26, cx + 10, 42), fill=TEXT)
        if t >= appear_at[0] - 6:
            d.text((margin, y_req - 30), "REQUIRED", font=head_font, fill=BRASS)
            d.line((margin + 96, y_req - 21, DEP_W - margin, y_req - 21), fill=BORDER)
        if t >= appear_at[3] - 6:
            d.text((margin, y_opt - 30), "OPTIONAL", font=head_font, fill=CYAN)
            d.line((margin + 96, y_opt - 21, DEP_W - margin, y_opt - 21), fill=BORDER)
            d.text((margin, DEP_H - 36), "Ballistix hooks into whichever of these is installed.", font=find_font(12),
                   fill=DIM)

        for i, (card, x, y, kind) in enumerate(cards):
            k = t - appear_at[i]
            if k < 0:
                continue
            ease = 1 - (1 - min(1.0, k / 7)) ** 3
            layer = card.copy()
            if ease < 1:
                layer.putalpha(layer.getchannel("A").point(lambda a, e=ease: int(a * e)))
            img.alpha_composite(layer, (x, y + int((1 - ease) * 14)))
            if k < 7:
                continue
            if t < check_at[i]:
                draw_badge(d, x, y, card.width, kind, spinner[t % 4], DIM, label_font)
            elif kind == BADGE_TOP_RIGHT:
                draw_badge(d, x, y, card.width, kind, "OK", GREEN, label_font)
            else:
                draw_badge(d, x, y, card.width, kind, "OPTIONAL", CYAN, label_font)

        fade = min(1.0, t / 8) if t < 8 else (1 - (t - hold_end) / 10 if t >= hold_end else 1.0)
        frame = img.convert("RGB")
        if fade < 1:
            frame = Image.blend(Image.new("RGB", frame.size, BG), frame, fade)
        frames.append(frame)

    durations = [FRAME_MS] * len(frames)
    durations[hold_end - 1] = 2400
    save_gif(frames, path, durations)


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
    assets = os.path.join(root, "docs", "assets")
    build_launch(os.path.join(assets, "launch.gif"))
    build_dependencies(os.path.join(assets, "dependencies.gif"))


if __name__ == "__main__":
    main()
