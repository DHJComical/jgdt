package net.morphismmc.jgdt.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.api.tasks.testing.Test
import org.gradle.external.javadoc.StandardJavadocDocletOptions
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService

class JgdtJavaLibraryPlugin : Plugin<Project> {

    companion object {
        private const val JAVA25_CONFIGURED_PROP = "jgdt.internal.java25Configured"

        internal fun registerJava25Sources(project: Project, dir: Provider<Directory>) {
            val compileJava25 = ensureJava25Setup(project)
            compileJava25.configure {
                source(dir)
            }
            project.tasks.named("sourcesJar", Jar::class.java) {
                into("META-INF/versions/25") {
                    from(dir)
                }
            }
        }

        private fun ensureJava25Setup(project: Project): TaskProvider<JavaCompile> {
            if (project.extensions.extraProperties.has(JAVA25_CONFIGURED_PROP)) {
                return project.tasks.named("compileJava25", JavaCompile::class.java)
            }
            project.extensions.extraProperties.set(JAVA25_CONFIGURED_PROP, true)

            val compileJavaTask = project.tasks.named("compileJava", JavaCompile::class.java)
            // Bind compileJava25 to a JDK 25 toolchain so the Gradle JVM version does
            // not decide whether the JAR silently ships without META-INF/versions/25.
            val java25Compiler = project.extensions.getByType(JavaToolchainService::class.java)
                .compilerFor {
                    languageVersion.set(JavaLanguageVersion.of(25))
                }

            val compileJava25 = project.tasks.register("compileJava25", JavaCompile::class.java) {
                javaCompiler.set(java25Compiler)
                val java25SourceDir = project.file("src/main/java25")
                if (java25SourceDir.isDirectory) {
                    source(project.fileTree(java25SourceDir))
                }
                destinationDirectory.set(project.layout.buildDirectory.dir("classes/java/java25"))
                classpath = project.files(
                    compileJavaTask.flatMap { it.destinationDirectory },
                    project.configurations.named("compileClasspath"),
                )
                options.release.set(25)
                options.encoding = "UTF-8"
                dependsOn(compileJavaTask)
            }

            val jarTask = project.tasks.named("jar", Jar::class.java) {
                dependsOn(compileJava25)
                into("META-INF/versions/25") {
                    from(compileJava25.flatMap { it.destinationDirectory })
                }
                manifest {
                    attributes(mapOf("Multi-Release" to "true"))
                }
            }

            val java25SourceDir = project.file("src/main/java25")
            if (java25SourceDir.isDirectory) {
                project.tasks.named("sourcesJar", Jar::class.java) {
                    into("META-INF/versions/25") {
                        from(java25SourceDir)
                    }
                }
            }

            val mainClassesDirs = project.extensions.getByType(SourceSetContainer::class.java)
                .named("main").get().output.classesDirs
            project.tasks.named("test", Test::class.java) {
                dependsOn(jarTask)
                classpath = classpath.minus(mainClassesDirs).plus(project.files(jarTask.flatMap { it.archiveFile }))
            }

            return compileJava25
        }
    }

    override fun apply(project: Project) {
        project.pluginManager.apply("java-library")
        project.pluginManager.apply(JgdtSpotlessPlugin::class.java)

        project.group = project.providers.gradleProperty("jgdt.group").orElse("net.morphismmc.jgdt").get()

        project.extensions.configure(JavaPluginExtension::class.java) {
            withSourcesJar()
            withJavadocJar()
        }

        project.tasks.named("compileJava", JavaCompile::class.java) {
            options.release.set(8)
            options.encoding = "UTF-8"
            options.headerOutputDirectory.set(project.layout.buildDirectory.dir("generated/jni-headers"))
        }

        project.tasks.named("compileTestJava", JavaCompile::class.java) {
            options.release.set(8)
            options.encoding = "UTF-8"
        }

        project.tasks.withType(Javadoc::class.java).configureEach {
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

        project.tasks.withType(Jar::class.java).configureEach {
            isPreserveFileTimestamps = false
            isReproducibleFileOrder = true
            into("META-INF") {
                from(project.rootProject.layout.projectDirectory.files("LICENSE", "NOTICE"))
            }
        }

        if (project.file("src/main/java25").isDirectory) {
            ensureJava25Setup(project)
        }
        configureTestLauncher(project)
    }

    private fun configureTestLauncher(project: Project) {
        val testJavaVersion = project.providers.gradleProperty("jgdt.testJavaVersion")
            .orNull
            ?.toIntOrNull()

        project.tasks.withType(Test::class.java).configureEach {
            useJUnitPlatform()
            if (testJavaVersion != null && testJavaVersion != JavaVersion.current().majorVersion.toInt()) {
                javaLauncher.set(
                    project.extensions.getByType(JavaToolchainService::class.java).launcherFor {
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
    }
}
