#!/usr/bin/env python3
"""Gera as imagens da ficha da Play a partir das capturas do screen tour.

Uso:
    python3 tools/store_assets.py CAPTURAS_DIR SAIDA_DIR [--repo .]

CAPTURAS_DIR tem os PNGs do screen tour (claro_05_resultado.png etc.,
1080x2400). Para o "ao vivo", ponha também um print do celular em
CAPTURAS_DIR/ao_vivo_celular.png (o emulador não tem mão na câmera).

Saída:
    capturas/NN_nome.png   1080x1920 (9:16), com frase no topo
    icone-512.png          512x512
    grafico-recursos-1024x500.png

Por que a moldura: 1080x2400 passa do limite da Play (lado maior até 2x o
menor). Precisa de Pillow.
"""
from __future__ import annotations

import argparse
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 1080, 1920
LIGHT_BG = (252, 241, 238)  # #FCF1EE
DARK_BG = (26, 17, 32)  # #1A1120
LIGHT_TEXT = (58, 31, 43)  # #3A1F2B
DARK_TEXT = (252, 241, 238)
ACCENT = (228, 92, 139)  # #E45C8B
ACCENT_DARK = (255, 182, 213)  # #FFB6D5

# (arquivo de entrada, frase, tema). A ordem é a da ficha.
SHOTS = [
    ("claro_05_resultado.png", "A cor certa para\no seu momento", "claro"),
    ("ao_vivo_celular.png", "Veja o esmalte\nna sua mão, ao vivo", "claro"),
    ("claro_03_contexto.png", "Conte a ocasião\ne o seu humor", "claro"),
    ("claro_01_home.png", "Inspiração todo dia\nou uma surpresa", "claro"),
    ("claro_10_historico.png", "Favoritos e histórico\nsó no seu celular", "claro"),
    ("escuro_05_resultado.png", "Também no\ntema escuro", "escuro"),
]

STATUS_BAR = 110  # px do topo da captura 1080x2400 (barra de status)
NAV_BAR = 120  # px da base (barra de navegação do Android)


def font(repo: Path, name: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(repo / "app/src/main/res/font" / name), size)


def rounded(im: Image.Image, radius: int) -> Image.Image:
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *im.size), radius, fill=255)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def frame(shot: Image.Image, caption: str, theme: str, repo: Path) -> Image.Image:
    dark = theme == "escuro"
    bg = DARK_BG if dark else LIGHT_BG
    canvas = Image.new("RGBA", (W, H), bg + (255,))
    draw = ImageDraw.Draw(canvas)

    title = font(repo, "playfair_display.ttf", 78)
    y = 110
    for line in caption.split("\n"):
        tw = draw.textlength(line, font=title)
        draw.text(((W - tw) / 2, y), line, font=title, fill=DARK_TEXT if dark else LIGHT_TEXT)
        y += 96
    bar_w = 90
    draw.rounded_rectangle(
        ((W - bar_w) / 2, y + 18, (W + bar_w) / 2, y + 26), 4,
        fill=ACCENT_DARK if dark else ACCENT,
    )

    sw, sh = shot.size
    if sh / sw > 2.1:  # captura de emulador com barras do sistema
        shot = shot.crop((0, STATUS_BAR, sw, sh - NAV_BAR))
    top = y + 80
    target_h = H - top - 70
    scale = target_h / shot.height
    shot = shot.convert("RGB").resize((round(shot.width * scale), target_h), Image.LANCZOS)
    shot = rounded(shot, 44)

    x = (W - shot.width) // 2
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (x, top + 14, x + shot.width, top + 14 + shot.height), 44,
        fill=(0, 0, 0, 110 if dark else 55),
    )
    canvas = Image.alpha_composite(canvas, shadow.filter(ImageFilter.GaussianBlur(24)))
    canvas.alpha_composite(shot, (x, top))
    return canvas.convert("RGB")


def icon(repo: Path) -> Image.Image:
    src = Image.open(repo / "design/guia/logos/logo-icone.png").convert("RGB")
    s = src.width
    # Recorta o miolo do quadrado arredondado do guia; a Play aplica a máscara dela.
    inset = round(s * 0.235)
    return src.crop((inset, inset, s - inset, s - inset)).resize((512, 512), Image.LANCZOS)


def feature_graphic(repo: Path) -> Image.Image:
    logo = Image.open(repo / "design/guia/logos/logo-horizontal-claro.png").convert("RGB")
    canvas = Image.new("RGB", (1024, 500), logo.getpixel((5, 5)))
    logo.thumbnail((980, 490), Image.LANCZOS)
    canvas.paste(logo, ((1024 - logo.width) // 2, (500 - logo.height) // 2))
    return canvas


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("captures", type=Path)
    ap.add_argument("out", type=Path)
    ap.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[1])
    args = ap.parse_args()

    shots_out = args.out / "capturas"
    shots_out.mkdir(parents=True, exist_ok=True)
    n = 0
    for name, caption, theme in SHOTS:
        src = args.captures / name
        if not src.exists():
            print(f"falta {name}, pulei")
            continue
        n += 1
        dest = shots_out / f"{n:02d}_{Path(name).stem}.png"
        frame(Image.open(src), caption, theme, args.repo).save(dest)
        print(dest)
    icon(args.repo).save(args.out / "icone-512.png")
    feature_graphic(args.repo).save(args.out / "grafico-recursos-1024x500.png")
    print(args.out / "icone-512.png")
    print(args.out / "grafico-recursos-1024x500.png")


if __name__ == "__main__":
    main()
