#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""国内常用品牌/App 图标批量生成器。

图标源（均为开源、可复现）：
  · Iconify 集合 arcticons / thesvg / simple-icons
    https://github.com/IconifyArcticons/arcticons (Apache 2.0)
    https://github.com/thesvg-org/the-svg (CC0 / MIT)
    https://github.com/simple-icons/simple-icons (CC0)
  全量 icons.json 通过 jsDelivr CDN 拉到 build/ 后离线渲染。

渲染链路与 tools/gen_brand_icons.py / gen_asset_icons.py 完全同源：
  256px 顶亮底暗对角渐变 + 亮度自适应黑/白单色图形 + bbox 自适应缩放 target=146，
  与现有品牌预设图标的设计语言严格一致。
"""
import io
import json
import os
import re
import urllib.request

from resvg_py import svg_to_bytes
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
BUILD = os.path.join(ROOT, "build")
CATALOG = os.path.join(ROOT, "app", "src", "main", "java", "com", "xixi", "subscription", "data", "PresetCatalog.kt")
SETS = ("arcticons", "thesvg", "simple-icons", "ep")

# (key, 中文名, iconify集合, 图标名, 官方品牌色, 兜底 material 图标)
CN_BRANDS = [
    # ── 电商 / 本地生活 ──
    ("cn_jd",              "京东",         "arcticons", "jd-com",              "#E1251B", "ShoppingCart"),
    ("cn_pdd",             "拼多多",       "arcticons", "pinduoduo",           "#E02E24", "ShoppingBag"),
    ("cn_eleme",           "饿了么",       "ep",        "eleme",               "#0085FF", "Restaurant"),
    ("cn_didi",            "滴滴出行",     "arcticons", "didi",                "#FF7D41", "LocalTaxi"),
    ("cn_ctrip",           "携程旅行",     "arcticons", "ctrip-travel",        "#2577E3", "Flight"),
    ("cn_hema",            "盒马",         "arcticons", "hema",                "#0089FF", "ShoppingBag"),
    ("cn_freshippo",       "盒马鲜生",     "arcticons", "freshippo",           "#0089FF", "ShoppingCart"),
    ("cn_luckin",          "瑞幸咖啡",     "arcticons", "luckin-coffee",       "#002FA7", "LocalCafe"),
    ("cn_dewu",            "得物",         "arcticons", "dewu",                "#1F1F1F", "ShoppingBag"),
    ("cn_58",              "58同城",       "arcticons", "58wuba",              "#FF5A00", "Apps"),
    ("cn_beike",           "贝壳找房",     "arcticons", "beike",               "#00AE66", "Home"),
    ("cn_boss",            "BOSS直聘",     "arcticons", "boss-zhipin",         "#00BEBD", "Work"),
    ("cn_jd_finance",      "京东金融",     "arcticons", "jd-finance",          "#E1251B", "AccountBalance"),
    ("cn_jd_sports",       "京东运动",     "arcticons", "jd-sports",           "#E1251B", "FitnessCenter"),
    # ── 办公 / 通讯 / 云 ──
    ("cn_wps",             "WPS Office",   "arcticons", "wps-office-lite",     "#D4301D", "Description"),
    ("cn_lark",            "飞书",         "arcticons", "lark",                "#3370FF", "Chat"),
    ("cn_dingtalk",        "钉钉",         "arcticons", "dingtalk",            "#0089FF", "Chat"),
    ("cn_tencent",         "腾讯",         "thesvg",    "tencent",             "#0052D9", "Groups"),
    ("cn_tencentcloud",    "腾讯云",       "thesvg",    "tencentcloud",        "#006EFF", "Cloud"),
    ("cn_alibabacloud",    "阿里云",       "thesvg",    "alibaba-cloud",       "#FF6A00", "Cloud"),
    ("cn_bytedance",       "字节跳动",     "simple-icons", "bytedance",        "#3C8CFF", "Apps"),
    ("cn_netease_mail",    "网易邮箱",     "arcticons", "netease-mail",        "#D43C33", "Mail"),
    # ── 银行 / 金融 ──
    ("cn_cmb",             "招商银行",     "arcticons", "cmb",                 "#C8161D", "AccountBalance"),
    ("cn_cmb_life",        "招行生活",     "arcticons", "cmb-life",            "#E4002B", "CreditCard"),
    ("cn_icbc",            "工商银行",     "arcticons", "icbc",                "#C8161D", "AccountBalance"),
    ("cn_boc",             "中国银行",     "arcticons", "boc",                 "#C8102E", "AccountBalance"),
    # ── 内容 / 社交 / 文娱 ──
    ("cn_weibo",           "微博",         "thesvg",    "sina-weibo",          "#E6162D", "Chat"),
    ("cn_douban",          "豆瓣",         "thesvg",    "douban",              "#2D963D", "Star"),
    ("cn_qq",              "QQ",           "thesvg",    "qq",                  "#12B7F5", "Chat"),
    ("cn_bilibili_comics", "哔哩哔哩漫画", "arcticons", "bilibili-comics",     "#FB7299", "MenuBook"),
    ("cn_weread",          "微信读书",     "thesvg",    "weread",              "#1AAD19", "MenuBook"),
    ("cn_netease_music",   "网易云音乐",   "thesvg",    "netease-cloud-music", "#D43C33", "MusicNote"),
    ("cn_mihoyo",          "米哈游",       "simple-icons", "mihoyo",           "#4EA4DD", "SportsEsports"),
    ("cn_hok",             "王者荣耀",     "arcticons", "honor-of-kings",      "#D4AF37", "SportsEsports"),
    ("cn_keep",            "Keep",         "arcticons", "keep",                "#00B8A9", "FitnessCenter"),
    # ── 国内 AI ──
    ("cn_deepseek",        "DeepSeek",     "simple-icons", "deepseek",        "#4D6BFE", "AutoAwesome"),
    ("cn_qwen",            "通义千问",     "simple-icons", "qwen",             "#6D28D9", "AutoAwesome"),
    ("cn_doubao",          "豆包",         "thesvg",    "doubao",              "#3370FF", "AutoAwesome"),
    ("cn_kimi",            "Kimi",         "simple-icons", "kimi",             "#4A5568", "AutoAwesome"),
    ("cn_minimax",         "MiniMax",      "simple-icons", "minimax",          "#111827", "AutoAwesome"),
    ("cn_zhipu",           "智谱清言",     "thesvg",    "zhipu",               "#4B5AE4", "AutoAwesome"),
    ("cn_yuanbao",         "腾讯元宝",     "thesvg",    "yuanbao",             "#0071FF", "AutoAwesome"),
    # ── 航空 / 硬件 / 家居 / 消费 ──
    ("cn_airchina",        "中国国航",     "simple-icons", "airchina",         "#E30E17", "Flight"),
    ("cn_ceair",           "中国东航",     "simple-icons", "chinaeasternairlines", "#1A2477", "Flight"),
    ("cn_csz",             "中国南航",     "simple-icons", "chinasouthernairlines", "#008BCB", "Flight"),
    ("cn_creality",        "创想三维",     "simple-icons", "creality",         "#2A2A2A", "Build"),
    ("cn_starbucks",       "星巴克",       "simple-icons", "starbucks",        "#006241", "LocalCafe"),
    ("cn_midea",           "美的智家",     "arcticons", "midea-smart-home",    "#005CA9", "Home"),
    ("cn_gree",            "格力+",        "arcticons", "gree-plus",           "#00994D", "AcUnit"),
    ("cn_huawei_wallet",   "华为钱包",     "arcticons", "huawei-wallet",       "#C7000B", "AccountBalanceWallet"),
    ("cn_huawei_appmarket","华为应用市场", "arcticons", "huawei-appmarket",    "#C7000B", "Apps"),
    ("cn_huawei_reader",   "华为阅读",     "arcticons", "huawei-reader",       "#C7000B", "MenuBook"),
    ("cn_honor_store",     "荣耀商城",     "arcticons", "honor-store",         "#0068B7", "ShoppingBag"),
    ("cn_oneplus_store",   "一加商店",     "arcticons", "oneplus-store",       "#EB0029", "ShoppingBag"),
    ("cn_oppo_store",      "OPPO商城",     "arcticons", "oppo-store",          "#1BA784", "ShoppingBag"),
]


def load_set(name):
    p = os.path.join(BUILD, f"iconify_{name}.json")
    if not os.path.exists(p):
        url = f"https://cdn.jsdelivr.net/npm/@iconify-json/{name}@latest/icons.json"
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
        data = urllib.request.urlopen(req, timeout=60).read()
        os.makedirs(BUILD, exist_ok=True)
        open(p, "wb").write(data)
    return json.load(open(p, encoding="utf-8"))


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


def logo_bbox(inner, viewbox):
    probe = f'<svg xmlns="http://www.w3.org/2000/svg" width="480" height="480" viewBox="0 0 {viewbox} {viewbox}"><g fill="#fff">{inner}</g></svg>'
    return Image.open(io.BytesIO(svg_to_bytes(probe))).convert("RGBA").getbbox()


def build_svg(inner, brand_hex, viewbox):
    r, g, b = hex_to_rgb(brand_hex)
    fill = "#111111" if luminance((r, g, b)) > 0.45 else "#FFFFFF"
    inner = inner.replace("currentColor", fill)
    c1 = "#%02X%02X%02X" % shade((r, g, b), 1.10)
    c2 = "#%02X%02X%02X" % shade((r, g, b), 0.88)
    bb = logo_bbox(inner, viewbox)
    bw, bh = bb[2] - bb[0], bb[3] - bb[1]
    ratio = 146.0 / max(bw, bh)
    # 任意 viewBox 泛化：probe 固定 480 画布 ⇒ 原始单位缩放 P=480/viewbox，最终缩放 S=ratio*P
    scale = ratio * 480.0 / viewbox
    tx, ty = 128.0 - (bb[0] + bb[2]) / 2 * ratio, 128.0 - (bb[1] + bb[3]) / 2 * ratio
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="0 0 256 256">
<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
<stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/>
</linearGradient></defs>
<rect width="256" height="256" fill="url(#bg)"/>
<g transform="translate({tx:.2f},{ty:.2f}) scale({scale:.4f})" fill="{fill}">{inner}</g>
</svg>"""


