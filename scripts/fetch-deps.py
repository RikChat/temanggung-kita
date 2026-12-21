#!/usr/bin/env python3
"""Unduh dependensi yang gagal diambil Gradle (TLS proxy VM) ke local-maven via curl."""
import os, re, subprocess, sys
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "local-maven")
BASES = ["https://dl.google.com/dl/android/maven2",
         "https://repo.maven.apache.org/maven2",
         "https://plugins.gradle.org/m2"]

def fetch(coord):
    g, a, v = coord.split(":")
    path = f"{g.replace('.', '/')}/{a}/{v}"
    dest = os.path.join(ROOT, path)
    os.makedirs(dest, exist_ok=True)
    got = False
    for ext in ["pom", "module", "aar", "jar"]:
        fn = f"{a}-{v}.{ext}"
        target = os.path.join(dest, fn)
        if os.path.exists(target) and os.path.getsize(target) > 0:
            got = True; continue
        for base in BASES:
            r = subprocess.run(["curl", "-sfL", "-o", target + ".tmp", f"{base}/{path}/{fn}"],
                               capture_output=True)
            if r.returncode == 0 and os.path.exists(target + ".tmp") and os.path.getsize(target + ".tmp") > 0:
                os.rename(target + ".tmp", target); got = True; break
            elif os.path.exists(target + ".tmp"):
                os.remove(target + ".tmp")
    print(("OK " if got else "MISS ") + coord)
    return got

log = open(sys.argv[1]).read()
coords = sorted({c.rstrip(".") for c in
                 re.findall(r"Could not (?:resolve|find) ([\w.\-]+:[\w.\-]+:[\w.\-+]+)", log)})

def job(c):
    g, a, v = c.split(":")
    dest = os.path.join(ROOT, g.replace('.', '/'), a, v)
    existed = os.path.isdir(dest) and any(os.listdir(dest))
    return 1 if (fetch(c) and not existed) else 0

with ThreadPoolExecutor(max_workers=16) as ex:
    new = sum(ex.map(job, coords))
print(f"coords={len(coords)} new={new}")
