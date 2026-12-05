plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":security"))
    implementation(project(":database"))
    implementation(project(":patients"))
    implementation(project(":appointments"))
    implementation(project(":billing"))
    testImplementation(project(":medicalrecords"))
    testImplementation(project(":dentalchart"))
    testImplementation(project(":backup"))
    testImplementation(project(":printing"))
    testImplementation(project(":export"))
    testImplementation(libs.kotlin.test.junit)
}
