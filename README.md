# Termux:Styling

> ### About this fork
>
> A fork of [termux/termux-styling](https://github.com/termux/termux-styling) carrying the
> `color-font-previews` branch.

## Previews in the lists

<img src="docs/fork/colors.jpg" width="300" alt="Colour scheme list with previews" />
<img src="docs/fork/fonts.jpg" width="300" alt="Font list with previews" />

Both lists used to show nothing but the name of each option, so the only way to find out what a
scheme looked like was to select it and go back to the terminal. Across 114 schemes and 26 fonts
that turns picking one into pure trial and error.

The rows now carry a preview:

- **Colour schemes** draw the row in the scheme's own `background` and `foreground`, with a sample
  command line and a strip of its `color1`..`color6` ANSI colours underneath. Light and dark
  variants are obvious at a glance.
- **Fonts** render the sample line in the font itself.

Preview data is read once while the lists are built. A scheme or font that cannot be read is still
listed, just without a preview.

### Download

The APK is on the [releases page](https://github.com/kedimuzafer/termux-styling/releases).

It is signed with `testkey_untrusted.jks`, the key committed in the Termux repos, so it matches the
[kedimuzafer/termux-app](https://github.com/kedimuzafer/termux-app) build and any other debug build
from source. It will **not** install alongside an F-Droid or Play Store Termux — Android requires a
plugin to carry the same signature as the app it extends.

### Building

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/termux-styling-app_v0.32.1+debug.apk
```

This app must be signed with the **same key** as the Termux app itself, otherwise Android refuses to
install it alongside. Building both from source with the repo's debug key makes them match. The
companion Termux fork is at
[kedimuzafer/termux-app](https://github.com/kedimuzafer/termux-app).

***



[![Build status](https://github.com/termux/termux-styling/workflows/Build/badge.svg)](https://github.com/termux/termux-styling/actions)
[![Join the chat at https://gitter.im/termux/termux](https://badges.gitter.im/termux/termux.svg)](https://gitter.im/termux/termux)

A [Termux](https://termux.org) add-on app to customize the terminal font and
color theme.

When developing (or packaging), note that this app needs to be signed with the
same key as the main Termux app in order to have the permission to modify the
required font or color files.

## Installation

Termux:Styling application can be obtained from [F-Droid](https://f-droid.org/en/packages/com.termux.styling/).

Additionally we provide per-commit debug builds for those who want to try
out the latest features or test their pull request. This build can be obtained
from one of the workflow runs listed on [Github Actions](https://github.com/termux/termux-styling/actions/workflows/github_action_build.yml?query=branch%3Amaster+event%3Apush)
page.

Signature keys of all offered builds are different. Before you switch the
installation source, you will have to uninstall the Termux application and
all currently installed plugins. Check https://github.com/termux/termux-app#Installation for more info.

## How to use

1. When inside Termux, long press anywhere on the terminal.
2. Select `More...` in the resulting dialog.
3. Select `Style` in the next dialog.
4. Click either `CHOOSE COLOR` or `CHOOSE FONT` depending on what you want to customize.
