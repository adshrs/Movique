<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg">
    <img src="docs/logo-light.svg" width="320" alt="Scenedot">
  </picture>
</h1>

**The best way to find what to watch, and remember what you loved.**

Scenedot is where your next favourite finds you. Log what you watch in a second, and every rating makes the next suggestion better. No account, no ads, and your taste profile stays on your phone.

<p>
  <img src="docs/screenshots/01-home.jpg" width="200" alt="Home">
  <img src="docs/screenshots/02-details.jpg" width="200" alt="A title's details page">
  <img src="docs/screenshots/07-profile.jpg" width="200" alt="Profile">
  <img src="docs/screenshots/09-coming-soon.jpg" width="200" alt="Coming Soon">
</p>

It began as a film diary that also covered TV, with a random movie picker for indecisive nights. Then it grew a recommendation engine of its own. Every favourite, rating and "not interested" teaches it something, and you can open its notes at any time to see what it thinks you like and why. All of that thinking happens on your phone. There is no Scenedot server behind it, and your library is kept on the device.

It runs on Android and iOS from a single Kotlin Multiplatform codebase, so both apps share every screen, every animation and the whole engine.

## What makes it different

- **It shows its working.** The *Your Taste* page sums you up in a sentence ("You're drawn to Sci-Fi and Adventure, mostly in films, with a soft spot for the 2020s"), lists the titles that shaped that view, and lets you turn any genre up, down or off entirely.
- **It's private by design.** Recommendations are built on the device from your own library. Scenedot only asks TMDB for public movie and TV data.
- **It knows about franchises.** Open *Dune: Part Two* and it tells you that you've seen 2 of the 3 films. One more tap shows the whole trilogy and which film to watch next.
- **It thinks ahead.** *Coming Soon* gathers upcoming releases from your library, the people you follow and your taste into a timeline or a month calendar, so new seasons and sequels don't sneak past you.
- **Every page has its own mood.** Each title's page takes its colours from the poster, so no two look quite alike. *Across the Spider-Verse*, for one, sits on a deep, dark red.

## A quick tour

### Home
The top of Home belongs to you. *Recommended for You* is your main feed, *Because You Liked* follows on from one of your favourites, *More [genre] for You* leans into what you watch most, and *Something Different* deliberately steps outside your comfort zone with acclaimed titles from genres you rarely touch. The usual popular and trending rows sit underneath, with separate tabs for movies, TV and anime.

### Logging without leaving the page
Long-press any poster, anywhere in the app, and a small toolbar appears. From there you can favourite the title, mark it watched, rate it in half stars, add it to your watchlist or hide it, all without opening a new screen.

### Search that works before you type
With an empty search box, Search turns into a place to browse. Pick a mood such as *Mind-bending*, *Cosy night in* or *Heists & capers*, see what's streaming on your own services, or dig through hidden gems. The filters cover type, sort order, mood, genre, anime and streaming service.

### When you can't decide
*Random Pick* shuffles a single title onto a card, either from all of TMDB or from your own watchlist, with filters if you want to narrow things down. If you don't like what comes up, roll again.

### Your profile
Your profile sits in front of a wall of your own posters. It shows how many hours of film and TV you've watched, your top five fanned out like a hand of cards, your recent activity and a breakdown of your taste. You can add a photo too, and that stays on the phone as well.

<details>
<summary><b>See more screenshots</b></summary>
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
  <img src="docs/screenshots/16-franchises.jpg" width="200" alt="Franchises in progress">
  <img src="docs/screenshots/11-drawer.jpg" width="200" alt="The drawer">
  <img src="docs/screenshots/14-home-light.jpg" width="200" alt="Home in light mode">
  <img src="docs/screenshots/15-profile-light.jpg" width="200" alt="Profile in light mode">
</p>
</details>

## Inside the recommendation engine

The engine runs in the background while the app is open and rebuilds your feed whenever your library changes or the feed is a few hours old. Each rebuild goes through five stages.

