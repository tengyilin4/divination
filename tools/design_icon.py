"""设计观象图标：矢量 🔮 + 金色星光 + 深紫渐变背景。

用法：python tools/design_icon.py
"""
import os

from PIL import Image, ImageDraw
from playwright.sync_api import sync_playwright

SVG = r"C:/Users/Administrator/AppData/Local/Temp/crystal.svg"
PNG_512 = r"C:/Users/Administrator/AppData/Local/Temp/crystal_512.png"

PROJECTS = [
    r"D:/桌面/占卜/android-native/app/src/main/res",
    r"D:/桌面/占卜/android/app/src/main/res",
]
SIZES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
RATIO = 0.58  # 水晶球占画布比例


def render_svg():
    with open(SVG, encoding="utf-8") as f:
        svg_text = f.read()
    svg_text = svg_text.replace("<svg ", '<svg width="512" height="512" ', 1)
    html = (
        '<html><head><meta charset="utf-8"><style>'
        'html,body{margin:0;padding:0;background:transparent}'
        '</style></head><body>' + svg_text + '</body></html>'
    )
    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(viewport={"width": 512, "height": 512})
        page.set_content(html)
        page.screenshot(path=PNG_512, omit_background=True)
        browser.close()
    print("SVG 渲染完成")


def draw_star(img, cx, cy, r, color=(255, 214, 90, 255)):
    """画一颗四角星。"""
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    k = 0.3
    pts = [
        (cx, cy - r), (cx + r * k, cy - r * k), (cx + r, cy), (cx + r * k, cy + r * k),
        (cx, cy + r), (cx - r * k, cy + r * k), (cx - r, cy), (cx - r * k, cy - r * k),
    ]
    d.polygon(pts, fill=color)
    img.alpha_composite(overlay)


def gradient_bg(size, top, bottom):
    """垂直线性渐变背景。"""
    img = Image.new("RGBA", (size, size))
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
        d.line([(0, y), (size, y)], fill=c)
    return img


def make_icons():
    src = Image.open(PNG_512).convert("RGBA")
    for proj in PROJECTS:
        for dpi, size in SIZES.items():
            canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            target = int(size * RATIO)
            scaled = src.resize((target, target), Image.LANCZOS)
            canvas.paste(scaled, ((size - target) // 2, (size - target) // 2), scaled)

            s = size
            draw_star(canvas, s * 0.22, s * 0.24, s * 0.085)
            draw_star(canvas, s * 0.80, s * 0.20, s * 0.055)
            draw_star(canvas, s * 0.82, s * 0.74, s * 0.07)

            out = os.path.join(proj, "mipmap-" + dpi, "ic_launcher_foreground.png")
            canvas.save(out)
    print("各密度前景已生成")


def preview():
    size = 512
    bg = gradient_bg(size, (109, 40, 217), (30, 27, 75))
    fg = Image.open(os.path.join(PROJECTS[1], "mipmap-xxxhdpi", "ic_launcher_foreground.png"))
    fg = fg.resize((int(size * RATIO) * 2, int(size * RATIO) * 2), Image.LANCZOS) \
        if False else fg.resize((size, size), Image.LANCZOS)
    bg.alpha_composite(fg)
    out = r"D:/桌面/占卜/dist/icon-design-preview.png"
    bg.save(out)
    print("预览：", out)


if __name__ == "__main__":
    render_svg()
    make_icons()
    preview()
