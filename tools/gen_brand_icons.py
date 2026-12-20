#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
品牌图标生成器（2026-12-21 图标大更新）
================================================================
从 Simple Icons（开源 CC0 品牌 SVG）拉白色 logo，渲染成 256x256
「品牌色渐变底 + 白色 logo」，风格与现有预设图标一致，放进
app/src/main/res/drawable-nodpi/preset_<key>.png

依赖：resvg-py（纯 Rust，无系统库）、Pillow
    python -m pip install resvg-py pillow

品牌色取 Simple Icons 官方 hex（_data/simple-icons.json）。
"""
import os
import re
import sys
import urllib.request

from resvg_py import svg_to_bytes
from PIL import Image
import io

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0 Safari/537.36"

# key|显示名|slug|品牌色hex|兜底material图标
# 手机厂商 + 数码生态品牌 —— 现有 264 预设里只有云服务图标，缺品牌本身
BRANDS = [
    # ── 手机厂商（颜色均取品牌官方主色，来源 brandcolor.dev / 品牌官网）──────
    ("huawei",    "华为",       "huawei",     "#C6362C", "PhoneAndroid"),  # 华为红
    ("samsung",   "三星",       "samsung",    "#1428A0", "PhoneAndroid"),  # 三星蓝
    ("xiaomi",    "小米",       "xiaomi",     "#FF6900", "PhoneAndroid"),  # 小米橙
    ("oppo",      "OPPO",       "oppo",       "#1BA784", "PhoneAndroid"),  # OPPO 绿
    ("vivo",      "vivo",       "vivo",       "#415FFF", "PhoneAndroid"),  # vivo 蓝
    ("honor",     "荣耀",       "honor",      "#0068B7", "PhoneAndroid"),  # 荣耀蓝
    ("oneplus",   "一加",       "oneplus",    "#EB0029", "PhoneAndroid"),  # 一加红
    ("motorola",  "摩托罗拉",   "motorola",   "#5C92FA", "PhoneAndroid"),  # 摩托蓝
    ("nokia",     "诺基亚",     "nokia",      "#005AFF", "PhoneAndroid"),  # 诺基亚蓝
    ("apple",     "苹果",       "apple",      "#1D1D1F", "PhoneAndroid"),  # 苹果深灰
    ("sony",      "索尼",       "sony",       "#000000", "PhoneAndroid"),  # 索尼黑
    ("lg",        "LG",         "lg",         "#A50034", "PhoneAndroid"),  # LG 红
    ("htc",       "HTC",        "htc",        "#0066B3", "PhoneAndroid"),  # HTC 蓝
    ("asus",      "华硕",       "asus",       "#00539B", "PhoneAndroid"),  # 华硕蓝
    ("lenovo",    "联想",       "lenovo",     "#E2231A", "PhoneAndroid"),  # 联想红
    ("meizu",     "魅族",       "meizu",      "#FF4132", "PhoneAndroid"),  # 魅族红
    ("blackberry","黑莓",       "blackberry", "#1475DC", "PhoneAndroid"),  # 黑莓蓝
    ("sharp",     "夏普",       "sharp",      "#99CC00", "PhoneAndroid"),  # 夏普绿
    ("panasonic", "松下",       "panasonic",  "#0041C0", "PhoneAndroid"),  # 松下蓝
    ("googlepixel","Google Pixel","google",  "#4285F4", "PhoneAndroid"),  # Google 蓝
    ("fairphone", "Fairphone",  "fairphone",  "#4495D1", "PhoneAndroid"),  # Fairphone 蓝
    # ── 数码生态 / 硬件品牌 ───────────────────────────────────
    ("dji",       "大疆 DJI",   "dji",        "#0971CE", "PhoneAndroid"),  # ★大疆科技蓝
    ("nikon",     "尼康",       "nikon",      "#FFE100", "PhoneAndroid"),  # 尼康黄
    ("nvidia",    "NVIDIA",     "nvidia",     "#76B900", "PhoneAndroid"),  # NVIDIA 绿
    ("intel",     "英特尔",     "intel",      "#0068B5", "PhoneAndroid"),  # 英特尔蓝
    ("amd",       "AMD",        "amd",        "#ED1C24", "PhoneAndroid"),  # AMD 红
    ("sonyplaystation","PlayStation","playstation","#00439C","SportsEsports"),  # PS 蓝
    # ── 补充运营商（现有 53 个里缺的）─────────────────────────
    ("orange",    "Orange",     "orange",     "#FF7900", "PhoneAndroid"),  # Orange 橙
    ("movistar",  "Movistar",   "movistar",   "#019DF4", "PhoneAndroid"),  # Movistar 蓝
    ("telefonica","Telefónica", "telefonica", "#019DF4", "PhoneAndroid"),  # Telefónica 蓝
    # ── 常用应用（2026-12-21 补充，官方色）──────────────────────
    ("wechat",    "微信",       "wechat",     "#07C160", "Chat"),          # 微信绿
    ("alipay",    "支付宝",     "alipay",     "#1677FF", "PhoneAndroid"),  # 支付宝蓝
    ("taobao",    "淘宝",       "taobao",     "#FF5000", "ShoppingCart"),  # 淘宝橙
    ("zhihu",     "知乎",       "zhihu",      "#0066FF", "PhoneAndroid"),# 知乎蓝
    ("tiktok",    "抖音",       "tiktok",     "#FE2C55", "PhoneAndroid"),    # 抖音红
    ("kuaishou",  "快手",       "kuaishou",   "#FF6600", "PhoneAndroid"),    # 快手橙
    ("xiaohongshu","小红书",    "xiaohongshu","#FF2442", "PhotoCamera"),  # 小红书红
    ("baidu",     "百度",       "baidu",      "#2932E1", "PhoneAndroid"),        # 百度蓝
    ("aliexpress","速卖通",     "aliexpress", "#E43225", "ShoppingCart"),  # 速卖通红
]


def fetch_svg(slug, color="white"):
    url = f"https://cdn.simpleicons.org/{slug}/{color}"
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=25) as r:
        return r.read().decode("utf-8")


def hex_to_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))


def shade(rgb, factor):
    """factor<1 变暗，>1 变亮（朝白）"""
    return tuple(max(0, min(255, int(c * factor))) for c in rgb)


def luminance(rgb):
    """相对亮度 0~1，用来决定 logo 用白色还是深色（浅色底上白 logo 看不清）"""
    def ch(c):
        c = c / 255.0
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * ch(rgb[0]) + 0.7152 * ch(rgb[1]) + 0.0722 * ch(rgb[2])


def logo_bbox(inner):
    """把 logo 渲染到透明大画布，量出真实内容边界（SVG 里文字类 logo 上下留白很多）。"""
    probe = f'<svg xmlns="http://www.w3.org/2000/svg" width="240" height="240" viewBox="0 0 24 24"><g fill="#fff">{inner}</g></svg>'
    im = Image.open(io.BytesIO(svg_to_bytes(probe))).convert("RGBA")
    return im.getbbox()  # (l,t,r,b)，240 画布坐标


def build_svg(slug, brand_hex):
    r, g, b = hex_to_rgb(brand_hex)
    # ★浅色底（尼康黄、夏普绿等）用深色 logo，深色底用白色 logo —— 保证对比度清晰。
    #   CDN 统一取 white 版（path 结构稳定），颜色在外层 g 显式指定，不依赖 CDN 的继承。
    fill = "#111111" if luminance((r, g, b)) > 0.45 else "#FFFFFF"
    svg = fetch_svg(slug, "white")
    # 取 <svg> 内的全部内容（title/path），去掉外层
    inner = re.sub(r"<svg[^>]*>", "", svg)
    inner = re.sub(r"</svg>", "", inner)
    inner = re.sub(r"<title>.*?</title>", "", inner, flags=re.S)
    if "<path" not in inner:
        raise RuntimeError("no path")

    # 顶亮底暗的轻微对角渐变（与现有「华为云/小米云」图标同款质感，接近纯色）
    c1 = "#%02X%02X%02X" % shade((r, g, b), 1.10)
    c2 = "#%02X%02X%02X" % shade((r, g, b), 0.88)

    # ★自适应缩放：量出 logo 真实内容 bbox，等比放大到统一视觉尺寸（内容撑到 256 的 62%）
    #   这样华为花瓣 / 苹果 / 小米 MI 与 SAMSUNG / SONY / NOKIA 文字 logo 观感一致，
    #   不会出现文字 logo 又小又空、图形 logo 偏大的问题 —— 与现有图标库大小观感统一。
    bb = logo_bbox(inner)
    bw, bh = bb[2] - bb[0], bb[3] - bb[1]
    target = 146.0  # 目标：logo 最长边占 256 的 ~57%（与现有图标库留白比例一致）
    ratio = target / max(bw, bh)
    # probe 里已 scale(10)，这里再乘 ratio；并把 bbox 中心对到画布中心
    scale = 10.0 * ratio  # 最终 g scale，作用于 24 viewBox
    # probe 坐标(bb) 在 240 画布下 = 10*原24坐标；最终 256 画布下 logo 坐标 = bb*ratio
    cx = (bb[0] + bb[2]) / 2 * ratio
    cy = (bb[1] + bb[3]) / 2 * ratio
    tx, ty = 128.0 - cx, 128.0 - cy
    # 外层 g 用 translate 到中心、再按原 10x 绘到 240 等效坐标，外层再 scale(256/240)
    # 简化：直接把 24 viewBox 内容按 scale 画，translate 用 256 坐标系
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="0 0 256 256">
<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/>
</linearGradient></defs>
<rect width="256" height="256" fill="url(#bg)"/>
<g transform="translate({tx:.2f},{ty:.2f}) scale({scale:.4f})" fill="{fill}">{inner}</g>
</svg>"""


