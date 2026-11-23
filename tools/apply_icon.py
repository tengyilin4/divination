"""把设计稿图片设为 App 图标（各密度传统图标），并移除自适应图标配置。

用法：python tools/apply_icon.py
"""
import os

from PIL import Image

SRC = r"D:/桌面/占卜/截图/App_icon_design_for_a_divinati_2026-11-23T03-53-55.png"

PROJECTS = [
    r"D:/桌面/占卜/android-native/app/src/main/res",
    r"D:/桌面/占卜/android/app/src/main/res",
]
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def main():
    img = Image.open(SRC).convert("RGBA")
    print("设计稿尺寸：", img.size)
    for proj in PROJECTS:
        for dpi, size in SIZES.items():
            out_dir = os.path.join(proj, "mipmap-" + dpi)
            os.makedirs(out_dir, exist_ok=True)
            resized = img.resize((size, size), Image.LANCZOS)
            resized.save(os.path.join(out_dir, "ic_launcher.png"))
            resized.save(os.path.join(out_dir, "ic_launcher_round.png"))
        # 移除自适应图标，避免只用前景+背景
        anydpi = os.path.join(proj, "mipmap-anydpi-v26")
        for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
            path = os.path.join(anydpi, name)
            if os.path.exists(path):
                os.remove(path)
                print("已移除", path)
    print("图标应用完成")


if __name__ == "__main__":
    main()
