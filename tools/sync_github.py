#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""快速同步工作区源码/图标/文档到 GitHub（照其他 app 的 upload_all_source.py 做法）。

★优化（解决之前并发 PUT 报 409、串行 GET+PUT 太慢）：
  1. 并发 GET 远端 sha（只读，可并发）筛出真正有变化的文件；
  2. 顺序 PUT + 0.12s 限速（写必须串行，避免 409 Conflict）；
  3. 用 git blob sha1 与远端 sha 比对，内容一致直接跳过；
  4. token 直读 Windows 凭据管理器，绝不弹 GitHub 账户选择窗口。
"""
import base64
import concurrent.futures
import hashlib
import json
import os
import subprocess
import sys
import time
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


def remote_sha(path):
    try:
        req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}?ref=main", headers=HDR)
        with urllib.request.urlopen(req, timeout=20) as r:
            return json.load(r).get("sha")
    except Exception:
        return None


def local_sha(data):
    return hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()


def put(path, data, sha):
    body = json.dumps({
        "message": f"upload {path}",
        "content": base64.b64encode(data).decode("ascii"),
        "branch": "main",
        **({"sha": sha} if sha else {}),
    }).encode("utf-8")
    req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}", data=body, method="PUT", headers=HDR)
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.status


def delete(path, sha):
    body = json.dumps({"message": f"remove {path}", "sha": sha, "branch": "main"}).encode("utf-8")
    req = urllib.request.Request(f"{API}/{urllib.parse.quote(path)}", data=body, method="DELETE", headers=HDR)
    with urllib.request.urlopen(req, timeout=30) as r:
        return r.status


def collect():
    raw = subprocess.check_output(["git", "status", "--porcelain", "-z"], cwd=ROOT)
    ups, dels = [], []
    for rec in raw.split(b"\0"):
        if not rec:
            continue
        st = rec[:2].decode("ascii")
        path = rec[3:].decode("utf-8")
        if "D" in st:
            dels.append(path)
        elif path.endswith("/"):
            for root, _, files in os.walk(os.path.join(ROOT, path)):
                for f in files:
                    full = os.path.join(root, f)
                    rel = os.path.relpath(full, ROOT).replace("\\", "/")
                    if rel.startswith(("keystore/", "build/", ".gradle/")):
                        continue
                    ups.append(rel)
        elif os.path.isfile(os.path.join(ROOT, path)) and not path.startswith("keystore/"):
            ups.append(path)
    return sorted(set(ups)), sorted(set(dels))


def main():
    ups, dels = collect()
    print(f"工作区变更：上传候选 {len(ups)} / 删除 {len(dels)}", flush=True)
    datas = {rel: open(os.path.join(ROOT, rel), "rb").read() for rel in ups}
    # 并发只读查远端 sha
    with concurrent.futures.ThreadPoolExecutor(max_workers=10) as ex:
        rshas = dict(zip(ups, ex.map(remote_sha, ups)))
    todo = [rel for rel in ups if rshas[rel] != local_sha(datas[rel])]
    print(f"实际需要上传 {len(todo)} 个（其余已一致跳过）", flush=True)
    ok = fail = 0
    for i, rel in enumerate(todo, 1):
        try:
            put(rel, datas[rel], rshas[rel])
            ok += 1
            time.sleep(0.12)
        except Exception as e:
            fail += 1
            print(f"  FAIL [{i}/{len(todo)}] {rel} {str(e)[:100]}", flush=True)
        if i % 30 == 0:
            print(f"  [{i}/{len(todo)}] ok={ok} fail={fail}", flush=True)
    for rel in dels:
        try:
            sha = remote_sha(rel)
            if sha:
                delete(rel, sha)
                time.sleep(0.1)
        except Exception as e:
            fail += 1
            print(f"  FAIL DEL {rel} {str(e)[:100]}", flush=True)
    print(f"完成：上传 {ok}、删除 {len(dels)}、失败 {fail}", flush=True)


if __name__ == "__main__":
    main()
