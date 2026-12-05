rootProject.name = "DR_MAYSAM_Dental_Clinic"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

include(
    ":core",
    ":security",
    ":database",
    ":patients",
    ":appointments",
    ":medicalrecords",
    ":dentalchart",
    ":billing",
    ":reports",
    ":backup",
    ":printing",
    ":export",
    ":desktopui"
)
