#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Regenera os ícones do app a partir do logo oficial do ModuBoard.

Fonte: `finalizados/Logos/07-ModuBoard/moduboard-1024.png` (squircle com gradiente
violeta-magenta, cartão branco do teclado e glifo).

- mipmap-*/ic_launcher(.png|_round.png): ícone legado (API < 26) com o squircle completo.
- drawable-*/ic_launcher_foreground.png: camada frontal do ícone adaptativo (cartão branco
  centralizado, ~66% do canvas 108dp, dentro da zona segura).
- drawable-nodpi/ic_moduboard_icon.png: logo usado no cabeçalho e no "Sobre".

Uso: python3 tools/make_icons.py [pasta-do-logo]
"""

from __future__ import annotations

import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOGO_DIR = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
    os.path.dirname(ROOT), "finalizados", "Logos", "07-ModuBoard"
)
SOURCE = os.path.join(LOGO_DIR, "moduboard-1024.png")
RES = os.path.join(ROOT, "app", "src", "main", "res")

DENSITIES = {
    "mdpi": 1.0,
    "hdpi": 1.5,
    "xhdpi": 2.0,
    "xxhdpi": 3.0,
    "xxxhdpi": 4.0,
}

# Fração do canvas adaptativo (108dp) ocupada pelo cartão branco do teclado.
CARD_RATIO = 0.66


def card_bbox(image: Image.Image) -> tuple[int, int, int, int]:
    """Caixa do cartão branco (ignora o gradiente do squircle e as bordas)."""
    alpha = image.getchannel("A")
    rgb = image.convert("RGB")
    w, h = image.size
    left, top, right, bottom = w, h, 0, 0
    px = rgb.load()
    ap = alpha.load()
    step = 2
    for y in range(0, h, step):
        for x in range(0, w, step):
            if ap[x, y] < 200:
                continue
            r, g, b = px[x, y]
            if r > 232 and g > 232 and b > 236:
                left = min(left, x)
                right = max(right, x)
                top = min(top, y)
                bottom = max(bottom, y)
    if left >= right or top >= bottom:
        margin = int(w * 0.2)
        return margin, margin, w - margin, h - margin
    return left, top, right + 1, bottom + 1


def write(path: str, image: Image.Image) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)
    print(f"{os.path.relpath(path, ROOT)} {image.width}x{image.height}")


def main() -> None:
    logo = Image.open(SOURCE).convert("RGBA")

    # Ícone legado completo (squircle oficial).
    for density, scale in DENSITIES.items():
        side = int(48 * scale)
        scaled = logo.resize((side, side), Image.LANCZOS)
        write(os.path.join(RES, f"mipmap-{density}", "ic_launcher.png"), scaled)
        round_icon = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        mask = Image.new("L", (side * 4, side * 4), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, side * 4 - 1, side * 4 - 1), fill=255)
        mask = mask.resize((side, side), Image.LANCZOS)
        round_icon.paste(scaled, (0, 0), mask)
        write(os.path.join(RES, f"mipmap-{density}", "ic_launcher_round.png"), round_icon)

    # Camada frontal do ícone adaptativo: cartão branco + teclas, sem o gradiente.
    left, top, right, bottom = card_bbox(logo)
    card = logo.crop((left, top, right, bottom))
    for density, scale in DENSITIES.items():
        canvas = int(108 * scale)
        target_w = int(canvas * CARD_RATIO)
        target_h = int(card.height * target_w / card.width)
        layer = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        resized = card.resize((target_w, target_h), Image.LANCZOS)
        left_px = (canvas - target_w) // 2
        top_px = (canvas - target_h) // 2

        # sombra suave do cartão, como no ícone oficial
        radius = int(target_w * 0.115)
        shadow = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).rounded_rectangle(
            (
                left_px,
                top_px + int(target_h * 0.05),
                left_px + target_w,
                top_px + target_h + int(target_h * 0.05),
            ),
            radius=radius,
            fill=(52, 26, 110, 96),
        )
        shadow = shadow.filter(ImageFilter.GaussianBlur(max(1, int(target_w * 0.03))))
        layer.alpha_composite(shadow)
        layer.alpha_composite(resized, (left_px, top_px))
        write(os.path.join(RES, f"drawable-{density}", "ic_launcher_foreground.png"), layer)

    # Logo do cabeçalho / tela Sobre.
    write(
        os.path.join(RES, "drawable-nodpi", "ic_moduboard_icon.png"),
        logo.resize((256, 256), Image.LANCZOS),
    )


if __name__ == "__main__":
    main()