def main():
    raw_sets = {name: load_set(name) for name in SETS}
    sets = {name: (v["icons"], v.get("width", 24)) for name, v in raw_sets.items()}
    existing = set(re.findall(r'Preset\("([^"]+)"', open(CATALOG, encoding="utf-8").read()))
    os.makedirs(OUT, exist_ok=True)
    ok, skip = [], []
    for key, label, prefix, name, color, material in CN_BRANDS:
        if key in existing:
            skip.append((key, "exists"))
            continue
        icons, viewbox = sets[prefix]
        icon = icons.get(name)
        if not icon:
            skip.append((key, "no-icon"))
            continue
        body = icon["body"]
        im = Image.open(io.BytesIO(svg_to_bytes(build_svg(body, color, viewbox)))).convert("RGBA")
        if im.size != (256, 256):
            im = im.resize((256, 256), Image.LANCZOS)
        im.save(os.path.join(OUT, f"preset_{key}.png"), "PNG", optimize=True)
        ok.append(f"{key}|{label}|LIFE|{color.lstrip('#')}|0|CNY|1|MONTH|ALIPAY|||cn|{material}")
        print(f"OK {key:<22} {label}")
    open(os.path.join(BUILD, "cn_presets.txt"), "w", encoding="utf-8").write("\n".join(ok) + "\n")
    print(f"\nadded {len(ok)}, skipped {len(skip)}: {skip}")


if __name__ == "__main__":
    main()
