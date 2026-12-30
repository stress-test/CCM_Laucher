#!/usr/bin/env python3
"""Prepare a pinned, read-only dependency in the disposable Gradle build tree."""
from hashlib import sha256
from pathlib import Path
import os
import shutil
import subprocess
import urllib.request
from zipfile import ZipFile

tag = "1.1.7"
commit = "56194e3d317a407c452dfc243722877bf552cf83"
url = f"https://codeload.github.com/AngelAuraMC/Amethyst-Android/zip/refs/tags/{tag}"
archive = Path(os.environ.get("AMETHYST_SOURCE", "build/deps/engine.zip"))
if not archive.is_file():
    archive.parent.mkdir(parents=True, exist_ok=True)
    tmp = archive.with_suffix(".part")
    urllib.request.urlretrieve(url, tmp)
    tmp.replace(archive)
root = Path("app/build/generated/engine")
prefix = f"Amethyst-Android-{tag}/app_pojavlauncher/"
libraries = {"libs/ExagearApacheCommons.jar", "libs/gson-2.8.6.jar",
             "libs/exp4j-0.4.9-SNAPSHOT.jar"}
with ZipFile(archive) as z:
    if z.comment.decode() != commit:
        raise SystemExit("Unexpected upstream revision")
    inputs = {}
    for entry in z.namelist():
        if not entry.startswith(prefix) or entry.endswith("/"):
            continue
        rel = entry[len(prefix):]
        if rel.startswith(("src/main/java/", "src/main/res/")):
            rel = rel[len("src/main/"):]
        elif rel not in libraries:
            continue
        if ".." in Path(rel).parts or Path(rel).is_absolute() or rel in inputs:
            raise SystemExit("Invalid source path")
        inputs[rel] = z.read(entry)
# Verify the selected files, so a change to GitHub ZIP compression won't break builds.
digest = sha256()
for rel, data in sorted(inputs.items()):
    digest.update(rel.encode() + b"\0" + sha256(data).digest())
if digest.hexdigest() != "407957a2b74ce66f786babe9d7f97383e600f3eb84cabcbe96a4b3274777d69e":
    raise SystemExit("Amethyst source checksum mismatch: " + digest.hexdigest())
if root.exists():
    shutil.rmtree(root)
for rel, data in inputs.items():
    # Keep the base, Vietnamese, English and landscape resources in this distribution.
    if rel.startswith("res/values-") and not rel.startswith(
        ("res/values-vi/", "res/values-en-rGB/", "res/values-land/")
    ):
        continue
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)
patch = Path("patches/amethyst-1.1.7.patch").resolve()
subprocess.run(["patch", "--batch", "-F0", "-p1", "-i", str(patch)],
               cwd=root / "java", check=True)
print(f"Verified {len(inputs)} engine source files at {commit[:10]}")
