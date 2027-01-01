#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""官方原版最新品牌图标生成器（不重绘、不套渐变、不改官方线条与配色）。

统一设计风格：全部 256x256 正方形，官方原版图形 + 官方原始配色：
  A. Lobe Icons / Iconify logos 彩色官方矢量 → 官方原色直出（透明底，bbox 居中 208px）
  B. 品牌官网 favicon / apple-touch-icon → 官方原版位图直出（正方形铺满；非方图居中留白）
  C. Simple Icons latest 官方单色矢量 → 官方品牌色纯底 + 亮度自适应黑/白原版 logo（官方规范用法）
  D. 通用资产物件 → Phosphor Icons v2.0.8 官方实心矢量（纯色底 + 白色原版实心图形）

数据源全部离线缓存在 build/ 与 tools/ 下，可复现；许可证 MIT / CC0。
"""
import base64
import io
import json
import os
import re
import urllib.request

from PIL import Image, ImageFilter
from resvg_py import svg_to_bytes

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")
BUILD = os.path.join(ROOT, "build")
OFFICIAL_DIR = os.path.join(BUILD, "official_icons")
PHOSPHOR_DIR = os.path.join(ROOT, "tools", "phosphor_icons")
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/130.0 Safari/537.36"


def load_json(name):
    p = os.path.join(BUILD, name)
    return json.load(open(p, encoding="utf-8"))


SI = load_json("simple-icons-latest.json")
SI_BY_SLUG = {re.sub(r"[^a-z0-9]", "", x["title"].lower()): x for x in SI}
LOBE = [s.split("/")[-1][:-10] for s in load_json("lobe_colors.json") if s.endswith("-color.svg")]
LOGOS = load_json("iconify_logos.json")["icons"]

# ── 官方彩色矢量：key -> (来源, 图标名) ──────────────────────────────────────
COLOR_VECTOR = {
    "cn_deepseek": ("lobe", "deepseek"),
    "cn_qwen": ("lobe", "qwen"),
    "cn_doubao": ("lobe", "doubao"),
    "cn_kimi": ("lobe", "kimi"),
    "cn_minimax": ("lobe", "minimax"),
    "cn_zhipu": ("lobe", "zhipu"),
    "cn_tencent": ("lobe", "tencent-brand"),
    "cn_tencentcloud": ("lobe", "tencentcloud"),
    "cn_alibabacloud": ("lobe", "alibabacloud"),
    "cn_bytedance": ("lobe", "bytedance-brand"),
    "cn_bilibili": ("lobe", "bilibili"),
    "cn_huawei": ("lobe", "huawei"),
    "cn_unionpay": ("logos", "unionpay"),
    "pay_unionpay": ("logos", "unionpay"),
}

# ── Simple Icons 官方单色矢量：key -> 官方 slug（Simple Icons latest） ─────────
SIMPLE_SLUG = {
    "cn_xhs": "xiaohongshu",
    "cn_zhihu": "zhihu",
    "cn_kuaishou": "kuaishou",
    "cn_douyin": "tiktok",
    "cn_tiktok": "tiktok",
    "cn_qq": "qq",
    "cn_netease_music": "neteasecloudmusic",
    "cn_mihoyo": "mihoyo",
    "cn_airchina": "airchina",
    "cn_ceair": "chinaeasternairlines",
    "cn_csz": "chinasouthernairlines",
    "ph_oneplus": "oneplus",
    "ph_meizu": "meizu",
    "ph_sony": "sony",
    "ph_motorola": "motorola",
    "ph_lenovo": "lenovo",
    "ph_asus": "asus",
    "cam_dji": "dji",
    "cam_dji": "dji",
}

# ── 官网原版位图：key -> 官方文件名（build/official_icons/） ──────────────────
OFFICIAL_BITMAP = {
    "cn_jd": "cn_jd.ico",
    "cn_pdd": "cn_pdd.png",
    "cn_eleme": "cn_eleme.png",
    "cn_meituan": "cn_meituan.ico",
    "cn_didi": "cn_didi.ico",
    "cn_ctrip": "cn_ctrip.ico",
    "cn_hema": "cn_hema.png",
    "cn_luckin": "cn_luckin.ico",
    "cn_dewu": "cn_dewu.ico",
    "cn_lark": "cn_lark.ico",
    "cn_dingtalk": "cn_dingtalk.png",
    "cn_wps": "cn_wps.ico",
    "cn_weibo": "cn_weibo.ico",
    "cn_douban": "cn_douban.ico",
    "cn_cmb": "cn_cmb.ico",
    "cn_icbc": "cn_icbc.ico",
    "cn_boc": "cn_boc.ico",
    "cn_beike": "cn_beike.ico",
    "cn_lianjia": "cn_lianjia.ico",
    "ph_apple": "ph_apple.ico",
    "ph_iphone": "ph_apple.ico",
    "ph_ipad": "ph_apple.ico",
    "ph_honor": "ph_honor.ico",
    "ph_oppo": "ph_oppo.ico",
    "ph_vivo": "ph_vivo.ico",
    "ph_iqoo": "ph_iqoo.ico",
    "ph_realme": "ph_realme.ico",
    "ph_samsung": "ph_samsung.png",
    "cam_canon": "cam_canon.ico",
    "cam_nikon": "cam_nikon.ico",
    "cam_fujifilm": "cam_fujifilm.ico",
    "cam_leica": "cam_leica.ico",
    "cam_gopro": "cam_gopro.ico",
    "cam_insta360": "cam_insta360.ico",
    "cam_panasonic": "cam_panasonic.ico",
    "cam_olympus": "cam_olympus.png",
    "cam_sigma": "cam_sigma.ico",
    "cam_pentax": "cam_pentax.ico",
    "pw_cuktech": "pw_cuktech.png",
    "pw_anker": "pw_anker.ico",
    "pw_baseus": "pw_baseus.ico",
    "pw_belkin": "pw_belkin.ico",
    "pw_pisen": "pw_pisen.ico",
    "re_longfor": "re_longfor.ico",
    "re_poly": "re_poly.png",
    "re_countrygarden": "re_countrygarden.ico",
    "re_crland": "re_crland.ico",
    "re_sunac": "re_sunac.ico",
}

# ── 通用资产物件：key -> (Phosphor 官方名, 中文名, 底色 hex, 兜底 Material 图标) ──
PHOSPHOR_ASSETS = [
    ("asset_home",       "house",           "房子",   "#4F46E5", "Home"),
    ("asset_building",   "buildings",       "楼房",   "#334155", "Apartment"),
    ("asset_laptop",     "laptop",          "电脑",   "#4F46E5", "Laptop"),
    ("asset_tablet",     "device-tablet",   "平板",   "#0E9BD1", "TabletAndroid"),
    ("asset_phone",      "device-mobile",   "手机",   "#10B981", "Smartphone"),
    ("asset_camera",     "camera",          "相机",   "#334155", "PhotoCamera"),
    ("asset_car",        "car",             "汽车",   "#DC2626", "DirectionsCar"),
    ("asset_gold",       "coins",           "黄金",   "#F59E0B", "MonetizationOn"),
    ("asset_watch",      "watch",           "手表",   "#7C3AED", "Watch"),
    ("asset_sofa",       "couch",           "沙发",   "#B45309", "Weekend"),
    ("asset_tv",         "television",      "电视",   "#2563EB", "Tv"),
    ("asset_washer",     "washing-machine", "洗衣机", "#0891B2", "LocalLaundryService"),
    ("asset_ac",         "fan",             "空调",   "#0284C7", "AcUnit"),
    ("asset_headphones", "headphones",      "耳机",   "#4F46E5", "Headphones"),
    ("asset_wallet",     "wallet",          "钱包",   "#059669", "AccountBalanceWallet"),
]

# ── 国内 / 设备 / 相机 / 充电宝 / 地产 精选预设行（官方原版） ─────────────────
# 格式：key|名称|分类|官方色|参考价|币种|周期数|周期单位|默认付款方式|GP包名|AS搜索词|网站|兜底设计图标
CURATED_ROWS = """
# ── 精选国内常用 App / 品牌（官方原版图标，2027-01-01）──
cn_jd|京东|SHOPPING|#E1251B|0|CNY|1|MONTH|ALIPAY|||jd.com|ShoppingCart
cn_pdd|拼多多|SHOPPING|#E02E24|0|CNY|1|MONTH|ALIPAY|||pinduoduo.com|ShoppingBag
cn_eleme|饿了么|LIFE|#0085FF|0|CNY|1|MONTH|ALIPAY|||ele.me|Restaurant
cn_meituan|美团|LIFE|#FFD100|0|CNY|1|MONTH|ALIPAY|||meituan.com|Restaurant
cn_didi|滴滴出行|LIFE|#FF7D41|0|CNY|1|MONTH|ALIPAY|||didi.com|LocalTaxi
cn_ctrip|携程旅行|CAR|#2577E3|0|CNY|1|MONTH|ALIPAY|||ctrip.com|Flight
cn_hema|盒马|SHOPPING|#0089FF|0|CNY|1|MONTH|ALIPAY|||freshippo.com|ShoppingBag
cn_luckin|瑞幸咖啡|LIFE|#002FA7|0|CNY|1|MONTH|ALIPAY|||luckincoffee.com|LocalCafe
cn_dewu|得物|SHOPPING|#1F1F1F|0|CNY|1|MONTH|ALIPAY|||dewu.com|ShoppingBag
cn_lark|飞书|TOOLS|#3370FF|0|CNY|1|MONTH|ALIPAY|||feishu.cn|Chat
cn_dingtalk|钉钉|TOOLS|#0089FF|0|CNY|1|MONTH|ALIPAY|||dingtalk.com|Chat
cn_wps|WPS Office|TOOLS|#D4301D|0|CNY|1|MONTH|ALIPAY|||wps.cn|Description
cn_weibo|微博|SOCIAL|#E6162D|0|CNY|1|MONTH|ALIPAY|||weibo.com|Chat
cn_douban|豆瓣|LIFE|#2D963D|0|CNY|1|MONTH|ALIPAY|||douban.com|Star
cn_xhs|小红书|SOCIAL|#FF2442|0|CNY|1|MONTH|ALIPAY|||xiaohongshu.com|PhotoCamera
cn_zhihu|知乎|SOCIAL|#0084FF|0|CNY|1|MONTH|ALIPAY|||zhihu.com|Help
cn_kuaishou|快手|VIDEO|#FF4906|0|CNY|1|MONTH|ALIPAY|||kuaishou.com|VideoLibrary
cn_douyin|抖音|VIDEO|#000000|0|CNY|1|MONTH|ALIPAY|||douyin.com|VideoLibrary
cn_tiktok|TikTok|VIDEO|#000000|0|CNY|1|MONTH|ALIPAY|||tiktok.com|VideoLibrary
cn_qq|QQ|SOCIAL|#1EBAFC|0|CNY|1|MONTH|ALIPAY|||qq.com|Chat
cn_bilibili|哔哩哔哩|VIDEO|#00A1D6|0|CNY|1|MONTH|ALIPAY|||bilibili.com|VideoLibrary
cn_netease_music|网易云音乐|MUSIC|#D43C33|0|CNY|1|MONTH|ALIPAY|||music.163.com|MusicNote
cn_mihoyo|米哈游|GAME|#4EA4DD|0|CNY|1|MONTH|ALIPAY|||mihoyo.com|SportsEsports
cn_tencent|腾讯|LIFE|#0052D9|0|CNY|1|MONTH|ALIPAY|||tencent.com|Groups
cn_tencentcloud|腾讯云|TOOLS|#006EFF|0|CNY|1|MONTH|ALIPAY|||cloud.tencent.com|Cloud
cn_alibabacloud|阿里云|TOOLS|#FF6A00|0|CNY|1|MONTH|ALIPAY|||aliyun.com|Cloud
cn_bytedance|字节跳动|LIFE|#3C8CFF|0|CNY|1|MONTH|ALIPAY|||bytedance.com|Apps
cn_cmb|招商银行|LIFE|#C8161D|0|CNY|1|MONTH|ALIPAY|||cmbchina.com|AccountBalance
cn_icbc|工商银行|LIFE|#C8161D|0|CNY|1|MONTH|ALIPAY|||icbc.com.cn|AccountBalance
cn_boc|中国银行|LIFE|#C8102E|0|CNY|1|MONTH|ALIPAY|||boc.cn|AccountBalance
cn_beike|贝壳找房|LIFE|#00AE66|0|CNY|1|MONTH|ALIPAY|||ke.com|Home
cn_lianjia|链家|LIFE|#00AE66|0|CNY|1|MONTH|ALIPAY|||lianjia.com|Home
cn_deepseek|DeepSeek|AI|#4D6BFE|0|CNY|1|MONTH|ALIPAY|||deepseek.com|AutoAwesome
cn_qwen|通义千问|AI|#6D28D9|0|CNY|1|MONTH|ALIPAY|||tongyi.aliyun.com|AutoAwesome
cn_doubao|豆包|AI|#3370FF|0|CNY|1|MONTH|ALIPAY|||doubao.com|AutoAwesome
cn_kimi|Kimi|AI|#4A5568|0|CNY|1|MONTH|ALIPAY|||kimi.moonshot.cn|AutoAwesome
cn_minimax|MiniMax|AI|#111827|0|CNY|1|MONTH|ALIPAY|||minimaxi.com|AutoAwesome
cn_zhipu|智谱清言|AI|#4B5AE4|0|CNY|1|MONTH|ALIPAY|||chatglm.cn|AutoAwesome
cn_airchina|中国国航|CAR|#E30E17|0|CNY|1|MONTH|ALIPAY|||airchina.com.cn|Flight
cn_ceair|中国东航|CAR|#1A2477|0|CNY|1|MONTH|ALIPAY|||ceair.com|Flight
cn_csz|中国南航|CAR|#008BCB|0|CNY|1|MONTH|ALIPAY|||csair.com|Flight
# ── 手机 / 平板品牌（官方原版）──
ph_iphone|Apple iPhone|DIGITAL|#000000|0|CNY|1|MONTH|APP_STORE||iPhone|apple.com|Smartphone
ph_ipad|Apple iPad|DIGITAL|#000000|0|CNY|1|MONTH|APP_STORE||iPad|apple.com|TabletAndroid
ph_honor|荣耀|DIGITAL|#0068B7|0|CNY|1|MONTH|ALIPAY|||honor.com|Smartphone
ph_oppo|OPPO|DIGITAL|#2D683D|0|CNY|1|MONTH|ALIPAY|||oppo.com|Smartphone
ph_vivo|vivo|DIGITAL|#415FFF|0|CNY|1|MONTH|ALIPAY|||vivo.com.cn|Smartphone
ph_iqoo|iQOO|DIGITAL|#415FFF|0|CNY|1|MONTH|ALIPAY|||iqoo.com|Smartphone
ph_realme|realme|DIGITAL|#FFCF00|0|CNY|1|MONTH|ALIPAY|||realme.com|Smartphone
ph_samsung|三星|DIGITAL|#1428A0|0|CNY|1|MONTH|ALIPAY|||samsung.com.cn|Smartphone
ph_oneplus|一加|DIGITAL|#F5010C|0|CNY|1|MONTH|ALIPAY|||oneplus.com|Smartphone
ph_meizu|魅族|DIGITAL|#FF4132|0|CNY|1|MONTH|ALIPAY|||meizu.com|Smartphone
ph_sony|索尼|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||sony.com.cn|Smartphone
ph_motorola|摩托罗拉|DIGITAL|#E1140A|0|CNY|1|MONTH|ALIPAY|||motorola.com|Smartphone
ph_lenovo|联想|DIGITAL|#E2231A|0|CNY|1|MONTH|ALIPAY|||lenovo.com|Laptop
ph_asus|华硕|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||asus.com|Laptop
# ── 相机品牌（官方原版）──
cam_canon|佳能 Canon|DIGITAL|#CC0000|0|CNY|1|MONTH|ALIPAY|||canon.com|PhotoCamera
cam_nikon|尼康 Nikon|DIGITAL|#F4B41A|0|CNY|1|MONTH|ALIPAY|||nikon.com|PhotoCamera
cam_fujifilm|富士 Fujifilm|DIGITAL|#0089CF|0|CNY|1|MONTH|ALIPAY|||fujifilm.com|PhotoCamera
cam_leica|徕卡 Leica|DIGITAL|#C8102E|0|CNY|1|MONTH|ALIPAY|||leica-camera.com|PhotoCamera
cam_gopro|GoPro|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||gopro.com|VideoCameraFront
cam_dji|大疆 DJI|DIGITAL|#0971CE|0|CNY|1|MONTH|ALIPAY|||dji.com|Flight
cam_insta360|影石 Insta360|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||insta360.com|PhotoCamera
cam_panasonic|松下 Panasonic|DIGITAL|#0046AD|0|CNY|1|MONTH|ALIPAY|||panasonic.com|PhotoCamera
cam_olympus|奥林巴斯 Olympus|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||explore.omsystem.com|PhotoCamera
cam_sigma|适马 Sigma|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||sigma-global.com|PhotoCamera
cam_pentax|宾得 Pentax|DIGITAL|#C8102E|0|CNY|1|MONTH|ALIPAY|||pentax.com|PhotoCamera
# ── 充电宝 / 数码配件品牌（官方原版）──
pw_cuktech|酷泰科 Cuktech|DIGITAL|#1F2937|0|CNY|1|MONTH|ALIPAY|||cuktech.com|BatteryChargingFull
pw_anker|安克 Anker|DIGITAL|#00A8E1|0|CNY|1|MONTH|ALIPAY|||anker.com|BatteryChargingFull
pw_baseus|倍思 Baseus|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||baseus.com|BatteryChargingFull
pw_belkin|贝尔金 Belkin|DIGITAL|#000000|0|CNY|1|MONTH|ALIPAY|||belkin.com|BatteryChargingFull
pw_pisen|品胜 Pisen|DIGITAL|#E4002B|0|CNY|1|MONTH|ALIPAY|||pisen.com.cn|BatteryChargingFull
# ── 楼房 / 地产品牌（官方原版）──
re_longfor|龙湖地产|HOUSING|#003B7A|0|CNY|1|MONTH|ALIPAY|||longfor.com|Home
re_poly|保利地产|HOUSING|#006837|0|CNY|1|MONTH|ALIPAY|||poly.com.cn|Home
re_countrygarden|碧桂园|HOUSING|#007A4D|0|CNY|1|MONTH|ALIPAY|||countrygarden.com.cn|Home
re_crland|华润置地|HOUSING|#E4002B|0|CNY|1|MONTH|ALIPAY|||crland.com|Home
re_sunac|融创中国|HOUSING|#C8102E|0|CNY|1|MONTH|ALIPAY|||sunac.com.cn|Home
# ── 通用物件（Phosphor 官方实心图标）──
asset_home|房子|OTHER|#4F46E5|0|CNY|1|MONTH|ALIPAY|||asset|Home
asset_building|楼房|OTHER|#334155|0|CNY|1|MONTH|ALIPAY|||asset|Apartment
asset_laptop|电脑|OTHER|#4F46E5|0|CNY|1|MONTH|ALIPAY|||asset|Laptop
asset_tablet|平板|OTHER|#0E9BD1|0|CNY|1|MONTH|ALIPAY|||asset|TabletAndroid
asset_phone|手机|OTHER|#10B981|0|CNY|1|MONTH|ALIPAY|||asset|Smartphone
asset_camera|相机|OTHER|#334155|0|CNY|1|MONTH|ALIPAY|||asset|PhotoCamera
asset_car|汽车|OTHER|#DC2626|0|CNY|1|MONTH|ALIPAY|||asset|DirectionsCar
asset_gold|黄金|OTHER|#F59E0B|0|CNY|1|MONTH|ALIPAY|||asset|MonetizationOn
asset_watch|手表|OTHER|#7C3AED|0|CNY|1|MONTH|ALIPAY|||asset|Watch
asset_sofa|沙发|OTHER|#B45309|0|CNY|1|MONTH|ALIPAY|||asset|Weekend
asset_tv|电视|OTHER|#2563EB|0|CNY|1|MONTH|ALIPAY|||asset|Tv
asset_washer|洗衣机|OTHER|#0891B2|0|CNY|1|MONTH|ALIPAY|||asset|LocalLaundryService
asset_ac|空调|OTHER|#0284C7|0|CNY|1|MONTH|ALIPAY|||asset|AcUnit
asset_headphones|耳机|OTHER|#4F46E5|0|CNY|1|MONTH|ALIPAY|||asset|Headphones
asset_wallet|钱包|OTHER|#059669|0|CNY|1|MONTH|ALIPAY|||asset|AccountBalanceWallet
"""


def hex_to_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def luminance(rgb):
    def ch(c):
        c = c / 255.0
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * ch(rgb[0]) + 0.7152 * ch(rgb[1]) + 0.0722 * ch(rgb[2])


def fetch(url, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path) and os.path.getsize(path) > 50:
        return open(path, "rb").read()
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=25) as r:
            d = r.read()
    except Exception:
        return b""
    if len(d) > 50:
        open(path, "wb").write(d)
    return d


def svg_inner(svg):
    s = re.sub(r"<svg[^>]*>", "", svg, flags=re.S)
    s = re.sub(r"</svg>", "", s)
    return re.sub(r"<title>.*?</title>", "", s, flags=re.S)


def render_svg(svg, max_side=208, bg_hex=None, fg_hex=None, square=False):
    """把官方 SVG 原版渲染到 256；不改图形与配色，只做 bbox 居中缩放。"""
    m = re.search(r"<svg[^>]*viewBox=\"([^\"]+)\"", svg)
    vb = m.group(1) if m else "0 0 256 256"
    if bg_hex:
        r, g, b = hex_to_rgb(bg_hex)
        fg = fg_hex or ("#111111" if luminance((r, g, b)) > 0.45 else "#FFFFFF")
        inner = svg_inner(svg)
        full = f'<svg xmlns="http://www.w3.org/2000/svg" width="256" height="256" viewBox="{vb}"><g fill="{fg}">{inner}</g></svg>'
        target = 146
    else:
        full = re.sub(r'width="[^"]*"', 'width="256"', svg, count=1)
        full = re.sub(r'height="[^"]*"', 'height="256"', full, count=1)
        if 'xmlns=' not in full:
            full = full.replace('<svg', '<svg xmlns="http://www.w3.org/2000/svg"', 1)
        target = max_side
    im = Image.open(io.BytesIO(svg_to_bytes(full))).convert("RGBA")
    bb = im.getbbox()
    if not bb:
        raise RuntimeError("empty svg render")
    crop = im.crop(bb)
    cw, ch = crop.size
    k = target / max(cw, ch)
    nw, nh = max(1, round(cw * k)), max(1, round(ch * k))
    crop = crop.resize((nw, nh), Image.LANCZOS)
    # ★统一实底方块：透明底官方彩色图标合成到纯白底，深浅色模式都能看清黑/深色彩色 logo
    if bg_hex:
        bc = hex_to_rgb(bg_hex) + (255,)
    else:
        bc = (255, 255, 255, 255)
    canvas = Image.new("RGBA", (256, 256), bc)
    canvas.alpha_composite(crop, ((256 - nw) // 2, (256 - nh) // 2))
    return canvas


def render_bitmap(path):
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    bb = im.getbbox()
    # 官方正方形 App 图标：原样铺满，保留官方留白
    if abs(w - h) <= max(2, w * 0.06) and bb and (bb[2] - bb[0]) >= w * 0.9 and (bb[3] - bb[1]) >= h * 0.9:
        return im.resize((256, 256), Image.LANCZOS)
    # 非正方形或带透明留白：按 bbox 居中缩放到 208
    if not bb:
        bb = (0, 0, w, h)
    crop = im.crop(bb)
    cw, ch = crop.size
    k = 208.0 / max(cw, ch)
    nw, nh = max(1, round(cw * k)), max(1, round(ch * k))
    crop = crop.resize((nw, nh), Image.LANCZOS)
    if min(nw, nh) < 100:
        crop = crop.filter(ImageFilter.UnsharpMask(radius=1.2, percent=120, threshold=2))
    canvas = Image.new("RGBA", (256, 256), (255, 255, 255, 255))
    canvas.alpha_composite(crop, ((256 - nw) // 2, (256 - nh) // 2))
    return canvas


def main():
    os.makedirs(OUT, exist_ok=True)
    # 1) 清理旧重绘图标
    for old in ("preset_cn_*.png", "preset_asset_*.png"):
        import glob
        for f in glob.glob(os.path.join(OUT, old)):
            os.remove(f)

    rows = []
    stats = {"lobe": 0, "logos": 0, "bitmap": 0, "simple": 0, "phosphor": 0, "missing": 0}
    missing = []

    # 精选新增（官方彩色矢量 / 官网原版 / Simple Icons / Phosphor）
    # 原有 303 个品牌图标不重绘，保持官方 Simple Icons 原版；本脚本只覆盖精选条目
    for raw in CURATED_ROWS.splitlines():
        if not raw.strip() or raw.startswith("#"):
            continue
        parts = raw.split("|")
        assert len(parts) == 13, raw
        key = parts[0]
        color = parts[3] if parts[3].startswith("#") else "#" + parts[3]
        parts[3] = color
        im = None
        if key in COLOR_VECTOR:
            src, name = COLOR_VECTOR[key]
            if src == "lobe":
                assert name in LOBE, f"lobe missing {name}"
                svg = fetch(f"https://cdn.jsdelivr.net/npm/@lobehub/icons-static-svg@latest/icons/{name}-color.svg",
                            os.path.join(BUILD, "lobe_svg", name + "-color.svg")).decode("utf-8")
            else:
                body = LOGOS[name]["body"]
                svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32" width="32" height="32">{body}</svg>'
            im = render_svg(svg, bg_hex=None)
            stats[src] += 1
        elif key in OFFICIAL_BITMAP:
            p = os.path.join(OFFICIAL_DIR, OFFICIAL_BITMAP[key])
            if os.path.exists(p):
                im = render_bitmap(p)
                stats["bitmap"] += 1
            else:
                missing.append((key, "no-bitmap"))
        elif key.startswith("asset_"):
            phos = next((x for x in PHOSPHOR_ASSETS if x[0] == key), None)
            if phos:
                _, name, _, bg, _ = phos
                svg = fetch(f"https://cdn.jsdelivr.net/npm/@phosphor-icons/core@latest/assets/fill/{name}-fill.svg",
                            os.path.join(PHOSPHOR_DIR, name + "-fill.svg")).decode("utf-8")
                im = render_svg(svg, bg_hex=bg, fg_hex="#FFFFFF")
                stats["phosphor"] += 1
        if im is None:
            # 回退到 Simple Icons 官方路径
            slug = SIMPLE_SLUG.get(key) or re.sub(r"[^a-z0-9]", "", key.lower())
            si = SI_BY_SLUG.get(slug)
            if not si:
                missing.append((key, "no-source"))
                stats["missing"] += 1
                continue
            slug2 = re.sub(r"[^a-z0-9]", "", si["title"].lower())
            svg = fetch(f"https://cdn.simpleicons.org/{slug2}/white", os.path.join(BUILD, "si_svg", slug2 + ".svg")).decode("utf-8")
            if "<path" not in svg:
                missing.append((key, "cdn-no-path"))
                stats["missing"] += 1
                continue
            color = "#" + si["hex"]
            parts[3] = color
            im = render_svg(svg, bg_hex=color)
            stats["simple"] += 1
        im.save(os.path.join(OUT, f"preset_{key}.png"), "PNG", optimize=True)
        rows.append("|".join(parts))

    # 合并回 presets.psv：同 key 替换，新 key 追加（原有 303 行保持不动）
    psv_path = os.path.join(ROOT, "tools", "presets.psv")
    header = "# key|名称|分类|品牌色|参考价|币种|周期数|周期单位|默认付款方式|Google Play 包名|App Store 搜索词|网站域名|无图时的设计图标"
    base = [l for l in open(psv_path, encoding="utf-8").read().splitlines()
            if l.strip() and not l.startswith("#")]
    by_key = {}
    order = []
    for l in base:
        k = l.split("|")[0]
        if k not in by_key:
            order.append(k)
        by_key[k] = l
    for l in rows:
        k = l.split("|")[0]
        if k not in by_key:
            order.append(k)
        by_key[k] = l
    open(psv_path, "w", encoding="utf-8").write(header + "\n" + "\n".join(by_key[k] for k in order) + "\n")
    print("stats:", stats, "curated:", len(rows), "total presets:", len(order))
    print("missing:", missing[:30])


if __name__ == "__main__":
    main()
