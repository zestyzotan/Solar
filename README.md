# Solar – Light Meter

An Android app that measures light (lux) with the phone's built-in ambient light sensor and saves measurements by place.

## Features

- **Live** – real-time lux reading, light level category, a chart of the last 30 seconds, min/max.
- **Measure** – samples the sensor for 3 seconds and saves the average, minimum and maximum under a place name.
- **History** – saved measurements grouped by place, with delete.

The UI is available in English and Hungarian and follows the phone's language. No permissions, no internet access.

## Build

Kotlin, Jetpack Compose, Room; minSdk 26, targetSdk 37.

```bash
./gradlew installDebug
```

The project can also be opened in Android Studio. From the command line, build with Android Studio's bundled JDK (`JAVA_HOME` → `android-studio/jbr`).
