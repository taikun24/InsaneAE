#!/usr/bin/env python3
"""超次元加速カードのアイテムテクスチャを生成する。

    python tools/gen_card_textures.py            (INSANEAE_MC=1.20.1 で 1.20.1 版)

下敷きは AE2 の加速カード (tools/textures/<版>/card_speed.png)。版で AE2 の絵柄が違うので版ごとに置く。
InsaneAE の階層付きの加速カードは本体の色だけを変えた絵なので、最上段のこのカードは
本体を虹にする (超次元プロセッサや 8E セルと同じ「最上段 = 虹」)。
本体の灰色と、赤い LED を虹にし、矢印 (暗い画素) と端子 (水色) はそのまま残す。
"""

from __future__ import annotations

import colorsys
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_crafting_textures import load_template, resolve_template_dirs, resource_root  # noqa: E402
from gen_processor_textures import rainbow_hue  # noqa: E402

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(resource_root(REPO), "assets/insaneae/textures/item")
TEMPLATE_DIRS = resolve_template_dirs(REPO)

# 本体とみなす画素。彩度が低く、矢印の影 (1.21.1 は明るさ 0.43〜0.52) より明るいもの
BODY_MAX_SAT = 0.2
BODY_MIN_VALUE = 0.55
# 本体に付ける虹の彩度。強すぎると矢印が見えにくくなる
BODY_SAT = 0.5
# LED とみなす色相 (赤) の幅
LED_HUE_WINDOW = 0.06
LED_MIN_SAT = 0.5


def rainbow_card(template: Image.Image) -> Image.Image:
    out = template.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s <= BODY_MAX_SAT and v >= BODY_MIN_VALUE:
                nh, ns = rainbow_hue(x, y), BODY_SAT
            elif s >= LED_MIN_SAT and min(h, 1 - h) <= LED_HUE_WINDOW:
                nh, ns = rainbow_hue(x, y), s
            else:
                continue
            nr, ng, nb = colorsys.hsv_to_rgb(nh, ns, v)
            px[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    return out


def main() -> None:
    template = load_template(TEMPLATE_DIRS, "card_speed.png")
    if template is None:
        sys.exit("tools/textures/<版>/card_speed.png が無い (AE2 の加速カードの絵を置くこと)")
    rainbow_card(template).save(os.path.join(OUT_DIR, "insane_acceleration_card.png"))
    print("card_speed.png -> insane_acceleration_card.png")


if __name__ == "__main__":
    main()
