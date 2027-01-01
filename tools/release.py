#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""一键发版（XiXiの订阅管家）—— 照徒步小记 / 六壬阁 release.py 做法。

一条命令做完：升版本 → 门禁体检 → 正式版编译 + 全测试 → 拷桌面 → 发 GitHub Release → 同步源码。
用法：
    python tools/release.py --note "资产图标放大"          # 升 vc 一版并全流程发布
    python tools/release.py --no-bump --note "重打包"      # 不升版本重发当前版
    python tools/release.py --no-publish                  # 只出包不上传
"""
import argparse
import os
import re
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GRADLE = "D:/AndroidDev/gradle-9.9.3/bin/gradle.bat"
JAVA_HOME = "D:/AndroidDev/jdk-21"
BUILD_GRADLE = os.path.join(ROOT, "app", "build.gradle.kts")
APK = os.path.join(ROOT, "app", "build", "outputs", "apk", "release", "app-release.apk")
REPO = "NiUKinGDoM/xixi-subscription"


def desktop():
    """★真实桌面是 D:\Desktop：读注册表，读不到兜底 D:\Desktop，绝不用 expanduser"""
    try:
        import winreg
        k = winreg.OpenKey(winreg.HKEY_CURRENT_USER,
                           r"Software\Microsoft\Windows\CurrentVersion\Explorer\User Shell Folders")
        p, _ = winreg.QueryValueEx(k, "Desktop")
        if p and os.path.isdir(p):
            return p
    except Exception:
        pass
    return r"D:\Desktop"


def run(cmd, **kw):
    env = os.environ.copy()
    env["JAVA_HOME"] = JAVA_HOME
    env["PATH"] = JAVA_HOME + "/bin;" + env.get("PATH", "")
    print("$", " ".join(cmd), flush=True)
    return subprocess.run(cmd, cwd=ROOT, env=env, **kw).returncode


def vc_and_name():
    s = open(BUILD_GRADLE, encoding="utf-8").read()
    vc = int(re.search(r"val\s+vc\s*=\s*(\d+)", s).group(1))
    return vc, "1.%d.%d.%d" % ((vc // 121) % 11, (vc // 11) % 11, vc % 11)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--note", default="", help="桌面 APK 描述与 Release 说明补充")
    ap.add_argument("--no-bump", action="store_true", help="不升 versionCode")
    ap.add_argument("--no-publish", action="store_true", help="只出包，不上传 GitHub")
    args = ap.parse_args()

    # 1) 升版本（只改 vc 一行，四段式版本名自动算）
    vc, ver = vc_and_name()
    if not args.no_bump:
        s = open(BUILD_GRADLE, encoding="utf-8").read()
        assert f"val vc = {vc}" in s
        open(BUILD_GRADLE, "w", encoding="utf-8").write(s.replace(f"val vc = {vc}", f"val vc = {vc + 1}", 1))
        vc, ver = vc_and_name()
    print(f"=== v{ver} / versionCode {vc} ===", flush=True)

    # 2) 正式版编译 + 全测试 + 六项体检
    if run([GRADLE, ":app:test", ":app:assembleRelease", "--console=plain"]) != 0:
        raise SystemExit("编译或测试失败，已停止发版")
    if run([sys.executable, "tools/six_checks.py", "--skip-build"]) != 0:
        raise SystemExit("六项体检失败，已停止发版")

    # 3) 拷桌面（旧包一律不删）
    desc = args.note or "正式版"
    desk = os.path.join(desktop(), f"XiXiの订阅管家-v{ver}-{desc}.apk")
    shutil.copy2(APK, desk)
    print("✓ 桌面正式版：", desk, flush=True)

    if args.no_publish:
        return

    # 4) 发 Release（一版一个，正式版标记）
    notes = f"release_notes_v{ver.replace('.', '')}.md"
    if not os.path.exists(os.path.join(ROOT, notes)):
        notes = "release_notes.md"
    cmd = [sys.executable, "tools/ghrelease.py", "upload", "--repo", REPO,
           "--tag", f"v{ver}",
           "--apk", desk,
           "--asset-name", f"xixi-subscription-v{ver.replace('.', '-')}.apk",
           "--name", f"XiXiの订阅管家 v{ver}",
           "--notes-file", notes, "--official"]
    if run(cmd) != 0:
        raise SystemExit("Release 发布失败")

    # 5) 同步源码/图标/文档（顺序限速 + sha 比对，避免 409）
    if run([sys.executable, "tools/sync_github.py"]) != 0:
        print("⚠ 源码同步有失败项，请检查上方日志", flush=True)
    print(f"=== 发版完成 v{ver} ===", flush=True)


if __name__ == "__main__":
    main()