def main():
    os.makedirs(OUT, exist_ok=True)
    ok, fail = 0, []
    for key, name, slug, color, material in BRANDS:
        try:
            svg = build_svg(slug, color)
            png = svg_to_bytes(svg)
            # 用 PIL 校验尺寸并统一转 RGBA PNG
            im = Image.open(io.BytesIO(png)).convert("RGBA")
            if im.size != (256, 256):
                im = im.resize((256, 256), Image.LANCZOS)
            # 清掉同名旧格式
            for ext in ("png", "jpg", "webp"):
                p = os.path.join(OUT, f"preset_{key}.{ext}")
                if os.path.exists(p):
                    os.remove(p)
            im.save(os.path.join(OUT, f"preset_{key}.png"), "PNG", optimize=True)
            ok += 1
            print(f"OK   {key:<16} {name}")
        except Exception as e:
            fail.append(key)
            print(f"FAIL {key:<16} {type(e).__name__}: {e}")
    print(f"\ndone: ok={ok} fail={len(fail)}" + (" ->" + " ".join(fail) if fail else ""))

    # 输出可直接粘进 presets.psv 的行（分类 DIGITAL，参考价 0，付款支付宝）
    print("\n===== presets.psv 追加行 =====")
    for key, name, slug, color, material in BRANDS:
        if key in fail:
            continue
        c = color.lstrip("#")
        print(f"{key}|{name}|DIGITAL|{c}|0|CNY|1|MONTH|ALIPAY|||{slug}.com|{material}")


if __name__ == "__main__":
    main()
