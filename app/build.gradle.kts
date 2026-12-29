import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps =
  Properties().apply {
    if (keystorePropsFile.exists()) {
      keystorePropsFile.inputStream().use { load(it) }
    }
  }
val releaseStorePath =
  System.getenv("WALLETDECK_KEYSTORE_PATH") ?: keystoreProps.getProperty("storeFile")
val releaseStoreFile = releaseStorePath?.let { rootProject.file(it) }?.takeIf { it.exists() }

android {
  namespace = "com.deck.wallet"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.deck.wallet"
    minSdk = 28
    targetSdk = 36
    versionCode = 63
    versionName = "1.0.0"
  }

  flavorDimensions += "distribution"
  productFlavors {
    create("prod") {
      dimension = "distribution"
      applicationId = "com.deck.wallet"
      buildConfigField("boolean", "IS_DEMO_BUILD", "false")
      buildConfigField("boolean", "ENABLE_PLAY_BILLING", "true")
      buildConfigField(
        "String",
        "PRIVACY_POLICY_URL",
        "\"https://thelegend96.github.io/cardstacker-mobile-app/privacy-policy.html\"",
      )
      buildConfigField(
        "String",
        "TERMS_URL",
        "\"https://thelegend96.github.io/cardstacker-mobile-app/terms.html\"",
      )
      buildConfigField("String", "SUPPORT_EMAIL", "\"pruthvirajmane96@gmail.com\"")
    }
    create("demo") {
      dimension = "distribution"
      applicationId = "com.deck.wallet.demo"
      versionName = "0.2.23-demo.33"
      buildConfigField("boolean", "IS_DEMO_BUILD", "true")
      buildConfigField("boolean", "ENABLE_PLAY_BILLING", "false")
      buildConfigField(
        "String",
        "PRIVACY_POLICY_URL",
        "\"https://thelegend96.github.io/cardstacker-mobile-app/privacy-policy.html\"",
      )
      buildConfigField(
        "String",
        "TERMS_URL",
        "\"https://thelegend96.github.io/cardstacker-mobile-app/terms.html\"",
      )
      buildConfigField("String", "SUPPORT_EMAIL", "\"pruthvirajmane96@gmail.com\"")
    }
  }

  signingConfigs {
    if (releaseStoreFile != null) {
      create("release") {
        storeFile = releaseStoreFile
        storePassword =
          System.getenv("WALLETDECK_KEYSTORE_PASSWORD")
            ?: keystoreProps.getProperty("storePassword", "")
        keyAlias =
          System.getenv("WALLETDECK_KEY_ALIAS")
            ?: keystoreProps.getProperty("keyAlias", "")
        keyPassword =
          System.getenv("WALLETDECK_KEY_PASSWORD")
            ?: keystoreProps.getProperty("keyPassword", "")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      signingConfig =
        signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    jniLibs {
      useLegacyPackaging = true
    }
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "/META-INF/*.kotlin_module"
      excludes += "DebugProbesKt.bin"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.exifinterface)

  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  debugImplementation(libs.androidx.compose.ui.tooling)

  implementation(libs.kotlinx.serialization.json)
  implementation(libs.play.services.mlkit.document.scanner)
  implementation(libs.play.billing.ktx)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
}
