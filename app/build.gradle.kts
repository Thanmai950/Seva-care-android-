import java.util.Properties

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.serialization)
}

/** Signing details stay out of the code. Copy keystore.properties.example to keystore.properties to sign a release. */
val signing = Properties().apply { rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }

android {
    namespace = "com.sevacare.app"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.sevacare.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "4.0.0"
        buildConfigField("String", "SERVER", "\"${providers.gradleProperty("sevacare.server").getOrElse("").trim().trimEnd('/')}\"")
        buildConfigField("boolean", "SAMPLE", "false")
    }

    signingConfigs {
        if (signing.isNotEmpty()) create("release") {
            storeFile = rootProject.file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { buildConfigField("boolean", "SAMPLE", "true") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        /** The release app with a sample hospital inside, to try on any phone without a server. */
        create("trial") {
            initWith(getByName("release"))
            applicationIdSuffix = ".trial"
            versionNameSuffix = "-trial"
            buildConfigField("boolean", "SAMPLE", "true")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // The sample hospital is only packed into the builds that offer it.
    sourceSets {
        getByName("debug").assets.directories += "src/sample/assets"
        getByName("trial").assets.directories += "src/sample/assets"
    }

    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.maxHeapSize = "3g"; it.systemProperty("robolectric.graphicsMode", "NATIVE"); listOf("BASE", "SHOTS").forEach { k -> it.systemProperty(k, System.getenv(k) ?: "") } } } }
    lint { warningsAsErrors = false; abortOnError = true; disable += setOf("GradleDependency", "NewerVersionAvailable") }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1,*.md}" }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity)
    implementation(libs.core)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.serialization)
    implementation(libs.coroutines)
    implementation(libs.okhttp)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    // Runs the sample hospital. Only the builds that offer it carry the engine's work, but the class is compiled into all of them.
    implementation(libs.quickjs)
    debugImplementation(libs.compose.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

// Tests run on a computer, so they take the engine that is built for one.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    resolutionStrategy.dependencySubstitution { substitute(module("io.github.dokar3:quickjs-kt-android")).using(module("io.github.dokar3:quickjs-kt-jvm:1.0.19")) }
}
