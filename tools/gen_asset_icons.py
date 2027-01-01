#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""通用资产图标生成器（34 个物件图标，订阅与资产通用）。

图标源：GitHub 开源库 Templarian/MaterialDesign (Material Design Icons, Apache 2.0)
    https://github.com/Templarian/MaterialDesign/tree/master/svg
SVG 原件缓存在 tools/mdi_icons/，离线可复现；渲染链路与 tools/gen_brand_icons.py
完全同源（顶亮底暗对角渐变 + 亮度自适应黑/白实心 logo + bbox 自适应缩放 target=146），
与现有 303 个品牌预设图标的设计语言严格一致。
"""
import io
import os
import re
import urllib.request

from resvg_py import svg_to_bytes
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
SRC = os.path.join(ROOT, "tools", "mdi_icons")
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0 Safari/537.36"

# (mdi图标名, 中文名, 底色 hex, 兜底 material 图标)
ITEMS = [
    ("home",              "房子",     "#E07A3F", "Home"),
    ("laptop",            "电脑",     "#4F46E5", "Laptop"),
    ("tablet",            "平板",     "#0E9BD1", "TabletAndroid"),
    ("cellphone",         "手机",     "#10B981", "Smartphone"),
    ("car",               "汽车",     "#DC2626", "DirectionsCar"),
    ("gold",              "黄金",     "#F59E0B", "MonetizationOn"),
    ("watch",             "手表",     "#7C3AED", "Watch"),
    ("camera",            "相机",     "#334155", "PhotoCamera"),
    ("sofa",              "沙发",     "#B45309", "Weekend"),
    ("television",        "电视",     "#2563EB", "Tv"),
    ("washing-machine",   "洗衣机",   "#0891B2", "LocalLaundryService"),
    ("air-conditioner",   "空调",     "#0284C7", "AcUnit"),
    ("bed",               "床",       "#9333EA", "Bed"),
    ("bicycle",           "自行车",   "#16A34A", "PedalBike"),
    ("diamond",           "钻石",     "#06B6D4", "Diamond"),
    ("ring",              "戒指",     "#DB2777", "Diamond"),
    ("wallet",            "钱包",     "#059669", "AccountBalanceWallet"),
    ("gamepad-variant",   "游戏机",   "#7C3AED", "SportsEsports"),
    ("headphones",        "耳机",     "#4F46E5", "Headphones"),
    ("guitar-electric",   "吉他",     "#EA580C", "MusicNote"),
    ("book-open-variant", "书籍",     "#2563EB", "MenuBook"),
    ("chart-line",        "投资理财", "#16A34A", "ShowChart"),
    ("cash",              "现金",     "#15803D", "Payments"),
    ("desktop-tower",     "主机",     "#475569", "Computer"),
    ("speaker",           "音箱",     "#6D28D9", "Speaker"),
    ("drone",             "无人机",   "#0F766E", "Flight"),
    ("piano",             "钢琴",     "#1E293B", "MusicNote"),
    ("bag-personal",      "箱包",     "#BE185D", "ShoppingBag"),
    ("lamp",              "灯具",     "#D97706", "Lightbulb"),
    ("desk-lamp",         "台灯",     "#CA8A04", "Lightbulb"),
    ("microphone",        "麦克风",   "#DC2626", "Mic"),
    ("keyboard",          "键盘",     "#475569", "Keyboard"),
    ("server",            "服务器",   "#1D4ED8", "Dns"),
    ("router-wireless",   "路由器",   "#0369A1", "Router"),
]


def fetch_svg(name):
    """本地缓存优先，缺失时从 GitHub 拉取并缓存"""
    local = os.path.join(SRC, name + ".svg")
    if os.path.exists(local):
        return open(local, encoding="utf-8").read()
    url = f"https://raw.githubusercontent.com/Templarian/MaterialDesign/master/svg/{name}.svg"
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=25) as r:
        data = r.read().decode("utf-8")
    os.makedirs(SRC, exist_ok=True)
    open(local, "w", encoding="utf-8").write(data)
    return data


def hex_to_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(rgb, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in rgb)


def luminance(rgb):
    def ch(c):
        c = c / 255.0
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * ch(rgb[0]) + 0.7152 * ch(rgb[1]) + 0.0722 * ch(rgb[2])


def logo_bbox(inner):
    probe = f'<svg xmlns="http://www.w3.org/2000/svg" width="240" height="240" viewBox="0 0 24 24"><g fill="#fff">{inner}</g></svg>'
    return Image.open(io.BytesIO(svg_to_bytes(probe))).convert("RGBA").getbbox()


def build_svg(name, brand_hex):
    r, g, b = hex_to_rgb(brand_hex)
    fill = "#111111" if luminance((r, g, b)) > 0.45 else "#FFFFFF"
    svg = fetch_svg(name)
    inner = re.sub(r"<svg[^>]*>", "", svg)
    inner = re.sub(r"</svg>", "", inner)
    inner = re.sub(r"<title>.*?</title>", "", inner, flags=re.S)
    if "<path" not in inner:
        raise RuntimeError("no path")

    c1 = "#%02X%02X%02X" % shade((r, g, b), 1.10)
    c2 = "#%02X%02X%02X" % shade((r, g, b), 0.88)
    bb = logo_bbox(inner)
    bw, bh = bb[2] - bb[0], bb[3] - bb[1]
    ratio = 146.0 / max(bw, bh)
    scale = 10.0 * ratio
    tx, ty = 128.0 - (bb[0] + bb[2]) / 2 * ratio, 128.0 - (bb[1] + bb[3]) / 2 * ratio
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="0 0 256 256">
<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/>
</linearGradient></defs>
<rect width="256" height="256" fill="url(#bg)"/>
<g transform="translate({tx:.2f},{ty:.2f}) scale({scale:.4f})" fill="{fill}">{inner}</g>
</svg>"""


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, label, color, material in ITEMS:
        key = "asset_" + name.replace("-", "_")
        im = Image.open(io.BytesIO(svg_to_bytes(build_svg(name, color)))).convert("RGBA")
        if im.size != (256, 256):
            im = im.resize((256, 256), Image.LANCZOS)
        im.save(os.path.join(OUT, f"preset_{key}.png"), "PNG", optimize=True)
        print(f"{key}|{label}|OTHER|{color.lstrip('#')}|0|CNY|1|MONTH|ALIPAY|||asset|{material}")


if __name__ == "__main__":
    main()
