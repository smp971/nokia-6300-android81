"""Refresh the approved clean ROM with signed KeyShell runtime components offline."""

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
PLATFORM_SHA256 = "c8a2e9bccf597c2fb6dc66bee293fc13f2fc47ec77bc6b2b0d52c11f51192ab8"
WAKE_BOOT_SHA256 = "434ec1381679d00e1c284897b5411e7c720491bd6ddfa933c7619f22dbbffeb5"
WAKE_HELPER_SHA256 = "0f68f6544f3d95d4e23ee6a87f2b417170c404e44e570d9a3f73f176fbfc0d5a"
VM_BMS_SHA256 = "c2a48403953f24fdac51428faf3cf9dc321d28e46527b5144213914f3ee32918"
VM_BMS_INIT = ROOT / "device/nokia/leo/init.leo.vm-bms.rc"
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
    if bool(args.wake_boot) != bool(args.wake_helper):
        raise ValueError("Supply the keypad wake boot and helper together")
    if args.wake_boot and (
        digest(args.wake_boot) != WAKE_BOOT_SHA256 or digest(args.wake_helper) != WAKE_HELPER_SHA256
    ):
        raise ValueError("Unexpected keypad wake boot or helper")
    if args.vm_bms and digest(args.vm_bms) != VM_BMS_SHA256:
        raise ValueError("Expected the original VM-BMS binary from the verified TA-1286 stock system")
    args.output.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="keyshell-rom-", dir=args.output.parent) as tmp:
        work = Path(tmp)
        system, label = work / "system.img", work / "file-label"
        label.write_bytes(b"u:object_r:system_file:s0\0")
        overlays = []
        with zipfile.ZipFile(args.base) as source:
            with source.open("images/system.img") as image, system.open("xb") as target:
                shutil.copyfileobj(image, target, 1024 * 1024)

            def write(path, artifact, mode=0o644, new_dir=False):
                directory = path.rsplit("/", 1)[0]
                prepare = (
                    f'mkdir {directory}\nset_inode_field {directory} mode 040755\n'
                    f'ea_set -f "{linux(label)}" {directory} security.selinux\n'
                    if new_dir else f"rm {path}\n"
                )
                recipe = work / "overlay.debugfs"
                recipe.write_text(
                    prepare + f'write "{linux(artifact)}" {path}\n'
                    f"set_inode_field {path} mode 0{0o100000 | mode:o}\n"
                    f"set_inode_field {path} uid 0\nset_inode_field {path} gid 0\n"
                    f'ea_set -f "{linux(label)}" {path} security.selinux\n',
                    encoding="utf-8", newline="\n",
                )
                wsl("debugfs", "-w", "-f", linux(recipe), linux(system))
                readback = work / "readback"
                readback.unlink(missing_ok=True)
                wsl("debugfs", "-R", f'dump {path} "{linux(readback)}"', linux(system))
                check_metadata(wsl("debugfs", "-R", f"stat {path}", linux(system)), mode)
                expected = digest(artifact)
                if digest(readback) != expected:
                    raise ValueError(f"System readback mismatch for {path}")
                return {"path": "/system" + path, "sha256": expected}

            def install_apk(package, path, apk, signer, new_dir=False):
                identity = run(android / "aapt.exe", "dump", "badging", apk)
                signature = run(java, "-jar", android / "lib/apksigner.jar", "verify", "--print-certs", apk)
                if f"package: name='{package}'" not in identity or signer not in signature:
                    raise ValueError(f"Unexpected APK identity or signature for {package}")
                overlays.append({"package": package, **write(path, apk, new_dir=new_dir)})

            for (package, path), apk in zip(PACKAGES, (args.visual, args.keypad)):
                install_apk(package, path, apk, SIGNER_SHA256)
            if args.settings:
                install_apk("com.android.settings", "/priv-app/Settings/Settings.apk",
                            args.settings, PLATFORM_SHA256)
            if args.chooser:
                manifest = run(android / "aapt.exe", "dump", "xmltree", args.chooser, "AndroidManifest.xml")
                if not re.search(r'android:targetPackage\([^)]*\)="android"', manifest):
                    raise ValueError("Expected the Android chooser resource overlay")
                install_apk("ro.leo.keypad.chooser", "/vendor/overlay/KeyShellChooser/KeyShellChooser.apk",
                            args.chooser, PLATFORM_SHA256, new_dir=True)
            setup = work / "leo-first-setup.sh"
            setup.write_bytes((ROOT / setup.name).read_bytes().replace(b"\r\n", b"\n"))
            overlays.append(write("/etc/leo-first-setup.sh", setup))
            if args.wake_helper:
                overlays.append(write("/bin/leo-keylight", args.wake_helper, mode=0o755))
            if args.vm_bms:
                service = work / "leo-vm-bms.rc"
                service.write_bytes(VM_BMS_INIT.read_bytes().replace(b"\r\n", b"\n"))
                overlays.append(write("/bin/vm_bms", args.vm_bms, mode=0o755))
                overlays.append(write("/etc/init/leo-vm-bms.rc", service))
            wsl("e2fsck", "-f", "-n", linux(system))
            print("System filesystem and embedded runtime components verified.", flush=True)

            members = dict(base["files"])
            readme = (
                "KeyShell ROM, Android 8.1 · Nokia 6300 4G TA-1286 / device ID 695d\n\n"
                "For a legacy pinned ZIP, copy it to LeoRecovery/packages/ on microSD. Open the matching\n"
                "KeyShell Recovery and select Install > Install from SD > Android + KeyShell.\n"
                "For a signed ZIP with Universal Recovery, select the ZIP directly from microSD.\n"
                "Install to eMMC performs a clean installation and erases internal data.\n"
                "Prepare on microSD creates a separate Android profile.\n"
                "The internal install requires the original verified backup images on the card.\n"
                "Empty Userdata comes from the approved clean ROM.\n"
                "First boot sets Android's cached-process limit to 8.\n"
                "The default is 24-hour time. Change it in Settings > Date & time > Time format.\n"
                + ("Boot includes the verified keypad wake change.\n" if args.wake_boot
                   else "Boot comes from the approved clean ROM.\n")
                + ("Includes the native chooser focus overlay.\n" if args.chooser else "")
                + ("Includes Android Wi-Fi keypad navigation.\n" if args.settings else "")
                + ("Starts the original Nokia VM-BMS battery service after Android boots.\n" if args.vm_bms else "")
                + "Packaged and checked offline. Hardware installation of this ZIP is pending.\n"
            ).encode()
            members["images/system.img"] = {"bytes": system.stat().st_size, "sha256": digest(system)}
            if args.wake_boot:
                members["images/boot.img"] = {"bytes": args.wake_boot.stat().st_size, "sha256": WAKE_BOOT_SHA256}
            members["README.txt"] = {"bytes": len(readme), "sha256": hashlib.sha256(readme).hexdigest()}
            metadata = {
                "format": base["format"], "schema": 2, "serial": base["serial"],
                "private": True, "version": base["version"],
                "source_commit": run("git", "-C", str(ROOT.parent), "rev-parse", "HEAD").strip(),
                "source_tree_dirty": bool(run("git", "-C", str(ROOT.parent), "status", "--porcelain").strip()),
                "clean_base_sha256": BASE_SHA256, "overlays": overlays,
                "hardware_flash_validated": False, "files": members,
            }
            approved["validate_manifest"](metadata)
            result = work / args.output.name
            with zipfile.ZipFile(result, "x", zipfile.ZIP_DEFLATED, compresslevel=4) as archive:
                for name, info in sorted(members.items()):
                    if name == "images/system.img":
                        archive.write(system, name)
                    elif name == "images/boot.img" and args.wake_boot:
                        archive.write(args.wake_boot, name)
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
    parser.add_argument("--chooser", type=Path)
    parser.add_argument("--settings", type=Path, help="Signed, verified Android Settings APK")
    parser.add_argument("--wake-boot", type=Path)
    parser.add_argument("--wake-helper", type=Path)
    parser.add_argument("--vm-bms", type=Path, help="Verified original Nokia VM-BMS binary")
    parser.add_argument("--wsl", default="Debian")
    build(parser.parse_args())
