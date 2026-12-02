#!/usr/bin/env python3
"""Gera os recursos de ícone Android do ModuBoard.

Fonte única: art/moduboard/1024x1024.png (logo oficial do Design System).
Saídas:
  * mipmap-<dpi>/ic_launcher.png        -> ícone legado (squircle oficial)
  * mipmap-<dpi>/ic_launcher_round.png  -> ícone legado circular
  * drawable-<dpi>/ic_launcher_foreground.png -> camada foreground do ícone
    adaptativo, com o teclado do logo redesenhado sobre fundo transparente
    (o fundo gradiente fica em drawable/ic_launcher_background.xml).

Uso: python3 tools/generate_app_icons.py
"""

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "art" / "moduboard"
RES = ROOT / "app" / "src" / "main" / "res"

# pasta de densidade -> (px do ícone legado, px da camada foreground)
DENSITIES = {
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}

SUPERSAMPLE = 4

PANEL = (255, 255, 255, 255)
KEY = (231, 224, 255, 255)
LEGEND = (124, 58, 237, 255)
SPACE = (236, 72, 153, 255)

# geometria do glifo, nas coordenadas do viewBox 0..512 do logo oficial
PANEL_RECT = (105, 134, 407, 364, 38)
KEYS = [
    (131, 199, 44, 39), (184, 199, 44, 39), (237, 199, 44, 39), (290, 199, 44, 39), (343, 199, 44, 39),
    (145, 248, 44, 39), (198, 248, 44, 39), (251, 248, 44, 39), (304, 248, 44, 39), (357, 248, 33, 39),
    (131, 297, 50, 39), (190, 297, 50, 39), (249, 297, 50, 39), (308, 297, 79, 39),
]
DOTS = [
    (153, 218), (206, 218), (259, 218), (312, 218), (365, 218),
    (167, 267), (220, 267), (273, 267), (326, 267),
]
# marcas pequenas das duas ultimas linhas (shift e simbolos)
MARKS = [
    (369, 261, 9, 3), (369, 269, 9, 3),
    (152, 310, 8, 4), (152, 319, 8, 4),
    (211, 310, 8, 4), (211, 319, 8, 4),
    (270, 310, 8, 4), (270, 319, 8, 4),
]
SPACE_RECT = (316, 305, 64, 23, 9)


def launcher_icon(master: Image.Image, size: int, round_mask: bool) -> Image.Image:
    img = master.resize((size, size), Image.LANCZOS)
    if not round_mask:
        return img
    big = size * SUPERSAMPLE
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
    mask = mask.resize((size, size), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def foreground_icon(size: int) -> Image.Image:
    s = size * SUPERSAMPLE
    k = s / 512.0
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    x, y, w, h, r = PANEL_RECT
    draw.rounded_rectangle((x * k, y * k, (x + w) * k, (y + h) * k), radius=r * k, fill=PANEL)

    for kx, ky, kw, kh in KEYS:
        draw.rounded_rectangle(
            (kx * k, ky * k, (kx + kw) * k, (ky + kh) * k), radius=11 * k, fill=KEY
        )

    for cx, cy in DOTS:
        rr = 4 * k
        draw.ellipse((cx * k - rr, cy * k - rr, cx * k + rr, cy * k + rr), fill=LEGEND)

    for mx, my, mw, mh in MARKS:
        draw.rectangle((mx * k, my * k, (mx + mw) * k, (my + mh) * k), fill=LEGEND)

    sx, sy, sw, sh, sr = SPACE_RECT
    draw.rounded_rectangle(
        (sx * k, sy * k, (sx + sw) * k, (sy + sh) * k), radius=sr * k, fill=SPACE
    )

    return img.resize((size, size), Image.LANCZOS)


def main() -> None:
    master = Image.open(ART / "1024x1024.png").convert("RGBA")
    for density, (legacy, fg) in DENSITIES.items():
        mipmap = RES / f"mipmap-{density}"
        mipmap.mkdir(parents=True, exist_ok=True)
        launcher_icon(master, legacy, False).save(mipmap / "ic_launcher.png")
        launcher_icon(master, legacy, True).save(mipmap / "ic_launcher_round.png")

        drawable = RES / f"drawable-{density}"
        drawable.mkdir(parents=True, exist_ok=True)
        foreground_icon(fg).save(drawable / "ic_launcher_foreground.png")
        print(f"{density}: launcher {legacy}px, foreground {fg}px")


if __name__ == "__main__":
    main()
