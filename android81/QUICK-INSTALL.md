# Fast installation with QFIL, KeyShell Recovery and microSD

**Nokia 6300 4G TA-1286 · target geometry for development unit 695d**

## Independent Recovery and ROM releases

With a signed-ROM-capable KeyShell Recovery, copy a signed KeyShell or KaiOS ZIP
anywhere on microSD and select it under **Install → Install from SD**. Choose
**Prepare microSD** for an independent System, Data and Cache. To start that
copy, choose **Boot from microSD** when preparation completes. You can also use
**Boot and power → Boot from SD**. **Install to eMMC** is a separate
destination that requires the original backups and erases internal data for a
clean Android installation.

New ROM ZIPs signed with the same trusted key and compatible with the same
device and format can reuse the same Recovery. The numbered kits below still
use their documented archive-specific Recovery. [Build and sign independent releases](LEO-RECOVERY.md#build-and-sign-independently)

## KeyShell Stability ROM

Verify `keyshell-rom-android81-ta1286-stability-v1.1.zip` against the release's
`SHA256SUMS.txt`. On the TA-1286 development unit `695d`, use **Install →
Install from SD** in KeyShell Recovery Universal v1.1 and select the signed
ZIP. **Prepare microSD** creates a separate profile. **Install to eMMC**
requires the original backups and erases internal data.

The dashboard centers the clock and date. The launcher opens an item on a
complete OK press and ignores a replay of the same press. First boot defaults
to 24-hour time. **Settings → Date & time → Time format** lets you change it
for KeyShell and Android.

The ROM includes the Android · Light and Dark theme packs and the software
WebView rendering fix for Pocket Board. First boot sets Android's
`max_cached_processes` to 8, preserves the other ActivityManager settings,
and leaves later edits to the cache limit in place on subsequent boots.
[ROM and checksums](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-rom-stability-v1.1) ·
[KeyShell Recovery Universal v1.1](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-recovery-universal-v1.1)

## ROM with the Nokia battery service

The ROM builder accepts `--vm-bms` with `/system/bin/vm_bms` extracted
from the verified original TA-1286 system image. It checks the stock
binary's SHA-256, installs it under `/system/bin` and adds the Android
init service. On a Nokia Leo with the MSM8909 board, init grants the
service the stock battery-device permissions and starts it when Android
finishes booting. Existing charging limits are set by the kernel's charger
driver and battery profile.

The same binary can be placed in `device/nokia/leo/local/vm_bms` for the
AOSP Leo Go product. Keep this stock component outside the source repository.
Package the ROM as a signed ZIP for the new Recovery, or use the matching
Recovery when installing the older pinned ZIP.

## December 17 ROM and Recovery kit

The local December 17 build pairs the clean KeyShell ROM ZIP with a Recovery
compiled for that exact archive. It includes the Slate theme, the current
KeyShell and keypad APKs, the native Android chooser focus overlay, and the
verified internal-boot keypad wake patch and helper. The kit contains blank
Android userdata.

Use the December 17 Recovery with the December 17 ROM in
`LeoRecovery/packages/`. The microSD kit also contains the original KaiOS
restore archive and the verified stock partition backups. In Recovery, open
**Install → Install from SD → Android + KeyShell** and choose the destination.

- **Prepare on microSD** creates a separate Android system, data and cache.
- **Install to eMMC** erases the phone's internal Android data.

The QFIL archive targets the Recovery partition only. The new Recovery and ROM
still need a hardware boot and clean-install trial.

## December 5 ROM

1. Start the matching **KeyShell Recovery** from the December 5 release. If
   you are starting from stock, extract `keyshell-qfil-recovery-20261205.zip`
   and use its programmer and XML files. Verify the image against its
   included manifest. Keep **Erase All Before Download** disabled.
2. Extract `keyshell-microsd-20261205.zip` at the card root. It places the ROM
   ZIP and verified original backups where Recovery expects them. If the
   originals are already in `LeoRecovery/stock-backups/`, copy
   `keyshell-rom-android81-ta1286-20261205.zip` into `LeoRecovery/packages/`.
   Keep the ROM file zipped.
3. Open **Install → Install from SD → Android + KeyShell**.

| Destination | Finish the installation |
| --- | --- |
| **Install to eMMC** | Back up internal data. Leave about 3.3 GiB free on the card after copying the ZIP. Unmount System and Data in Recovery, then choose **Review install → Erase & install**. After verification, choose **Boot internal OS**. |
| **Prepare on microSD** | Leave about 1.4 GiB free and use a card without an existing `LeoAndroid/` profile. Choose **Create SD images**, then **Boot and power → Boot Leo from SD**. A normal restart returns to the internal OS. |

Use the ROM and Recovery from the same release. The QFIL loader and hardware
installation for this build remain to be tested. [December 5 downloads](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-rom-20261205)

To rebuild the ROM on a Windows PC with Debian in WSL, supply the existing
approved November clean ROM and the two newly built, signed APKs.

```powershell
python android81/build-keyshell-rom.py --base .\november-rom.zip --visual .\keyshell.apk --keypad .\keypad.apk --output .\keyshell-rom.zip
```

The builder checks the signed APK identities, their readback from System,
the ext4 image and the complete ZIP. Generate a matching Recovery catalog
when the ROM's bytes or filename change.

## November reference kit

This kit pairs the 16 November Unified Recovery with its exact internal ROM and
external Android images. The 2 December KeyShell APK is a separate app update.
The QFIL package was verified on the PC. Loader acceptance and the combined
QFIL-to-first-boot path still need a separate phone trial. The same Recovery
image previously booted on Nokia and started the matched Android profile from SD.
[Recovery evidence](leo-recovery/leo-unified-hardware-validation.json) · [Public downloads](https://github.com/smp971/nokia-6300-android81/releases/tag/leo-dual-install-20261203)

| Package | Where it goes | Effect |
| --- | --- | --- |
| `leo-qfil-unified-recovery.zip` | Extract to a folder on the Windows PC and open the XML in QFIL | Writes Leo Recovery to eMMC p33. |
| `leo-internal-card.zip` | Extract to the root of microSD | Stages both approved native-install ZIPs and the original partition backups in the layout Recovery expects. |
| `leo-fresh-0.14.0-dev-20261116-all-fixes-sd.zip` | Extract to the root of microSD | Creates the external Android profile `LeoAndroid/`. Use it for a trial boot or alongside the internal installation. |
| `kaios-sd-storage-695d.zip` | Extract to the root of microSD | Creates the separate `LeoKaiOS/` profile. |
| `SHA256SUMS.txt` | Keep with the downloads | Check these exact archives before extraction. |

## 1. Put Leo Recovery on the phone

If Leo Unified Recovery is already working, go straight to step 2. A working
root recovery can flash and read back the known image over ADB as documented
in the full guide. Use the QFIL route on the matching phone with intact GPT in
Qualcomm 9008/EDL. [Root ADB alternative](INSTALL-GUIDE.md#2-install-leo-recovery)

1. Extract `leo-qfil-unified-recovery.zip` and check its hashes.
2. Open **QFIL** from **QPST**, choose **Flat Build**, select **eMMC**, and use
   this folder's `8k.mbn`, `rawprogram0.xml` and `patch0.xml`.
3. Review the target. It is a single 32 MiB write to **recovery**, p33,
   starting at LBA **2488416**. Keep **Erase All Before Download** disabled.
4. Proceed only on the confirmed TA-1286 geometry. If the loader fails,
   preserve the QFIL log and use the working recovery/ADB route where available.
5. Verify the partition hash with root ADB when available, then enter Leo
   Recovery using the handset's recovery key combination. The expected
   recovery SHA-256 is `4391ca0b0a3b520f9d9d8d5e7b3b02893289a5a77c5e6b9103a767b144b7599c`.

[Full QFIL notes](QFIL-RECOVERY.md)

## 2. Choose internal installation or SD boot

### Internal Android

1. Back up your personal files and keep a copy off the phone. This route
   **erases internal userdata**.
2. Extract `leo-internal-card.zip` to an empty staging directory, then copy
   its `LeoRecovery/` folder to the microSD root. Keep each ROM inside
   `LeoRecovery/packages/` as a ZIP. Leave roughly **3.3 GiB additional free
   space** on the card for Recovery's staging files.
3. In Recovery, unmount the phone's **System** and **Data** targets under
   **Mount partitions**. Choose **Install → Install from SD → Leo**. The
   Recovery lists the package location for this build. **Check archive** is
   available as a separate preflight. The install flow rechecks the approved
   ZIP and extracted images before writing.
4. Choose **Review install → Erase & install**. Recovery writes and verifies
   **System → empty Data → Boot**. Choose **Boot and power → Boot internal OS**
   after verification.

The ZIP name and SHA-256 are selected when Unified Recovery is built. Swapping
in another ROM ZIP requires a recovery that explicitly approves it. The Android and
KaiOS ZIPs in the release contain the same Boot and System images offered as
standalone downloads. The standalone System files use gzip. Verify the
decompressed image against `RAW-IMAGES-SHA256.txt`.

### External Android on microSD

1. Extract the matching SD ZIP to a spare card, or place its `LeoAndroid/`
   directory alongside `LeoRecovery/` on the same card.
2. Check that `LeoAndroid/` contains `owner`, `system.img`, `data.img` and
   `cache.img`.
3. In Unified Recovery use **Boot and power → Boot Leo from SD** and confirm.
   The one-time request is consumed during boot. A normal reboot returns to
   the current internal OS, which may be KaiOS or Android.

The Recovery kernel starts Android using loop-mounted images from the card.
The card's System is read-only. Its Data and Cache are writable and separate.
The internal OS partitions are protected read-only during that SD session.
Device radio features have their own SD validation limits. [SD boot design](LEO-RECOVERY.md#leo-one-shot-boot-from-microsd)

## How the images can be switched

| Choice | System and settings |
| --- | --- |
| Internal Android | eMMC contains Boot, System and Data. Normal startup uses this set. |
| External Android | The approved System image is identical to the internal ROM's System. Separate Data and Cache files keep an independent installation. |
| External KaiOS | The matching `LeoKaiOS/` profile uses the original KaiOS System and its own Data and Cache. Choose **Boot from SD → KaiOS → Boot KaiOS once**. |
| Different SD profile | Shut down and replace the microSD, or back up one complete profile directory and put another Recovery-approved directory in its place. Keep each profile's Data and Cache with it. |
| Restore KaiOS internally | Use the approved KaiOS restore ZIP through Recovery, then factory reset Data and Cache before booting. This is a separate write and wipe operation. |

The tested design has one internal OS installation and selectable external
profiles. SD boot does not depend on Android running first. There are no
interchangeable internal A/B slots in this layout. A normal restart falls back
to the internal installation.

## New destination menu

The updated recovery source puts both systems under **Install → Install from SD**.
For either system select **Install to eMMC** or **Prepare on microSD**. Preparing a
card extracts the approved System from that system's ZIP and creates fresh Data
and Cache for that profile. Both profiles' existing release archives use identical
blank Data and Cache templates. The action stops if the profile folder already exists.
Start the prepared copy from **Boot and power**.

The ARM candidate is available as `leo-recovery-dual-destination-candidate.zip`.
Its manifest records the build and image hashes. Only the Recovery menu
executable changed against the Unified reference image. Phone boot and
installation through this binary still require validation. The QFIL kit carries
the Unified image with separate install and boot menus.

## KeyShell Recovery ZIP browser

The newer `keyshell-recovery-candidate-20261203.zip` adds **Install → Other ZIPs** and starts with
**Signature: OFF**. Open a compatible non-A/B ZIP from microSD and confirm
it in Recovery. **Signature: ON** routes the selected ZIP through the
original verifier. Android + KeyShell and KaiOS retain their pinned checksum
checks. The new candidate has PC validation. The QFIL kit uses the earlier
Unified Recovery image. [ZIP compatibility and previews](LEO-RECOVERY.md#other-zips)

## What's in Recovery

**Install** handles approved ZIPs. **Backup / Restore** reads and verifies
individual raw partitions. **Mount partitions** controls access for inspection
and staging. **Boot and power** selects the internal OS, a one-time SD profile,
power off or bootloader. **Tools** includes a read-only file browser, factory
reset, cache wipe, logs, the original recovery and experimental MTP. Use Up/Down
and OK to navigate and the right softkey to go back. Write confirmations start
on Cancel. [Recovery menu and compatibility](LEO-RECOVERY.md#updated-menu-and-linux-compatibility)

## Reproduce the kit offline

Use the original assets of the [Unified build](https://github.com/smp971/nokia-6300-leo-releases/releases/tag/leo-unified-20261116),
the backed-up primary GPT and the pinned local programmer. The builder checks
the firmware inputs and packs the card layout. It does not open a USB connection.

```powershell
python android81/build-quick-install-kit.py .\unified-assets --gpt .\gpt_main0.bin --programmer .\8k.mbn --output .\leo-quick-install
```

The build verifies the pinned internal ZIP, the shared System digest, the
three original partition backups, the programmer and Recovery hashes, and the
QFIL recovery-only XML. It keeps older packages intact. Firmware artifacts are Release attachments and stay outside Git history.
