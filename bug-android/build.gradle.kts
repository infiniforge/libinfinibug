plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "org.infiniforge.bug"
    compileSdk = 36
    defaultConfig { minSdk = 24; consumerProguardFiles("consumer-rules.pro") }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
}
dependencies {
    debugImplementation(project(":bug-core"))
    debugImplementation("io.github.gretchycat.libinfiniselect:select-android:0.2.7")
    debugImplementation("androidx.core:core:1.15.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
