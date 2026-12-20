#!/usr/bin/env python3
"""Drives the daily goal, the streak and the reminder on the emulator."""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

OUT = sys.argv[1] if len(sys.argv) > 1 else "shots"
PKG = "com.ghazal.app"


def sh(cmd):
    return subprocess.run(cmd, shell=True, capture_output=True, text=True)


def shot(name):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "wb") as f:
        f.write(subprocess.run("adb exec-out screencap -p", shell=True, capture_output=True).stdout)
    print("shot", name)


def dump():
    for _ in range(5):
        sh("adb shell uiautomator dump /sdcard/ui.xml")
        sh("adb pull /sdcard/ui.xml /tmp/ui.xml")
        try:
            return ET.parse("/tmp/ui.xml")
        except Exception:
            time.sleep(1)
    return None


def texts(tree=None):
    t = tree if tree is not None else dump()
    if t is None:
        return []
    return [(n.get("text") or "").strip() for n in t.iter("node") if (n.get("text") or "").strip()]


def centre(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def tap_node(match, timeout=8):
    end = time.time() + timeout
    while time.time() < end:
        tree = dump()
        for n in (tree.iter("node") if tree is not None else []):
            if match(n):
                c = centre(n)
                if c:
                    sh(f"adb shell input tap {c[0]} {c[1]}")
                    time.sleep(0.8)
                    return True
        time.sleep(0.5)
    return False


def main():
    sh(f"adb shell pm clear {PKG}")
    sh("adb shell pm grant com.ghazal.app android.permission.POST_NOTIFICATIONS")
    time.sleep(1)

    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen home")
    time.sleep(5)
    shot("goal_zero.png")
    print("start:", texts()[:8])

    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen lesson")
    print("studying 70s in a lesson ...")
    time.sleep(70)
    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen home")
    time.sleep(4)
    shot("goal_after_study.png")
    print("after study:", texts()[:8])

    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen home --ei studySeconds 600")
    time.sleep(4)
    shot("goal_done.png")
    t = texts()
    print("after goal:", t[:8])

    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen profile")
    time.sleep(4)
    on = tap_node(lambda n: n.get("class", "").endswith("Switch"))
    print("reminder switch tapped:", on)
    time.sleep(1)
    shot("reminder_settings.png")
    print("settings:", [x for x in texts() if "تذكير" in x or "هنفكّرك" in x or "مقفول" in x])

    sh(f"adb shell am start -n {PKG}/.MainActivity --es screen home --ei remindInSec 45")
    print("waiting for the reminder ...")
    time.sleep(55)
    sh("adb shell cmd statusbar expand-notifications")
    time.sleep(2)
    shot("reminder_notification.png")
    sh("adb shell dumpsys notification --noredact | grep -A3 com.ghazal.app | head -20 > /tmp/notif.txt")
    print(sh("cat /tmp/notif.txt").stdout[:600])
    return 0


if __name__ == "__main__":
    sys.exit(main())
