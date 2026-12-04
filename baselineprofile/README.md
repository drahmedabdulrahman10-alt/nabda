# Baseline Profile

`BaselineProfileGenerator` opens Nabda cold, then the calendar, the daily tasks and the goals, and
records the code that runs. The result is kept in `app/src/main/baseline-prof.txt` and packed into
every release build; `profileinstaller` hands it to Android on the first run.

Making it again (phone on Android 13+ connected; it only opens screens, never changes data):

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew :app:assembleNonMinifiedRelease :baselineprofile:assembleNonMinifiedRelease
adb install -r app/build/outputs/apk/nonMinifiedRelease/app-nonMinifiedRelease.apk
adb install -r -t baselineprofile/build/outputs/apk/nonMinifiedRelease/baselineprofile-nonMinifiedRelease.apk
adb shell am instrument -w -e androidx.benchmark.enabledRules BaselineProfile \
  io.github.drahmedabdulrahman10_alt.nabda.baselineprofile/androidx.test.runner.AndroidJUnitRunner
# then pull the *-baseline-prof.txt the run names under /sdcard/Android/media/ and copy it over
# app/src/main/baseline-prof.txt, and install the normal release build again with `adb install -r`.
```

Installing by hand with `install -r` keeps the app's data. Avoid `connectedAndroidTest` / `generateBaselineProfile`
on the phone you use: Gradle uninstalls the app after the run, which deletes its data.
