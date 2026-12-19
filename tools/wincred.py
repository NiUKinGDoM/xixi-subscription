#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""直接读 Windows 凭据管理器里的 GitHub token（绕过 Git Credential Manager，不弹选账户窗口）。"""
import ctypes
from ctypes import wintypes

advapi32 = ctypes.WinDLL("advapi32", use_last_error=True)


class FILETIME(ctypes.Structure):
    _fields_ = [("dwLowDateTime", wintypes.DWORD), ("dwHighDateTime", wintypes.DWORD)]


class CREDENTIAL(ctypes.Structure):
    _fields_ = [
        ("Flags", wintypes.DWORD),
        ("Type", wintypes.DWORD),
        ("TargetName", wintypes.LPWSTR),
        ("Comment", wintypes.LPWSTR),
        ("LastWritten", FILETIME),
        ("CredentialBlobSize", wintypes.DWORD),
        ("CredentialBlob", ctypes.POINTER(ctypes.c_byte)),
        ("Persist", wintypes.DWORD),
        ("AttributeCount", wintypes.DWORD),
        ("Attributes", ctypes.c_void_p),
        ("TargetAlias", wintypes.LPWSTR),
        ("UserName", wintypes.LPWSTR),
    ]


advapi32.CredReadW.argtypes = [wintypes.LPCWSTR, wintypes.DWORD, wintypes.DWORD,
                                ctypes.POINTER(ctypes.POINTER(CREDENTIAL))]
advapi32.CredReadW.restype = wintypes.BOOL
advapi32.CredFree.argtypes = [ctypes.POINTER(CREDENTIAL)]


def read(target="git:https://github.com"):
    cred_ptr = ctypes.POINTER(CREDENTIAL)()
    ok = advapi32.CredReadW(target, 1, 0, ctypes.byref(cred_ptr))  # 1 = CRED_TYPE_GENERIC
    if not ok:
        return None
    try:
        c = cred_ptr.contents
        raw = ctypes.string_at(c.CredentialBlob, c.CredentialBlobSize)
        # GCM 存的 blob 一般是 UTF-16LE，也可能是 UTF-8
        for enc in ("utf-16-le", "utf-8"):
            try:
                s = raw.decode(enc).strip("\x00")
                if s and all(ch.isprintable() for ch in s):
                    return s
            except UnicodeDecodeError:
                continue
        return None
    finally:
        advapi32.CredFree(cred_ptr)


if __name__ == "__main__":
    tok = read()
    print("读取成功, token 长度:", len(tok) if tok else "失败")
