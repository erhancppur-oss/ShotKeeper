# ShotKeeper – Screenshot organizer & cleaner

Android (Kotlin + Jetpack Compose). On-device OCR (Google ML Kit), Room FTS4 search,
1 / 7 / 30 day timers for new screenshots, Tinder-style swipe cleanup, 14 languages
(starts in the phone's language).

- Architecture, permissions, Play policy notes and the database schema: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Privacy policy: https://erhancppur-oss.github.io/ShotKeeper/privacy.html

## Build

```
JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew assembleDebug testDebugUnitTest
./gradlew bundleRelease   # needs keystore.properties + upload.jks (git-ignored)
python tools/strings.py   # regenerate res/values*/strings.xml after editing the table
```
