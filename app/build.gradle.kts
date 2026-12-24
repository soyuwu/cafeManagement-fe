plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.se114.cafe"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.se114.cafe"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        val staffId = providers.gradleProperty("cafeStaffId").orNull?.toLong() ?: 0L
        val customerId = providers.gradleProperty("cafeCustomerId").orNull?.toLong() ?: 0L
        val adminId = providers.gradleProperty("cafeAdminId").orNull?.toLong() ?: 0L
        buildConfigField("long", "ADMIN_ID", "${adminId}L")
        buildConfigField("long", "STAFF_ID", "${staffId}L")
        buildConfigField("long", "CUSTOMER_ID", "${customerId}L")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

dependencies {
    // API
    implementation(libs.okhttp.logging)
    // Navigation
    implementation("androidx.navigation:navigation-compose:2.9.5")

    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    // StateFlow
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:3.0.0")

    // JSON
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")

    // Logging
    implementation("com.squareup.okhttp3:logging-interceptor:5.1.0")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

}
