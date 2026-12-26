#!/usr/bin/env python3
"""从 Android launcher 图标生成桌面打包图标（icon.ico / icon.png）。

源图：app/src/main/res/mipmap-xxhdpi/ic_start.png（与 ic_launcher 同一黑羽
剪影，512px 带透明通道）。合成方式：白底圆角方块（模拟 Android launcher
遮罩呈现）+ 羽毛占宽约 66%（与 ic_launcher 比例一致）。
改了 launcher 图标后在仓库根目录重跑：python3 desktopApp/icons/generate_icons.py
需要 Pillow。
"""
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main/res/mipmap-xxhdpi/ic_start.png"
ICONS = ROOT / "desktopApp/icons"


def build(size: int = 512) -> Image.Image:
    src = Image.open(SRC).convert("RGBA")
    feather = src.crop(src.getchannel("A").getbbox())
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        [0, 0, size - 1, size - 1], radius=int(size * 0.19), fill=255
    )
    canvas.paste(Image.new("RGBA", (size, size), (255, 255, 255, 255)), (0, 0), mask)
    target_w = int(size * 0.66)
    target_h = round(feather.height * target_w / feather.width)
    feather = feather.resize((target_w, target_h), Image.LANCZOS)
    canvas.alpha_composite(feather, ((size - target_w) // 2, (size - target_h) // 2))
    return canvas


def main() -> None:
    icon = build()
    ICONS.mkdir(parents=True, exist_ok=True)
    icon.save(ICONS / "icon.png")
    icon.save(
        ICONS / "icon.ico",
        format="ICO",
        sizes=[(s, s) for s in (16, 24, 32, 48, 64, 128, 256)],
    )
    print("wrote", ICONS / "icon.ico", ICONS / "icon.png")


if __name__ == "__main__":
    main()
