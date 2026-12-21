# Movique

A movie and TV tracker for Android and iOS. It's built with Kotlin Multiplatform, so both apps run the same code and the same Compose UI.

<p>
  <img src="docs/screenshots/01-home.jpg" width="200" alt="Home">
  <img src="docs/screenshots/02-details.jpg" width="200" alt="A title's details page">
  <img src="docs/screenshots/07-profile.jpg" width="200" alt="Profile">
  <img src="docs/screenshots/09-coming-soon.jpg" width="200" alt="Coming Soon">
</p>

It started as a Letterboxd-style tracker that also covered TV, plus a random movie picker, and grew from there. You log what you've watched, what you love and what you want to see, and the app recommends things from that. The recommendations are worked out on the phone itself: there's no Movique server and no account, and your library never leaves the device.

Movie and TV data comes from [TMDB](https://www.themoviedb.org).

## What's in it

### Home

Personal rows come first. *Recommended for you* is the main feed. *Because you liked* is based on one of your favourites. *More [genre] for you* comes from the genres you watch most, and *Something different* is deliberately outside them. Below those are the usual popular and trending rows, plus separate tabs for movies, TV and anime.

### Logging

You can log a title from anywhere its poster shows up. Long-press a card to favourite it, mark it watched, rate it (half stars, 0.5 to 5), add it to your watchlist or say you're not interested, without opening the page.

### Details

A title's page takes its colours from the poster and shows the trailer, cast and crew, similar titles, and the franchise the title belongs to.

### Search

With nothing typed, Search works as a browser and shows moods ("Mind-bending", "Cosy night in", "Heists & capers"…), what's on the streaming services you picked, and hidden gems. Filters cover type, sort order, mood, genre, anime and services.

### The drawer

- *Coming Soon*: upcoming releases from your library, people you follow and your taste, as a timeline or a month calendar.
- *Franchises*: every series you've started, how far through you are, and what to watch next.
- *Random Pick*: a shuffle from TMDB or from your own watchlist, with filters.
- *Your Taste*: what the app thinks you like and which titles taught it that. You can turn any genre up, down or off.
- *Following*: actors and directors, and their new work.
- *Not Interested*: everything you've hidden, in case you change your mind.

### Profile

Your profile shows hours watched, your top 5 (fanned out like a hand of cards), recent activity, a taste breakdown and a wall of your posters behind your name. You can set a photo; it's stored on the phone.

<details>
<summary>More screenshots</summary>
<br>
<p>
  <img src="docs/screenshots/03-quick-actions.jpg" width="200" alt="Quick actions on a long press">
  <img src="docs/screenshots/04-search.jpg" width="200" alt="Search with moods">
  <img src="docs/screenshots/05-filters.jpg" width="200" alt="Filters">
  <img src="docs/screenshots/06-franchise.jpg" width="200" alt="A franchise page">
</p>
<p>
  <img src="docs/screenshots/08-your-taste.jpg" width="200" alt="Your Taste">
  <img src="docs/screenshots/10-calendar.jpg" width="200" alt="Coming Soon as a calendar">
  <img src="docs/screenshots/12-random-pick.jpg" width="200" alt="Random Pick">
  <img src="docs/screenshots/13-library.jpg" width="200" alt="My Library">
</p>
<p>
  <img src="docs/screenshots/11-drawer.jpg" width="200" alt="The drawer">
  <img src="docs/screenshots/14-home-light.jpg" width="200" alt="Home in light mode">
  <img src="docs/screenshots/15-profile-light.jpg" width="200" alt="Profile in light mode">
</p>
</details>

## How the recommendations work

Everything here runs on the device, in the background, while the app is open.

1. Signals. Every title in your library gets a weight. A favourite counts more than a high rating, which counts more than a watchlist entry, which counts more than a plain "watched". A low rating counts against. Titles you opened but didn't save count a little, and fade quickly. Everything fades over time so the profile follows your taste as it changes. Favourites have a floor and never fade away completely.
2. Taste profile. Those weights are added up over genres, TMDB keywords, language, decade and movie-vs-TV, then scaled so a 20-title library and a 2,000-title one produce comparable numbers. It's one pass over the library: around a millisecond.
3. Candidates. TMDB recommendations for a weighted sample of your library, Discover queries built from the profile, and popular titles for exploration. Results are cached per title, so a large library gets covered over a few sessions instead of firing hundreds of requests at once.
4. Ranking. Each candidate is scored against the profile, then the list is shuffled for variety: no more than a few titles from one franchise, no genre taking over a row, and an exploration pick every few slots. Cards you keep scrolling past are held back.
5. Saving. The finished feed goes into the local database. If a rebuild fails halfway (no signal, TMDB having a bad day), the old feed stays.

The genre dials on *Your Taste* feed straight into step 4, and every saved title, rating and "not interested" shapes the next build.

## Under the hood

- Kotlin 2.4 and Compose Multiplatform 1.12. All UI and logic is shared; the Android and iOS projects are thin hosts.
- Room 3 with the bundled SQLite driver for the library, cached TMDB metadata, the feed and activity history. Schema changes go through auto-migrations only, so updating never wipes anyone's library.
- Ktor for networking, Coil 3 for images, Koin for dependency injection, Navigation Compose for screens, and multiplatform-settings for small preferences.
- Platform code is kept small and behind `expect`/`actual`: the photo pickers (Android's Photo Picker and iOS's PHPicker, neither of which needs a permission), haptics, reading poster pixels for the page colours, system bar icons, the device's region, and full-screen dialogs.

```
androidApp/   Android host: activity, manifest, icons
iosApp/       iOS host: app and scene delegates
composeApp/   everything else
  commonMain/   screens, view models, recommendation engine, data
  androidMain/  Android-only pieces
  iosMain/      iOS-only pieces
  iosTest/      tests (run on the iOS simulator)
```

## Running it

You'll need Android Studio, Xcode (for iOS, on a Mac) and a free [TMDB API key](https://www.themoviedb.org/settings/api).

Put the key in `local.properties` in the project root. This file is git-ignored.

```properties
tmdbApiKey=your_key_here
```

On CI, set a `TMDB_API_KEY` environment variable instead.

On Android, open the project in Android Studio and run the `androidApp` configuration, or:

```bash
./gradlew :androidApp:installDebug
```

Debug builds run with most of Android's runtime optimisations switched off, so animations can stutter. To see the app at its real speed, use the `smooth` variant. It's the debug build, just not debuggable, and it installs over debug without losing your data:

```bash
./gradlew :androidApp:installSmooth
```

On iOS, open `iosApp/iosApp.xcodeproj` in Xcode and run it on a simulator or a device. It needs iOS 18.2 or newer.

Tests run on the iOS simulator:

```bash
./gradlew :composeApp:iosSimulatorArm64Test
```

## What's next

- A website version. Compose Multiplatform can target the browser through WebAssembly, so most of the screens and the whole recommendation engine should carry over as they are. The local database and the image loading are the parts that will need real work.
- Accounts and sync. Rows in the library are never hard-deleted, so changes from two devices can be merged later. The plan is optional sign-in that keeps the phone, and later the website, in step.
- Release reminders: a notification when something on your watchlist comes out, or when a show you're watching gets a new episode. Coming Soon already knows the dates.
- Your own lists alongside favourites, watched and watchlist, like "Halloween" or "To show my parents".
- Tablet layouts. It runs on an iPad today, but as a phone layout stretched wide.
- Releases on Google Play and the App Store.

## Credits

Movie and TV data and images come from [TMDB](https://www.themoviedb.org). This product uses the TMDB API but is not endorsed or certified by TMDB.

Built by Aditya Chandra Shrestha.
