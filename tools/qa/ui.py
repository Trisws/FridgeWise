"""Tiny adb UI driver used for the agent-run manual QA (docs/05-testing.md section 4).

Works on any machine with adb (Android SDK platform-tools) and a booted emulator/device.
ADB is found via $ANDROID_HOME / $ANDROID_SDK_ROOT / %LOCALAPPDATA%\\Android\\Sdk, else `adb` on PATH.
Run with: python -I tools/qa/ui.py <command> ...   (Python 3.8+, no packages needed)

Commands:
  dump                    list visible nodes: flags (C=clickable X=checked F=focused), class, bounds, text, content-desc
  find <text>             same, filtered by text / content-desc (case-insensitive substring)
  tap <text>              tap the centre of the first node matching <text>
  tapn <n> <text>         tap the n-th (0-based) match
  xy <x> <y>              tap pixel coordinates
  set <label> <value>     fill the text field whose label contains <label> (ASCII value only; empty value clears)
  type <ascii text>       type into the focused field
  key <KEYNAME>           key event, e.g. BACK, ENTER, DEL
  hidekb                  close the soft keyboard if it is open
  shot <name>             screenshot to docs/qa-screenshots/<name>.png
  counters                print the 4 dashboard counters
  sleep <seconds>
  script <file>           run one command per line from a UTF-8 file ('#' comments, shell-style quoting)

Gotchas (learned the hard way):
  * adb cannot type accented Vietnamese characters; use ASCII values. Match UI text with the accents in a UTF-8 *file*
    (script/Write tool) - do not pass accented strings through a Git Bash heredoc, they get corrupted.
  * Some labels exist twice (the "Them thuc pham" button and the FAB; counter cards and status chips share text).
    Use `xy` for those (FAB centre on a 1080x2400 screen is about 804,2221).
  * `dump` takes ~2 s; a Long snackbar lasts ~10 s, so do not interleave dumps when timing a snackbar.
"""
import os
import re
import shlex
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SHOTS = os.path.join(REPO_ROOT, "docs", "qa-screenshots")


def find_adb():
    exe = "adb.exe" if os.name == "nt" else "adb"
    roots = [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT")]
    if os.environ.get("LOCALAPPDATA"):
        roots.append(os.path.join(os.environ["LOCALAPPDATA"], "Android", "Sdk"))
    for root in roots:
        if root:
            p = os.path.join(root, "platform-tools", exe)
            if os.path.exists(p):
                return p
    return "adb"


ADB = find_adb()


def adb(*args, binary=False):
    r = subprocess.run([ADB, *args], capture_output=True)
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def nodes():
    out = ""
    for _ in range(3):
        out = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        i, j = out.find("<?xml"), out.rfind("</hierarchy>")
        if i >= 0 and j > 0:
            root = ET.fromstring(out[i:j + len("</hierarchy>")])
            res = []
            for n in root.iter("node"):
                b = re.findall(r"\d+", n.get("bounds", ""))
                if len(b) != 4:
                    continue
                res.append(dict(
                    text=n.get("text", ""), desc=n.get("content-desc", ""),
                    cls=n.get("class", "").split(".")[-1], click=n.get("clickable") == "true",
                    checked=n.get("checked"), focused=n.get("focused") == "true",
                    b=tuple(map(int, b))))
            return res
        time.sleep(1)
    raise RuntimeError("ui dump failed: " + out[:200])


def show(ns):
    for n in ns:
        if not (n["text"] or n["desc"] or n["click"]):
            continue
        flags = ("C" if n["click"] else "-") + ("X" if n["checked"] == "true" else "-") + ("F" if n["focused"] else "-")
        print(f'{flags} {n["cls"][:12]:12} {n["b"]} text={n["text"]!r} desc={n["desc"]!r}')


def match(ns, q):
    q = q.lower()
    return [n for n in ns if q in n["text"].lower() or q in n["desc"].lower()]


def tap_node(n):
    x1, y1, x2, y2 = n["b"]
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def run(cmd, *a):
    a = list(a)
    if cmd == "dump":
        show(nodes())
    elif cmd == "find":
        show(match(nodes(), " ".join(a)))
    elif cmd in ("tap", "tapn"):
        idx = int(a.pop(0)) if cmd == "tapn" else 0
        ms = match(nodes(), " ".join(a))
        if len(ms) <= idx:
            raise RuntimeError(f"no match for {' '.join(a)!r} (found {len(ms)})")
        tap_node(ms[idx])
        print("tapped", ms[idx]["text"] or ms[idx]["desc"], ms[idx]["b"])
    elif cmd == "set":
        label, value = a[0], " ".join(a[1:])
        ns = nodes()
        lab = match(ns, label)
        if not lab:
            raise RuntimeError(f"no label {label!r}")
        lx1, ly1, lx2, ly2 = lab[0]["b"]
        fields = [n for n in ns if n["cls"] == "EditText"
                  and n["b"][0] <= lx1 and n["b"][1] <= ly1 and n["b"][2] >= lx2 and n["b"][3] >= ly2]
        if not fields:
            raise RuntimeError(f"no field around {label!r}")
        tap_node(fields[0])
        time.sleep(0.4)
        adb("shell", "input", "keycombination", "113", "29")  # CTRL+A
        adb("shell", "input", "keyevent", "KEYCODE_DEL")
        if value:
            adb("shell", "input", "text", value.replace(" ", "%s"))
        print("set", label, "=", value)
    elif cmd == "hidekb":
        if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
    elif cmd == "xy":
        adb("shell", "input", "tap", a[0], a[1])
    elif cmd == "type":
        adb("shell", "input", "text", " ".join(a).replace(" ", "%s"))
    elif cmd == "key":
        adb("shell", "input", "keyevent", "KEYCODE_" + a[0])
    elif cmd == "shot":
        os.makedirs(SHOTS, exist_ok=True)
        p = os.path.join(SHOTS, a[0] + ".png")
        with open(p, "wb") as f:
            f.write(adb("exec-out", "screencap", "-p", binary=True))
        print(p)
    elif cmd == "sleep":
        time.sleep(float(a[0]))
    elif cmd == "counters":
        print(" | ".join(n["desc"] for n in nodes() if re.match(r"^\d+ ", n["desc"])))
    else:
        raise SystemExit(f"unknown command {cmd!r}; see the docstring")
    time.sleep(0.6)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    if sys.argv[1] == "script":
        with open(sys.argv[2], encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if line and not line.startswith("#"):
                    print(">", line)
                    run(*shlex.split(line))
        return
    run(*sys.argv[1:])


if __name__ == "__main__":
    main()
