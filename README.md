<div align="center">
  <h1>LightLauncher</h1>
  <p><strong>An open-source, offline-first Android launcher built for aftermarket car head units.</strong></p>

  [![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)
  [![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen.svg)](http://makeapullrequest.com)
</div>

---

## Why another car launcher?

Most Android launchers are built for phones and look out of place on a dashboard. LightLauncher is a focused, landscape head-unit shell with one home page, a compact bottom dock, and six purpose-built widgets.

## Features

### One Home Page

The home screen is a single 6×4 grid. There are no pages to swipe between and no multi-page setup. Widgets live on one canvas and can be arranged however suits the dashboard.

### Widgets

- **Clock** — digital or analog clock with the current date.
- **Now Playing** — track info, album art, and playback controls from any active media session. Assign a radio app to mirror its frequency and station readout with seek and open-app controls.
- **Gate** — open / stop / close your gate through the Tuya cloud, paired by QR code in widget options.
- **Battery** — classic voltage gauge fed by the passive `ACTION_BATTERY_CHANGED` broadcast (no polling). On head units that report vehicle power it shows the 12 V bus voltage.
- **Wi-Fi** — connected network, signal, band, and link speed from passive Wi-Fi broadcasts. Tap opens Wi-Fi settings.
- **Shortcuts** — a grid of app shortcuts with a dedicated Add tile; shortcuts can be reordered or removed in edit mode.

### Direct Layout Editing

Long-press the home page to enter edit mode. From there you can:

- Drag and resize widgets on the 6×4 grid
- Add or remove any of the six widgets
- Change widget options and assign a radio app
- Pick a wallpaper preset or choose an image with the system picker

### Bottom Bar

A compact floating dock over the wallpaper with quick access to Apps, launcher Options, and Android system settings.

### App Library

Lists installed and system apps, including apps that head units sometimes hide. LightLauncher hides itself from the list, and apps from the factory launcher are split into individual tools where applicable (for example screen off and restart).

Long-press any app to open its system **App info** screen or **Uninstall** it when supported. In picker mode the library becomes a full-screen app selector for shortcuts and the radio app.

### Settings

Settings keeps the essentials:

- **Permissions** — default launcher, notification access, Wi-Fi network name access, app info, and media diagnostics
- **Home** — an Edit Home Layout shortcut
- **Updates** — link to GitHub releases
- **Maintenance** — reset to defaults

### Onboarding

A short first-run flow introduces the single home page and widgets, then guides you through notification access and Wi-Fi permissions before setting the default launcher.

## Permissions

- **Notification access / media control** — used to read active media sessions for Now Playing and radio mirroring.
- **Fine location and nearby Wi-Fi devices** — used by the Wi-Fi widget to read the connected network name and status.
- **Package query** — used to list installed apps.
- **Uninstall confirmation** — used only to open the system uninstall prompt from the App Library.
- **SAF document picker** — used to select a custom wallpaper image without broad storage permissions.
- **Internet** — used only by the optional Gate widget to reach the Tuya cloud.

## Contributing

This project is open-source because it takes a community to make a launcher work across many head-unit models.

1. Test on your hardware and report issues.
2. Open a discussion for feature requests.
3. Fork, branch, and submit a pull request.
