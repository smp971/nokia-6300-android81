"""Assemble the matched 16 November Leo Recovery and ROM kits on a PC."""
import argparse
import importlib.util
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parent
INTERNAL_ROM = "leo-fresh-0.14.0-dev-20261116-all-fixes.zip"
SD_ROM = "leo-fresh-0.14.0-dev-20261116-all-fixes-sd.zip"
KAIOS_ROM = "kaios-original-restore-695d.zip"
KAIOS_SD = "kaios-sd-storage-695d.zip"
RECOVERY = "leo-recovery-unified-20261116.zip"
ORIGINALS = "leo-stock-originals-695d.zip"
INTERNAL_SHA = "781d974523b95f695e28188c347eb1e5ff2644bb4fe86d58c4d9f662e8fabf36"
SD_SHA = "748a9b8535ff129455ae4377cf0b470b2a8bdd053afb3827746575870eef6f1d"
SYSTEM_SHA = "0b2da6e3046c5ed42d21d09767dca9f77a72800781db5d6cb08ab479203f5464"
KAIOS_ROM_SHA = "459b662a2a11683d5d53c06ca095bd63bdcab33aa575f2e1e076056a60f0819e"
KAIOS_SD_SHA = "172620594fdfb0d13d547231b8e3a4d1a69e47f8e361c1834754f6ab433a0d41"
RECOVERY_MEMBER = "leo-recovery-0.2.img"

spec = importlib.util.spec_from_file_location("recovery_bundle", ROOT / "install-recovery-bundle.py")
bundle = importlib.util.module_from_spec(spec)
spec.loader.exec_module(bundle)


def digest(path):
    with path.open("rb") as stream:
        return bundle.digest_stream(stream)


def check_asset(path, expected):
    if digest(path) != expected:
        raise ValueError(f"{path.name} does not match the Unified Recovery release")


def create_internal_card(path, roms, originals):
    with zipfile.ZipFile(originals) as source, zipfile.ZipFile(
        path, "x", compression=zipfile.ZIP_DEFLATED
    ) as card:
        for rom in roms:
            card.write(rom, f"LeoRecovery/packages/{rom.name}", compress_type=zipfile.ZIP_STORED)
        for name, (size, expected) in bundle.STOCK_BACKUPS.items():
            entry = source.getinfo(f"stock-backups/{name}")
            with source.open(entry) as data:
                if entry.file_size != size or bundle.digest_stream(data) != expected:
                    raise ValueError(f"Original partition image does not match: {name}")
            with source.open(entry) as data, card.open(f"LeoRecovery/stock-backups/{name}", "w") as out:
                shutil.copyfileobj(data, out, length=1024 * 1024)
    with zipfile.ZipFile(path) as card:
        bad_member = card.testzip()
        if bad_member:
            raise ValueError(f"Invalid staged card member: {bad_member}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("release", type=Path, help="Local Unified release assets")
    parser.add_argument("--gpt", required=True, type=Path, help="Matching read-only GPT backup")
    parser.add_argument("--programmer", required=True, type=Path, help="Known local eMMC programmer")
    parser.add_argument("--output", required=True, type=Path, help="New directory for the finished kit")
    args = parser.parse_args()
    output = args.output.resolve()
    if output.exists():
        parser.error("output already exists")
    output.parent.mkdir(parents=True, exist_ok=True)

    profiles = [
        (INTERNAL_ROM, INTERNAL_SHA, SD_ROM, SD_SHA, "LeoAndroid", SYSTEM_SHA),
        (KAIOS_ROM, KAIOS_ROM_SHA, KAIOS_SD, KAIOS_SD_SHA, "LeoKaiOS", bundle.STOCK_BACKUPS["system-kaios.img"][1]),
    ]
    roms = []
    sd_roms = []
    for rom_name, rom_sha, sd_name, sd_sha, folder, system_sha in profiles:
        rom = args.release / rom_name
        sd_rom = args.release / sd_name
        check_asset(rom, rom_sha)
        check_asset(sd_rom, sd_sha)
        manifest = bundle.verify(rom)
        if manifest["files"]["images/system.img"]["sha256"] != system_sha:
            raise ValueError(f"{folder} has an unexpected internal System image")
        with zipfile.ZipFile(sd_rom) as sd, sd.open(f"{folder}/system.img") as system:
            if bundle.digest_stream(system) != system_sha:
                raise ValueError(f"{folder} internal and microSD System images differ")
        roms.append(rom)
        sd_roms.append(sd_rom)

    with tempfile.TemporaryDirectory(prefix="leo-quick-install-", dir=output.parent) as scratch:
        scratch = Path(scratch)
        staged = scratch / "kit"
        staged.mkdir()
        image = scratch / RECOVERY_MEMBER
        with zipfile.ZipFile(args.release / RECOVERY) as recovery:
            if recovery.getinfo(RECOVERY_MEMBER).file_size != 32 * 1024 * 1024:
                raise ValueError("Unexpected recovery image size")
            with recovery.open(RECOVERY_MEMBER) as source, image.open("xb") as target:
                shutil.copyfileobj(source, target)
        subprocess.run(
            [sys.executable, str(ROOT / "build-qfil-recovery.py"), "--edition", "unified",
             "--recovery-image", str(image), "--gpt", str(args.gpt),
             "--programmer", str(args.programmer),
             "--output", str(staged / "leo-qfil-unified-recovery.zip")],
            check=True,
        )
        create_internal_card(staged / "leo-internal-card.zip", roms, args.release / ORIGINALS)
        for sd_rom in sd_roms:
            shutil.copyfile(sd_rom, staged / sd_rom.name)
        shutil.copyfile(ROOT / "QUICK-INSTALL.md", staged / "QUICK-INSTALL.md")
        files = sorted(staged.iterdir())
        checksums = "\n".join(f"{digest(path)}  {path.name}" for path in files)
        (staged / "SHA256SUMS.txt").write_text(checksums + "\n", encoding="utf-8")
        staged.rename(output)
    print(f"Verified Unified installation kit: {output}")


if __name__ == "__main__":
    main()
