"""Рамки с подписями для магазина: python3 tools/store_frames.py <папка со скриншотами> <куда>.
Скриншоты — из ScreenshotTest (screenshots.zip в Releases). Результат 1080×1920."""
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

W, H = 1080, 1920
FONT = "/usr/share/fonts/opentype/inter/InterDisplay-Bold.otf"
SHOTS = [  # (файл скриншота, имя результата, подпись, цвет свечения)
    ("1b_hold", "1_hold", "Удержите карточку —\nи проезжайте", (34, 197, 94)),
    ("2_opened", "2_opened", "Шлагбаум открывается\nза секунды", (34, 197, 94)),
    ("3_edit", "3_edit", "Свой цвет, иконка\nи SIM-карта", (245, 158, 11)),
    ("4_share", "4_share", "Поделитесь с соседями\nпо QR-коду", (56, 189, 248)),
    ("5_add", "5_add", "Добавьте вручную,\nпо QR или ссылке", (168, 85, 247)),
    ("6_settings", "6_settings", "Время нажатия\nи автосброс звонка", (34, 197, 94)),
    ("7_widget", "7_widget", "Виджет\nна рабочем столе", (20, 184, 166)),
    ("8_widget_hold", "8_widget_hold", "Без случайных звонков\nиз кармана", (56, 189, 248)),
]


def background(glow):
    bg = Image.new("RGB", (W, H), (9, 13, 24))
    g = Image.new("RGB", (W, H), (0, 0, 0))
    ImageDraw.Draw(g).ellipse((W * 0.45, -H * 0.25, W * 1.45, H * 0.22), fill=tuple(int(c * 0.35) for c in glow))
    return ImageChops.add(bg, g.filter(ImageFilter.GaussianBlur(180)))


def frame(src: Path, title: str, glow) -> Image.Image:
    img = background(glow)
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(FONT, 78)
    d.multiline_text((W / 2, 200), title, font=font, fill="white", anchor="mm", align="center", spacing=14)

    shot = Image.open(src).convert("RGB")
    pw = 680  # ширина экрана телефона
    top, bottom = 390, H - 60  # телефон уходит за нижний край
    ph = int(shot.height * pw / shot.width)
    shot = shot.resize((pw, ph), Image.LANCZOS)
    x = (W - pw) // 2
    r = 64
    border = 6
    # тень
    sh = Image.new("L", (W, H), 0)
    ImageDraw.Draw(sh).rounded_rectangle((x - border, top - border + 20, x + pw + border, top + ph + 40), r + border, fill=170)
    img.paste((0, 0, 0), mask=sh.filter(ImageFilter.GaussianBlur(40)))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((x - border, top - border, x + pw + border, top + ph + border), r + border, fill=(52, 62, 84))
    m = Image.new("L", (pw, ph), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, pw, ph), r, fill=255)
    img.paste(shot, (x, top), m)
    return img


def main(src_dir, out_dir):
    src_dir, out_dir = Path(src_dir), Path(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, out, title, glow in SHOTS:
        frame(src_dir / f"{name}.png", title, glow).save(out_dir / f"{out}.png", optimize=True)
        print(out)


if __name__ == "__main__":
    main(*sys.argv[1:3])
