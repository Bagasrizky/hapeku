#!/usr/bin/env python3
"""Builds the generated assets of MySmapho 0.6.0 from the author's source files (tools/assets/):
  - Smartphone.bbmodel  -> Java item-model JSON (geometry unchanged; only rotated so the screen faces +Z),
                           7 colour variants (re-coloured textures) and 5 camera-module variants
  - app_icons_sheet.png -> 14 app icons (textures/gui/app/*.png, 128px, squircle alpha, mcmeta blur)
  - shop preview images (textures/gui/shop/<color>__<camera>.png)
Run from the project root: python3 tools/build_assets.py   (needs Pillow, numpy)
"""
import base64, io, json, os, shutil
import numpy as np
from PIL import Image, ImageDraw

MOD = "smartphone_mod"
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
A = os.path.join(RES, "assets", MOD)
TEX_PHONE = os.path.join(A, "textures", "item", "phone")
MODELS = os.path.join(A, "models", "item", "phone")
GUI_APP = os.path.join(A, "textures", "gui", "app")
GUI_SHOP = os.path.join(A, "textures", "gui", "shop")
for d in (TEX_PHONE, MODELS, GUI_APP, GUI_SHOP):
    shutil.rmtree(d, ignore_errors=True)
for d in (TEX_PHONE, MODELS, GUI_APP, GUI_SHOP, os.path.join(A, "items")):
    os.makedirs(d, exist_ok=True)


def jdump(path, obj):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=1)


COLORS = [("graphite", None, 0), ("silver", (198, 199, 205), 200), ("ocean", (46, 98, 168), 300),
          ("emerald", (38, 128, 92), 300), ("crimson", (170, 38, 52), 400), ("rose_gold", (214, 150, 142), 500),
          ("gold", (206, 170, 82), 800)]            # id, shell RGB (None = original), USD minor units
CAMERAS = [("triple", 0), ("single", 150), ("dual", 300), ("quad", 600), ("bar", 800)]

bb = json.load(open(os.path.join(HERE, "assets", "Smartphone.bbmodel")))
tex_info = bb["textures"]
tex_img = [Image.open(io.BytesIO(base64.b64decode(t["source"].split(",", 1)[1]))).convert("RGBA") for t in tex_info]
TEX_NAME = [t["name"] for t in tex_info]          # body, volume, power, camframe, cam1, cam2, cam3


def lum(rgb):
    return (0.2126 * rgb[..., 0] + 0.7152 * rgb[..., 1] + 0.0722 * rgb[..., 2]) / 255.0


def recolor(img, base, keep_box=None, keep_bright=False):
    a = np.array(img).astype(np.float32)
    rgb, alpha = a[..., :3], a[..., 3]
    L = lum(rgb)
    mask = alpha > 0
    if keep_box:
        x0, y0, x1, y1 = keep_box
        mask[y0:y1, x0:x1] = False
    if keep_bright:
        mask &= L < 0.8
    ref = max(0.05, float(L[mask].mean())) if mask.any() else 0.2
    ratio = np.clip(L / ref, 0.0, 2.2)[..., None] ** 0.9
    new = np.clip(np.array(base, dtype=np.float32)[None, None, :] * ratio, 0, 255)
    out = a.copy()
    out[..., :3] = np.where(mask[..., None], new, rgb)
    return Image.fromarray(out.astype(np.uint8), "RGBA")


SHELL = {"body": (0, 0, 18, 30), "volume": None, "power": None, "camframe": None}   # body: east face (screen) untouched
for cid, base, _ in COLORS:
    for i, name in enumerate(TEX_NAME):
        img = tex_img[i]
        if name in SHELL and base is not None:
            img = recolor(img, base, keep_box=SHELL[name], keep_bright=(name == "camframe"))
        img.save(os.path.join(TEX_PHONE, f"{name}_{cid}.png"))

# original model: screen = +X face, back (camera) = -X, width along Z, height along Y.
# Rotate -90deg about Y so the screen faces +Z (south) and centre on (8,8,8):  x' = 7.5 - z ; y' = y - 12 ; z' = x + 8
FACE_MAP = {"north": "east", "east": "south", "south": "west", "west": "north", "up": "up", "down": "down"}
FACE_ROT = {"up": 90, "down": 270}


def tx(x, y, z):
    return (7.5 - z, y - 12.0, x + 8.0)


def build_cube(name, frm, to, faces, tex_for):
    a, b = tx(*frm), tx(*to)
    out = {"name": name, "from": [round(min(a[i], b[i]), 4) for i in range(3)],
           "to": [round(max(a[i], b[i]), 4) for i in range(3)], "faces": {}}
    for old, f in faces.items():
        ti = f["texture"]
        if ti is None:
            continue
        ui, vi = tex_info[ti]["uv_width"], tex_info[ti]["uv_height"]
        u1, v1, u2, v2 = f["uv"]
        face = {"uv": [round(u1 * 16 / ui, 4), round(v1 * 16 / vi, 4), round(u2 * 16 / ui, 4), round(v2 * 16 / vi, 4)],
                "texture": "#" + tex_for(ti)}
        new = FACE_MAP[old]
        if new in FACE_ROT:
            face["rotation"] = FACE_ROT[new]
        out["faces"][new] = face
    return out


