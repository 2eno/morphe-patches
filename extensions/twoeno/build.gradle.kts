import org.gradle.api.tasks.testing.Test

extension {
    name = "extensions/twoeno.mpe"
}

android {
    namespace = "app.twoeno.extension"
}

dependencies {
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation("junit:junit:4.13.2")
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine:5.14.4")
    testImplementation("org.robolectric:robolectric:4.18.1")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
