plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":reports"))
    implementation(libs.openpdf)
    implementation(libs.icu4j)
    implementation(libs.poi.ooxml)
    testImplementation(libs.kotlin.test.junit)
}
