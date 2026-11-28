plugins {
    id("com.diffplug.spotless")
    id("dev.openjavaformat.java-format")
}

configure<com.diffplug.gradle.spotless.SpotlessExtension> {
    java {
        target("src/main/java/**/*.java", "src/main/java25/**/*.java", "src/test/java/**/*.java")
    }
}
