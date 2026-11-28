import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService

plugins {
    `java-library`
    id("jgdt.spotless")
}

group = providers.gradleProperty("jgdt.group").orElse("net.morphismmc.jgdt").get()

java {
    withSourcesJar()
    withJavadocJar()
}

val compileJavaTask = tasks.named<JavaCompile>("compileJava") {
    options.release.set(8)
    options.encoding = "UTF-8"
    options.headerOutputDirectory.set(layout.buildDirectory.dir("generated/jni-headers"))
}

tasks.named<JavaCompile>("compileTestJava") {
    options.release.set(8)
    options.encoding = "UTF-8"
}

tasks.withType<Javadoc>().configureEach {
    options.encoding = "UTF-8"
    val stdOpts = options as? StandardJavadocDocletOptions
    if (stdOpts != null) {
        stdOpts.charSet("UTF-8")
        stdOpts.docEncoding("UTF-8")
        stdOpts.addStringOption("Xdoclint:all,-missing", "-quiet")
        if (JavaVersion.current().isJava9Compatible) {
            stdOpts.addBooleanOption("html5", true)
        }
    }
}

tasks.withType<Jar>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    into("META-INF") {
        from(rootProject.layout.projectDirectory.files("LICENSE", "NOTICE"))
    }
}

val java25SourceDir = file("src/main/java25")
if (java25SourceDir.isDirectory && JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_25)) {
    val compileJava25 = tasks.register<JavaCompile>("compileJava25") {
        source = fileTree(java25SourceDir)
        destinationDirectory.set(layout.buildDirectory.dir("classes/java/java25"))
        classpath = files(
            compileJavaTask.flatMap { it.destinationDirectory },
            configurations.named("compileClasspath"),
        )
        options.release.set(25)
        options.encoding = "UTF-8"
        dependsOn(compileJavaTask)
    }

    val jarTask = tasks.named<Jar>("jar") {
        dependsOn(compileJava25)
        into("META-INF/versions/25") {
            from(compileJava25.flatMap { it.destinationDirectory })
        }
        manifest {
            attributes("Multi-Release" to "true")
        }
    }

    tasks.named<Jar>("sourcesJar") {
        into("META-INF/versions/25") {
            from(java25SourceDir)
        }
    }

    val mainClassesDirs = extensions.getByType<SourceSetContainer>().named("main").get().output.classesDirs
    tasks.named<Test>("test") {
        dependsOn(jarTask)
        classpath = classpath.minus(mainClassesDirs).plus(files(jarTask.flatMap { it.archiveFile }))
    }
}

val testJavaVersion = providers.gradleProperty("jgdt.testJavaVersion")
    .orNull
    ?.toIntOrNull()

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    if (testJavaVersion != null && testJavaVersion != JavaVersion.current().majorVersion.toInt()) {
        javaLauncher.set(
            extensions.getByType<JavaToolchainService>().launcherFor {
                languageVersion.set(JavaLanguageVersion.of(testJavaVersion))
            }
        )
    }
    val testJvmIs24Plus = testJavaVersion?.let { it >= 24 }
        ?: JavaVersion.current().isCompatibleWith(JavaVersion.VERSION_24)
    if (testJvmIs24Plus) {
        jvmArgs("--enable-native-access=ALL-UNNAMED")
    }
}
