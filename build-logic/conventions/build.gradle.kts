plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    implementation(libs.spotless.gradle.plugin)
    implementation(libs.openjavaformat.gradle.plugin)
}
