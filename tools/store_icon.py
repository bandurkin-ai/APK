"""Иконка для магазина (512×512) и графика 1024×500 из векторов ic_launcher_*.xml.
python3 tools/store_icon.py <куда>"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter

SS = 4


def tf(x, y):
    return 54 + (x - 54) * 0.82 + 2.7, 54 + (y - 54) * 0.82 + 2.05


def gradient(w, h, c0, c1):
    g = Image.new("RGB", (w, h))
    px = g.load()
    for y in range(h):
        for x in range(w):
            t = (x / w + y / h) / 2
            px[x, y] = tuple(int(a + (b - a) * t) for a, b in zip(c0, c1))
    return g


def barrier(size, bg=True):
    """Рисует иконку на холсте size×size (с прозрачным фоном, если bg=False)."""
    n = size * SS
    k = n / 108
    img = gradient(n, n, (0x16, 0xA3, 0x4A), (0x0E, 0x74, 0x90)).convert("RGBA") if bg else Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def poly(pts, fill):
        d.polygon([(tf(*p)[0] * k, tf(*p)[1] * k) for p in pts], fill=fill)

    def rrect(x0, y0, x1, y1, r, fill):
        a, b = tf(x0, y0), tf(x1, y1)
        d.rounded_rectangle((a[0] * k, a[1] * k, b[0] * k, b[1] * k), r * 0.82 * k, fill=fill)

    def circle(cx, cy, r, fill):
        c = tf(cx, cy)
        d.ellipse(((c[0] - r * 0.82) * k, (c[1] - r * 0.82) * k, (c[0] + r * 0.82) * k, (c[1] + r * 0.82) * k), fill=fill)

    white, red, yellow, dark = "#FFFFFF", "#F43F5E", "#FDE047", "#0F172A"
    poly([(32.25, 46.97), (73.85, 22.97), (77.35, 29.03), (35.75, 53.03)], white)
    poly([(46.11, 38.97), (53.03, 34.97), (56.53, 41.03), (49.61, 45.03)], red)
    poly([(59.96, 30.97), (66.89, 26.97), (70.39, 33.03), (63.46, 37.03)], red)
    rrect(30, 46, 38, 78, 1, white)
    rrect(24, 77, 44, 80, 2, white)
    circle(34, 41, 3.5, yellow)
    circle(34, 50, 1.6, dark)
    return img.resize((size, size), Image.LANCZOS)


def feature(out):
    W, H = 1024, 500
    bg = gradient(W, H, (0x09, 0x0D, 0x18), (0x0B, 0x2A, 0x2E)).convert("RGBA")
    ic = barrier(300)
    m = Image.new("L", (300, 300), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, 299, 299), 66, fill=255)
    sh = Image.new("L", (W, H), 0)
    ImageDraw.Draw(sh).rounded_rectangle((90, 120, 390, 420), 66, fill=160)
    bg.paste((0, 0, 0, 255), mask=sh.filter(ImageFilter.GaussianBlur(24)))
    bg.paste(ic, (80, 100), m)
    d = ImageDraw.Draw(bg)
    f1 = ImageFont.truetype("/usr/share/fonts/opentype/inter/InterDisplay-Bold.otf", 88)
    f2 = ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-Medium.otf", 36)
    d.text((440, 190), "Шлагбаум +", font=f1, fill="white", anchor="ls")
    d.text((444, 260), "Открывайте шлагбаумы\nи ворота звонком", font=f2, fill=(148, 163, 184), spacing=10)
    bg.convert("RGB").save(out, optimize=True)


if __name__ == "__main__":
    o = Path(sys.argv[1]); o.mkdir(parents=True, exist_ok=True)
    barrier(512).convert("RGB").save(o / "icon-512.png", optimize=True)  # без скруглений: маску добавит Google Play
    feature(o / "feature-graphic-1024x500.png")
