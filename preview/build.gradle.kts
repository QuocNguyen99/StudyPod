plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(libs.coroutines.swing)
}

compose.desktop {
    application { mainClass = "app.studypod.preview.MainKt" }
}

/** Draws every screen to PNG files, for checking the look without a phone. */
tasks.register<JavaExec>("screenshots") {
    group = "verification"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "app.studypod.preview.ScreenshotsKt"
    args(layout.buildDirectory.dir("screenshots").get().asFile.path)
}
