<div align="center">

<img src=".github/assets/icon.png" width="128" height="128" alt="LibreBuds icon" />

# LibreBuds

**Open-source companion app for HUAWEI FreeBuds on Android.**<br />
Battery, noise control, gestures, equalizer and a popup when you open the case. No root, no vendor app.

<a href="https://github.com/librebuds/librebuds/releases"><img src="https://img.shields.io/github/v/release/librebuds/librebuds?include_prereleases&label=release" alt="Latest release" /></a>
<a href="https://github.com/librebuds/librebuds/releases"><img src="https://img.shields.io/github/downloads/librebuds/librebuds/total?label=downloads" alt="Downloads" /></a>
<a href="LICENSE"><img src="https://img.shields.io/github/license/librebuds/librebuds?color=blue" alt="License: GPL-3.0" /></a>
<img src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white" alt="Android 13+" />
<img src="https://img.shields.io/badge/platform-Android-3DDC84" alt="Platform: Android" />
<a href="https://github.com/librebuds/librebuds-windows"><img src="https://img.shields.io/badge/Windows-librebuds--windows-0078D4" alt="Windows version" /></a>

<br />

<a href="https://github.com/librebuds/librebuds/releases"><b>Download</b></a> ·
<a href="#features">Features</a> ·
<a href="#supported-models">Supported models</a> ·
<a href="#automation-tasker">Tasker</a> ·
<a href="#faq-and-troubleshooting">FAQ</a> ·
<a href="#building-from-source">Build</a>

</div>

<br />

<p align="center">
  <img src=".github/assets/screenshots/home-light.webp" width="200" alt="Home screen with the connected earbuds and their battery levels" />
  <img src=".github/assets/screenshots/device-light.webp" width="200" alt="Device screen with left, right and case battery and noise control" />
  <img src=".github/assets/screenshots/levels-light.webp" width="200" alt="Noise cancellation level picker" />
  <img src=".github/assets/screenshots/eq-light.webp" width="200" alt="Custom equalizer preset editor" />
</p>
<p align="center">
  <img src=".github/assets/screenshots/card-dark.webp" width="200" alt="Card popup with the case animation, shown when the case opens" />
  <img src=".github/assets/screenshots/island-dark.webp" width="200" alt="Island popup at the top of the screen" />
  <img src=".github/assets/screenshots/gestures-dark.webp" width="200" alt="Pinch and head gesture settings" />
  <img src=".github/assets/screenshots/device-dark.webp" width="200" alt="Device screen in dark theme" />
</p>

> [!NOTE]
> LibreBuds is in early testing. Builds on the releases page are marked as pre-releases while
> the feature set settles. Bug reports with a diagnostics export are very welcome.

## Features

