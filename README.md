# FoodYou OCR

An offline nutrition-table OCR fork of [Food You](https://github.com/maksimowiczm/FoodYou) (originally created by [Mateusz Maksimowicz](https://github.com/maksimowiczm)).

I built this fork because a lot of German and European supermarket products aren't indexed by barcode in Open Food Facts. Instead of typing macros manually when a barcode comes up empty, you can point your camera (or pick a photo from your gallery) at the *Nährwerttabelle*, crop the label, and populate the product form completely offline.

Everything runs on-device with no account or cloud API, and the app ships under a separate package ID (`com.sarimsohail.foodyouocr`) so it can be installed side by side with the original Food You.

## What this fork adds

- **Decoupled KMP OCR module (`:shared:nutritionocr`)**: structured as a standalone Kotlin Multiplatform / Compose Multiplatform module using `expect`/`actual` bindings so the OCR stack stays isolated from the core app.
- **Offline capture & crop pipeline (CameraX + bundled ML Kit)**:
  - Live CameraX viewfinder with a nutrition-table framing guide, tap-to-focus, and flashlight toggle.
  - Permission-free gallery import (`PickVisualMedia`) with EXIF orientation correction and safe bitmap downsampling.
  - Interactive Compose Canvas crop and 90° rotation overlay before running bundled offline ML Kit Text Recognition off the main thread.
- **2D spatial multilingual label parser (`OcrSpatialLayout` + `NutritionLabelParser`)**:
  - Automatic deskewing and orientation recovery (tilted, 90°/270° sideways, and 180° upside-down labels) using ML Kit line angles and header heuristics.
  - Bounding-box row reconstruction and vertical-span column pairing for wrapped tables across German, English, French, Czech, Croatian, and Polish packaging.
  - Dual-column extraction for both **per 100g/100ml** and **per serving** values (including multi-line serving sizes like `1 Portion (340 g)`) while filtering out `% RM` / `% NRV` columns.
  - Handles real-world European formatting: decimal commas (`3,2 g`), kJ thousands separators (`1.520 kJ`), `< 0,5 g` / `Spuren` traces, automatic `kJ -> kcal` derivation, `g`/`mg`/`µg` micronutrient normalization, and common OCR character confusions, backed by unit tests.
- **Review UI & app integration**:
  - Material 3 review screen with checkboxes, inline editing, live toggling between **per 100g/100ml** and **per serving** values, and an expandable Raw OCR text inspector.
  - Barcode-not-found fast path that carries an unrecognized barcode straight from Food Search into Create Product and opens OCR automatically.
  - Integrated into both Create Product and Edit Product screens, preserving existing metadata and overriding auto-calculated energy when explicit label calories are scanned.
  - Full English and German localization (`values` + `values-de-rDE`) and ProGuard keep rules.

All credit for the original Food You app, Material You design, database integrations, and core architecture goes to [Mateusz Maksimowicz](https://github.com/maksimowiczm). The original upstream README is preserved below.

---

## Original Food You README

[![F-Droid](https://img.shields.io/f-droid/v/com.maksimowiczm.foodyou?color=b4eb12&label=F-Droid&logo=fdroid&logoColor=1f78d2)](https://f-droid.org/en/packages/com.maksimowiczm.foodyou)
[![GitHub release (latest by date)](https://img.shields.io/github/v/release/maksimowiczm/FoodYou?color=black&label=Stable&logo=github)](https://github.com/maksimowiczm/FoodYou/releases/latest/)
[![GitHub all releases](https://img.shields.io/github/downloads/maksimowiczm/FoodYou/total?label=Downloads&logo=github)](https://github.com/maksimowiczm/FoodYou/releases/)
[![GitHub Repo stars](https://img.shields.io/github/stars/maksimowiczm/FoodYou?style=flat&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPD94bWwgdmVyc2lvbj0iMS4wIiBlbmNvZGluZz0idXRmLTgiPz4KPHN2ZyBoZWlnaHQ9IjI0IiB2aWV3Qm94PSIwIC05NjAgOTYwIDk2MCIgd2lkdGg9IjI0IiB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciPgogIDxwYXRoIGQ9Im0zNTQtMjQ3IDEyNi03NiAxMjYgNzctMzMtMTQ0IDExMS05Ni0xNDYtMTMtNTgtMTM2LTU4IDEzNS0xNDYgMTMgMTExIDk3LTMzIDE0M1pNMjMzLTgwbDY1LTI4MUw4MC01NTBsMjg4LTI1IDExMi0yNjUgMTEyIDI2NSAyODggMjUtMjE4IDE4OSA2NSAyODEtMjQ3LTE0OUwyMzMtODBabTI0Ny0zNTBaIiBzdHlsZT0iZmlsbDogcmdiKDI0NSwgMjI3LCA2Nik7Ii8%2BCjwvc3ZnPg%3D%3D&color=%23f8e444)](https://github.com/maksimowiczm/FoodYou/stargazers)

<div align="center">
    <img src="./metadata/en-US/images/featureGraphic.png" alt="Feature Graphic" />
</div>

**Food You** is a free, open-source, and privacy-focused food diary and nutrition tracker built
using [Material Design](https://m3.material.io/) principles.

## Installation

<div align="center">

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="75">](https://f-droid.org/packages/com.maksimowiczm.foodyou)
[<img src="https://s1.ax1x.com/2023/01/12/pSu1a36.png" alt="Download from GitHub" height="75">](https://github.com/maksimowiczm/FoodYou/releases)

</div>

SHA-256 hash of signing certificate: `cd74b0aedd8ead8184063a65909d639a8c885cf6465829690a9be83a8904bdea`

The above signature is also valid for the F-Droid, thanks to [reproducible builds](https://f-droid.org/docs/Reproducible_Builds/)


## ✨ Features

<br>

<div align="center">
  <img src="metadata/en-US/images/phoneScreenshots/1.png" width="23%" alt="Modular Home Screen"/>
  <img src="metadata/en-US/images/phoneScreenshots/2.png" width="23%" alt="Comprehensive Food Databases"/>
  <img src="metadata/en-US/images/phoneScreenshots/3.png" width="23%" alt="Full Nutrition Tracking"/>
  <img src="metadata/en-US/images/phoneScreenshots/4.png" width="23%" alt="Recipe Creation"/>
</div>

<br>

- 📷 **Offline Nutrition Label OCR** - Scan packaged food labels with your camera or gallery to
  instantly fill in calories, macros, micronutrients, and serving weights, with live switching
  between per 100g/100ml and per serving values
- 🔒 **Privacy First** – No account required, all data stored locally on your device
- 🧩 **Modular Home Screen** – Customize your home view with functional cards that suit your habits
- 📚 **Comprehensive Food Databases** – Seamlessly integrates Open Food Facts, USDA FoodData Central,
  and Swiss Food Composition Database
- 🧪 **Full Nutrition Tracking** – Set and track personalized nutrition targets, monitoring not only
  calories and macros but also vitamins, minerals, and other essential nutrients
- 🍲 **Recipe Creation** – Create custom recipes by combining foods, with nutrition calculated
  instantly
- 🎨 **Material You Design** – Adaptive theming and modern UI

## 🤝 Contributing

Want to help make Food You even better? Here are some great ways to contribute:

- 🌍 **Translate the App** – Help improve international accessibility
  via [Crowdin](https://crowdin.com/project/food-you). Let me know if you'd like to credited
- 💡 **Request a Feature** – Got an idea? Open
  a [GitHub issue](https://github.com/maksimowiczm/FoodYou/issues) to suggest a new feature or
  improvement
- 🐞 **Report Bugs** – Found a bug? Submit it
  via [GitHub issue](https://github.com/maksimowiczm/FoodYou/issues) so it can be fixed
- ⭐ **Star the Repository** – If you like the project, give it a star

**Important Note:** I am currently not accepting any code contributions due to licensing and the
fact that this app generates some income.

## ❤️ Sponsor

This app is free, open-source, and ad-free. You directly support full-time development of the
project.

- [Support on Ko-fi](https://ko-fi.com/maksimowiczm)
- **BTC**: `bc1qml4g4jwt6mqq2tsk9u7udhwysmjfknx68taln2`
- **ETH**: `0x7C794aF78235504014cC5c987161b80a803ee514`
- **Monero**:
  `41eXqs6zg8PFQ8Fec3iyYcVA3rFHc7wgj9hLRuiVh2FtbE2q2TGoCbhSmVX5R76SmYPpSM2VR7qmD4SQ4YMZCEFK6DGGWfB`

## ✉️ Contact

Have questions, feedback, or want to collaborate? Reach out!

- **Email**: [maksimowicz.dev@gmail.com](mailto:maksimowicz.dev@gmail.com?subject=Food%20You)
- **Discord**: https://discord.gg/MuF6VZjufn

## 🔄 Similar Open-Source Apps

Looking for alternatives or similar tools?

- [OpenNutriTracker](https://github.com/simonoppowa/OpenNutriTracker)
- [Energize](https://codeberg.org/epinez/Energize)
- [FitBook](https://github.com/brandonp2412/FitBook)
- [Waistline](https://github.com/davidhealey/waistline)

## 💡 Credits

- [Food You](https://github.com/maksimowiczm/FoodYou) by
  [Mateusz Maksimowicz](https://github.com/maksimowiczm) - original app and codebase this fork is
  built on
- [ReadYou](https://github.com/Ashinch/ReadYou) — I shamelessly borrowed inspiration from this
  project 🙃
- [Icons8](https://icons8.com) — sushi icon 🍣

## 📜 License

```
Copyright (C) 2024-2026 Mateusz Maksimowicz

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.
```
