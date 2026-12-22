# [DEV] Android 8.1 port + KeyShell

<p align="center">
  <img src="android81/artwork/keyshell-project-banner.svg" width="100%" alt="KeyShell — Android 8.1 port and interactive keypad shell">
</p>

<p align="center">
  <b>Nokia 6300 4G · TA-1286</b><br>
  <code>AOSP 8.1 / API 27</code> · <code>240 × 320</code> · <code>ARMv7</code> · <code>0.14.0-dev</code><br>
  <sub>Device captures · December 2026</sub>
</p>

<p align="center">
  <a href="#screenshots">Screenshots</a> ·
  <a href="#what-works">Working features</a> ·
  <a href="android81/UI-AUDIT-2026-12-02.md">Interface audit</a> ·
  <a href="#android-apk-trials">Android APK trials</a> ·
  <a href="#known-issues">Known issues</a> ·
  <a href="#keyshell-recovery">KeyShell Recovery</a> ·
  <a href="#installation-and-recovery">Install / downloads</a> ·
  <a href="#changelog">Changelog</a> ·
  <a href="#roadmap">Roadmap</a> ·
  <a href="#building-keyshell">Build</a>
</p>

**An experimental Android 8.1 port for a physical-key phone, with an interactive
native shell: KeyShell.** Android supplies the device services and application
runtime. KeyShell brings the dashboard, launcher, Settings, everyday apps and
system controls together around the D-pad, OK, number keys and two softkeys.
**N0d3** is the wider project; **KeyShell** names its interactive Android shell.

The reference handset boots Android and runs this interface on its real
**240 × 320 non-touch display**. The project includes device integration,
framework/SystemUI adaptations, a physical-keyboard IME, recovery/build tooling
and the shell itself. Selected Mozilla Gaia artwork gives the UI its colorful
feature-phone character; the apps use native Android views and Canvas.

> **Development status:** installed and tested on the project's Nokia 6300 4G
> TA-1286. Individual ROM packages have their own validation dates. Nokia 8000
> compatibility and a general release for other variants remain unverified.

<a id="leo-în-imagini"></a>
<a id="screenshots"></a>

## On the actual phone

<a id="android-themes"></a>

### Android · Light and Android · Dark

Both themes use the same keypad layout, with Android 8.1-inspired surfaces,
a teal accent and a visible D-pad focus state. Open **Settings → Appearance →
Themes → Complete theme packs**, choose **Android · Light** or **Android · Dark**,
then use **Apply → Colors only across all apps** to keep your wallpaper and font.

These are 240 × 320 captures from the Nokia 6300 4G TA-1286.
[Download the KeyShell APK with both themes](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-android-themes-v1.0)

| Theme | Home | Apps | Settings | Quick settings |
| --- | :---: | :---: | :---: | :---: |
| **Android · Light** | <a href="android81/screenshots/android-themes/light-home.png"><img src="android81/screenshots/android-themes/light-home.png" width="155" alt="Android Light Home with a bright clock card and app shortcuts"></a> | <a href="android81/screenshots/android-themes/light-launcher.png"><img src="android81/screenshots/android-themes/light-launcher.png" width="155" alt="Android Light app grid with a teal focus outline"></a> | <a href="android81/screenshots/android-themes/light-settings.png"><img src="android81/screenshots/android-themes/light-settings.png" width="155" alt="Android Light Settings with the Appearance tab selected"></a> | <a href="android81/screenshots/android-themes/light-quick-settings.png"><img src="android81/screenshots/android-themes/light-quick-settings.png" width="155" alt="Android Light quick controls with brightness and media sliders"></a> |
| **Android · Dark** | <a href="android81/screenshots/android-themes/dark-home.png"><img src="android81/screenshots/android-themes/dark-home.png" width="155" alt="Android Dark Home with a graphite clock card and app shortcuts"></a> | <a href="android81/screenshots/android-themes/dark-launcher.png"><img src="android81/screenshots/android-themes/dark-launcher.png" width="155" alt="Android Dark app grid with a pale teal focus outline"></a> | <a href="android81/screenshots/android-themes/dark-settings.png"><img src="android81/screenshots/android-themes/dark-settings.png" width="155" alt="Android Dark Settings with the Appearance tab selected"></a> | <a href="android81/screenshots/android-themes/dark-quick-settings.png"><img src="android81/screenshots/android-themes/dark-quick-settings.png" width="155" alt="Android Dark quick controls with brightness and media sliders"></a> |

[See both options in the Theme packs picker](android81/screenshots/android-themes/theme-packs.png)

### Slate · 16 December 2026

Slate is a keypad-first theme with a centered Home clock, a flatter app grid,
visible focus, and a three-part action bar shared by the shell's pages and menus.
Select it under **Settings → Appearance → Themes → Complete theme packs**.
**Restore previous appearance** in the same list restores the prior selection.

| Home | Launcher | Standby |
| --- | --- | --- |
| <img src="android81/screenshots/slate-2026-12-16/home-0.png" width="190" alt="Slate Home with centered clock and two SIM cards"> | <img src="android81/screenshots/slate-2026-12-16/apps.png" width="190" alt="Slate launcher grid with numbered shortcuts and outlined focus"> | <img src="android81/screenshots/slate-2026-12-16/standby-0.png" width="190" alt="Slate standby with a centered clock and unlock action"> |

| Settings | Quick settings | Messages · local fixture |
| --- | --- | --- |
| <img src="android81/screenshots/slate-2026-12-16/settings.png" width="190" alt="Slate Settings with tabs and a focused row"> | <img src="android81/screenshots/slate-2026-12-16/quick-settings.png" width="190" alt="Slate quick settings with both sliders visible"> | <img src="android81/screenshots/slate-2026-12-16/messages-demo.png" width="190" alt="Slate message tabs with a synthetic conversation list"> |

### December interface audit