| Feature | Details |
| --- | --- |
| **Popup when the case opens** | A card that slides up with an animation of your model's case opening, in the colour of your earbuds, or a compact island at the top of the screen. Shows left, right and case battery. |
| **Battery** | Separate levels for the left earbud, right earbud and case, with charging state. Also in a notification while the earbuds are connected, a home screen widget and the quick settings tile. |
| **Out of the way** | The status bar icon and notification are there only while FreeBuds are connected. The list shows only the earbuds connected right now. |
| **Noise control** | Off, noise cancellation and awareness, with the levels your model offers (for example Dynamic, Cozy, General, Ultra or Dual-engine). |
| **Awareness modes** | Standard, voice mode and adaptive awareness, plus the awareness level where supported. |
| **Gestures** | Double tap, triple tap, touch and hold, swipe and the noise control cycle, per earbud and during calls. Pinch controls on stem models. Head gestures (nod, shake) to answer or decline calls. |
| **Equalizer** | Built-in presets and up to three custom presets with a 10-band editor. |
| **Find earbuds** | Play a sound on the left or right earbud. |
| **Sound** | Low latency mode, sound quality priority, pickup mode and voice prompt language. |
| **Spatial audio** | Processed by the earbuds: off, fixed or head tracking, with a choice of room, on models that report it. On FreeBuds Pro 5 it needs the stable connection priority; the app asks before switching it. |
| **Case and battery** | Charging case sounds on or off, and the charge cycles of each earbud, on models that report them. |
| **Multipoint** | Turn dual connection on or off, see the connected devices, pick the preferred one, connect or disconnect them. |
| **More settings** | Wear detection, single-earbud noise cancelling, adaptive volume, conversation awareness, ear tip type, drop detection, rest reminders and HD calls, depending on the model. |
| **Quick settings tile** | Battery at a glance and noise control from the notification shade. |
| **Widgets** | A battery widget and a noise control widget. |
| **Connection island** | A small island when the earbuds connect or move to another device, with an undo action. |
| **Live Update** | Optional, off by default. [Battery in the status bar and on the lock screen](#live-update), with noise control buttons. |
| **Automation** | Optional, off by default. [Control the earbuds from Tasker](#automation-tasker) and similar apps. |
| **Material You** | Optional dynamic colours, light and dark theme. |

Which settings appear depends on what your earbuds report. Settings that have not yet been
confirmed on a given model are labelled *Experimental* in the app.

## Supported models

| Model | Status | Settings | Popup art |
| --- | --- | --- | --- |
| FreeBuds 5 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds Pro 5 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds 6 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds Pro 2 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds Pro 3 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds Pro 4 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds 4 | ✅ Tested on hardware | Full | Model animation |
| FreeBuds 3 | ✅ Tested on hardware | Battery, noise control | Model animation |
| FreeBuds Neo | 🟡 Expected to work | Battery, noise control, wear detection, gestures, equalizer, multipoint | Generic animation |

<details>
<summary>🟡 <b>Other models with basic support</b> (battery and noise control, expected to work)</summary>

<br />

| Family | Models |
| --- | --- |
| FreeBuds | 3i, 4i, 4E, 4E (no ANC, battery only), 5i, 6i, 7, 7i, A1 (no ANC), Pro, Pro 2+, Studio |
| FreeBuds SE | SE, SE 2, SE 3 (no ANC), SE 4 ANC, SE 5 MAX |
| FreeBuds Lipstick | Lipstick, Lipstick 2 |
| FreeClip and FreeArc | FreeClip, FreeClip 2, FreeClip 2 (Collector's Edition), FreeArc |
| FreeLace | FreeLace, FreeLace Pro, FreeLace Pro 2 |
| Other | W Buds, W Buds 2, Eyewear, Eyewear 2 |

A1 and SE 3 also list gestures, equalizer and low latency. These models use a generic popup animation.

</details>

LibreBuds shows FreeBuds 3, 4, 5, 6 and Pro 2 to Pro 5 in their own colour, which the earbuds report
themselves. A colour it does not know is shown in white.

| Symbol | Meaning |
| --- | --- |
| ✅ | Tested with real earbuds |
| 🟡 | Supported in the app, not yet tested on this model. Reports welcome |

Tested on a model that is not marked ✅? Please [open an issue](https://github.com/librebuds/librebuds/issues)
with the result and a diagnostics export, so it can be marked.

## Download and install

1. Download the latest `librebuds-<version>.apk` from [GitHub Releases](https://github.com/librebuds/librebuds/releases).
   Release APKs are signed, so later versions install over earlier ones.
2. Open the APK on your phone and allow installs from your browser or file manager when asked.
3. Start LibreBuds and grant the permissions on the welcome screen.

Requires Android 13 or newer. LibreBuds is not on Google Play yet.

<details>
<summary><b>"Display over other apps" is greyed out or blocked</b></summary>

<br />

Android treats this permission as a *restricted setting* for apps installed from a file. Open
**App info** for LibreBuds, tap the **⋮** menu, choose **Allow restricted settings**, then grant
the permission again.

</details>

## Permissions

| Permission | Why |
| --- | --- |
| **Nearby devices** (Bluetooth connect and scan) | Talk to your paired earbuds, and notice when their case opens nearby for the popup. Declared as never used for location. |
| **Notifications** | Battery status while your earbuds are connected, and the case popup when it cannot be drawn over other apps. |
| **Display over other apps** | Draw the popup card and the island over other apps. Without it, the popup shows as a notification. |
| **Companion device** (optional) | "Reliable background start" lets Android start LibreBuds when your earbuds connect, even after the system stopped the app. Android asks you to confirm. |

LibreBuds has no internet permission. It does not collect or send any data. Fonts are loaded
through Android's downloadable fonts service.

## Live Update

<img src=".github/assets/screenshots/live-update.webp" width="360" alt="Lock screen with the LibreBuds Live Update: battery levels and noise control buttons" />

Turn on **Live Update** in LibreBuds settings. While the earbuds are connected, the status bar shows
the level of the earbud that runs out first, and the notification moves to the lock screen with a
button for each noise control mode your model has.

- It needs an Android 16 version with Live Updates. On other phones the setting is hidden.
- Android has its own switch for this per app. If it is off, LibreBuds shows a row that opens it.
- **Samsung Now Bar:** LibreBuds uses the standard Android Live Update and nothing specific to
  Samsung. Whether One UI shows it in the Now Bar is up to Samsung, and it has not been tested.
  Reports are welcome.

## Automation (Tasker)

Turn on **Control by other apps** in LibreBuds settings first. It is off by default, because while it
is on, any app installed on the phone can use these broadcasts. With it off, LibreBuds ignores them
and sends none. Tested with Tasker 6.7.9 and FreeBuds 6.

**Broadcasts LibreBuds accepts.** Send them to the package `io.github.librebuds`.

| Action | Extra |
| --- | --- |
| `io.github.librebuds.automation.SET_NOISE_CONTROL` | `noise_control`: `off`, `noise_cancellation` or `awareness` |
| `io.github.librebuds.automation.SET_LOW_LATENCY` | `low_latency`: `true` or `false` (`on` and `off` work too) |
| `io.github.librebuds.automation.GET_STATE` | none |

**Broadcasts LibreBuds sends.**

`io.github.librebuds.automation.STATE` is sent when one of its values changes, and as the answer to
`GET_STATE`. Values that are not known are left out. While not connected, only `connected` and
`trigger` are sent.

| Extra | Value |
| --- | --- |
| `trigger` | `change` or `request` |
| `connected`, `in_ear`, `low_latency` | `true` or `false` |
| `model` | Model name, for example `FreeBuds Pro 5` |
| `battery_left`, `battery_right`, `battery_case` | 0 to 100 |
| `charging_left`, `charging_right`, `charging_case` | `true` or `false` |
| `noise_control` | `off`, `noise_cancellation` or `awareness` |

`in_ear` is `true` when at least one earbud is worn. An earbud held in the hand can count as worn. It is
there only once the earbuds have reported it. Some models do not report every change by themselves, so
send `GET_STATE` when you need the current value.

`io.github.librebuds.automation.RESULT` answers each `SET_` command.

| Extra | Value |
| --- | --- |
| `command` | `set_noise_control` or `set_low_latency` |
| `result` | `ok` once the earbuds confirmed the change, otherwise `error` |
| `reason` | Only with `error`: `not_connected`, `not_supported` (by this model), `invalid_value`, `rejected`, `no_reply` or `unknown` |

**Example: turn on noise cancellation.** In a Tasker task, add **System → Send Intent** with

- Action: `io.github.librebuds.automation.SET_NOISE_CONTROL`
- Extra: `noise_control:noise_cancellation`
- Package: `io.github.librebuds`
- Target: `Broadcast Receiver`

**Example: say when an earbud runs low.** Add a profile **Event → System → Intent Received** with the
action `io.github.librebuds.automation.STATE`. Tasker turns each extra into a variable of the same
name, so its task can be **Alert → Flash** with the text `Left earbud: %battery_left%` and the
condition `%battery_left < 20`.

LibreBuds has to be connected to the earbuds. If Android stopped the app, a command starts it, but
Android may not let it connect from the background; the result is then `not_connected`. Setting the
app's battery use to **Unrestricted** avoids that. After a force stop, open LibreBuds once.

**Taps, pinches and head gestures cannot start a Tasker task.** The earbuds carry out the action you
assigned to a gesture and are not known to tell the phone about the gesture itself.

## Windows

The Windows app lives in a separate repository: [librebuds/librebuds-windows](https://github.com/librebuds/librebuds-windows),
a fork of [OpenFreebuds](https://github.com/melianmiko/OpenFreebuds).

## FAQ and troubleshooting

<details>
<summary><b>Tasker commands do nothing</b></summary>

<br />

Check that **Control by other apps** is on in LibreBuds settings; while it is off, there is no answer
at all. With it on, every `SET_` command is answered with a `RESULT` broadcast that says what went
wrong, for example `not_supported` for a mode your model does not have.

</details>

<details>
<summary><b>The popup does not show when I open the case</b></summary>

<br />

- Check that **Popup when the case opens** is on in LibreBuds settings.
- Grant **Nearby devices** and **Display over other apps** (see above for the restricted setting).
- Bluetooth must be on, and the earbuds must already be paired with the phone.
- The popup appears once per opening. Close the case for a few seconds before trying again.
- With the screen off, the popup can arrive with a delay.
- After Bluetooth was turned off and on, the first case opening may not show the popup. It works
  again once the earbuds have connected, or after turning **Popup when the case opens** off and on.

</details>

<details>
<summary><b>My earbuds are not in the list</b></summary>

<br />

The list shows only the FreeBuds connected to this phone right now. Take them out of the case, or
connect them in the Bluetooth settings, and they appear.

</details>

<details>
<summary><b>There is no LibreBuds icon in the status bar</b></summary>

<br />

That is normal while no FreeBuds are connected. The case popup works without it. If the icon is
also missing with FreeBuds connected, check that notifications are allowed for LibreBuds, including
the **FreeBuds connected** category (**Live Update** when that setting is on). An earlier version had a **Hide notification** button that
turned this category off.

</details>

<details>
<summary><b>The popup shows as a notification instead of a card</b></summary>

<br />

On the lock screen this is normal. Otherwise LibreBuds is not allowed to draw over other apps:
grant **Display over other apps** in App info.

</details>

<details>
<summary><b>LibreBuds stops updating in the background</b></summary>

<br />

Some phones stop background apps aggressively. Open **App info → Battery** and choose
**Unrestricted**, and turn on **Reliable background start** in LibreBuds settings.

</details>

<details>
<summary><b>"Controlled by another device"</b></summary>

<br />

Another phone or computer is currently connected to the earbuds' control channel. Tap
**Take over** to control them from this phone.

</details>

<details>
<summary><b>A setting does not change or shows Experimental</b></summary>

<br />

*Experimental* means the setting is supported by the model but not yet confirmed with real
earbuds. If it does not work, please open an issue with a diagnostics export.

</details>

## Building from source

You need JDK 17 or newer and the Android SDK (compile SDK 37). No keystore is needed for debug
builds.

```bash
git clone https://github.com/librebuds/librebuds.git
cd librebuds/android
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew test                      # unit tests
```

Release builds are signed only when `android/keystore.properties` (or the path in
`LIBREBUDS_KEYSTORE_PROPERTIES`) is present; otherwise `./gradlew :app:assembleRelease`
produces an unsigned APK.

Debug builds have a demo mode in settings that shows sample earbuds, useful for UI work without
hardware.

## Contributing

Bug reports, test results on new models and pull requests are welcome.

- When reporting a problem, attach a diagnostics export: **Settings → Share diagnostics** or
  **Save diagnostics to file**. The export leaves out serial numbers, host device names and full
  Bluetooth addresses.
- Mention your earbud model, firmware version (shown on the device screen) and phone.
- Before a pull request, run `./gradlew test` in `android/` and `python3 tools/check_ui_import.py`.

## Credits

- [LibrePods](https://github.com/librepods-org/librepods) (GPL-3.0): LibreBuds started as a
  remake of the LibrePods Android app. Its UI components, theme, island and popup window are
  imported and modified. No LibrePods media or fonts are included.
- [OpenFreebuds](https://github.com/melianmiko/OpenFreebuds): the base of
  [LibreBuds for Windows](https://github.com/librebuds/librebuds-windows).
- Material Symbols icons by Google (Apache License 2.0) and the Inter typeface (SIL Open Font
  License 1.1).

See [NOTICE](NOTICE) for details.

## License

LibreBuds is free software, licensed under the [GNU General Public License v3.0](LICENSE).

## Disclaimer

LibreBuds is an independent project. It is not affiliated with or endorsed by Huawei.
FreeBuds and HUAWEI are trademarks of Huawei Technologies Co., Ltd. Product names are used only
to identify compatible devices.
