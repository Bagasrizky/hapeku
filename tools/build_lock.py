#!/usr/bin/env python3
"""Aset layar kunci: wallpaper dua lengkungan, ikon gembok, panah, sidik jari."""
import json, os
import numpy as np
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "smartphone_mod", "textures", "gui", "lock")
os.makedirs(OUT, exist_ok=True)


def save(img, name):
    img.save(os.path.join(OUT, name + ".png"))
    with open(os.path.join(OUT, name + ".png.mcmeta"), "w") as f:
        json.dump({"texture": {"blur": True}}, f)


def circle(points):
    p = np.array(points, float)
    a = np.c_[2 * p, np.ones(len(p))]
    cx, cy, c = np.linalg.lstsq(a, (p ** 2).sum(1), rcond=None)[0]
    return cx, cy, np.sqrt(c + cx * cx + cy * cy)


W, H, K, OFF = 540, 912, 540 / 853, 70
ys, xs = np.mgrid[0:H, 0:W]
X, Y = xs / K, (ys + OFF) / K
v = np.zeros((H, W))
for pts, focus, strength in (([(0, 385), (230, 790), (560, 1030), (853, 1143)], (560, 1030), 150),
                             ([(0, 1072), (300, 1003), (640, 1100), (853, 1270)], (330, 1005), 90)):
    cx, cy, r = circle(pts)
    d = r - np.hypot(X - cx, Y - cy)                       # >0 di dalam lingkaran
    fall = np.exp(-(((X - focus[0]) ** 2 + (Y - focus[1]) ** 2) / (2 * 420.0 ** 2)))
    glow = (np.exp(-np.abs(d) / 3.0) * 0.8 + np.exp(-np.clip(d, 0, None) / 45.0) * 0.35) * np.clip(d + 2, 0, 1)
    v += glow * strength * (0.25 + 0.75 * fall)
save(Image.fromarray(np.clip(v, 0, 255).astype(np.uint8), "L").convert("RGBA"), "wallpaper")

S = 512
WHITE = (255, 255, 255, 255)


def canvas():
    img = Image.new("RGBA", (S, S), (255, 255, 255, 0))
    return img, ImageDraw.Draw(img)


def done(img, name):
    save(img.resize((64, 64), Image.LANCZOS), name)


img, d = canvas()
d.arc((150, 40, 362, 300), 180, 360, fill=WHITE, width=48)
d.rectangle((150, 165, 198, 250), fill=WHITE)
d.rectangle((314, 165, 362, 250), fill=WHITE)
d.rounded_rectangle((100, 225, 412, 470), radius=36, fill=WHITE)
done(img, "padlock")

img, d = canvas()
d.line([(180, 90), (350, 256), (180, 422)], fill=WHITE, width=70, joint="curve")
for x, y in ((180, 90), (350, 256), (180, 422)):
    d.ellipse((x - 35, y - 35, x + 35, y + 35), fill=WHITE)
done(img, "chevron")

img, d = canvas()
for i, (r, a0, a1) in enumerate(((235, 160, 20), (185, 150, 40), (135, 140, 50), (85, 130, 60), (38, 125, 70))):
    d.arc((256 - r, 260 - r, 256 + r, 260 + r), a0, a1 + 360, fill=WHITE, width=24)
d.line([(256, 240), (262, 360), (285, 450)], fill=WHITE, width=24, joint="curve")
done(img, "fingerprint")
