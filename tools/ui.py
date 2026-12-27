"""Tiny ADB UI-automation helper for the MuMu test pass (not part of the app)."""
from __future__ import annotations

import base64
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

# Defaults target the MuMu test instance; override for other devices
# (e.g. SHJ_SERIAL=emulator-5554 with the Android SDK adb).
ADB = os.environ.get("SHJ_ADB", r"C:\Program Files\Netease\MuMu\nx_main\adb.exe")
SERIAL = os.environ.get("SHJ_SERIAL", "127.0.0.1:7555")


def adb(*args: str, binary: bool = False):
    cmd = [ADB, "-s", SERIAL, *args]
    res = subprocess.run(cmd, capture_output=True)
    if res.returncode != 0:
        raise RuntimeError(res.stderr.decode("utf-8", "replace"))
    return res.stdout if binary else res.stdout.decode("utf-8", "replace")


def dump():
    for _ in range(3):
        out = adb("shell", "uiautomator dump /sdcard/window.xml >/dev/null 2>&1; cat /sdcard/window.xml")
        if "<hierarchy" in out:
            break
        time.sleep(0.5)
    else:
        raise RuntimeError("uiautomator dump failed")
    start = out.index("<?xml")
    end = out.rindex("</hierarchy>") + len("</hierarchy>")
    return ET.fromstring(out[start:end])


def bounds(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib["bounds"])
    return tuple(map(int, m.groups()))


def center(node):
    x1, y1, x2, y2 = bounds(node)
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(query, exact=False, desc=False, contains=False):
    nodes = []
    for n in dump().iter("node"):
        val = n.attrib.get("content-desc" if desc else "text", "")
        if not val:
            continue
        ok = (val == query) if exact else (query in val if contains or desc else query in val)
        if ok:
            nodes.append(n)
    return nodes


def tap_node(node):
    adb("shell", "input", "tap", str(center(node)[0]), str(center(node)[1]))


def main():
    cmd = sys.argv[1]
    if cmd == "ls":
        for n in dump().iter("node"):
            text = n.attrib.get("text", "")
            desc = n.attrib.get("content-desc", "")
            cls = n.attrib.get("class", "").split(".")[-1]
            if text or desc:
                print(f"{cls:12} text={text!r} desc={desc!r} click={n.attrib.get('clickable')} bounds={n.attrib['bounds']}")
    elif cmd == "tap":
        q = sys.argv[2]
        desc = len(sys.argv) > 3 and sys.argv[3] == "desc"
        nodes = find(q, desc=desc)
        if not nodes:
            raise SystemExit(f"not found: {q}")
        print("tap", q, bounds(nodes[0]), center(nodes[0]))
        tap_node(nodes[-1] if len(sys.argv) > 4 and sys.argv[4] == "last" else nodes[0])
    elif cmd == "tapxy":
        adb("shell", "input", "tap", sys.argv[2], sys.argv[3])
    elif cmd == "type":
        text = sys.argv[2]
        b64 = base64.b64encode(text.encode("utf-8")).decode("ascii")
        adb("shell", "am", "broadcast", "-a", "ADB_INPUT_B64", "--es", "msg", b64)
    elif cmd == "key":
        adb("shell", "input", "keyevent", sys.argv[2])
    elif cmd == "swipe":
        adb("shell", "input", "swipe", *sys.argv[2:6], "350")
    elif cmd == "shot":
        path = sys.argv[2]
        data = adb("exec-out", "screencap", "-p", binary=True)
        with open(path, "wb") as f:
            f.write(data)
        print("saved", path)
    else:
        raise SystemExit("unknown command")


if __name__ == "__main__":
    main()
