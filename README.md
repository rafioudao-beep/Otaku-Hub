# Otaku-Hub

A desktop app for finding anime and keeping track of the ones you watch. Built with Java 25 and JavaFX, with data from the [AniList](https://anilist.co) API.

![Home page with the trending banner](docs/screenshots/home.jpg)

## Features

- Home: a banner that rotates through trending anime, a genre picker, and rows for trending titles, classics and anime for newcomers. Each row has a "See more" link.
- Search: suggestions appear as you type. Press Enter for a full results page you can filter by genre, year, season, format and status, and sort.
- Movies and Season: browse pages that load more results as you scroll. Season has arrows to step through past and upcoming seasons.
- Anime page: synopsis, score, studios and genres, plus:
  - a countdown to the next episode;
  - the main characters with their Japanese voice actors;
  - related anime (sequels, side stories) and recommendations;
  - buttons for the trailer and the streaming sites.
- My list: sort anime into Watching, Plan to watch, Completed or Dropped. Track your progress with a +1 button, and see a "New episode" badge when an episode you haven't watched yet is out. The list is saved on your computer, so you don't need an account.
- Offline: when the network is down, pages show a clear message and a Retry button, and My list still works.

| Anime page | My list | Browse |
|---|---|---|
| ![Anime page](docs/screenshots/details.jpg) | ![My list](docs/screenshots/my-list.jpg) | ![Browse page](docs/screenshots/browse.jpg) |

## Download

Get the latest version from the [Releases page](https://github.com/rafioudao-beep/Otaku-Hub/releases). Java comes bundled, so there is nothing else to install.

- `OtakuHub-<version>-windows-setup.msi` installs the app for your user (no administrator rights needed) and adds a Start menu entry.
- `OtakuHub-<version>-windows-portable.zip` needs no installation: unzip it and run `OtakuHub\OtakuHub.exe`.

The packages are not code-signed, so the first time you launch the app Windows may say "Windows protected your PC". Click **More info**, then **Run anyway**.

## Build from source

You need a full JDK 25 (with `javac`). The Maven Wrapper takes care of Maven.

```bash
./mvnw javafx:run          # run the app
./mvnw test                # run the tests
scripts/package.sh msi     # build an installer for the current system (msi, exe, deb or app-image)
```

On Windows, run the wrapper with `mvnw.cmd` instead of `./mvnw`. Building an `.msi` also needs [WiX](https://wixtoolset.org).

## How it's built

- Java 25 modules and JavaFX 25. The views are FXML files. All colors come from a small set of CSS variables, so the theme is easy to change.
- AniList GraphQL through OkHttp and Gson. Each screen makes as few requests as it can: the home page needs a single request, and so does an anime page. Requests run off the UI thread and respect AniList's rate limit (retries, `Retry-After`). When a newer search or filter change replaces a request, the old one is cancelled before it is sent.
- Navigation. A small navigator keeps a history for Back, with a fade between pages.
- My list. The list is a JSON file in the user's data folder. It is written to a temporary file first and then moved into place, so an interrupted save cannot corrupt it. If the file can't be read, the app sets it aside instead of overwriting it.
- Tests. 65 JUnit tests cover the parts without UI: the list rules and storage, response parsing (checked against a recorded AniList response), paging, the search cache and the countdown.
- Delivery. GitHub Actions runs the tests on every push. Tagging a version builds the Windows installer and the portable zip with `jpackage` and publishes them.

## Project structure

```
src/main/java/com/otakuhub/
  controller/   one controller per view, plus reusable pieces (cards, banner)
  model/        records for anime data and the list
  navigation/   page history and transitions
  service/      AniList client, response parsing, list storage
  util/         loading states, paging, search cache, countdown, link opening
src/main/resources/com/otakuhub/
  view/         FXML views
  styles/       stylesheets and color variables
  graphql/      AniList queries
  fonts/        Poppins
scripts/package.sh       native packaging with jlink and jpackage
.github/workflows/       CI and Windows release builds
docs/release-notes/      notes published with each release
```

## Project history

Otaku-Hub began as a smaller app that used the [Jikan](https://jikan.moe) API, an unofficial API for MyAnimeList. When the public Jikan API shut down in October 2026, the app moved to AniList's GraphQL API. The Jikan version is kept under the [`v1.0.0-jikan`](https://github.com/rafioudao-beep/Otaku-Hub/tree/v1.0.0-jikan) tag. The AniList migration was released as v1.1.0.

Version 2.0 rebuilt the app in five parts, each developed on its own branch and merged into `develop`: a new interface, search and browse pages, richer anime pages, My list, and packaging.

## Credits

- Anime data and images: [AniList](https://anilist.co). Otaku-Hub is not affiliated with AniList. Anime artwork belongs to its respective owners.
- Font: [Poppins](https://fonts.google.com/specimen/Poppins), under the SIL Open Font License (see `src/main/resources/com/otakuhub/fonts/OFL.txt`).
- Icons: Font Awesome 5, through [Ikonli](https://kordamp.org/ikonli/).

## License

[MIT](LICENSE) © 2026 Ambdou Rafiou
