plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.sqldelight)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":security"))
    api(libs.sqldelight.runtime)
    api(libs.sqldelight.driver.sqlite)
    api(libs.sqldelight.coroutines)
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.kotlin.test.junit)
}

sqldelight {
    databases {
        create("ClinicDatabase") {
            packageName.set("com.drmaysam.clinic.database")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:2.0.2")
        }
    }
}
