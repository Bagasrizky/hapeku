#!/usr/bin/env python3
"""Inter (OTF/CFF) -> TTF (glyf) subset. Minecraft hanya menerima TrueType; CFF membuat semua teks jadi kotak."""
import os
from fontTools import subset
from fontTools.ttLib import TTFont, newTable
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.ttGlyphPen import TTGlyphPen

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "smartphone_mod", "font")
UNI = [c for a, b in [(0x20, 0x7E), (0xA0, 0x24F), (0x2C6, 0x2DC), (0x2010, 0x2027), (0x2030, 0x203A), (0x20A0, 0x20BF), (0x2190, 0x2193)]
       for c in range(a, b + 1)] + [0x2212, 0x2022, 0x221E, 0x2713, 0x2192]


def convert(weight, name):
    font = TTFont(f"/usr/share/fonts/opentype/inter/Inter-{weight}.otf")
    opts = subset.Options()
    s = subset.Subsetter(opts)
    s.populate(unicodes=UNI)
    s.subset(font)
    order = font.getGlyphOrder()
    glyphs = font.getGlyphSet()
    glyf = newTable("glyf")
    glyf.glyphOrder, glyf.glyphs = order, {}
    for g in order:
        pen = TTGlyphPen(None)
        glyphs[g].draw(Cu2QuPen(pen, 1.0, reverse_direction=True))
        glyf.glyphs[g] = pen.glyph()
    del font["CFF "]
    if "VORG" in font:
        del font["VORG"]
    font["glyf"] = glyf
    font["loca"] = newTable("loca")
    maxp = font["maxp"]
    maxp.tableVersion = 0x00010000
    for k in ("maxZones", "maxTwilightPoints", "maxStorage", "maxFunctionDefs", "maxInstructionDefs",
              "maxStackElements", "maxSizeOfInstructions", "maxComponentElements", "maxComponentDepth"):
        setattr(maxp, k, 0)
    maxp.maxZones = 1
    for g in order:
        glyf[g].recalcBounds(glyf)
        font["hmtx"][g] = (font["hmtx"][g][0], getattr(glyf[g], "xMin", 0))
    font["post"].formatType = 3.0
    font.sfntVersion = "\000\001\000\000"
    font.save(os.path.join(OUT, f"{name}.ttf"))


convert("Medium", "phone")
convert("SemiBold", "phone_bold")
convert("Bold", "phone_clock")
