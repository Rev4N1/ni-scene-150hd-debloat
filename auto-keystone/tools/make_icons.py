# Draws res/drawable-xhdpi/icon.png (192x192) and banner.png (320x180): "AUTO" over a keystone trapezoid.
from PIL import Image, ImageDraw, ImageFont
import os
FONT = "C:/Windows/Fonts/segoeuib.ttf"
BG1, BG2, FG, ACC = (20, 90, 200), (10, 40, 110), (255, 255, 255), (120, 210, 255)

def draw(w, h, path, scale):
    img = Image.new("RGBA", (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):  # vertical gradient
        t = y / (h - 1)
        d.line([(0, y), (w, y)], fill=tuple(int(BG1[i] * (1 - t) + BG2[i] * t) for i in range(3)) + (255,))
    # keystone trapezoid outline, wider at the top
    m, top, bot = w * 0.14, h * 0.18, h * 0.82
    inset = w * 0.08
    d.line([(m, top), (w - m, top), (w - m - inset, bot), (m + inset, bot), (m, top)], fill=ACC, width=max(3, int(4 * scale)))
    font = ImageFont.truetype(FONT, int(h * (0.22 if w == h else 0.34)))
    tw, th = d.textbbox((0, 0), "AUTO", font=font)[2:]
    x0, y0, _, _ = d.textbbox((0, 0), "AUTO", font=font)
    d.text(((w - tw - x0) / 2 + x0 / 2, (h - th - y0) / 2), "AUTO", font=font, fill=FG)
    if w == h:  # round the square icon's corners
        mask = Image.new("L", (w, h), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=int(w * 0.18), fill=255)
        img.putalpha(mask)
    img.save(path)

out = os.path.join(os.path.dirname(__file__), "..", "res", "drawable-xhdpi")
draw(192, 192, os.path.join(out, "icon.png"), 1.0)
draw(320, 180, os.path.join(out, "banner.png"), 1.2)
print("ok")
