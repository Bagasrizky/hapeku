#!/usr/bin/env python3
"""Generates all textures + JSON models of the Smartphone Mod.
Run from the project root:  python3 tools/generate_assets.py   (needs Pillow)
Output: src/main/resources/assets/smartphone_mod/** and data/smartphone_mod/recipe/**
"""
import json, math, os, random
from PIL import Image, ImageDraw

MOD = "smartphone_mod"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", MOD)
TEX = os.path.join(A, "textures", "item")
MOD_DIR = os.path.join(A, "models", "item")
for d in (TEX, MOD_DIR, os.path.join(A, "items"), os.path.join(A, "lang"), os.path.join(ROOT, "data", MOD, "recipe")):
    os.makedirs(d, exist_ok=True)

W, H = 64, 120
rnd = random.Random(7)


def save_img(img, name):
    img.save(os.path.join(TEX, name + ".png"))


def jdump(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)


def clamp(v):
    return max(0, min(255, int(v)))


def corner_mask(img, r):
    if r <= 0:
        return img
    w, h = img.size
    px = img.load()
    for cx, cy in ((r, r), (w - 1 - r, r), (r, h - 1 - r), (w - 1 - r, h - 1 - r)):
        for y in range(h):
            for x in range(w):
                inx = (x < r and cx == r) or (x > w - 1 - r and cx != r)
                iny = (y < r and cy == r) or (y > h - 1 - r and cy != r)
                if inx and iny and (x - cx) ** 2 + (y - cy) ** 2 > r * r:
                    px[x, y] = (0, 0, 0, 0)
    return img


# ---------------------------------------------------------------- frame textures
def frame_tex(name, radius):
    img = Image.new("RGBA", (W, H))
    px = img.load()
    for y in range(H):
        for x in range(W):
            v = 205 - int(18 * y / H)
            edge = min(x, y, W - 1 - x, H - 1 - y)
            if edge < 2:
                v = 238
            px[x, y] = (v, v, v, 255)
    save_img(corner_mask(img, radius), name)


frame_tex("frame_round", 12)
frame_tex("frame_flat", 0)
frame_tex("frame_bold", 16)


