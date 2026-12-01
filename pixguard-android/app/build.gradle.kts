plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "com.pixguard.android"
 compileSdk = 35
 defaultConfig { applicationId = "com.pixguard.android"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }
 buildFeatures { buildConfig = true }
 buildTypes {
  debug { buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8081\"") }
  release { buildConfigField("String", "API_BASE_URL", "\"https://api.example.invalid\"") }
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("androidx.activity:activity-ktx:1.10.1")
 implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
 implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")
 implementation("com.squareup.okhttp3:okhttp:4.12.0")
 testImplementation("junit:junit:4.13.2")
 testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
 testImplementation("org.json:json:20240303")
}