DISPLAY = {
    "gui": {"rotation": [12, 155, 0], "translation": [0, 0, 0], "scale": [0.72, 0.72, 0.72]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 1], "scale": [0.55, 0.55, 0.55]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2, 1], "scale": [0.55, 0.55, 0.55]},
    # translation x is mirrored by Minecraft for the LEFT hand; keep in sync with TX/TY/TZ/S of client/HeldScreenHud.java
    "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [-2.3, 6.8, 2.7], "scale": [0.42, 0.42, 0.42]},
    "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [2.3, 6.8, 2.7], "scale": [0.42, 0.42, 0.42]},
}


def write_model(path, textures, elements):
    tex = {k: f"{MOD}:item/phone/{v}" for k, v in textures.items()}
    tex["particle"] = next(iter(tex.values()))
    jdump(path, {"textures": tex, "elements": elements, "display": DISPLAY})


by_name = {}
for e in bb["elements"]:
    by_name.setdefault(e["name"], []).append(e)
BODY_PARTS = ["body", "volume", "power"]
orig_frame = by_name["frame"][0]
CAM_DEF = {   # ORIGINAL coordinates: plate (y0,y1,z0,z1) + lenses (y0,y1,z0,z1); "triple" = untouched original
    "triple": None,
    "single": ((13.5, 16, -3, -0.5), [(14, 15.5, -2.5, -1)]),
    "dual": ((12, 16, -3, -0.5), [(14, 15.5, -2.5, -1), (12.4, 13.9, -2.5, -1)]),
    "quad": ((12, 16, -3, 1), [(14.3, 15.7, -2.6, -1.2), (14.3, 15.7, -0.8, 0.6), (12.3, 13.7, -2.6, -1.2), (12.3, 13.7, -0.8, 0.6)]),
    "bar": ((13.6, 15.8, -3.5, 4.5), [(14.0, 15.4, -2.2, -0.8), (14.0, 15.4, -0.2, 1.2), (14.0, 15.4, 1.8, 3.2)]),
}


def fit(y0, y1, z0, z1):
    return (29 - (16 - y0) * 1.5, 29 - (16 - y1) * 1.5, -6 + (z0 + 3) * 1.5, -6 + (z1 + 3) * 1.5)


CAM_DEF = {k: None if v is None else (fit(*v[0]), [fit(*l) for l in v[1]]) for k, v in CAM_DEF.items()}
lens_proto = by_name["cam"][0]


def camera_elements(variant):
    def tex_for(ti):
        return "camframe" if TEX_NAME[ti] == "camframe" else "lens"
    els = []
    if CAM_DEF[variant] is None:
        els.append(build_cube("frame", orig_frame["from"], orig_frame["to"], orig_frame["faces"], tex_for))
        for i, c in enumerate(by_name["cam"]):
            els.append(build_cube(f"lens{i}", c["from"], c["to"], c["faces"], tex_for))
    else:
        (py0, py1, pz0, pz1), lenses = CAM_DEF[variant]
        els.append(build_cube("frame", [-1.2, py0, pz0], [-1.0, py1, pz1], orig_frame["faces"], tex_for))
        for i, (ly0, ly1, lz0, lz1) in enumerate(lenses):
            els.append(build_cube(f"lens{i}", [-1.3, ly0, lz0], [-1.1, ly1, lz1], lens_proto["faces"], tex_for))
    return els


for cid, base, _ in COLORS:
    body_els = [build_cube(e["name"], e["from"], e["to"], e["faces"], lambda ti: TEX_NAME[ti]) for n in BODY_PARTS for e in by_name[n]]
    write_model(os.path.join(MODELS, f"body_{cid}.json"), {"body": f"body_{cid}", "volume": f"volume_{cid}", "power": f"power_{cid}"}, body_els)
    for cam, _ in CAMERAS:
        write_model(os.path.join(MODELS, f"cam_{cam}_{cid}.json"), {"camframe": f"camframe_{cid}", "lens": f"cam1_{cid}"}, camera_elements(cam))


def m(name):
    return {"type": "minecraft:model", "model": f"{MOD}:item/phone/{name}"}


def sel(index, cases, fallback):
    return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index,
            "cases": [{"when": w, "model": mod} for w, mod in cases], "fallback": fallback}


def cam_select(cid):
    return sel(1, [(c, m(f"cam_{c}_{cid}")) for c, _ in CAMERAS], m(f"cam_triple_{cid}"))