**Captured on 2–3 December 2026** on the Nokia 6300 4G TA-1286, using the
English build from [`ec14c41`](https://github.com/smp971/nokia-6300-android81/commit/ec14c41) and the [Romanian build record](android81/UI-AUDIT-2026-12-02.md#build-and-capture-record).
Select a capture for its original 240 × 320 image. The main gallery uses English. [Romanian captures](android81/screenshots/ui-audit-2026-12-02/ro)
Weather, unread counts, messages and the incoming call use local fixtures.
The music player has a silent preview. Radio and the recorder are idle.

| Home dashboard | Launcher | Settings |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/home-0.png"><img src="android81/screenshots/ui-audit-2026-12-02/home-0.png" width="220" alt="KeyShell Home with dual SIM rows, clock, weather and shortcut tiles"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/apps.png"><img src="android81/screenshots/ui-audit-2026-12-02/apps.png" width="220" alt="KeyShell app grid with a focused tile and label"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/settings.png"><img src="android81/screenshots/ui-audit-2026-12-02/settings.png" width="220" alt="KeyShell Settings with large native tabs"></a> |

| Digital standby | Quick controls | Internet radio catalog |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/standby-0.png"><img src="android81/screenshots/ui-audit-2026-12-02/standby-0.png" width="220" alt="Digital standby with time, weather and unlock softkey"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/quick-settings.png"><img src="android81/screenshots/ui-audit-2026-12-02/quick-settings.png" width="220" alt="Quick Settings with five controls and brightness and media sliders"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/radio-directory.png"><img src="android81/screenshots/ui-audit-2026-12-02/radio-directory.png" width="220" alt="Internet radio catalog with station names and categories"></a> |

| Now Playing · Music | Now Playing · Internet | Now Playing · FM |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/now-playing-music.png"><img src="android81/screenshots/ui-audit-2026-12-02/now-playing-music.png" width="220" alt="KeyShell Now Playing Music tab when no track is selected"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/now-playing-internet.png"><img src="android81/screenshots/ui-audit-2026-12-02/now-playing-internet.png" width="220" alt="KeyShell Now Playing Internet radio tab with idle spectrum and stations action"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/now-playing-fm.png"><img src="android81/screenshots/ui-audit-2026-12-02/now-playing-fm.png" width="220" alt="KeyShell Now Playing FM tab with frequency, signal and volume"></a> |

<details>
<summary><b>Open the full gallery — communication, web, tools and appearance</b></summary>

### Communication and system access

| SMS · local demo | Call screen · local demo | Dedicated global Menu |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/messages-demo.png"><img src="android81/screenshots/ui-audit-2026-12-02/messages-demo.png" width="220" alt="Modern Messages tabs and conversation cards using synthetic messages; no SMS sent"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/call-demo.png"><img src="android81/screenshots/ui-audit-2026-12-02/call-demo.png" width="220" alt="Built-in incoming-call demonstration without a Telecom call"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/global-menu.png"><img src="android81/screenshots/ui-audit-2026-12-02/global-menu.png" width="220" alt="Global menu opened through the Nokia's physical dedicated Menu key"></a> |

### Web and daily tools

| Browser hub | Graphical page · local | Terminal · real command |
| :---: | :---: | :---: |
| <a href="android81/screenshots/browser-2026-12-09/browser-hub.png"><img src="android81/screenshots/browser-2026-12-09/browser-hub.png" width="220" alt="Browser hub with graphical browsing, last-page continuation, favorites, history and text mode"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/browser-local.png"><img src="android81/screenshots/ui-audit-2026-12-02/browser-local.png" width="220" alt="Software-rendered graphical browser with visible keypad cursor and a loopback HTML page"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/terminal.png"><img src="android81/screenshots/ui-audit-2026-12-02/terminal.png" width="220" alt="Native terminal displaying the actual ARM architecture returned by uname -m"></a> |

| Files · owned fixture | Gallery · Gaia samples | Recorder · idle |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/files-fixture.png"><img src="android81/screenshots/ui-audit-2026-12-02/files-fixture.png" width="220" alt="File browser showing only the capture tool's own directories and text file"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/gallery-fixture.png"><img src="android81/screenshots/ui-audit-2026-12-02/gallery-fixture.png" width="220" alt="Four-thumbnail gallery using the bundled Gaia illustrations"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/recorder-idle.png"><img src="android81/screenshots/ui-audit-2026-12-02/recorder-idle.png" width="220" alt="Idle voice-recorder screen; no recording made for these captures"></a> |

| Clock | Calculator | Seven-day weather · fixture |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/clock.png"><img src="android81/screenshots/ui-audit-2026-12-02/clock.png" width="220" alt="Clock with shared native header, keypad tabs and softkeys"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/calculator.png"><img src="android81/screenshots/ui-audit-2026-12-02/calculator.png" width="220" alt="Calculator evaluating 128 plus 64 locally"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/weather-week.png"><img src="android81/screenshots/ui-audit-2026-12-02/weather-week.png" width="220" alt="Seven-day forecast rendered from the local capture fixture"></a> |

### Dedicated audio players

| Music player · silent preview | Internet radio · idle | MiXplorer · local text file |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/music-demo.png"><img src="android81/screenshots/ui-audit-2026-12-02/music-demo.png" width="220" alt="Music player with artwork and transport controls in a silent fixture"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/internet-radio-idle.png"><img src="android81/screenshots/ui-audit-2026-12-02/internet-radio-idle.png" width="220" alt="Internet radio player with station card, volume and spectrum area"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/mixplorer-editor.png"><img src="android81/screenshots/ui-audit-2026-12-02/mixplorer-editor.png" width="220" alt="MiXplorer Code Editor showing the contents of the local test file"></a> |

### Navigation and setup

| WhatsApp registration form | Radio options | English / Romanian selector |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/whatsapp-number-form.png"><img src="android81/screenshots/ui-audit-2026-12-02/whatsapp-number-form.png" width="220" alt="WhatsApp phone registration form with no number entered"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/radio-options.png"><img src="android81/screenshots/ui-audit-2026-12-02/radio-options.png" width="220" alt="The Internet radio Options menu with Stations and no Library entry"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/language-picker.png"><img src="android81/screenshots/ui-audit-2026-12-02/language-picker.png" width="220" alt="The English and Romanian shell language selector"></a> |

### One style choice for Home and standby

| Minimal Home | High-contrast Home | Home configuration |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/home-1.png"><img src="android81/screenshots/ui-audit-2026-12-02/home-1.png" width="220" alt="Minimal Home without wallpaper or heavy card fills"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/home-2.png"><img src="android81/screenshots/ui-audit-2026-12-02/home-2.png" width="220" alt="High-contrast Home with stronger lettering and yellow focus accents"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/home-settings.png"><img src="android81/screenshots/ui-audit-2026-12-02/home-settings.png" width="220" alt="Home layout, automatic cards and shared Home/standby preset entry"></a> |

| Minimal standby | High-contrast standby | Current weather · fixture |
| :---: | :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/standby-1.png"><img src="android81/screenshots/ui-audit-2026-12-02/standby-1.png" width="220" alt="Minimal standby with a plain theme background"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/standby-2.png"><img src="android81/screenshots/ui-audit-2026-12-02/standby-2.png" width="220" alt="High-contrast standby sharing the Home preset"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/weather-current.png"><img src="android81/screenshots/ui-audit-2026-12-02/weather-current.png" width="220" alt="Current-weather details from the local demonstration forecast"></a> |

</details>

[Full interface audit and capture evidence](android81/UI-AUDIT-2026-12-02.md) ·
[23 November gallery](android81/SHOWCASE-2026-11-23.md) ·
[Home/standby details](android81/HOME-STANDBY-UI.md) ·
[Earlier device atlas](archive/screenshots/atlas-2026-11-13/README.md)

## At a glance

| Project layer | What is here |
| --- | --- |
| **Android port** | AOSP `android-8.1.0_r81`, low-RAM product, stock-derived Linux 4.9, Qualcomm msm8909 / Adreno 304 and adapted device services |
| **Interactive shell** | Home, app grid/list, contextual cards, Settings, global menu, notifications, pointer and native daily apps |
| **Physical input** | D-pad/softkeys, multi-tap, Romanian T9, personal dictionary and keypad adaptations for Android screens |
| **Current catalog** | **50 stable destinations**: 36 available in the full launcher and 14 contextual or Settings entries; some share an app implementation |
| **Appearance** | 21 palettes including Android · Light, Android · Dark and Slate, per-app themes, Gaia icons and wallpapers, adjustable text and three shared Home/standby presets |
| **Delivery** | Source, signed app builders, versioned app bundles, recovery/ROM packaging and dated hardware reports |

The [December audit](android81/UI-AUDIT-2026-12-02.md) maps all 50 destinations to
their keypad routes, device evidence and remaining work.

<a id="ce-poți-face-deja"></a>
<a id="tabelul-funcțiilor"></a>

## What works

**Evidence matters:** **Device** refers to a recorded handset check; **Local**
uses an owned fixture or demonstration; **Partial** identifies an incomplete
hardware or compatibility area. The capture session covers UI routes and presentation. Linked reports identify
when carrier, audio and endurance trials took place.

The [24 November integration update](android81/KEYSHELL-NETWORK-SIP.md) adds real-state
VoLTE/Internet badges, a separate keypad-operated Android KaiSIP port, and
OK → star as an alternative unlock sequence. KaiSIP now registers with a PBX
and establishes an outgoing test call; voice audibility and incoming calls
still need confirmation. A legacy WebRTC compatibility fix is included. An intermittent
duplicate-key report remains under diagnosis.

| SIM badges · device canvas fixture | KaiSIP · unconfigured on device |
| :---: | :---: |
| <a href="android81/KEYSHELL-NETWORK-SIP.md"><img src="android81/screenshots/network-sip-2026-11-24/home-network-0.png" width="160" alt="Synthetic operator names with VoLTE 4G and a globe on the data SIM, rendered on the phone"></a> | <a href="android81/KEYSHELL-NETWORK-SIP.md"><img src="android81/screenshots/network-sip-2026-11-24/kaisip-account.png" width="160" alt="KaiSIP Android account screen, with no account configured"></a> |

The [Messages UI refresh](android81/MESSAGES-UI.md) adds Conversations / Drafts /
Archive tabs, recycled contact cards, clearer message bubbles and a themed editor.
It retains SMS/draft data and the existing send/confirmation workflow.

The [launcher folders update](android81/LAUNCHER-FOLDERS.md) reduces the default
main menu from 35 to 18 entries. Tools, Organizer, Media, Internet and Advanced
collect secondary apps; Phone, Messages and the other core apps stay direct.
Use **Options → Move to folder** to change an app’s location. Use **List view** or
**Grid view** in the same menu to change the layout. The grid shows the current
page and labels each slot **1–9**. Enable **1–9: Open directly** to launch the
matching app or folder with one press.

The numbered grid and direct-open option draw on the
[KaiOS Android Launcher](https://github.com/juliancruzsanchez/kaiOS-android-launcher#app-drawer-all-apps).

| Numbered grid | Tools folder | List view |
| :---: | :---: | :---: |
| <a href="android81/screenshots/launcher-keys-2026-12-04/grid.png"><img src="android81/screenshots/launcher-keys-2026-12-04/grid.png" width="170" alt="Apps grid with numbered slots 1–9 and a Page 1/2 label"></a> | <a href="android81/screenshots/launcher-keys-2026-12-04/folder.png"><img src="android81/screenshots/launcher-keys-2026-12-04/folder.png" width="170" alt="Tools folder with seven numbered apps"></a> | <a href="android81/screenshots/launcher-keys-2026-12-04/list.png"><img src="android81/screenshots/launcher-keys-2026-12-04/list.png" width="170" alt="KeyShell apps displayed as a list with Camera selected"></a> |

### KeyShell, controlled from your browser

The [WebUI](android81/WEBUI.md) shows the **real Nokia screen inside a keypad
handset**. Its D-pad, softkeys, digits, Call/End, Menu and Back operate the phone.
You can paste Unicode text, launch apps, manage files/themes/folders, consult
contacts/messages/history and prepare calls or SMS with explicit confirmation.
Call audio stays on Nokia.

**27 November · faster remote control:** ordered input, a reusable local helper,
adaptive frames and unchanged-image responses replace per-key process startup
and fixed display delays. The interface contains real device data after sign-in;
the offline simulator and sample catalog have been removed.
[Measurements and current build](android81/WEBUI-REMOTE-FAST.md).

<a href="android81/WEBUI.md"><img src="android81/screenshots/webui-fast-2026-11-27/remote.png" width="900" alt="Authenticated real Nokia control inside a handset with working physical keys"></a>

Enable it on Nokia from **Applications → Advanced → WebUI**. Its first row shows
its current Wi-Fi HTTPS address. The service can stay in the background and start
automatically. Native controls and browser **Administrare** provide passwords,
users, theme and feature switches. Remote input and dedicated communications
require an administrator; read-only accounts cannot access those private controls.

Device/browser checks exercise actual input, image capture, UI routes and private
API boundaries. Call/SMS dispatch uses a fake test transport; cellular establishment
and delivery from these browser pages remain live trials. The separate **keySIP**
[extension-200 trial](android81/KEYSHELL-NETWORK-SIP.md#keysip-follow-up--25-november-2026)
confirms SIP signaling, bidirectional RTP and route switches; voice audibility
still needs a listening result.

### The interactive shell and its apps

| Area | Current functionality | Evidence / boundary |
| --- | --- | --- |
| **Home and launcher** | Clock/date, real per-SIM operator and RAT, compact cached weather, automatic/manual cards, unread counts, four configurable shortcuts, five customizable launcher folders, grid/list and editable layout | **Device + Local:** current Home/standby and physical-key checks; fixture weather/counts in the gallery. [Home guide](android81/LEO-HOME.md) |
| **Standby and themes** | Digital clock, cached weather with age, alarms, unread counters, media/notification area; classic/minimal/high-contrast presets, text scaling and per-app colors | **Device:** Light/Dark switching in Theme packs and current Home, launcher, Settings and quick settings captures. [Earlier standby checks](android81/HOME-STANDBY-UI.md) |
| **Settings and notifications** | Six Settings tabs, native lists/forms/dialogs, app permissions, quick controls, Android notifications and a dedicated global menu | **Device:** keypad routes and selected Android screens/dialogs. Individual third-party app behavior varies. [Android integration](android81/ANDROID-KEYPAD-NAVIGATION.md) |
| **Physical text input** | Multi-tap, Romanian diacritics, Romanian T9, candidate selection, private personal dictionary and optional learned ranking | **Device + host:** editor/word fixtures and physical typing history. English UI is available; English T9 remains open. [IME](android81/KEYPAD-IME.md) · [T9 follow-up](android81/LEO-DAILY-REFINEMENTS.md) |
| **Phone, contacts and SMS** | Native dial/in-call UI, physical answer/end, contact tools, favorites, SMS conversation/editor, drafts, search and SIM markers | **Earlier Device + current Local UI:** recorded real incoming-call/audio and SMS trials; no calls/SMS in the current showcase. MMS remains absent. [Calling](android81/CALL-KEYPAD.md) · [Function inventory](android81/LEO-SHELL-AUDIT.md) |
| **Music and Internet radio** | Media library, artwork, queue/playlists, Now Playing tabs for Music/Internet/FM, dedicated Internet radio player, 100 bundled stations with country/genre filters, live spectrum and station management in WebUI | **Current Device + earlier playback:** tab, Options and catalog checks on 2 December; earlier MP3/AAC stream trials. [Player source](android81/visual-shell/StreamRadioActivity.java) · [Pocket apps](android81/POCKET-APPS.md) |
| **FM and recorder** | Keypad tuner, seek/presets/RDS, speaker/headset controls; recorder with saved clips and quality choices | **Earlier Device + current idle UI:** FM/audio and recording checks are separate from the screenshot session. [FM](android81/FM-INVESTIGATION.md) · [Daily apps](android81/DAILY-UI-POLISH.md) |
| **Web browser** | Software-rendered WebView, visible D-pad cursor, scrolling, native address/search, text-field focus, bookmarks/history and last-page continuation | **Device + Local:** HTTP/DOM/editor tests; current local HTML capture. Old WebView limits modern-site compatibility. [Browser](android81/KEYSHELL-WEB-BROWSER.md) · [Daily use](android81/BROWSER-DAILY-USE.md) |
| **Files, gallery and reader** | Internal/microSD browsing, file actions, ZIP tools, four-thumbnail gallery, viewer and TXT/Markdown/EPUB/PDF reading | **Device + Local:** owned file/image/archive fixtures; large/corrupt media and card-removal coverage still need expansion. [Pocket suite](android81/POCKET-APPS.md) · [Daily UI](android81/DAILY-UI-POLISH.md) |
| **Clock, calendar and notes** | Alarms, world time, timer/stopwatch, local calendar/events, notes/drafts, calculator, converter and task-oriented tools | **Local + earlier Device:** calculation, scheduling and persistence checks. Calendar account synchronization is outside the local-calendar implementation. [Daily tools](android81/DAILY-TOOLS.md) |
| **Terminal and SSH/SFTP** | Local command shell, opt-in root session, command history/symbols; SSH terminal and file transfer | **Local:** actual `uname -m` in this gallery and earlier loopback SSH/SFTP fixtures. The local shell has no PTY; full-screen terminal apps have separate limits. [Pocket apps](android81/POCKET-APPS.md) |
| **Java ME and games** | Native games, launcher/JAR handoff to **J2ME Loader**, physical left/right softkeys with separate Menu and Back | **Device checked:** owned MIDlet receives `-6` / `-7`; individual games still need testing. [Keys and evidence](android81/POWER-WAKE-J2ME.md#physical-keys-in-j2me-loader) |
| **Backup and app updates** | Selective settings/app-data archives, validated schemas, interrupted-restore recovery, signed update/rollback workflow and update-journal recovery | **Local:** isolated round trips and interruption fixtures; archive versions and firmware packages remain distinct. [App bundles](android81/RELEASE-APPS.md) · [Reliability work](android81/SHELL-SIX-OPTIMIZATIONS.md) |
| **More built-in tools** | News/podcasts, dictionary/study, expenses, metronome, QR codes and contextual help | **Mixed:** local parser/storage/QR fixtures and source wiring; external providers and long sessions require their own tests. [Pocket apps](android81/POCKET-APPS.md) |

### Android APK trials

Both publisher-supplied APKs installed on the ARMv7 Nokia and opened on Android
8.1. Launch them from **Applications → Android apps**. WhatsApp has a tall
onboarding screen. **Menu → Keypad mouse**, then **`*`** for scroll mode,
reveals the bottom controls. MiXplorer Beta opened local storage with root
access disabled and read an audit-owned text file in Code Editor.

| WhatsApp · keypad mouse | MiXplorer · test folder |
| :---: | :---: |
| <a href="android81/screenshots/ui-audit-2026-12-02/whatsapp-keypad-mouse.png"><img src="android81/screenshots/ui-audit-2026-12-02/whatsapp-keypad-mouse.png" width="220" alt="WhatsApp welcome screen scrolled down using the KeyShell keypad mouse"></a> | <a href="android81/screenshots/ui-audit-2026-12-02/mixplorer-files.png"><img src="android81/screenshots/ui-audit-2026-12-02/mixplorer-files.png" width="220" alt="MiXplorer showing the audit’s local text file on the Nokia"></a> |

See the [APK trials](android81/UI-AUDIT-2026-12-02.md#apk-trials) for versions,
input behavior and account or storage coverage.

### Android and hardware integration

| Component | Recorded state | Remaining boundary |
| --- | --- | --- |
| **Boot / display / graphics** | Android boots on the reference device; stock-derived kernel, SPI RGB565 display path and Adreno 304 integration | Engineering port; presentation timing and broad graphics compatibility need continued testing. [Graphics](android81/ADRENO-INTEGRATION.md) · [Latency](android81/UI-LATENCY.md) |
| **Speaker and phone audio** | Qualcomm audio integration, speaker playback and supervised call/audio trials recorded | Earpiece/headset/Bluetooth routes, interruptions and handover need a larger repeatable matrix. [Audio](android81/AUDIO-BRINGUP.md) · [Headset](android81/WIRED-HEADSET.md) |
| **Dual SIM / LTE / IMS** | Both SIMs in standby; LTE/data and selected-slot IMS voice registration verified in dated trials | Simultaneous dual LTE/dual VoLTE is unverified. The 17 November comparison observed one LTE stack + one GSM stack on both Android and KaiOS with the tested SIM pair. [Read the modem comparison](android81/IMS-DUAL-SLOT.md#live-comparison-with-stock-kaios-17-november) |
| **Wi-Fi / hotspot** | Wi-Fi association/Internet and tethering to another phone verified; initialization survived follow-up boots | Long-duration reconnect/suspend tests remain. Radios were not toggled for the new gallery. [Connectivity](android81/CONNECTIVITY-BRINGUP.md) |
| **Bluetooth** | Earlier HID input, A2DP audio and OPP file-transfer evidence | HFP/call audio and a wider accessory matrix remain open. [Hardware inventory](android81/LEO-SHELL-AUDIT.md#shared-functions-and-hardware) |
| **Camera** | One HAL1 camera, preview and JPEG capture, including a capture after reboot | Video capture and broader HAL stability are unfinished. [Camera runtime](android81/CAMERA-RUNTIME.md) |
| **USB / storage** | ADB, microSD and file-transfer paths work in recorded tests | Intermittent USB/ADB reconnection and MTP transition validation remain open. [16 November follow-up](android81/PROJECT-AUDIT-2026-11-13.md#16-november-follow-up) |
| **GPS** | GPS/provider UI and request lifecycle are implemented | A real satellite fix has not been verified. [Inventory](android81/LEO-SHELL-AUDIT.md) |
| **Recovery / internal install / SD boot** | Native keypad recovery; exact clean-install packages verified by partition readback; dated internal/SD boot evidence | Full KaiOS restoration, EDL/QFIL flashing and SD telephony/data need further hardware validation. [Install record](android81/FLASH-FROM-STOCK.md) · [Recovery](android81/LEO-RECOVERY.md) |

## Recent system UI fixes

Android's native **Mobile network** page and **PackageInstaller** received scoped
rendering corrections on the Nokia. The installer no longer repeats confirmation
text, and its app-name header remains readable. The manifest/header fix retains
the original package identity, signer and installation decisions.

| Corrected installer · 21 November | Native permission dialog · 21 November | N0d3 boot artwork · rendered preview |
| :---: | :---: | :---: |
| <a href="android81/screenshots/installer-rendering/after.png"><img src="android81/screenshots/installer-rendering/after.png" width="160" alt="Corrected native Android PackageInstaller confirmation"></a> | <a href="android81/screenshots/installer-rendering/permission.png"><img src="android81/screenshots/installer-rendering/permission.png" width="160" alt="Native permission dialog with keypad focus on Deny"></a> | <a href="android81/screenshots/keyshell-2026-11-17/boot.gif"><img src="android81/screenshots/keyshell-2026-11-17/boot.gif" width="160" alt="Rendered preview of the installed N0d3 KeyShell boot animation"></a> |

[Installer fix and checks](android81/PACKAGEINSTALLER-RENDERING.md) ·
[Android system UI integration](android81/ANDROID-KEYPAD-NAVIGATION.md) ·
[Boot animation](android81/BOOTANIMATION-SD.md)

<a id="known-issues"></a>

## Known issues / unfinished work

| Area | What still needs work |
| --- | --- |
| **Firmware freshness** | Package and validate a firmware kit containing the latest shell, IME and system UI fixes together. Existing firmware downloads are tied to earlier snapshots. |
| **Power / suspend** | First valid unplug trial: **4 h 22 min**, **94.9% suspended**, battery **99% → 98%**, with Opera stopped. Native screen wake: **0.34 s vs 1.64 s** on USB. Repeat longer discharge and keypad wake after prolonged unplugged suspend before claiming daily autonomy. [Recorded trial](android81/POWER-WAKE-J2ME.md#battery-trial-2026-11-23) · [Keypad wake/unlock follow-up](android81/KEYPAD-WAKE-UNLOCK.md) |
| **Modem / calling** | Broader carrier-call, DTMF, handover, Bluetooth HFP and VoWiFi checks; independent second-stack LTE/IMS evidence before any dual-VoLTE claim. |
| **USB** | Resolve the intermittent reconnect behavior and complete real MTP transition trials. |
| **Modern websites** | Assess a compatible newer WebView and repeat cursor/editor/media tests. The current selected provider is WebView 61.0.3163.98. See the [external browser trials](android81/KEYSHELL-WEB-BROWSER.md#firefox-trial). |
| **Hardware completeness** | Verify a real GPS fix; finish camera video and test more camera/audio interruptions and removable-storage failures. |
| **Messaging / language** | MMS is absent. Add English T9 coverage and expand application/editor compatibility. |
| **Recovery / other devices** | Complete a verified stock-return run and recovery-only QFIL trial; validate SD radio services and investigate Nokia 8000 / other variants separately. |
| **Extended services** | WebUI HTTPS, concurrent-transfer protection and browser/device checks are implemented. Expand external email, SSH, feed, router and long-session validation. [WebUI evidence](android81/WEBUI.md). |

<a id="din-taste"></a>

## Keypad controls

| Screen | Keys | Action |
| --- | --- | --- |
| Home | **OK** with no focus | Open Applications |
| Home | **Left / Right** | Focus a shortcut, compact weather or a contextual card |
| Home | **Up / Down** | Quick Settings / notifications |
| Home | **Hold 0 / 1** | Now Playing / local search |
| Home | **Tap a digit** | Open the dialer with that digit |
| Home | **\* / #** | Switch / open the current card |
| Apps | **D-pad / OK** | Select / launch; left softkey opens Options |
| Apps | **\* / #** | Previous / next page |
| Shell or compatible Android screen | **Dedicated Menu** | Global menu, app switching, notifications, quick controls and optional pointer |
| Pointer | **D-pad / OK / #** | Move / click / leave pointer mode |
| Graphical browser | **D-pad / OK** | Move cursor / click; scroll at screen edges |
| Browser, outside an editor | **\* / #** | Scroll mode / cursor mode |
| Now Playing | **← / →** or **\*** | Switch Music / Internet / FM while audio continues; Library is on Music |
| Now Playing | **#** | Open the selected player or the Internet-radio directory |
| Internet radio | **4 / 5 / 6** | Previous preset / play-stop / next preset |
| Standby | **Left softkey or OK, then \*** | Complete both presses within three seconds to unlock |

Change the shell language from **Settings → Appearance → Personalization → Text and language → Language / Limbă**.
The two softkey actions are visible at the bottom. Detailed instructions live
under each page's **Info / Help**. Presets are available from **Apps → Options →
Personalization → Home and standby**. [Full Home guide](android81/LEO-HOME.md)

<a id="changelog"></a>

## How the project reached this point

| Stage | Work completed | Record |
| --- | --- | --- |
| **October · Android bring-up** | Boot, display/Adreno and UI scheduling; Qualcomm audio, LTE data, Wi-Fi/BT/hotspot; physical calling/text input | [Development log](android81/STATUS.md), [graphics](android81/ADRENO-INTEGRATION.md), [connectivity](android81/CONNECTIVITY-BRINGUP.md) |
| **Late October · device services** | Camera HAL1/JPEG, selected-slot IMS integration, native recovery and a verified clean installation | [Camera](android81/CAMERA-RUNTIME.md), [IMS](android81/IMS-DUAL-SLOT.md), [flash record](android81/FLASH-FROM-STOCK.md) |
| **13–16 November · packaging and audit** | Feature atlas, signed app/ROM tooling, backup/restore follow-ups, internal installation and SD/recovery radio initialization | [Project audit](android81/PROJECT-AUDIT-2026-11-13.md), [packages](android81/GITHUB-PACKAGES.md) |
| **17 November · KeyShell identity** | N0d3 naming, Gaia artwork/wallpapers, square app tiles and subtitle, dedicated radio player, larger Settings, themes, lock screen, J2ME handoff and boot animation | [Modern UI](android81/LEO-MODERN-UI.md), [boot artwork](android81/BOOTANIMATION-SD.md) |
| **17 November · modem comparison** | Same-phone, same-SIM Android/KaiOS NAS/DMS comparison and selected-slot IMS follow-up | [Measured results](android81/IMS-DUAL-SLOT.md#live-comparison-with-stock-kaios-17-november) |
| **18–19 November · web and daily UI** | Native graphical browser, D-pad cursor, delayed web-editor focus, shared browser records, consistent files/gallery/player and keypad actions | [Browser](android81/KEYSHELL-WEB-BROWSER.md), [daily UI](android81/DAILY-UI-POLISH.md), [browser follow-up](android81/BROWSER-DAILY-USE.md) |
| **21 November · reliability** | Full text scaling on remaining pages, stable focus, incremental Quick Settings, idle work/cache handling, interrupted-update recovery and native installer artifact fix | [Six refinements](android81/SHELL-SIX-OPTIMIZATIONS.md), [installer](android81/PACKAGEINSTALLER-RENDERING.md) |
| **23 November · Home and standby** | Balanced dashboard, separate weather, explicit notification counters, shared standby styling, clearer softkeys and three presentation presets | [Implementation and validation](android81/HOME-STANDBY-UI.md) |
| **27 November–2 December · controls, radio and APK trials** | Faster WebUI remote, a corrected brightness slider, 100 bundled Internet stations, live spectrum and three Now Playing tabs | [December audit](android81/UI-AUDIT-2026-12-02.md) |

<a id="auditul-proiectului"></a>

## Validation snapshot

| Check | Result and scope |
| --- | --- |
| **Current shell APK** | `92fb4a2c5dec4f777ac11ee39d78cc6c5736dcd72f8fdd59f40fb2dcbbc27a11` · signed app update tested on the reference Nokia. [Android theme release](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-android-themes-v1.0) |
| **Source inventory** | 50 fixed catalog entries, 36 launcher destinations and 14 contextual or Settings-only routes. The manifest declares 111 activities and one alias. |
| **Current UI** | Both Android theme packs applied on the Nokia and captured in the gallery above. [December interface audit](android81/UI-AUDIT-2026-12-02.md) |
| **3 December APK integrity** | All 431 earlier external dependency classes retained, 2,364 total classes, zero duplicate definitions. Home, accessibility, notifications listener and IME checked after replacement. |
| **Earlier validation** | 700 Home/standby checks and 188 daily UI checks on the dated November build. [November evidence](android81/SHOWCASE-2026-11-23.md) |

The installed APK is a newer app update on the existing Android port. Each
downloadable firmware kit retains its own validation date.

## KeyShell Recovery

A standalone, keypad-operated recovery for the **Nokia 6300 4G TA-1286**.
Use the D-pad and OK to install a system, prepare or boot a microSD profile,
back up or restore partitions, and review recovery logs.

### KeyShell Stability ROM

Version 1.1 centers the dashboard clock and date, defaults to 24-hour time,
and requires a complete OK press to open a launcher item. Change the
shared Android and KeyShell format in **Settings → Date & time → Time format**.
The ROM includes Android · Light and Dark, software rendering for the KeyShell
web apps, and a first-boot limit of 8 cached Android processes.

Use KeyShell Recovery Universal v1.1 on the Nokia 6300 4G TA-1286 development
unit `695d`. The signed ZIP supports a separate microSD profile or a clean
eMMC install that erases internal data.
[ROM and SHA-256 checksums](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-rom-stability-v1.1) ·
[Installation steps](android81/QUICK-INSTALL.md#keyshell-stability-rom)

### December 5 clean ROM

The Android 8.1 ROM now includes the numbered KeyShell launcher and the
updated keypad IME with the corner typing indicator. Put the ROM ZIP in
`LeoRecovery/packages/` or extract the microSD kit to the card root. In the
matched Recovery, choose **Install → Install from SD → Android + KeyShell**.
Choose **Install to eMMC** for a clean install that erases internal data or
**Prepare on microSD** for a separate Android profile. This package targets
the TA-1286 development unit with device ID `695d`.
[ROM, microSD kit and matching Recovery downloads](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-rom-20261205) ·
[Installation steps](android81/QUICK-INSTALL.md#december-5-rom)

### December 3 Recovery reference

[Download the December 3 ARM candidate](https://github.com/smp971/nokia-6300-android81/releases/download/leo-dual-install-20261203/keyshell-recovery-candidate-20261203.zip) ·
[Recovery guide](android81/LEO-RECOVERY.md) ·
[Public ROM ZIPs, images and checksums](https://github.com/smp971/nokia-6300-android81/releases/tag/leo-dual-install-20261203)

| Main menu | Install and signature options | Choose a destination |
| :---: | :---: | :---: |
| <img src="android81/screenshots/keyshell-recovery-2026-12-03/home.png" width="220" alt="KeyShell Recovery main menu"> | <img src="android81/screenshots/keyshell-recovery-2026-12-03/install.png" width="220" alt="Install menu with Other ZIPs and signature checking off"> | <img src="android81/screenshots/keyshell-recovery-2026-12-03/destination.png" width="220" alt="Android plus KeyShell destination menu with eMMC and microSD choices"> |

These 240 × 320 previews were rendered on PC using the native Recovery
framebuffer. [All recovery previews](android81/screenshots/keyshell-recovery-2026-12-03)

### Install and boot choices

Put the approved Android + KeyShell or KaiOS ZIP in `LeoRecovery/packages/`
on the card. From **Install → Install from SD**, select the system and choose
**Install to eMMC** or **Prepare on microSD**. Recovery checks each pinned ROM
and its images against their SHA-256 values.

| Choice | What it does |
| --- | --- |
| **Android + KeyShell on eMMC** | The clean install writes System, empty Userdata and Boot, in that order. Back up your data before a real install. |
| **KaiOS on eMMC** | The restore writes System and Boot. Reset internal Data and Cache before the first KaiOS boot. |
| **Android or KaiOS on microSD** | Prepare `LeoAndroid/` or `LeoKaiOS/` with its own System, Data and Cache. Select a one-time SD boot in **Boot and power**. A normal restart returns to the internal OS. |
| **Other ZIPs** | Browse microSD for a compatible non-A/B ZIP and confirm the installation. Signature checking starts **OFF** for this manual route. **ON** uses the original recovery verifier. |

An unsigned ZIP selected through **Other ZIPs** runs its installer with root
access after confirmation. The pinned Android + KeyShell and KaiOS installs
always use their compiled SHA-256 checks. [ZIP compatibility and confirmation](android81/LEO-RECOVERY.md#other-zips)

### KaiOS and Android + KeyShell installation simulations

Both release ZIPs went through system selection, eMMC confirmation, image
extraction, and SHA-256 readback verification. The simulation redirected all
partition writes to temporary files on the PC. The Nokia and its partitions
were untouched.

<a href="android81/screenshots/keyshell-recovery-2026-12-03/rom-install-simulation.gif"><img src="android81/screenshots/keyshell-recovery-2026-12-03/rom-install-simulation.png" width="764" alt="Simulated eMMC installation of KaiOS and Android plus KeyShell from selection through verified completion"></a>

[Watch the side-by-side simulation](android81/screenshots/keyshell-recovery-2026-12-03/rom-install-simulation.gif)

### QFIL and hardware validation

The recovery-only QFIL kit writes the earlier Unified Recovery to p33.
That image previously booted on Nokia through the direct recovery path.
The December kit passed PC checks. QFIL flashing and physical installation with
the latest KeyShell Recovery candidate still need separate handset trials.
[Fast installation guide](android81/QUICK-INSTALL.md)

<details>
<summary><b>Earlier Unified Recovery captures from Nokia</b></summary>

| Recovery menu | Verified installation screen |
| :---: | :---: |
| <img src="android81/screenshots/leo-recovery-02-sd-menu.png" width="220" alt="Earlier Leo Recovery menu on Nokia"> | <img src="android81/screenshots/leo-recovery-install-complete.png" width="220" alt="Earlier verified Recovery installation on Nokia"> |

</details>

<a id="installation-and-recovery"></a>

## Downloads, installation and recovery

| Starting point | Route | Status |
| --- | --- | --- |
| **Already on a compatible KeyShell Android port** | Download the signed KeyShell APK with Android · Light and Android · Dark, or build KeyShell/Keypad APKs from source | [Android theme APK](https://github.com/smp971/nokia-6300-android81/releases/tag/keyshell-android-themes-v1.0) · [App-update workflow](android81/RELEASE-APPS.md) |
| **Rooted KaiOS on the exact TA-1286 reference device** | Follow the recovery-entry, backup, clean-install and post-install procedure | Exact dated packages have hardware evidence. Internal clean installation erases userdata. [Install / stock return](android81/FLASH-FROM-STOCK.md) |
| **Firmware/recovery artifacts** | Use the package index, checksums and the guide matching the specific archive | Public December release and earlier dated packages. Some historical November kits require access. [Package index](android81/GITHUB-PACKAGES.md) · [Releases](https://github.com/smp971/nokia-6300-android81/releases) |
| **microSD profiles** | Use the matching SD storage layout and Recovery | Dated boot evidence; complete SD telephony/data validation remains open. [SD boot](android81/KAIOS-SD.md) · [Recovery](android81/LEO-RECOVERY.md) |
| **Locked stock / another phone variant** | Device-specific bring-up and recovery work first | No universal unlock, stock-signed OTA or Nokia 8000 installation is validated here |

Firmware artifacts are pinned to their own dates; update the current apps
separately. Proprietary runtime, modem/NV/persist data, private keys and personal
backups stay outside the source repository. The recovery guides explain the
exact-device prerequisites and tested post-install fixes.

<a id="architecture"></a>

## Architecture / source map

| Layer | Main sources | Responsibility |
| --- | --- | --- |
| **Android device port** | [Device tree](android81/device/nokia/leo), [reproducible source pins](android81/repro), runtime/bring-up reports | Kernel/platform configuration, display, graphics, audio, connectivity and telephony integration |
| **Interactive shell** | [visual-shell](android81/visual-shell) | `MainActivity`, `LeoHome`, app catalog, native pages, common lists/forms/tabs/dialogs and Home/standby presentation |
| **Keypad IME** | [keypad-ime](android81/keypad-ime) | Multi-tap, Romanian T9, candidate handling and text entry |
| **System input / Android UI** | [Framework keypad work](android81/framework-keypad), [system-dark](android81/system-dark), [integration guide](android81/ANDROID-KEYPAD-NAVIGATION.md) | Physical routes in Android Settings, SystemUI, notifications and system dialogs |
| **Recovery / release tooling** | [leo-recovery](android81/leo-recovery), [app releases](android81/RELEASE-APPS.md), [ROM bundles](android81/RECOVERY-BUNDLE.md) | Native recovery, device/package verification, install/update/rollback and offline artifact checks |

Common components own typography, focus, softkeys and lifecycle handling. App
destinations live in one stable registry. Android IDs `ro.leo.visual` and
`ro.leo.keypad` preserve compatible updates; the visible project identity is
**KeyShell**, part of the wider **N0d3** project. The separate SIP client is
**keySIP**; its existing package and origin preserve the owner's account.

<a id="building-leo"></a>
<a id="pentru-cei-care-vor-să-construiască"></a>
<a id="building-keyshell"></a>

## Building and checking the project

The app build uses **Java 8**, API 27, pinned dependencies and the local SDK/tool
setup described in [REBUILD](android81/REBUILD.md). The full Android port also
needs the documented device/vendor inputs. A clean full-ROM rebuild on a new PC
is a separate validation goal from the working app build.

```powershell
# Full-source Windows shell APK
python -X utf8 android81/build-pocket-apps-windows.py

# Source/manifest inventory and host checks
python -X utf8 android81/audit-leo-shell.py
python -m unittest discover -s android81/tests
```

```bash
# Shell + IME using the prepared AOSP environment
bash android81/repro/build-apps.sh
```

Device checks and the screenshot fixture are documented in the
[showcase report](android81/SHOWCASE-2026-11-23.md) and
[Home/standby report](android81/HOME-STANDBY-UI.md). They require the explicit
project handset, an idle phone and the appropriate prepared host environment.

<a id="ce-mai-avem-de-construit"></a>
<a id="roadmap"></a>

## Roadmap — next acceptance targets

### Release and everyday reliability

- [ ] Build one dated firmware kit containing the current shell/IME/system fixes;
  complete clean-install, first-boot, permissions and update/rollback checks.
- [x] Complete the first valid physical USB-unplug trial: **4 h 22 min**,
  **94.9% system suspension**, battery **99% → 98%**. [Evidence and conditions](android81/POWER-WAKE-J2ME.md#battery-trial-2026-11-23)
- [ ] Repeat longer discharge and physical keypad wake after prolonged unplugged
  suspend; extend startup, memory-pressure and longer audio/browser sessions.
- [ ] Diagnose the intermittent USB reconnect and verify real MTP transitions.
- [ ] Evaluate a newer compatible WebView and repeat cursor, editor, page-resume
  and media checks against the replacement provider.

### Hardware and compatibility

- [ ] Expand real calling/audio tests: carrier DTMF, handover, HFP and VoWiFi.
- [ ] Investigate dual LTE/IMS configurations with independent NAS/IMS evidence;
  retain the measured Android/KaiOS comparison as the baseline.
- [ ] Verify GPS acquisition; finish camera video and more interruption tests.
- [ ] Complete stock restoration and the scoped QFIL recovery trial; validate SD
  registration, voice, SMS and mobile data.
- [ ] Validate other Nokia variants, including the 8000, before advertising support.

### Apps and polish

- [ ] Extend English T9 and third-party editor/navigation coverage.
- [ ] Expand corrupt/large file, removable-card and interrupted import/restore tests.
- [x] Add authenticated phone WebUI, remote keypad/screen and concurrent-upload protection.
- [ ] Expand external-provider, PC Wi-Fi/router and long-session trials.

<a id="harta-proiectului"></a>

## Documentation and credits

[Documentation index](android81/README.md) ·
[Hardware/development log](android81/STATUS.md) ·
[Source and feature audit](android81/LEO-SHELL-AUDIT.md) ·
[Historical work and original READMEs](archive/README.md)

- **Android/AOSP and device-port references:** platform sources and the
  [Nokia Leo reference](https://github.com/ducmbuii/nokia-leo), plus the
  [kernel source reference](https://github.com/bmndc/nokia-leo); pinned projects and
  local adaptations are recorded in [repro](android81/repro) and the build guides.
- **Mozilla Gaia:** selected unmodified icons, SIM artwork and wallpapers, with
  the bundled notices and original source revision. [Icons](android81/visual-shell/assets/catalog-icons/gaia/README.md) · [Wallpapers](android81/visual-shell/assets/wallpapers/gaia/README.md)
- **Java ME:** [J2ME Loader](https://github.com/nikita36078/J2ME-Loader), installed
  separately from KeyShell.
- **Third-party components:** the per-component notices live in
  [Pocket licenses](android81/visual-shell/assets/licenses/POCKET-THIRD-PARTY.txt).

For a useful issue report, include the device variant, ROM/package date or APK
hash, exact key sequence, expected/observed behavior and whether it survives a
normal restart. Remove phone numbers, account data and identifiers from logs.
