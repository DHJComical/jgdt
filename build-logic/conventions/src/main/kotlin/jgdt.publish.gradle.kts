plugins {
    `maven-publish`
    signing
}

afterEvaluate {
    val resolvedArtifactId = base.archivesName.get()
    val projectDesc = project.description ?: "Java Graphics Debugging Toolkit module"

    publishing {
        publications {
            create<MavenPublication>("mavenJava") {
                from(components["java"])
                artifactId = resolvedArtifactId

                pom {
                    name.set(resolvedArtifactId)
                    description.set(projectDesc)
                    url.set("https://github.com/MorphismMC/jgdt")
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
                        connection.set("scm:git:https://github.com/MorphismMC/jgdt.git")
                        developerConnection.set("scm:git:ssh://git@github.com/MorphismMC/jgdt.git")
                        url.set("https://github.com/MorphismMC/jgdt")
                    }
                }
            }
        }

        val mavenUrl = providers.gradleProperty("jgdt.mavenUrl")
            .orElse(providers.environmentVariable("JGDT_MAVEN_URL"))
            .orNull
        if (!mavenUrl.isNullOrBlank()) {
            repositories {
                maven {
                    name = "remoteMaven"
                    url = uri(mavenUrl)
                    val user = providers.gradleProperty("jgdt.mavenUsername")
                        .orElse(providers.environmentVariable("JGDT_MAVEN_USERNAME"))
                        .orNull
                    val pass = providers.gradleProperty("jgdt.mavenPassword")
                        .orElse(providers.environmentVariable("JGDT_MAVEN_PASSWORD"))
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

    val signingKey = providers.gradleProperty("signingInMemoryKey")
        .orElse(providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey"))
        .orNull
        ?: providers.gradleProperty("signing.keyId").orNull
    if (!signingKey.isNullOrBlank()) {
        signing {
            val inMemoryKey = providers.gradleProperty("signingInMemoryKey")
                .orElse(providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKey"))
                .orNull
            val inMemoryPassword = providers.gradleProperty("signingInMemoryKeyPassword")
                .orElse(providers.environmentVariable("ORG_GRADLE_PROJECT_signingInMemoryKeyPassword"))
                .orNull ?: ""
            if (!inMemoryKey.isNullOrBlank()) {
                useInMemoryPgpKeys(inMemoryKey, inMemoryPassword)
            }
            sign(publishing.publications["mavenJava"])
        }
    }
}