1. **Weighing your library.** Every title gets a weight based on what you did with it. A favourite counts for more than a high rating, which counts for more than a watchlist entry, which counts for more than a plain "watched". A low rating counts against a title. Titles you opened but never saved count a little and fade quickly. Everything fades gradually over time, so the profile keeps up as your taste changes, but favourites never fade below a floor.
2. **Building a taste profile.** Those weights are added up across genres, TMDB keywords, languages, decades and movies versus TV. The totals are then scaled, so a library of 20 titles and one of 2,000 produce comparable numbers. The whole pass takes about a millisecond.
3. **Gathering candidates.** Scenedot collects TMDB's recommendations for a weighted sample of your library, runs Discover searches built from your profile, and mixes in popular titles for exploration. Results are cached per title, so a large library is covered gradually over a few sessions rather than with hundreds of requests at once.
4. **Ranking.** Each candidate is scored against your profile, and then the order is adjusted for variety. No franchise gets more than a few places, no single genre takes over a row, and every few slots is an exploration pick. Titles you keep scrolling past are held back.
5. **Saving the result.** The finished feed is written to the local database. If a rebuild fails halfway, perhaps because you've lost signal or TMDB is having a bad day, your previous feed stays exactly where it was.

The genre dials on *Your Taste* plug straight into the ranking stage, so turning a genre down takes effect on the next rebuild.

## Under the hood

- **Kotlin 2.4 and Compose Multiplatform 1.12.** All of the UI and logic is shared. The Android and iOS projects are thin hosts around it.
- **Room 3** with the bundled SQLite driver stores the library, cached TMDB metadata, the feed and your activity history. Schema changes go through automatic migrations only, so an update never wipes anyone's library.
- **Ktor** handles networking, **Coil 3** loads images, **Koin** provides dependency injection, **Navigation Compose** moves between screens, and **multiplatform-settings** keeps small preferences.
- **Platform code is kept to a minimum** behind `expect`/`actual`. It covers the photo pickers (Android's Photo Picker and iOS's PHPicker, neither of which needs a permission), haptics, reading poster pixels for the page colours, system bar icons, the device's region, and full-screen dialogs.

```
androidApp/   Android host: activity, manifest, icons
iosApp/       iOS host: app and scene delegates
composeApp/   everything else
  commonMain/   screens, view models, recommendation engine, data
  androidMain/  Android-only pieces
  iosMain/      iOS-only pieces
  iosTest/      tests (run on the iOS simulator)
```

Scenedot was called Movique until recently. The package names and app IDs still use the old name, so existing installs update in place and keep their library.

## Running it yourself

You'll need Android Studio, Xcode if you want to build for iOS (which means a Mac), and a free [TMDB API key](https://www.themoviedb.org/settings/api).

Add your key to `local.properties` in the project root. Git ignores this file, so the key stays on your machine.

```properties
tmdbApiKey=your_key_here
```

On a CI server, set a `TMDB_API_KEY` environment variable instead.

**Android.** Open the project in Android Studio and run the `androidApp` configuration, or install it from the command line:

```bash
./gradlew :androidApp:installDebug
```

Debug builds run with most of Android's runtime optimisations switched off, so animations can stutter. To see the app at its real speed, install the `smooth` variant instead. It's the same as the debug build, only not debuggable, and it installs over a debug build without losing your data:

```bash
./gradlew :androidApp:installSmooth
```

**iOS.** Open `iosApp/iosApp.xcodeproj` in Xcode and run it on a simulator or a device. It needs iOS 18.2 or later.

**Tests.** The test suite runs on the iOS simulator:

```bash
./gradlew :composeApp:iosSimulatorArm64Test
```

## What's next

- **Scenedot on the web.** Compose Multiplatform can run in the browser through WebAssembly, so most of the screens and the entire recommendation engine should carry over largely unchanged. The local database and image loading are where the real work will be.
- **Accounts and sync.** The library was designed for this from the start: rows are never hard-deleted, so changes made on different devices can be merged later. The plan is an optional sign-in that keeps your phone, and eventually the website, in step.
- **Release reminders.** A notification when something on your watchlist comes out, or when a show you're following gets a new episode. *Coming Soon* already knows the dates.
- **Your own lists.** Beyond favourites, watched and watchlist, you'll be able to make lists of your own, like "Halloween marathon" or "Ones to show my parents".
- **Proper tablet layouts.** Scenedot already runs on an iPad, but for now it's a phone layout stretched wide.
- **Store releases** on Google Play and the App Store.

## Credits

Movie and TV data and images come from [TMDB](https://www.themoviedb.org). This product uses the TMDB API but is not endorsed or certified by TMDB.

Built by Aditya Chandra Shrestha.
