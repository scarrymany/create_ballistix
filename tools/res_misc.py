"""sounds.json and particle descriptors."""
import os, sys
NS = "create_ballistix"
OUT = {}

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "art", "tools"))
import gen_sounds

PARTICLE_FRAMES = {"plume_fire": 4, "shock_diamond": 2, "spark": 2, "ember": 2, "curing_glow": 2}
# Soft smoke, dust and blast particles use the vanilla sprites by id and get their colour from the provider's tint
# (CreateBallistixClient.particles). Nothing of Mojang's is copied into the mod.
SMOKE = [f"minecraft:big_smoke_{i}" for i in range(12)]
BLAST = [f"minecraft:explosion_{i}" for i in range(16)]
VANILLA_SPRITES = {
    "plume_smoke": SMOKE, "ignition_smoke": SMOKE, "mushroom_smoke": SMOKE, "dust_cloud": SMOKE,
    "shock_dust": SMOKE, "column_smoke": SMOKE, "trail_glow": SMOKE,
    "fireball": BLAST, "ground_fire": BLAST,
    "ignition_flash": ["minecraft:flash"],
}
STREAM = {"engine_loop", "engine_far", "solid_motor_loop", "siren", "explosion_far", "explosion_distant"}


def build():
    for p, n in PARTICLE_FRAMES.items():
        OUT[f"particles/{p}.json"] = {"textures": [f"{NS}:{p}_{i}" for i in range(n)]}
    for p, textures in VANILLA_SPRITES.items():
        OUT[f"particles/{p}.json"] = {"textures": textures}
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
