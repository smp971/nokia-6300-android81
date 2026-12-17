"""Rebuild a pinned Leo Settings APK with an incremental source patch."""

import argparse
import hashlib
import re
import subprocess
import tempfile
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
TOOLS = ROOT / "output/windows-build-tools"
BASELINE_SHA256 = "ed5bc737ed0d2d744219f59587d87e14cade279d1407dc0d37d4b1eb1ccd7cb8"
WIFI_BASELINE_SHA256 = "a4a9062154e931622ce67dbf8076f5365e9f5b6781de821b6db8acf98a271e10"


def run(*command):
    return subprocess.check_output([str(arg) for arg in command], text=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--wifi-keypad", action="store_true")
    args = parser.parse_args()
    baseline, output = args.baseline.resolve(), args.output.resolve()
    expected = WIFI_BASELINE_SHA256 if args.wifi_keypad else BASELINE_SHA256
    if hashlib.sha256(baseline.read_bytes()).hexdigest() != expected:
        parser.error("expected the verified Leo Settings keypad APK")
    if baseline == output:
        parser.error("choose a different output path")

    java = next(TOOLS.glob("jdk/*/bin/java.exe"))
    build_tools = next(TOOLS.glob("build-tools/*/zipalign.exe")).parent
    signer = (java, "-jar", build_tools / "lib/apksigner.jar")
    pattern = r"Signer #\d+ certificate SHA-256 digest: ([a-f0-9]+)"
    baseline_cert = re.findall(pattern, run(*signer, "verify", "--print-certs", baseline))
    jars = [TOOLS / name for name in ("dexlib2.jar", "guava.jar", "jsr305.jar")]
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as directory:
        work = Path(directory)
        cp = ";".join(map(str, [work, *jars]))
        patch = "PatchSettingsWifi" if args.wifi_keypad else "PatchSettingsOemLock"
        javac = java.with_name("javac.exe")
        sources = ROOT / "framework-keypad"
        run(javac, "-cp", cp, "-d", work, sources / (patch + ".java"))
        patch_args = []
        if args.wifi_keypad:
            classes = work / "classes"
            classes.mkdir()
            sdk = next(TOOLS.glob("platform/*/android.jar"))
            run(javac, "-source", "1.8", "-target", "1.8", "-encoding", "UTF-8",
                "-bootclasspath", sdk, "-d", classes, sources / "WifiKeypadNavigation.java",
                sources / "LeoKeypadNavigation.java")
            helper = work / "helper.dex"
            run(java, "-jar", build_tools / "lib/dx.jar", "--dex", "--output=" + str(helper), classes)
            patch_args.append(helper)
        unsigned, aligned, signed = (work / name for name in ("unsigned.apk", "aligned.apk", "signed.apk"))
        with ZipFile(baseline) as original, ZipFile(unsigned, "w") as candidate:
            dex = Path(original.extract("classes.dex", work))
            changed = work / "classes-patched.dex"
            run(java, "-Xmx1024m", "-cp", cp, patch, dex, *patch_args, changed)
            for entry in original.infolist():
                if not entry.filename.startswith("META-INF/"):
                    data = changed.read_bytes() if entry.filename == "classes.dex" else original.read(entry)
                    candidate.writestr(entry, data)
        run(build_tools / "zipalign.exe", "-f", "4", unsigned, aligned)
        run(*signer, "sign", "--key", TOOLS / "platform.pk8", "--cert", TOOLS / "platform.x509.pem",
            "--out", signed, aligned)
        if len(baseline_cert) != 1 or re.findall(pattern, run(*signer, "verify", "--print-certs", signed)) != baseline_cert:
            raise RuntimeError("Settings signing certificate changed")
        with ZipFile(baseline) as original, ZipFile(signed) as candidate:
            entries = [name for name in original.namelist()
                       if name != "classes.dex" and not name.startswith("META-INF/")]
            if any(original.read(name) != candidate.read(name) for name in entries):
                raise RuntimeError("Settings resources changed")
        signed.replace(output)
    print(f"{hashlib.sha256(output.read_bytes()).hexdigest()}  {output}")


if __name__ == "__main__":
    main()
