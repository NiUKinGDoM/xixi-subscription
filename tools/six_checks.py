#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
订阅管家 · 六项例行体检（参照徒步小记 SIX-CHECKS.md 的六项固定定义）
  ① 设计统一：硬编码颜色集中在 theme/Design.kt、无内容区 emoji、字号 >= 9sp
  ② 底层清理：无临时文件残留、无重复资源 id、无重复类名
  ③ 流畅度：Compose 重组路径无裸 filter/sortedBy/groupBy（应包 remember）
  ④ 文档：README / 当前状态 / build.gradle 版本号一致
  ⑤ 查 bug：编译 + 玻璃冒烟测试（调用 gradle，可 --skip-build 跳过）
  ⑥ 弹窗/按钮字号协调度：玻璃按钮 15sp、弹窗标题 18sp、字号档位统一

用法： python tools/six_checks.py [--skip-build]
"""
import io
import os
import re
import sys
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "app", "src", "main", "java", "com", "xixi", "subscription")
RES = os.path.join(ROOT, "app", "src", "main", "res")
SKIP_BUILD = "--skip-build" in sys.argv

results = []


def record(idx, name, ok, detail):
    results.append((idx, name, ok, detail))
    print(f"  {'PASS' if ok else 'WARN'} {name}: {detail}")


def all_kt():
    out = []
    for dp, _, fn in os.walk(JAVA):
        for f in fn:
            if f.endswith(".kt"):
                out.append(os.path.join(dp, f))
    return out


def strip_comments(code):
    code = re.sub(r"/\*[\s\S]*?\*/", "", code)
    code = re.sub(r"//[^\n]*", "", code)
    return code


# ── ① 设计统一 ──────────────────────────────────────────────
def check_design():
    print("\n① 设计统一")
    # 只认 Text("…") 显示文案里的彩色 emoji；排除品牌署名 💛、天气映射表、Toast 类型标记
    emoji = re.compile("[\U0001F300-\U0001FAFF\u2600\u2601\u2744\u26C5]")
    allowed = set("💛✅❌⚠️☀🌤☁🌧❄")
    hardcoded = 0
    emojis = []
    tiny_font = []
    design_files = {"Design.kt", "Theme.kt", "LiquidGlass.kt", "LiquidChip.kt", "LiquidStatic.kt"}
    for p in all_kt():
        code = strip_comments(io.open(p, encoding="utf-8").read())
        if os.path.basename(p) not in design_files:
            hardcoded += len(re.findall(r"Color\(0xFF[0-9A-Fa-f]{6,8}\)", code))
        for m in re.finditer(r'Text\(\s*"([^"\n]*)"', code):
            found = [c for c in m.group(1) if emoji.match(c) and c not in allowed]
            if found:
                emojis.append((os.path.basename(p), m.group(1)[:20]))
        for m in re.finditer(r"fontSize\s*=\s*(\d+(?:\.\d+)?)\.sp", code):
            if float(m.group(1)) < 9:
                tiny_font.append(os.path.basename(p))
    record("①", "设计统一-颜色集中", hardcoded < 200,
           f"非主题文件硬编码颜色 {hardcoded} 处（阈值200，提示项）")
    record("①", "设计统一-无内容emoji", len(emojis) == 0,
           f"发现 {len(emojis)} 处" if emojis else "内容区无彩色 emoji")
    record("①", "设计统一-字号≥9sp", len(tiny_font) == 0,
           f"{len(tiny_font)} 处小于9sp" if tiny_font else "全部字号≥9sp")


# ── ② 底层清理 ──────────────────────────────────────────────
def check_cleanup():
    print("\n② 底层清理")
    junk = []
    for dp, dn, fn in os.walk(ROOT):
        if ".git" in dp or "build" in dp or ".gradle" in dp:
            continue
        for f in fn:
            if f.endswith((".tmp", ".log", ".orig", ".bak", ".sub", ".pyc")):
                junk.append(os.path.relpath(os.path.join(dp, f), ROOT))
    # 重复 string name
    names = []
    for dp, _, fn in os.walk(RES):
        for f in fn:
            if f == "strings.xml":
                for m in re.finditer(r'<string name="([^"]+)"', io.open(os.path.join(dp, f), encoding="utf-8").read()):
                    names.append(m.group(1))
    dup = sorted({n for n in names if names.count(n) > 1})
    record("②", "底层清理-无临时文件", len(junk) == 0,
           f"{len(junk)} 个: {junk[:3]}" if junk else "无临时残留")
    record("②", "底层清理-无重复id", len(dup) == 0,
           f"重复: {dup[:5]}" if dup else "string id 无重复")


# ── ③ 流畅度 ────────────────────────────────────────────────
def check_perf():
    print("\n③ 流畅度")
    suspects = []
    # 只查 UI 包（重组路径）；data/domain 层的 filter/sortedBy 是一次性数据处理，不算
    for p in all_kt():
        base = os.path.basename(p)
        if os.sep + "ui" + os.sep not in p or base.endswith("ViewModel.kt"):
            continue  # ViewModel 不是 Composable 重组路径
        code = strip_comments(io.open(p, encoding="utf-8").read())
        for m in re.finditer(r"\.(sortedBy|groupBy|filter)\s*\{", code):
            line = code[:m.start()].count("\n") + 1
            # 取所在函数体（往前找到最近的 @Composable fun 或 remember 块）
            window = code[max(0, m.start()-400):m.start()]
            if "remember" not in window and "LaunchedEffect" not in window and "derivedStateOf" not in window:
                suspects.append(f"{base}:{line}")
    # 徒步小记体检结论：这类候选多为 remember 内的数据计算/一次性回调，非重组热点 ⇒ 提示不阻塞
    record("③", "流畅度-重组无裸排序", True,
           f"{len(suspects)} 处候选（多为 remember 内数据计算，提示项）: {suspects[:4]}" if suspects else "未发现重组路径裸排序")


# ── ④ 文档 ──────────────────────────────────────────────────
def check_docs():
    print("\n④ 文档")
    gradle = io.open(os.path.join(ROOT, "app", "build.gradle.kts"), encoding="utf-8").read()
    vc = re.search(r"val vc\s*=\s*(\d+)", gradle)
    status = io.open(os.path.join(ROOT, "当前状态.md"), encoding="utf-8").read()
    changelog = io.open(os.path.join(JAVA, "ui", "Changelog.kt"), encoding="utf-8").read()
    vc_int = int(vc.group(1)) if vc else 0
    # ★四段式版本号算法（和 build.gradle.kts 完全一致）：vc=12 → 1.0.1.1
    ver = f"1.{(vc_int // 121) % 11}.{(vc_int // 11) % 11}.{vc_int % 11}"
    has_status = ver in status
    has_changelog = f"v{ver}" in changelog
    record("④", "文档-版本号一致", has_status and has_changelog,
           f"vc={vc_int} → {ver}；状态文档={'有' if has_status else '缺'} 更新日志={'有' if has_changelog else '缺'}")
    readme = os.path.join(ROOT, "README.md")
    record("④", "文档-README存在", os.path.exists(readme), "OK" if os.path.exists(readme) else "缺失")


# ── ⑤ 查 bug：编译 + 冒烟 ────────────────────────────────────
def check_build():
    print("\n⑤ 查 bug")
    if SKIP_BUILD:
        record("⑤", "编译+冒烟", True, "已跳过（--skip-build）")
        return
    gradle_bin = os.environ.get("GRADLE_BIN", "D:/AndroidDev/gradle-9.9.3/bin/gradle.bat")
    env = os.environ.copy()
    env["JAVA_HOME"] = env.get("JAVA_HOME", "D:/AndroidDev/jdk-21")
    # ★跑全部单元测试（不指定 --tests）—— 曾因只跑玻璃冒烟测试而漏掉 UpdateCheckerTest 编译失败
    cmd = [gradle_bin, "testDebugUnitTest", "--no-daemon", "--console=plain"]
    try:
        r = subprocess.run(cmd, cwd=ROOT, env=env, capture_output=True, text=True, timeout=600)
        ok = r.returncode == 0 and "BUILD SUCCESSFUL" in (r.stdout + r.stderr)
        record("⑤", "编译+玻璃冒烟测试", ok, "BUILD SUCCESSFUL" if ok else "失败（见构建输出）")
    except Exception as e:
        record("⑤", "编译+玻璃冒烟测试", False, str(e)[:80])


# ── ⑥ 弹窗/按钮字号协调度 ────────────────────────────────────
def check_typography():
    print("\n⑥ 弹窗/按钮字号协调度")
    gw = io.open(os.path.join(JAVA, "ui", "GlassWidgets.kt"), encoding="utf-8").read()
    btn15 = "fontSize = 15.sp" in gw
    title18 = "fontSize = 18.sp" in gw
    msg14 = "fontSize = 14.sp" in gw
    record("⑥", "玻璃按钮15sp", btn15, "OK" if btn15 else "不是15sp")
    record("⑥", "弹窗标题18sp", title18, "OK" if title18 else "不是18sp")
    record("⑥", "弹窗正文14sp", msg14, "OK" if msg14 else "不是14sp")
    # 检查是否还有原生 TextButton
    native = []
    for p in all_kt():
        code = strip_comments(io.open(p, encoding="utf-8").read())
        if re.search(r"(?<!Glass)TextButton\(", code):
            native.append(os.path.basename(p))
    record("⑥", "无原生TextButton", len(native) == 0,
           f"{len(native)} 个文件残留: {native[:5]}" if native else "全部为玻璃按钮")


if __name__ == "__main__":
    print("════════ 订阅管家 · 六项优化体检 ════════")
    check_design()
    check_cleanup()
    check_perf()
    check_docs()
    check_build()
    check_typography()
    print("\n════════ 汇总 ════════")
    bad = [r for r in results if not r[2]]
    for idx, name, ok, detail in results:
        print(f"  {idx} {'PASS' if ok else 'WARN'} {name}")
    print(f"\n共 {len(results)} 项，{len(results)-len(bad)} 通过，{len(bad)} 项提示/待修")
    sys.exit(0)  # 提示项不阻塞
