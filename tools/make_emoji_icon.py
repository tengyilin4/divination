"""生成 🔮 占卜图标（透明底 emoji 前景 + 紫色背景预览）。

用法：python tools/make_emoji_icon.py
"""
import os

from PIL import Image, ImageDraw, ImageFont

PROJECTS = [
    r"D:/桌面/占卜/android-native/app/src/main/res",
    r"D:/桌面/占卜/android/app/src/main/res",
]

SIZES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

FONT_PATH = "C:/Windows/Fonts/seguiemj.ttf"
EMOJI = "\U0001F52E"  # 🔮
RATIO = 0.62


def main():
    for proj in PROJECTS:
        for dpi, size in SIZES.items():
            img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            draw = ImageDraw.Draw(img)
            font = ImageFont.truetype(FONT_PATH, int(size * RATIO))
            bbox = draw.textbbox((0, 0), EMOJI, font=font)
            w, h = bbox[2] - bbox[0], bbox[3] - bbox[1]
            x = (size - w) / 2 - bbox[0]
            y = (size - h) / 2 - bbox[1]
            draw.text((x, y), EMOJI, font=font, embedded_color=True)
            out = os.path.join(proj, "mipmap-" + dpi, "ic_launcher_foreground.png")
            img.save(out)
            print("生成", out)

    # 紫底圆形预览
    bg = Image.new("RGBA", (432, 432), (76, 29, 149, 255))
    fg = Image.open(os.path.join(PROJECTS[1], "mipmap-xxxhdpi", "ic_launcher_foreground.png"))
    bg.alpha_composite(fg)
    bg.save(r"D:/桌面/占卜/dist/icon-emoji-preview.png")
    print("预览：dist/icon-emoji-preview.png")


if __name__ == "__main__":
    main()
