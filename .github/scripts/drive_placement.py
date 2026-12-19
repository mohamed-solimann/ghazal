#!/usr/bin/env python3
"""Drives the real placement test on the emulator and records where the course starts.

It answers every question correctly (the answer key is read from the course inside the APK),
then taps the button the result screen offers and screenshots the home screen afterwards.
"""
import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APK = sys.argv[1] if len(sys.argv) > 1 else "app/build/outputs/apk/debug/app-debug.apk"
OUT = sys.argv[2] if len(sys.argv) > 2 else "shots"
PKG = "com.ghazal.app"


def sh(cmd):
    return subprocess.run(cmd, shell=True, capture_output=True, text=True)


def shot(name):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "wb") as f:
        f.write(subprocess.run(f"adb exec-out screencap -p", shell=True, capture_output=True).stdout)
    print("shot", name)


def dump():
    for _ in range(6):
        sh("adb shell uiautomator dump /sdcard/ui.xml")
        sh("adb pull /sdcard/ui.xml /tmp/ui.xml")
        try:
            return ET.parse("/tmp/ui.xml")
        except Exception:
            time.sleep(1.0)
    return None


def centre(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
    if not m:
        return None
    x1, y1, x2, y2 = (int(v) for v in m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def texts(tree):
    if tree is None:
        return []
    return [(n.get("text") or "").strip() for n in tree.iter("node") if (n.get("text") or "").strip()]


def tap_text(target, exact=True, timeout=12.0):
    end = time.time() + timeout
    while time.time() < end:
        tree = dump()
        for n in (tree.iter("node") if tree is not None else []):
            t = (n.get("text") or "").strip()
            hit = (t == target) if exact else (target in t)
            if hit:
                c = centre(n)
                if c:
                    sh(f"adb shell input tap {c[0]} {c[1]}")
                    time.sleep(0.7)
                    return t
        time.sleep(0.6)
    return None


def answer_key():
    raw = subprocess.run(f"unzip -p {APK} assets/course.json", shell=True, capture_output=True, text=True).stdout
    course = json.loads(raw)
    level = course["levels"][0]
    key = []
    for unit in sorted(level["units"], key=lambda u: u["num"]):
        pool = [q for lesson in unit["lessons"] for q in lesson["quiz"] if len(q["opts"]) >= 2]
        for q in pool[:2]:
            key.append((unit["num"], q["opts"][q["a"]]))
    return key


def main():
    key = answer_key()
    print("questions:", len(key), "last unit:", key[-1][0] if key else None)

    sh(f"adb shell pm clear {PKG}")
    time.sleep(1)
    sh(f"adb shell am start -n {PKG}/.MainActivity")
    time.sleep(4)
    shot("run_intro.png")

    if tap_text("ابدأ الاختبار") is None:
        print("FAIL: start button not found; screen texts:", texts(dump())[:20])
        return 1
    time.sleep(1.5)

    for i, (unit, correct) in enumerate(key):
        if tap_text(correct) is None:
            print(f"FAIL: option {correct!r} (unit {unit}) not found at question {i + 1}")
            print("screen texts:", texts(dump())[:30])
            shot("run_stuck.png")
            return 1
        nxt = "شوف النتيجة" if i == len(key) - 1 else "التالي"
        if tap_text(nxt) is None:
            print(f"FAIL: {nxt!r} not found after question {i + 1}; texts:", texts(dump())[:30])
            shot("run_stuck.png")
            return 1
        print(f"answered {i + 1}/{len(key)} (unit {unit})")

    time.sleep(1.5)
    shot("run_result.png")
    result_texts = texts(dump())
    named = None
    for t in result_texts:
        m = re.match(r"^ابدأ من الوحدة (\d+)$", t)
        if m:
            named = int(m.group(1))
    print("RESULT_UNIT:", named)
    print("result screen:", result_texts[:20])

    if named is None:
        print("FAIL: no start-unit button on the result screen")
        return 1
    if tap_text(f"ابدأ من الوحدة {named}") is None:
        print("FAIL: could not tap the start button")
        return 1
    # after the test the app asks for a field, then lands on home
    for _ in range(3):
        time.sleep(1.5)
        t = texts(dump())
        if any("أهلاً بيك" in x for x in t):
            break
        if any("مجالك إيه" in x for x in t):
            tap_text("الاتصالات والشبكات", timeout=6)
            for _ in range(3):
                sh("adb shell input swipe 160 520 160 200 260")
                time.sleep(0.5)
            tap_text("ابدأ بمجالي", timeout=6)
    time.sleep(2.0)
    shot("run_home.png")
    home = texts(dump())
    print("home screen:", home[:25])

    want = f"الوحدة {named}"
    ok = any(want in t for t in home)
    print("HOME_SHOWS:", "yes" if ok else "no", "->", want)
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
