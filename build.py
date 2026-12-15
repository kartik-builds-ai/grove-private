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
    compile_java(classes, "src/Main.java", "src/Book.java", libraries=("-classpath", api))
    run("jar", "cf", tmp / "app.jar", "-C", classes, ".")
    run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8",
        "--lib", api, "--min-api", "26", "--output", tmp / "dex.zip", tmp / "app.jar")
    raw = tmp / "raw.apk"
    run(tools / ("aapt2" + exe), "link", "-I", api, "--manifest", "AndroidManifest.xml", "-o", raw)
    with zipfile.ZipFile(raw, "a") as target, zipfile.ZipFile(tmp / "dex.zip") as dex:
        target.writestr("classes.dex", dex.read("classes.dex"))
    Path("build").mkdir(exist_ok=True)
    output = Path("build/grove-unsigned.apk")
    run(tools / ("zipalign" + exe), "-f", "4", raw, output)
    run(tools / ("aapt2" + exe), "dump", "permissions", output)


with tempfile.TemporaryDirectory() as folder:
    tmp = Path(folder)
    compile_java(tmp / "tests", "src/Book.java", "tests/Test.java")
    run("java", "-ea", "-cp", tmp / "tests", "in.grove.privatefolio.Test")
    if "--apk" in sys.argv:
        package(tmp)
