pluginManagement {
    repositories {
        maven {
            name = "Fabric"
            url = uri("https://maven.fabricmc.net/")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "gold-grabber"

// The game rules on their own (plain Java, unit-tested).
include("gold-grabber-core")
// A desktop window for trying the rules without Minecraft.
include("gold-grabber-playtest")
// The Fabric mod for Minecraft Java Edition 26.4.
include("gold-grabber-fabric")