body_sel = sel(0, [(c, m(f"body_{c}")) for c, _, _ in COLORS], m("body_graphite"))
cam_sel = sel(0, [(c, cam_select(c)) for c, _, _ in COLORS], cam_select("graphite"))
jdump(os.path.join(A, "items", "smartphone.json"), {"model": {"type": "minecraft:composite", "models": [body_sel, cam_sel]}})

# ---- icons (boxes detected from the sheet; order = phone..chatgjls)
sheet = Image.open(os.path.join(HERE, "assets", "app_icons_sheet.png")).convert("RGB")
BOXES = [(59, 192, 255, 388), (294, 193, 491, 388), (529, 193, 725, 388), (764, 192, 963, 388), (1001, 193, 1197, 388),
         (59, 543, 255, 737), (294, 542, 491, 737), (531, 543, 724, 737), (766, 543, 960, 737), (1001, 543, 1197, 737),
         (67, 892, 277, 1094), (338, 892, 546, 1094), (610, 892, 818, 1094), (882, 892, 1090, 1094)]
IDS = ["phone", "messages", "camera", "gallery", "browser", "music", "maps", "notes", "calculator", "settings",
       "bank", "social", "games", "chatgjls"]


def squircle_mask(size, n=4.2, inset=0.03, ss=4):
    big = size * ss
    ys, xs = np.mgrid[0:big, 0:big]
    x = (xs + 0.5) / big * 2 - 1
    y = (ys + 0.5) / big * 2 - 1
    k = 1.0 - inset
    inside = (np.abs(x / k) ** n + np.abs(y / k) ** n) <= 1.0
    return Image.fromarray((inside * 255).astype(np.uint8), "L").resize((size, size), Image.LANCZOS)


for iid, box in zip(IDS, BOXES):
    crop = sheet.crop(box)
    side = max(crop.size)
    sq = Image.new("RGB", (side, side), (0, 0, 0))
    sq.paste(crop, ((side - crop.width) // 2, (side - crop.height) // 2))
    out = sq.resize((256, 256), Image.LANCZOS).convert("RGBA")
    out.putalpha(squircle_mask(256))
    out.resize((128, 128), Image.LANCZOS).save(os.path.join(GUI_APP, f"{iid}.png"))
    jdump(os.path.join(GUI_APP, f"{iid}.png.mcmeta"), {"texture": {"blur": True}})

# ---- shop previews (back of the phone, colour x camera)
SC = 6


def back_preview(cid, cam):
    body = Image.open(os.path.join(TEX_PHONE, f"body_{cid}.png"))
    back = body.crop((18, 0, 36, 30)).resize((18 * SC, 30 * SC), Image.LANCZOS)
    plate_tex = Image.open(os.path.join(TEX_PHONE, f"camframe_{cid}.png")).crop((0, 4, 4, 8))
    plate_rgb = tuple(int(v) for v in np.array(plate_tex.convert("RGBA")).reshape(-1, 4)[:, :3].mean(axis=0))
    img = Image.new("RGBA", back.size, (0, 0, 0, 0))
    mask = Image.new("L", back.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, back.width - 1, back.height - 1), radius=14, fill=255)
    img.paste(back, (0, 0), mask)
    d = ImageDraw.Draw(img)
    ux, uy = back.width / 13.0, back.height / 20.0

    def rect(z0, z1, y0, y1):
        return ((z0 + 7) * ux, (30 - y1) * uy, (z1 + 7) * ux, (30 - y0) * uy)

    if CAM_DEF[cam] is None:
        plate, lenses = (23, 29, -6, 0), [(26, 28.5, -5.5, -3), (23.4, 25.9, -5.5, -3), (24, 26.5, -2.7, -0.2)]
    else:
        plate, lenses = CAM_DEF[cam]
    y0, y1, z0, z1 = plate
    d.rounded_rectangle(rect(z0, z1, y0, y1), radius=7, fill=plate_rgb + (255,), outline=(0, 0, 0, 90))
    for (ly0, ly1, lz0, lz1) in lenses:
        r = rect(lz0, lz1, ly0, ly1)
        d.ellipse(r, fill=(24, 24, 28, 255), outline=(150, 150, 160, 255), width=2)
        cx, cy = (r[0] + r[2]) / 2, (r[1] + r[3]) / 2
        d.ellipse((cx - 3, cy - 3, cx + 3, cy + 3), fill=(70, 90, 140, 255))
    return img


for cid, _, _ in COLORS:
    for cam, _ in CAMERAS:
        back_preview(cid, cam).save(os.path.join(GUI_SHOP, f"{cid}__{cam}.png"))
        jdump(os.path.join(GUI_SHOP, f"{cid}__{cam}.png.mcmeta"), {"texture": {"blur": True}})
print("assets built:", len(COLORS), "colours x", len(CAMERAS), "cameras;", len(IDS), "icons")
