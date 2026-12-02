#!/usr/bin/env python3
"""Convert a Recraft card-back SVG into Kotlin path data with colour roles.

Usage: python3 scripts/svg2kt.py <svg> <ValName> <r:g:b=ROLE>... > out.kt

Drops full-canvas paths (background and border) and hairline slivers, normalises the motif to
its own bounds, rounds coordinates to whole units and merges consecutive paths of the same role.
Every fill left in the SVG needs a role, an ArtInk name; the script stops on an unmapped colour.
Paste the output into sharedUI/.../ui/game/components/cards/CardBackArtData.kt.

Example (Ember):
    python3 scripts/svg2kt.py heat-compass.svg EmberArt 20:22:25=BASE 250:175:46=AMBER \
        231:184:107=GOLD 245:143:102=CORAL 252:231:190=CREAM 171:123:58=GOLD
"""

import re
import sys

MIN_EXTENT = 15
CHUNK = 88


def main():
    svg, name, *rest = sys.argv[1:]
    roles = dict(a.split("=") for a in rest if "=" in a)
    src = open(svg).read()
    width, height = map(float, re.search(r'viewBox="0 0 (\S+) (\S+)"', src).groups())
    paths = []
    for fill, d in re.findall(r'<path[^>]*fill="([^"]*)"[^>]*d="([^"]*)"', src):
        rgb = fill[4:-1].replace(",", ":")
        nums = list(map(float, re.findall(r"-?\d+\.?\d*", d)))
        xs, ys = nums[0::2], nums[1::2]
        w, h = max(xs) - min(xs), max(ys) - min(ys)
        if w > 0.9 * width and h > 0.9 * height:
            continue  # background or border ring: the frame is drawn in code
        if min(w, h) < MIN_EXTENT:
            continue  # tracing sliver
        if rgb not in roles:
            sys.exit(f"no role for {rgb}")
        paths.append((roles[rgb], d, min(xs), min(ys), max(xs), max(ys)))

    min_x = min(p[2] for p in paths)
    min_y = min(p[3] for p in paths)
    max_x = max(p[4] for p in paths)
    max_y = max(p[5] for p in paths)

    def shift(d):
        out, axis = [], 0
        for tok in re.findall(r"[A-Za-z]|-?\d+\.?\d*", d):
            if tok.isalpha():
                out.append(tok)
                axis = 0
            else:
                out.append(str(round(float(tok) - (min_x if axis == 0 else min_y))))
                axis ^= 1
        return re.sub(r" ?([A-Za-z]) ?", r"\1", " ".join(out))

    layers = []
    for role, d, *_ in paths:
        if layers and layers[-1][0] == role:
            layers[-1][1].append(shift(d))
        else:
            layers.append((role, [shift(d)]))

    print(f"internal val {name} =")
    print("    CardBackArt(")
    print(f"        width = {round(max_x - min_x)}f,")
    print(f"        height = {round(max_y - min_y)}f,")
    print("        layers =")
    print("            listOf(")
    for role, ds in layers:
        data = "".join(ds)
        chunks = [data[i : i + CHUNK] for i in range(0, len(data), CHUNK)]
        print(f"                ArtLayer(")
        print(f"                    ArtInk.{role},")
        for i, c in enumerate(chunks):
            sep = " +" if i < len(chunks) - 1 else ","
            print(f'                    "{c}"{sep}')
        print("                ),")
    print("            ),")
    print("    )")


main()