# ---------------------------------------------------------------- back/material textures (grayscale, tinted in-game)
def back_tex(material):
    img = Image.new("RGBA", (W, H))
    px = img.load()
    for y in range(H):
        for x in range(W):
            a = 255
            if material == "matte":
                v = 218 + rnd.randint(-6, 6)
            elif material == "glossy":
                v = 222 - int(30 * y / H)
                d = (x + y * 0.55) % 90
                if 18 < d < 34:
                    v += 30
                elif 38 < d < 42:
                    v += 18
            elif material == "metallic":
                v = 196 + rnd.randint(-3, 3) + int(34 * math.sin(x / W * math.pi))
                if y % 2 == 0:
                    v += rnd.randint(-10, 10)
            elif material == "glass":
                v = 236 - int(40 * y / H)
                a = 205
                d = (x * 0.8 + y) % 120
                if 20 < d < 50:
                    v += 18
                if min(x, y, W - 1 - x, H - 1 - y) < 2:
                    v, a = 255, 235
            elif material == "gradient":
                v = int(255 - 140 * y / H)
            else:  # carbon
                cell = ((x // 4) + (y // 4)) % 2
                twill = ((x + y) % 8) < 4
                v = (118 if cell else 158) + (14 if twill else 0)
                if x % 4 == 0 or y % 4 == 0:
                    v -= 22
            v = clamp(v)
            px[x, y] = (v, v, v, a)
    save_img(img, "back_" + material)


MATERIALS = ["matte", "glossy", "metallic", "glass", "gradient", "carbon"]
for m in MATERIALS:
    back_tex(m)

# ---------------------------------------------------------------- screen (dark UI mock, tinted by "screen glow")
img = Image.new("RGBA", (W, H))
px = img.load()
for y in range(H):
    for x in range(W):
        t = y / H
        px[x, y] = (clamp(12 + 18 * t), clamp(18 + 30 * t), clamp(40 + 55 * t), 255)
d = ImageDraw.Draw(img)
d.rounded_rectangle((26, 2, 38, 5), radius=2, fill=(0, 0, 0, 255))
for i in range(5):
    d.rectangle((4 + i * 3, 8, 5 + i * 3, 9), fill=(210, 220, 240, 255))
d.rectangle((44, 8, 58, 10), fill=(210, 220, 240, 255))
cols = [(80, 140, 255), (255, 120, 120), (120, 220, 150), (255, 200, 90)]
for r in range(4):
    for c in range(3):
        x0, y0 = 8 + c * 18, 24 + r * 20
        d.rounded_rectangle((x0, y0, x0 + 11, y0 + 11), radius=4, fill=cols[(r + c) % 4] + (255,))
d.rounded_rectangle((18, 112, 46, 114), radius=1, fill=(230, 235, 245, 255))
save_img(corner_mask(img, 5), "screen")

# ---------------------------------------------------------------- small parts
img = Image.new("RGBA", (16, 16), (222, 222, 222, 255))
ImageDraw.Draw(img).rectangle((0, 0, 15, 0), fill=(245, 245, 245, 255))
save_img(img, "btn")

img = Image.new("RGBA", (16, 16), (196, 196, 196, 255))
ImageDraw.Draw(img).rectangle((0, 0, 15, 1), fill=(228, 228, 228, 255))
save_img(corner_mask(img, 4), "cam_plate")

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
d.ellipse((0, 0, 15, 15), fill=(120, 124, 134, 255))
d.ellipse((2, 2, 13, 13), fill=(30, 32, 40, 255))
d.ellipse((4, 4, 11, 11), fill=(12, 14, 22, 255))
d.ellipse((5, 5, 7, 7), fill=(120, 150, 220, 255))
save_img(img, "lens")

img = Image.new("RGBA", (16, 16), (235, 235, 235, 255))
save_img(img, "case")
img = Image.new("RGBA", (16, 16), (255, 255, 255, 105))
ImageDraw.Draw(img).rectangle((0, 0, 15, 2), fill=(255, 255, 255, 170))
save_img(img, "case_clear")

# ---------------------------------------------------------------- accents (white on transparent, tinted by accent colour)
def accent(name):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    white = (255, 255, 255, 255)
    if name == "stripe":
        d.rectangle((26, 0, 31, H), fill=white)
        d.rectangle((35, 0, 36, H), fill=white)
    elif name == "dots":
        for gy in range(44, H - 6, 14):
            for gx in range(8, W - 4, 14):
                d.ellipse((gx, gy, gx + 4, gy + 4), fill=white)
    elif name == "stars":
        for sx, sy in ((14, 50), (46, 62), (22, 84), (50, 96), (12, 108), (36, 40)):
            d.rectangle((sx - 1, sy - 4, sx + 1, sy + 4), fill=white)
            d.rectangle((sx - 4, sy - 1, sx + 4, sy + 1), fill=white)
    elif name == "logo":
        d.ellipse((22, 56, 42, 76), outline=white, width=3)
        d.ellipse((29, 63, 35, 69), fill=white)
    save_img(img, "accent_" + name)


for n in ("stripe", "dots", "stars", "logo"):
    accent(n)

# power cell icon (16x16 sprite)
img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
d.rectangle((4, 3, 11, 14), fill=(60, 66, 80, 255), outline=(20, 22, 30, 255))
d.rectangle((6, 1, 9, 2), fill=(200, 200, 210, 255))
d.rectangle((5, 5, 10, 12), fill=(90, 220, 140, 255))
d.rectangle((7, 6, 8, 11), fill=(255, 255, 255, 200))
save_img(img, "power_cell")

# ---------------------------------------------------------------- model helpers
DISPLAY = {
    "gui": {"rotation": [12, 155, 0], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    # Tangan kiri: layar menghadap kamera, tanpa kemiringan agar overlay layar (client/HeldScreenHud.java) pas.
    # Untuk tangan KIRI, translation x dibalik oleh Minecraft. Jika diubah, ubah juga TX/TY/TZ/S di HeldScreenHud.java.
    "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [-2.3, 6.8, 2.7], "scale": [0.42, 0.42, 0.42]},
}


def face(tex, tint=None, uv=(0, 0, 16, 16)):
    f = {"uv": list(uv), "texture": "#" + tex}
    if tint is not None:
        f["tintindex"] = tint
    return f


def cube(frm, to, tex, tint, faces=("north", "south", "east", "west", "up", "down"), side_uv=(7, 2, 9, 14)):
    fs = {}
    for fc in faces:
        uv = (0, 0, 16, 16) if fc in ("north", "south") else side_uv
        fs[fc] = face(tex, tint, uv)
    return {"from": list(frm), "to": list(to), "faces": fs}


def write_model(name, textures, elements):
    tex = {k: f"{MOD}:item/{v}" for k, v in textures.items()}
    tex["particle"] = next(iter(tex.values()))
    jdump(os.path.join(MOD_DIR, name + ".json"), {"textures": tex, "elements": elements, "display": DISPLAY})


# frames ---------------------------------------------------------
frame_el = cube((4, 0.5, 7.4), (12, 15.5, 8.6), "frame", 1)
write_model("frame_round", {"frame": "frame_round"}, [frame_el])
write_model("frame_flat", {"frame": "frame_flat"}, [frame_el])
rim = [
    cube((3.75, 0.25, 7.2), (12.25, 0.5, 8.8), "frame", 1),
    cube((3.75, 15.5, 7.2), (12.25, 15.75, 8.8), "frame", 1),
    cube((3.75, 0.5, 7.2), (4.0, 15.5, 8.8), "frame", 1),
    cube((12.0, 0.5, 7.2), (12.25, 15.5, 8.8), "frame", 1),
]
write_model("frame_bold", {"frame": "frame_bold"}, [frame_el] + rim)

# back panels (one per material) ----------------------------------
for m in MATERIALS:
    write_model("back_" + m, {"back": "back_" + m}, [cube((4.15, 0.65, 7.3), (11.85, 15.35, 7.4), "back", 0)])

# screen / buttons -------------------------------------------------
write_model("screen", {"screen": "screen"},
            [cube((4.4, 0.9, 8.6), (11.6, 15.1, 8.65), "screen", 4, faces=("south",))])
write_model("buttons", {"btn": "btn"}, [
    cube((12.0, 8.6, 7.85), (12.3, 10.4, 8.15), "btn", 2, side_uv=(0, 0, 16, 16)),
    cube((12.0, 11.0, 7.85), (12.3, 12.7, 8.15), "btn", 2, side_uv=(0, 0, 16, 16)),
    cube((3.7, 11.5, 7.9), (4.0, 13.0, 8.1), "btn", 2, side_uv=(0, 0, 16, 16)),
])


# camera designs ---------------------------------------------------
def lens(cx, cy, s=1.6):
    h = s / 2
    return cube((cx - h, cy - h, 7.05), (cx + h, cy + h, 7.1), "lens", None, faces=("north",))


def plate(x0, y0, x1, y1):
    return cube((x0, y0, 7.1), (x1, y1, 7.3), "plate", 3, side_uv=(2, 2, 14, 14))


cam_tex = {"plate": "cam_plate", "lens": "lens"}
write_model("camera_single", cam_tex, [plate(9.2, 12.9, 11.4, 15.1), lens(10.3, 14.0)])
write_model("camera_dual", cam_tex, [plate(9.2, 11.6, 11.4, 15.1), lens(10.3, 14.2, 1.5), lens(10.3, 12.5, 1.5)])
write_model("camera_triple", cam_tex, [plate(8.4, 11.6, 11.6, 15.1), lens(10.9, 14.2, 1.4), lens(9.1, 14.2, 1.4),
                                        lens(10.0, 12.4, 1.4)])

# accents ------------------------------------------------------------
for n in ("stripe", "dots", "stars", "logo"):
    write_model("accent_" + n, {"accent": "accent_" + n},
                [cube((4.15, 0.65, 7.27), (11.85, 15.35, 7.3), "accent", 5, faces=("north",))])

# cases ----------------------------------------------------------------
bumper = [
    cube((3.5, 0.1, 7.15), (12.5, 0.5, 8.85), "case", 6),
    cube((3.5, 15.5, 7.15), (12.5, 15.9, 8.85), "case", 6),
    cube((3.5, 0.5, 7.15), (4.0, 15.5, 8.85), "case", 6),
    cube((12.0, 0.5, 7.15), (12.5, 8.2, 8.85), "case", 6),
    cube((12.0, 13.2, 7.15), (12.5, 15.5, 8.85), "case", 6),
]
write_model("case_bumper", {"case": "case"}, bumper)
write_model("case_clear", {"case": "case", "clear": "case_clear"}, [
    cube((4.0, 0.5, 7.12), (12.0, 15.5, 7.2), "clear", 6, faces=("north", "south"))] + [
    dict(e, faces={k: dict(v) for k, v in e["faces"].items()}) for e in bumper])

# ---------------------------------------------------------------- client item definition
DEFAULTS = [0x3B82F6, 0xC8CDD6, 0xC8CDD6, 0x20242C, 0xFFFFFF, 0xFFD166, 0x1B1F27]
TINTS = [{"type": "minecraft:custom_model_data", "index": i, "default": c} for i, c in enumerate(DEFAULTS)]


def part(model):
    return {"type": "minecraft:model", "model": f"{MOD}:item/{model}", "tints": TINTS}


def select(idx, variants, fallback):
    cases = []
    for when, model in variants:
        cases.append({"when": when, "model": model})
    return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": idx,
            "cases": cases, "fallback": fallback}


EMPTY = {"type": "minecraft:empty"}
composite = {"type": "minecraft:composite", "models": [
    select(0, [("round", part("frame_round")), ("flat", part("frame_flat")), ("bold", part("frame_bold"))],
           part("frame_round")),
    select(2, [(m, part("back_" + m)) for m in MATERIALS], part("back_matte")),
    part("buttons"),
    part("screen"),
    select(1, [("single", part("camera_single")), ("dual", part("camera_dual")), ("triple", part("camera_triple"))],
           part("camera_dual")),
    select(3, [(n, part("accent_" + n)) for n in ("stripe", "dots", "stars", "logo")], EMPTY),
    select(4, [("bumper", part("case_bumper")), ("clear", part("case_clear"))], EMPTY),
]}
jdump(os.path.join(A, "items", "smartphone.json"), {"model": composite})
jdump(os.path.join(A, "items", "smartphone_held.json"), {"model": composite})


# power cell
jdump(os.path.join(MOD_DIR, "power_cell.json"),
      {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/power_cell"}})
jdump(os.path.join(A, "items", "power_cell.json"),
      {"model": {"type": "minecraft:model", "model": f"{MOD}:item/power_cell"}})

# ---------------------------------------------------------------- lang
jdump(os.path.join(A, "lang", "en_us.json"), {
    "item.smartphone_mod.smartphone": "Smartphone",
    "item.smartphone_mod.power_cell": "Power Cell",
})
jdump(os.path.join(A, "lang", "id_id.json"), {
    "item.smartphone_mod.smartphone": "Smartphone",
    "item.smartphone_mod.power_cell": "Sel Daya",
})

# ---------------------------------------------------------------- recipes
jdump(os.path.join(ROOT, "data", MOD, "recipe", "smartphone.json"), {
    "type": "minecraft:crafting_shaped", "category": "equipment",
    "pattern": ["IGI", "RDR", "ICI"],
    "key": {"I": "minecraft:iron_ingot", "G": "minecraft:glass_pane", "R": "minecraft:redstone",
            "D": "minecraft:diamond", "C": "minecraft:copper_ingot"},
    "result": {"id": f"{MOD}:smartphone", "count": 1}})
jdump(os.path.join(ROOT, "data", MOD, "recipe", "power_cell.json"), {
    "type": "minecraft:crafting_shapeless", "category": "misc",
    "ingredients": ["minecraft:redstone", "minecraft:copper_ingot", "minecraft:iron_nugget"],
    "result": {"id": f"{MOD}:power_cell", "count": 2}})
print("assets generated")
