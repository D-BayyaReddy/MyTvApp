# Fit Forge Studio TV

By default the TV automatically starts the public studio playlist. Press Back or select **Connect gym** to sign in for the gym queue, trainer notices and private dashboard. Home and Live Gym startup preferences still open gym sign-in first. Select Studio playlist on the sign-in page to return to public music.

Selecting a gym pairs this installation. A second TV requires unpairing the first in platform settings. The TV checks the gym UUID and access at sign-in, on resume and every five seconds while connected. Access failure clears private content. Sessions are held in memory, so a cold start requires reconnecting to use gym requests.

## Build and install

Open the existing project in Android Studio with SDK Platform 35 installed. The project uses its checked-in Gradle wrapper, Kotlin Compose plugin and Gradle daemon toolchain configuration. The minimum device API is 26.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.fitness.tv/.MainActivity
```

For distribution, run `gradlew.bat assembleRelease` and sign the release with your own Android signing key using Android Studio’s Generate Signed Bundle or APK workflow. Keep signing credentials outside the repository.

## Owner setup

Set the owner PIN in Settings on first launch before putting the display on the gym floor. The PIN verifier uses a random salt and PBKDF2-HMAC-SHA256. Choose a local gym logo and optionally configure valid HTTPS destinations for membership, social or contact QR codes on the Announcements screen. Configure the gym name, welcome line, announcement, slide duration, idle timeout and startup destination. Preview the announcement before saving it. Settings survive restarts. Uninstalling the app removes this local configuration.

Live Gym cycles through local slides without network access. Add licensed video files with the system document picker or enter a direct HTTPS media address. Use “Move earlier” to change sequential order. Controls support pause, previous, next and mute. The video schedule uses the device’s local time. A custom window can cross midnight and belongs to its starting weekday. “All day” overrides time filtering.

## Exercise and media sources

The default catalog is original local content in `app/src/main/assets/catalog.json`. It contains 16 exercises, 25 routine entries and 13 floor-guide articles. Edit the catalog to tailor the display. Program sequences refer to exercise positions in the same file. Keep references synchronized when reordering the exercise list. Every exercise includes offline steps for the library and guided workouts. The controls advance the text independently of the full-movement GIF. The TV fetches media by exerciseDbId for 13 exercises. Box squat, band row and kettlebell farmer carry have no verified match. Steady walk uses the incline treadmill variation.

Debug builds use ExerciseDB V1 by AscendAPI for non-commercial evaluation. Release builds keep written steps and omit GIFs until you provide a licensed HTTPS base with Gradle property exerciseDbApi. The endpoint must support GET /exercises/{id} and return data.exerciseId and data.gifUrl (HTTPS GIF up to 8 MB). Keep API keys on your server.

### Adding Instagram tutorials

Edit app/src/main/assets/instagram_tutorials.json and rebuild the APK. For each entry, keep exercise identical to the catalog name. Fill title and url with the label and public Instagram Reel or post link. Duplicate an entry for another clip. Empty or invalid entries stay hidden. These are bundled files, editable by the app maintainer, with no member editing screen. Select a clip in the exercise guide to load its Instagram embed. If the provider blocks playback, scan the QR code. Use content authorized for gym display. A coach should review programming before deploying it to members.

No exercise API credentials are required. Gym access and video playback require the hosted API. The trainer pairing service has a separate address configured in owner settings. For a commercial provider integration, implement ExerciseDataSource behind the catalog, enforce each asset’s licence and attribution before distribution, and keep any private API credentials on a server.

The public ExerciseDB V1 documentation restricts the free API to non-commercial use and lists attribution, rate restrictions and 180p GIF media. The separately licensed ExerciseDB.io downloadable product includes GIFs and restricts redistribution. Neither product is bundled here. [V1 API documentation](https://oss.exercisedb.dev/docs) · [Downloadable dataset terms](https://exercisedb.io/terms)

The wger documentation endpoint presented an access challenge during evaluation. Its current rate limits, per-asset rights, attribution and commercial offline permissions still require verification before importing any data. [wger API](https://wger.de/en/software/api)

## Architecture

The existing package, TV launcher and media feed are preserved. GymApp handles top-level destinations. Catalog loads local content, Owner persists display preferences, DisplayWindow evaluates schedules, and timerPhase computes countdown transitions from monotonic elapsed time. Live Gym releases its Media3 player when the screen leaves composition or the activity leaves the foreground.

## Test and deployment checklist

Run `gradlew.bat testDebugUnitTest` for clock boundaries and overnight scheduling. After signing in, adapt the legacy offline smoke checks in `tools/tv-smoke.ps1 -Serial emulator-5554` with adb on PATH for the dashboard, D-pad selection, Live Gym and Back flow.

Before commercial rollout, test remote navigation on each target TV, prolonged video playback with network interruptions, PIN enrollment and persistence, hardware decode performance, overscan and readability at viewing distance. No physical device or extended playback qualification is recorded here.

## Known limitations and roadmap

Muscle Explorer includes original front and back diagrams and a muscle list. Program entries supply individual exercise sequences, with shared dosing by level. Multi-day progressions, full exercise-specific coaching, complete focus restoration, per-announcement priority and scheduling, exercise-specific companion links are outstanding. Exercise provider pagination, attribution-aware media caching, additional translations and release qualification remain future work. Display settings and the training session use local device state. Owner preferences remain local. One TV can pair with each gym.



## TV music

Apply database migrations 014 and 015 and deploy the matching backend before installing this client. The default debug build uses the hosted API. For emulator testing, use `gradlew.bat -PlocalGymFlow assembleDebug` and run the API on host port 5081.

The TV combines the authenticated queue with the local playlist on the device. The API queue holds up to 100 items. The 107 bundled tracks stay in app/src/main/assets/youtube_playlist.json and use no server slots. An owner-imported playlist takes precedence. YouTube playback needs internet access.

On the gym dashboard, **TV music** requests take priority in server order, including deliberate repeats. Pause, resume, skip and reorder apply to those requests. An empty server queue starts local playback even when the empty feed reports playing=false. Failed requests stay available for retry or admin skip. Failed local videos are skipped for the session.

The device SQLite database tracks automatic and requested starts separately. Matching an API request by YouTube ID or normalized title marks its local counterpart played. The TV selects from unplayed tracks in the current round, favors lower combined counts, shuffles ties and avoids the previous track at a round boundary when possible. Round membership survives restarts. A new round begins only when a video starts after the available list is exhausted. A playback timeout without a start does not increment counts.

The TV signs in with `purpose=tv`. It reads `GET /api/v1/tv/feed` and sends the completed queueId to the same endpoint via POST. The TV also shows front desk calls and optional trainer notices with countdowns. The backend API guide describes the JSON contract.

The playback integration uses the [YouTube IFrame Player API](https://developers.google.com/youtube/iframe_api_reference) and the documented [Android WebView client identification](https://developers.google.com/youtube/terms/required-minimum-functionality#api-client-identity-and-credentials).



