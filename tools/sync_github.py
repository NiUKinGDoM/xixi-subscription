#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把本地工作区变更快速同步到 GitHub（REST contents API，并发，直读 Windows 凭据）。

用途：git 协议走代理不稳、Git Trees API 对中文路径易报 422 时的快速发版通道。
用法：python tools/sync_github.py
"""
import concurrent.futures
import json
import os
import subprocess
import sys
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, r"D:/Desktop/buddy")
from wincred import read as wincred_read  # noqa: E402

TOKEN = wincred_read()
API = "https://api.github.com/repos/NiUKinGDoM/xixi-subscription/contents"
HDR = {
    "Authorization": f"Bearer {TOKEN}",
    "Accept": "application/vnd.github+json",
    "Content-Type": "application/json",
    "User-Agent": "xixi-sync",
}


def get_sha(path):
    try:
        req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}?ref=main", headers=HDR)
        with urllib.request.urlopen(req, timeout=30) as r:
            return json.load(r).get("sha")
    except Exception:
        return None


def put(path, data, sha):
    body = json.dumps({
        "message": f"sync {path}",
        "content": __import__("base64").b64encode(data).decode("ascii"),
        "branch": "main",
        **({"sha": sha} if sha else {}),
    }).encode("utf-8")
    req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}", data=body, method="PUT", headers=HDR)
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.status


def delete(path, sha):
    body = json.dumps({"message": f"remove {path}", "sha": sha, "branch": "main"}).encode("utf-8")
    req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}", data=body, method="DELETE", headers=HDR)
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.status


def collect():
    raw = subprocess.check_output(["git", "status", "--porcelain", "-z"], cwd=ROOT)
    ups, dels = [], []
    for rec in raw.split(b"\0"):
        if not rec:
            continue
        st = rec[:2].decode("ascii")
        path = rec[3:].decode("utf-8")  # 正常 UTF-8，不用 surrogateescape
        if "D" in st:
            dels.append(path)
        elif path.endswith("/"):
            for root, _, files in os.walk(os.path.join(ROOT, path)):
                for f in files:
                    full = os.path.join(root, f)
                    rel = os.path.relpath(full, ROOT).replace("\\", "/")
                    if not rel.startswith("keystore/") and not rel.startswith("build/"):
                        ups.append(rel)
        elif os.path.isfile(os.path.join(ROOT, path)):
            ups.append(path)
    return ups, dels


def main():
    ups, dels = collect()
    print("upload:", len(ups), "delete:", len(dels), flush=True)
    fails = []

    def do_up(rel):
        try:
            sha = get_sha(rel)
            put(rel, open(os.path.join(ROOT, rel), "rb").read(), sha)
            return None
        except Exception as e:
            return (rel, str(e)[:120])

    def do_del(rel):
        try:
            sha = get_sha(rel)
            if sha:
                delete(rel, sha)
            return None
        except Exception as e:
            return (rel, str(e)[:120])

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        for r in ex.map(do_up, ups):
            if r:
                fails.append(r)
        for r in ex.map(do_del, dels):
            if r:
                fails.append(r)
    print("DONE fails:", len(fails))
    for f in fails[:20]:
        print("  FAIL", f)


if __name__ == "__main__":
    main()
