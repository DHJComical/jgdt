package net.morphismmc.jgdt.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.plugins.signing.SigningExtension

class JgdtPublishPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        project.pluginManager.apply("maven-publish")
        project.pluginManager.apply("signing")

        project.afterEvaluate {
            val resolvedArtifactId = project.extensions.getByType(BasePluginExtension::class.java).archivesName.get()
            val projectDesc = project.description ?: "Java Graphics Debugging Toolkit module"
            val mavenUrl = project.providers.gradleProperty("jgdt.mavenUrl")
                .orElse(project.providers.environmentVariable("JGDT_MAVEN_URL"))
                .orNull

            project.extensions.configure(PublishingExtension::class.java) {
                publications {
                    create("mavenJava", MavenPublication::class.java) {
                        from(project.components.getByName("java"))
                        artifactId = resolvedArtifactId
                        pom {
                            name.set(resolvedArtifactId)
                            description.set(projectDesc)
                            url.set("https://github.com/morphismx/jgdt")
                            licenses {
                                license {
                                    name.set("Apache License, Version 2.0")
                                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                                }
                            }
                            developers {
                                developer {
                                    id.set("morphismmc")
                                    name.set("MorphismMC")
                                }
                            }
                            scm {
                                connection.set("scm:git:https://github.com/morphismx/jgdt.git")
                                developerConnection.set("scm:git:ssh://git@github.com/morphismx/jgdt.git")
                                url.set("https://github.com/morphismx/jgdt.git")
                            }
                        }
                    }
                }

                if (!mavenUrl.isNullOrBlank()) {
                    repositories {
                        maven {
                            name = "remoteMaven"
                            url = project.uri(mavenUrl)
                            val user = project.providers.gradleProperty("jgdt.mavenUsername")
                                .orElse(project.providers.environmentVariable("JGDT_MAVEN_USERNAME"))
                                .orNull
                            val pass = project.providers.gradleProperty("jgdt.mavenPassword")
                                .orElse(project.providers.environmentVariable("JGDT_MAVEN_PASSWORD"))
                                .orNull
                            if (!user.isNullOrBlank() && !pass.isNullOrBlank()) {
                                credentials {
                                    username = user
                                    password = pass
                                }
                            }
                        }
                    }
                }
            }

            val signingKey = project.providers.gradleProperty("signingInMemoryKey")
                .orElse(project.providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey"))
                .orNull
                ?: project.providers.gradleProperty("signing.keyId").orNull
            if (!signingKey.isNullOrBlank()) {
                project.extensions.configure(SigningExtension::class.java) {
                    val inMemoryKey = project.providers.gradleProperty("signingInMemoryKey")
                        .orElse(project.providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey"))
                        .orNull
                    val inMemoryPassword = project.providers.gradleProperty("signingInMemoryKeyPassword")
                        .orElse(project.providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKeyPassword"))
                        .orNull ?: ""
                    if (!inMemoryKey.isNullOrBlank()) {
                        useInMemoryPgpKeys(inMemoryKey, inMemoryPassword)
                    }
                    sign(
                        project.extensions.getByType(PublishingExtension::class.java)
                            .publications.getByName("mavenJava")
                    )
                }
            }

            // Remote publishing without a signing key would silently ship
            // unsigned artifacts — fail the publish task instead.
            if (!mavenUrl.isNullOrBlank() && signingKey.isNullOrBlank()) {
                project.tasks.named("publish") {
                    doFirst {
                        throw GradleException(
                            "[jgdt] ${project.path} remote repository is configured (jgdt.mavenUrl / " +
                                "JGDT_MAVEN_URL) but no signing key was found. Set signingInMemoryKey / " +
                                "signing.keyId or ORG_GRADLE_PROJECT_signingInMemoryKey — artifacts must " +
                                "not be published unsigned."
                        )
                    }
                }
            }
        }
    }
}
