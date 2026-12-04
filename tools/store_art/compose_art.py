#!/usr/bin/env python3
"""Build the README screenshots, README hero and store graphics from simulator captures.

The art is composited from real captures with the app's bundled fonts and felt texture,
so it always shows the game's actual card backs, felt and type. Requires Pillow.

    python3 tools/store_art/compose_art.py --raw /tmp/captures              # write into the repo
    python3 tools/store_art/compose_art.py --raw /tmp/captures --out /tmp/art  # preview only

--raw must hold full-resolution PNGs named start, game, match, results, settings,
high-scores, shop and heat (see tools/store_art/README.md and capture.sh).
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "sharedUI/src/commonMain/composeResources"
FONT = RES / "font"

README_SHOTS = ["start", "game", "match", "results", "settings", "high-scores", "shop"]
REQUIRED = README_SHOTS + ["heat"]
README_WIDTH = 540


def hexc(h: str, a: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return tuple(int(h[i : i + 2], 16) for i in (0, 2, 4)) + (a,)


# Mirrors sharedUI/.../theme/Color.kt.
IVORY = hexc("F3EEDF")
SAGE = hexc("A9BDB0")
CHAMPAGNE = hexc("F6E09E")
BRASS = hexc("B58A2E")
FELT_CENTER = hexc("14604A")
FELT_EDGE = hexc("06231A")
HEAT_FELT_CENTER = hexc("6B1A1F")
HEAT_FELT_EDGE = hexc("1F0709")
HEAT_CHAMP = hexc("FFE8C2")
HEAT_AMBER = hexc("FFA94D")
HEAT_DEEP = hexc("B8641A")
HEAT_SAGE = hexc("D9B8B0")

TRANSPARENT = (0, 0, 0, 0)


def font(name: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT / name), size)


def felt(w: int, h: int, center, edge) -> Image.Image:
    """Radial felt like the app's table: lit centre, dark edges, a light felt texture."""
    small = Image.new("RGB", (w // 4, h // 4))
    cx, cy = small.width * 0.62, small.height * 0.5
    rmax = (small.width**2 + small.height**2) ** 0.5 * 0.62
    px = small.load()
    for y in range(small.height):
        for x in range(small.width):
            t = min(1.0, (((x - cx) ** 2 + (y - cy) ** 2) ** 0.5) / rmax) ** 1.4
            px[x, y] = tuple(int(center[i] * (1 - t) + edge[i] * t) for i in range(3))
    bg = small.resize((w, h), Image.BICUBIC)
    tex = Image.open(RES / "drawable/texture_felt.png").convert("L")
    tiled = Image.new("L", (w, h))
    for y in range(0, h, tex.height):
        for x in range(0, w, tex.width):
            tiled.paste(tex, (x, y))
    lit = ImageChops.soft_light(bg, Image.merge("RGB", [tiled] * 3))
    return Image.blend(bg, lit.filter(ImageFilter.GaussianBlur(0.8)), 0.16).convert("RGBA")


def gradient_text(canvas, xy, text, fnt, top, bottom, anchor="la"):
    """Text filled with a vertical foil gradient, over a soft drop shadow."""
    mask = Image.new("L", canvas.size, 0)
    ImageDraw.Draw(mask).text(xy, text, font=fnt, fill=255, anchor=anchor)
    box = mask.getbbox()
    shadow = ImageChops.offset(mask.filter(ImageFilter.GaussianBlur(6)).point(lambda v: v * 150 // 255), 0, 5)
    canvas.alpha_composite(Image.composite(Image.new("RGBA", canvas.size, (0, 0, 0, 255)), Image.new("RGBA", canvas.size, TRANSPARENT), shadow))
    grad = Image.new("RGBA", canvas.size)
    gd = ImageDraw.Draw(grad)
    y0, y1 = box[1], box[3]
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        gd.line([(box[0], y), (box[2], y)], fill=tuple(int(top[i] * (1 - t) + bottom[i] * t) for i in range(4)))
    canvas.alpha_composite(Image.composite(grad, Image.new("RGBA", canvas.size, TRANSPARENT), mask))


def text(canvas, xy, s, fnt, fill, anchor="la", tracking=0):
    d = ImageDraw.Draw(canvas)
    if not tracking:
        d.text(xy, s, font=fnt, fill=fill, anchor=anchor)
        return
    widths = [d.textlength(c, font=fnt) for c in s]
    x, y = xy
    if anchor[0] == "m":
        x -= (sum(widths) + tracking * (len(s) - 1)) / 2
    for c, w in zip(s, widths):
        d.text((x, y), c, font=fnt, fill=fill, anchor="l" + anchor[1])
        x += w + tracking


def divider(canvas, cx, y, half, color):
    """Gold rule with a centre diamond, as under the app's titles."""
    d = ImageDraw.Draw(canvas)
    d.line([(cx - half, y), (cx - 14, y)], fill=color, width=2)
    d.line([(cx + 14, y), (cx + half, y)], fill=color, width=2)
    r = 7
    d.polygon([(cx, y - r), (cx + r, y), (cx, y + r), (cx - r, y)], fill=color)


def phone(raw: Path, name: str, height: int, rotate: float = 0.0) -> Image.Image:
    """A capture in a thin dark bezel with rounded corners and a soft shadow."""
    shot = Image.open(raw / f"{name}.png").convert("RGBA")
    w = round(shot.width * height / shot.height)
    shot = shot.resize((w, height), Image.LANCZOS)
    bezel = max(6, height // 70)
    radius = round(w * 0.13)
    fw, fh = w + 2 * bezel, height + 2 * bezel
    frame = Image.new("RGBA", (fw, fh), TRANSPARENT)
    fd = ImageDraw.Draw(frame)
    fd.rounded_rectangle([0, 0, fw - 1, fh - 1], radius + bezel, fill=(12, 12, 12, 255))
    fd.rounded_rectangle([1, 1, fw - 2, fh - 2], radius + bezel - 1, outline=(70, 66, 58, 255), width=2)
    m = Image.new("L", (w, height), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, w - 1, height - 1], radius, fill=255)
    frame.paste(shot, (bezel, bezel), m)
    pad = 60
    out = Image.new("RGBA", (fw + 2 * pad, fh + 2 * pad), TRANSPARENT)
    sm = Image.new("L", out.size, 0)
    ImageDraw.Draw(sm).rounded_rectangle([pad, pad + 18, pad + fw, pad + fh + 18], radius + bezel, fill=170)
    out.paste((0, 0, 0, 255), (0, 0), sm.filter(ImageFilter.GaussianBlur(24)))
    out.alpha_composite(frame, (pad, pad))
    return out.rotate(rotate, resample=Image.BICUBIC, expand=True) if rotate else out


def place(canvas, img, cx, cy):
    canvas.alpha_composite(img, (round(cx - img.width / 2), round(cy - img.height / 2)))


def title_block(canvas, cx, baseline, size, subtitle):
    """'Memory' in ivory and 'Match' in gold foil, as on the start screen."""
    f = font("fraunces_bold.ttf", size)
    d = ImageDraw.Draw(canvas)
    w1 = d.textlength("Memory ", font=f)
    x0 = cx - (w1 + d.textlength("Match", font=f)) / 2
    gradient_text(canvas, (x0, baseline), "Memory", f, IVORY, IVORY, anchor="ls")
    gradient_text(canvas, (x0 + w1, baseline), "Match", f, CHAMPAGNE, BRASS, anchor="ls")
    divider(canvas, cx, baseline + size * 0.42, size * 1.1, BRASS)
    text(canvas, (cx, baseline + size * 0.92), subtitle, font("inter_semibold.ttf", max(18, size // 5)), SAGE, anchor="mm", tracking=max(3, size // 22))


def save(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    rgb = img.convert("RGB")  # Play rejects feature graphics with alpha.
    if path.suffix == ".jpg":
        rgb.save(path, quality=88, optimize=True, progressive=True)
    else:
        rgb.save(path, optimize=True)
    print(f"  {path}  {rgb.width}x{rgb.height}")


def hero(raw: Path, path: Path) -> None:
    c = felt(1600, 900, FELT_CENTER, FELT_EDGE)
    title_block(c, 450, 400, 104, "A CARD ROOM MEMORY GAME")
    text(c, (450, 590), "Match pairs against the clock.", font("inter_medium.ttf", 30), IVORY, anchor="mm")
    text(c, (450, 635), "Chain combos to set the table on fire.", font("inter_medium.ttf", 30), IVORY, anchor="mm")
    place(c, phone(raw, "start", 640, rotate=7), 1040, 470)
    place(c, phone(raw, "heat", 640, rotate=-7), 1400, 470)
    place(c, phone(raw, "match", 720), 1220, 470)
    save(c, path)


def feature_graphic(raw: Path, path: Path) -> None:
    """Google Play feature graphic: exactly 1024x500, no alpha."""
    c = felt(1024, 500, FELT_CENTER, FELT_EDGE)
    title_block(c, 290, 245, 66, "A CARD ROOM MEMORY GAME")
    place(c, phone(raw, "heat", 520, rotate=-6), 900, 330)
    place(c, phone(raw, "match", 560), 700, 345)
    save(c, path)


def heat_promo(raw: Path, path: Path) -> None:
    c = felt(1600, 900, HEAT_FELT_CENTER, HEAT_FELT_EDGE)
    text(c, (470, 285), "MEMORY MATCH", font("inter_semibold.ttf", 30), HEAT_SAGE, anchor="mm", tracking=10)
    gradient_text(c, (470, 450), "Heat Mode", font("fraunces_bold.ttf", 150), HEAT_CHAMP, HEAT_DEEP, anchor="ms")
    divider(c, 470, 505, 170, HEAT_AMBER)
    text(c, (470, 575), "Chain three matches and", font("inter_medium.ttf", 34), IVORY, anchor="mm")
    text(c, (470, 622), "the felt catches fire.", font("inter_medium.ttf", 34), IVORY, anchor="mm")
    place(c, phone(raw, "results", 680, rotate=-7), 1380, 470)
    place(c, phone(raw, "heat", 720, rotate=4), 1100, 460)
    save(c, path)


def readme_shots(raw: Path, out: Path) -> None:
    for name in README_SHOTS:
        img = Image.open(raw / f"{name}.png")
        h = round(img.height * README_WIDTH / img.width)
        save(img.resize((README_WIDTH, h), Image.LANCZOS), out / f"{name}.png")


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--raw", type=Path, required=True, help="folder of full-resolution captures")
    ap.add_argument("--out", type=Path, help="write everything here instead of screenshots/ and store/")
    ap.add_argument("--only", choices=["readme", "art"], help="just the README screenshots, or just the hero and store art")
    args = ap.parse_args()

    missing = [n for n in REQUIRED if not (args.raw / f"{n}.png").exists()]
    if missing:
        print(f"missing captures in {args.raw}: {', '.join(missing)}", file=sys.stderr)
        return 1

    shots = args.out or ROOT / "screenshots"
    store = args.out or ROOT / "store"
    if args.only != "art":
        readme_shots(args.raw, shots)
    if args.only != "readme":
        hero(args.raw, shots / "hero.jpg")
        feature_graphic(args.raw, store / "play_feature_graphic.png")
        heat_promo(args.raw, store / "promo_heat_mode.jpg")
    return 0


if __name__ == "__main__":
    sys.exit(main())
