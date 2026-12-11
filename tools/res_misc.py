"""sounds.json and particle descriptors."""
import os, sys
NS = "create_ballistix"
OUT = {}

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "art", "tools"))
import gen_sounds

PARTICLE_FRAMES = {"plume_smoke": 4, "plume_fire": 4, "shock_diamond": 2, "ignition_smoke": 4, "spark": 2,
                   "fireball": 4, "mushroom_smoke": 4, "dust_cloud": 4, "ember": 2, "curing_glow": 2}
STREAM = {"engine_loop", "solid_motor_loop", "siren", "explosion_far"}


def build():
    for p, n in PARTICLE_FRAMES.items():
        OUT[f"particles/{p}.json"] = {"textures": [f"{NS}:{p}_{i}" for i in range(n)]}
    sounds = {}
    for name in gen_sounds.SOUNDS:
        entries = []
        for f in gen_sounds.files_for(name):
            e = {"name": f"{NS}:{f}"}
            if name in STREAM:
                e["stream"] = True
            entries.append(e)
        sounds[name] = {"subtitle": f"{NS}.subtitle.{name}", "sounds": entries}
    OUT["sounds.json"] = sounds
