"""Refresh the approved clean ROM with signed KeyShell and keypad APKs offline."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import runpy
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
BASE_SHA256 = "781d974523b95f695e28188c347eb1e5ff2644bb4fe86d58c4d9f662e8fabf36"
SIGNER_SHA256 = "a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc"
PACKAGES = (
    ("ro.leo.visual", "/priv-app/LeoVisual/LeoVisual.apk"),
    ("ro.leo.keypad", "/app/LeoKeypad/LeoKeypad.apk"),
)


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def linux(path):
    return "/mnt/" + path.resolve().drive[0].lower() + path.resolve().as_posix()[2:]


def build(args):
    approved = runpy.run_path(str(ROOT / "install-recovery-bundle.py"))
    check_metadata = runpy.run_path(str(ROOT / "prepare-clean-system.py"))["verify_metadata"]
    tool = runpy.run_path(str(ROOT / "build-pocket-apps-windows.py"))["only_tool"]
    java = tool("jdk/*/bin/java.exe")
    android = tool("build-tools/*/aapt.exe").parent

    def run(*command):
        return subprocess.check_output(command, encoding="utf-8", stderr=subprocess.STDOUT, timeout=120)

    def wsl(*command):
        return run("wsl", "-d", args.wsl, "--", *command)

    if args.output.exists() or args.output.suffix.lower() != ".zip":
        raise ValueError("Choose a new output ZIP")
    if digest(args.base) != BASE_SHA256:
        raise ValueError("Expected the published 16 November clean ROM")
    base = approved["verify"](args.base)
    if base["schema"] != 2:
        raise ValueError("The base must include the approved blank Userdata image")
    args.output.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="keyshell-rom-", dir=args.output.parent) as tmp:
        work = Path(tmp)
        system, label = work / "system.img", work / "file-label"
        label.write_bytes(b"u:object_r:system_file:s0\0")
        overlays = []
        with zipfile.ZipFile(args.base) as source:
            with source.open("images/system.img") as image, system.open("xb") as target:
                shutil.copyfileobj(image, target, 1024 * 1024)
            for (package, path), apk in zip(PACKAGES, (args.visual, args.keypad)):
                identity = run(android / "aapt.exe", "dump", "badging", apk)
                signature = run(java, "-jar", android / "lib/apksigner.jar", "verify", "--print-certs", apk)
                if f"package: name='{package}'" not in identity or SIGNER_SHA256 not in signature:
                    raise ValueError(f"Unexpected APK identity or signature for {package}")
                recipe = work / "overlay.debugfs"
                recipe.write_text(
                    f'rm {path}\nwrite "{linux(apk)}" {path}\n'
                    f"set_inode_field {path} mode 0100644\n"
                    f"set_inode_field {path} uid 0\nset_inode_field {path} gid 0\n"
                    f'ea_set -f "{linux(label)}" {path} security.selinux\n',
                    encoding="utf-8", newline="\n",
                )
                wsl("debugfs", "-w", "-f", linux(recipe), linux(system))
                readback = work / f"{package}.apk"
                wsl("debugfs", "-R", f'dump {path} "{linux(readback)}"', linux(system))
                check_metadata(wsl("debugfs", "-R", f"stat {path}", linux(system)), 0o644)
                apk_hash = digest(apk)
                if digest(readback) != apk_hash:
                    raise ValueError(f"System readback mismatch for {package}")
                overlays.append({"package": package, "path": "/system" + path, "sha256": apk_hash})
            wsl("e2fsck", "-f", "-n", linux(system))
            print("System filesystem and both embedded APKs verified.", flush=True)

            members = dict(base["files"])
            readme = (
                "KeyShell ROM, Android 8.1 · Nokia 6300 4G TA-1286 / device ID 695d\n\n"
                "Copy this ZIP to LeoRecovery/packages/ on microSD. Open the matching\n"
                "KeyShell Recovery and select Install > Install from SD > Android + KeyShell.\n"
                "Install to eMMC performs a clean installation and erases internal data.\n"
                "Prepare on microSD creates a separate Android profile.\n"
                "The internal install requires the original verified backup images on the card.\n"
                "Boot and empty Userdata come from the approved clean ROM.\n"
                "Packaged and checked offline. Hardware installation of this ZIP is pending.\n"
            ).encode()
            members["images/system.img"] = {"bytes": system.stat().st_size, "sha256": digest(system)}
            members["README.txt"] = {"bytes": len(readme), "sha256": hashlib.sha256(readme).hexdigest()}
            metadata = {
                "format": base["format"], "schema": 2, "serial": base["serial"],
                "private": True, "version": base["version"],
                "source_commit": run("git", "-C", str(ROOT.parent), "rev-parse", "HEAD").strip(),
                "clean_base_sha256": BASE_SHA256, "overlays": overlays,
                "hardware_flash_validated": False, "files": members,
            }
            approved["validate_manifest"](metadata)
            result = work / args.output.name
            with zipfile.ZipFile(result, "x", zipfile.ZIP_DEFLATED, compresslevel=4) as archive:
                for name, info in sorted(members.items()):
                    if name == "images/system.img":
                        archive.write(system, name)
                    elif name == "README.txt":
                        archive.writestr(name, readme)
                    else:
                        with source.open(name) as original, archive.open(
                            name, "w", force_zip64=info["bytes"] > zipfile.ZIP64_LIMIT
                        ) as copied:
                            shutil.copyfileobj(original, copied, 1024 * 1024)
                archive.writestr("manifest.json", json.dumps(metadata, indent=2) + "\n")
        approved["verify"](result)
        checksum = digest(result)
        result.rename(args.output)
    print(f"{checksum}  {args.output}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for option in ("base", "visual", "keypad", "output"):
        parser.add_argument("--" + option, required=True, type=Path)
    parser.add_argument("--wsl", default="Debian")
    build(parser.parse_args())
