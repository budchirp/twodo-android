<div align="center">
    <h1>twodo-android</h1>
    <h2>A shared to-do list for couples</h2>
</div>

<div align="center">
  <img alt="Stargazers" src="https://img.shields.io/github/stars/budchirp/twodo?style=for-the-badge&colorA=0b1221&colorB=ff8e8e" />
  <img alt="Last commit" src="https://img.shields.io/github/last-commit/budchirp/twodo?style=for-the-badge&colorA=0b1221&colorB=BDB0E4" />
  <img alt="Issues" src="https://img.shields.io/github/issues/budchirp/twodo?style=for-the-badge&colorA=0b1221&colorB=FBC19D" />
</div>

## About

TwoDo is a shared space where couples can plan tasks, keep notes, and stay in sync.

## Features

- **Shared tasks** — create to-dos, set due dates, and check things off together.
- **Shared notes** — keep plans, lists, and everyday thoughts in one place.
- **Shared calendar** — plan events and see what comes next.
- **Cycle tracking** — log periods and symptoms and view upcoming estimates.
- **Couple space** — pair your profiles, manage invites, and edit relationship details.
- **Personalization** — pick a light, dark, or black theme, customize colors, and use the app in two
  languages.

## Screenshots

<p align="center">
  <img src=".github/screenshots/welcome.jpg" alt="Home" width="240" />
  <img src=".github/screenshots/home.jpg" alt="Home" width="240" />
  <img src=".github/screenshots/calendar.jpg" alt="Calendar" width="240" />
</p>

<p align="center">
  <img src=".github/screenshots/task.jpg" alt="Task details" width="240" />
  <img src=".github/screenshots/couple.jpg" alt="Couple profile" width="240" />
  <img src=".github/screenshots/about.jpg" alt="About" width="240" />
</p>

## Build

Each successful GitHub Actions run provides a release APK you can download from the Actions tab.

To build the APK locally:

```bash
./gradlew :app:assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`.
