"""Run the financial model tests and optionally package an unsigned Android APK."""
from pathlib import Path
import os
import subprocess
import sys
import tempfile
import zipfile

os.chdir(Path(__file__).resolve().parent)


def run(*args):
    subprocess.run(args, check=True)


def compile_java(dest, *files, libraries=()):
    run("javac", "-encoding", "UTF-8", "--release", "8", *libraries, "-d", dest, *files)


def package(tmp):
    sdk = Path(os.getenv("ANDROID_HOME", "."))
    tools = Path(os.getenv("BUILD_TOOLS", sdk / "build-tools/35.0.1"))
    api = Path(os.getenv("ANDROID_JAR", sdk / "platforms/android-35/android.jar"))
    exe = ".exe" if os.name == "nt" else ""
    if not api.is_file() or not tools.is_dir():
        sys.exit("Set ANDROID_HOME or supply ANDROID_JAR and BUILD_TOOLS.")
    classes = tmp / "app"
    compile_java(classes, "src/Main.java","src/Discovery.java","src/SafeData.java","src/Vault.java","src/Plot.java","src/Inbox.java","src/Sip.java","src/Pulse.java","src/Ledger.java","src/Coach.java","src/Steps.java","src/Cycle.java","src/Insights.java","src/Market.java","src/Bank.java","src/Series.java","src/Bell.java", "src/Book.java","src/Review.java","src/Groww.java","src/Performance.java", libraries=("-classpath", api))
    run("jar", "cf", tmp / "app.jar", "-C", classes, ".")
    run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8",
        "--lib", api, "--min-api", "26", "--output", tmp / "dex.zip", tmp / "app.jar")
    run(tools / ("aapt2"+exe),"compile","--dir","res","-o",tmp/"res.zip")
    raw = tmp / "raw.apk"
    run(tools / ("aapt2" + exe), "link", "-I", api, "--manifest", "AndroidManifest.xml", "-o", raw,tmp/"res.zip")
    with zipfile.ZipFile(raw, "a") as target, zipfile.ZipFile(tmp / "dex.zip") as dex:
        target.writestr("classes.dex", dex.read("classes.dex"))
        target.write("assets/discover.tsv", "assets/discover.tsv", compress_type=zipfile.ZIP_DEFLATED)
    Path("build").mkdir(exist_ok=True)
    output = Path("build/grove-unsigned.apk")
    run(tools / ("zipalign" + exe), "-f", "4", raw, output)
    run(tools / ("aapt2" + exe), "dump", "permissions", output)


import xml.etree.ElementTree as ET
manifest = ET.parse("AndroidManifest.xml")
permissions = {item.attrib["{http://schemas.android.com/apk/res/android}name"]
               for item in manifest.findall("uses-permission")}
if "android.permission.USE_BIOMETRIC" not in permissions or "android.permission.INTERNET" in permissions:
    sys.exit("Unexpected biometric or network permission configuration")

import research
research.demo()
with tempfile.TemporaryDirectory() as folder:
    tmp = Path(folder)
    core = [p for p in sorted(Path("src").glob("*.java"))
            if p.stem not in {"Main", "Plot", "Bell", "Vault"}]
    tests = sorted(Path("tests").glob("*.java"))
    compile_java(tmp / "tests", *core, *tests)
    for test in tests:
        run("java", "-ea", "-cp", tmp / "tests", "in.grove.privatefolio." + test.stem)
    print(f"{len(tests)} test programs passed", flush=True)
    if "--apk" in sys.argv:
        package(tmp)
