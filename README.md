# Weather Buddy — Android Weather App

Weather Buddy is presented as a Kotlin Android weather application with a focus on weather lookup, a straightforward mobile experience and OpenWeatherMap integration.

> **Repository note:** the current default branch contains this README and a GitHub Actions directory, but the Android application source and Gradle project files were not present in the repository tree when this documentation was reviewed. Add the complete Android Studio project before treating this repository as a buildable portfolio submission.

## Intended technology

The existing project documentation describes the following stack. Verify each item against the source when the application code is uploaded:

- Kotlin and Android SDK
- Android Jetpack architecture components
- Retrofit for weather API requests
- Room for local persistence
- ViewModel / LiveData
- OpenWeatherMap API

## Planned capabilities described by the project

- Retrieve weather information for a selected location.
- Present weather information in an Android interface.
- Handle API and network errors.
- Support local caching/offline access if the Room implementation is included.

Authentication, encryption, accessibility and CI test coverage should only be claimed once their implementation and tests are included in this repository.

## Repository completion checklist

- [ ] Add the Android Studio project, including Gradle wrapper and build files.
- [ ] Add screenshots of the main screens.
- [ ] Document the API key setup using a local properties file or environment variable.
- [ ] Ensure API keys and signing credentials are excluded from Git.
- [ ] Add unit tests for repository and ViewModel behaviour.
- [ ] Confirm the GitHub Actions workflow builds the actual Android project.

## Local development

Once the Android project is committed:

1. Open the project root in Android Studio.
2. Configure the OpenWeatherMap API key locally; do not commit it.
3. Allow Gradle to sync.
4. Run the app on an emulator or Android device.

A complete command-line build command will be added after the Gradle wrapper and module paths are present.
