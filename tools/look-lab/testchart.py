#!/usr/bin/env python3
"""Synthetic test scene for lab.py: sky, foliage, skin tones, colour patches, a grey ramp and point lights."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 1200, 900
y, x = np.mgrid[0:H, 0:W] / np.array([H, W])[:, None, None]
img = np.zeros((H, W, 3))
img[:] = np.stack([0.35 + 0.25 * y, 0.55 + 0.2 * y, 0.85 - 0.05 * y], -1)  # sky
ground = y > 0.55
rng = np.random.default_rng(1)
leaf = rng.random((H, W))
img[ground] = (np.stack([0.18 + 0.1 * leaf, 0.42 + 0.15 * leaf, 0.15 + 0.05 * leaf], -1))[ground]
im = Image.fromarray((img * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))
d = ImageDraw.Draw(im)
for i, c in enumerate([(224, 172, 150), (198, 140, 110), (141, 85, 60), (90, 55, 40)]):  # skin
    d.ellipse((60 + i * 140, 140, 180 + i * 140, 300), fill=c)
patches = [(175, 54, 60), (231, 199, 31), (70, 148, 73), (56, 61, 150), (187, 86, 149), (8, 133, 161),
           (214, 126, 44), (80, 91, 166), (193, 90, 99), (94, 60, 108), (157, 188, 64), (224, 163, 46)]
for i, c in enumerate(patches):
    d.rectangle((640 + (i % 4) * 135, 60 + (i // 4) * 120, 760 + (i % 4) * 135, 170 + (i // 4) * 120), fill=c)
for i in range(24):  # grey ramp
    v = round(255 * i / 23)
    d.rectangle((i * 50, 520, i * 50 + 50, 580), fill=(v, v, v))
dark = Image.new("RGB", (W, 250), (12, 10, 18))  # night strip with lights for bloom, halation and smear
dd = ImageDraw.Draw(dark)
for i, c in enumerate([(255, 255, 255), (255, 230, 180), (255, 120, 60), (120, 200, 255)]):
    dd.ellipse((150 + i * 260, 110, 172 + i * 260, 132), fill=c)
im.paste(dark, (0, 650))
im.save(sys.argv[1] if len(sys.argv) > 1 else "chart.png")
