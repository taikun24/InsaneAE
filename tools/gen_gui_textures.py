#!/usr/bin/env python3
"""画面のボタンに載せるアイコンを生成する。

    pip install pillow
    python tools/gen_gui_textures.py [--preview DIR]

出力 (両版共通なので src/main/resources に置く):

    src/main/resources/assets/insaneae/textures/gui/compact_patterns.png

AE2 のアイコン (assets/ae2/textures/guis/states.png) に合わせて、白い図形の 1 画素下に影を付ける。
色も states.png から拾った値。--preview を付けると、ボタンの背景色に載せて 8 倍に拡大した確認用の絵も出す。
"""

from __future__ import annotations

import argparse
import os

from PIL import Image

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(REPO, "src", "main", "resources", "assets", "insaneae", "textures", "gui")

WHITE = (242, 242, 242, 255)
SHADOW = (77, 77, 103, 255)
# 確認用の下敷き。AE2 のツールバーのボタンの地の色
PREVIEW_BACKGROUND = (139, 139, 139, 255)

# パターン枠の隙間を詰めるボタン。上段は「埋まった枠・空き枠・埋まった枠」、
# 下段は右の枠を空き枠へ移す矢印
COMPACT_PATTERNS = """
................
................
.####.####.####.
.####.#..#.####.
.####.#..#.####.
.####.####.####.
................
................
.......#........
......##........
.....#########..
.....#########..
......##........
.......#........
................
................
"""

ICONS = {
    "compact_patterns": COMPACT_PATTERNS,
}


def draw(grid: str) -> Image.Image:
    rows = [row for row in grid.strip("\n").split("\n")]
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError("アイコンは 16x16 で書く")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell == "#":
                image.putpixel((x, y), WHITE)
    for y in range(15, 0, -1):
        for x in range(16):
            if rows[y][x] != "#" and rows[y - 1][x] == "#":
                image.putpixel((x, y), SHADOW)
    return image


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", help="確認用の拡大画像を書き出すフォルダ")
    args = parser.parse_args()

    os.makedirs(OUT_DIR, exist_ok=True)
    for name, grid in ICONS.items():
        image = draw(grid)
        out = os.path.join(OUT_DIR, name + ".png")
        image.save(out)
        print(out)
        if args.preview:
            os.makedirs(args.preview, exist_ok=True)
            preview = Image.new("RGBA", image.size, PREVIEW_BACKGROUND)
            preview.alpha_composite(image)
            preview.resize((128, 128), Image.NEAREST).save(os.path.join(args.preview, name + "_x8.png"))


if __name__ == "__main__":
    main()
