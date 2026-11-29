package net.morphismmc.jgdt.buildlogic

import com.diffplug.gradle.spotless.SpotlessExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class JgdtSpotlessPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        project.pluginManager.apply("com.diffplug.spotless")
        project.pluginManager.apply("dev.openjavaformat.java-format")

        project.extensions.configure(SpotlessExtension::class.java) {
            java {
                target(
                    "src/main/java/**/*.java",
                    "src/main/java11/**/*.java",
                    "src/main/java25/**/*.java",
                    "src/test/java/**/*.java",
                )
            }
        }
    }
}
