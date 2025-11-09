// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.2.0" apply false
    id("com.android.library") version "8.2.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.10" apply false
    id("com.google.gms.google-services") version "4.4.0" apply false
    id("com.google.devtools.ksp") version "1.9.10-1.0.13" apply false
}

// Define versions for testing
ext {
    extra["testRunnerVersion"] = "1.5.2"
    extra["espressoVersion"] = "3.5.1"
    extra["junitVersion"] = "4.13.2"
    extra["mockitoVersion"] = "5.5.0"
    extra["coroutinesTestVersion"] = "1.7.3"
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}