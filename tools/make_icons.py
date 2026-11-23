"""从 ic_launcher.png 提取「观」字，生成自适应图标前景（透明底白字）。

用法：python tools/make_icons.py
"""
import os
from PIL import Image

# 源图：192x192，紫底白「观」字（两个工程这份图完全一致）
SRC = r"D:/桌面/占卜/android-native/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png"

# 需要生成图标的工程
PROJECTS = [
    r"D:/桌面/占卜/android-native/app/src/main/res",
    r"D:/桌面/占卜/android/app/src/main/res",
]

# 自适应图标前景画布 = 108dp × 密度
DENSITIES = {
    "mdpi": 1,
    "hdpi": 1.5,
    "xhdpi": 2,
    "xxhdpi": 3,
    "xxxhdpi": 4,
}

LOGO_RATIO = 0.6  # 字形占画布比例，落在圆形安全区内


def extract_logo(path):
    """白字 min(R,G,B) 高、紫底 min 低，按 min 通道分离字形。"""
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    src = img.load()
    out = Image.new("RGBA", (w, h), (255, 255, 255, 0))
    dst = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, _ = src[x, y]
            m = min(r, g, b)
            # 阈值以下视为背景，以上渐变为白色字形
            alpha = max(0, min(255, int((m - 140) * 255 / 115)))
            if alpha:
                dst[x, y] = (255, 255, 255, alpha)
    bbox = out.getbbox()
    if bbox:
        out = out.crop(bbox)
    return out


def main():
    logo = extract_logo(SRC)
    print(f"提取字形尺寸：{logo.size}")

    for proj in PROJECTS:
        for dpi, mult in DENSITIES.items():
            canvas = int(108 * mult)
            logo_size = int(canvas * LOGO_RATIO)
            lw, lh = logo.size
            scale = min(logo_size / lw, logo_size / lh)
            nw, nh = max(1, int(lw * scale)), max(1, int(lh * scale))
            scaled = logo.resize((nw, nh), Image.LANCZOS)

            bg = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
            bg.paste(scaled, ((canvas - nw) // 2, (canvas - nh) // 2), scaled)

            out_dir = os.path.join(proj, "mipmap-" + dpi)
            os.makedirs(out_dir, exist_ok=True)
            out_path = os.path.join(out_dir, "ic_launcher_foreground.png")
            bg.save(out_path)
            print(f"生成 {dpi:7s} {canvas:3d}x{canvas:<3d} -> {out_path}")


if __name__ == "__main__":
    main()
