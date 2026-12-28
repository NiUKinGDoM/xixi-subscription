import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.xixi.subscription"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.xixi.subscription"
        minSdk = 26
        targetSdk = 36
        // ★四段式版本号（与待办 app 完全同款规则）：只改 vc 一行，版本名自动算
        //   每段 0~10（满 10 进位）：第四段=vc%11，第三段=(vc/11)%11，第二段=(vc/121)%11
        //   vc=1 → 1.0.0.1；待办 vc=54 → 1.0.4.10
        val vc = 19
        versionCode = vc
        versionName = "1.${(vc / 121) % 11}.${(vc / 11) % 11}.${vc % 11}"
        ksp { arg("room.schemaLocation", "$projectDir/schemas") }
    }

    signingConfigs {
        val propsFile = rootProject.file("keystore.properties")
        if (propsFile.exists()) {
            val props = Properties().apply { propsFile.inputStream().use { load(it) } }
            val ks = rootProject.file(props.getProperty("storeFile", "keystore/release.jks"))
            if (ks.exists()) {
                create("release") {
                    storeFile = ks
                    storePassword = props.getProperty("storePassword")
                    keyAlias = props.getProperty("keyAlias")
                    keyPassword = props.getProperty("keyPassword")
                }
            }
        }
    }

    buildTypes {
        release {
            // ★★R8 混淆 + 资源压缩（与徒步小记/待办同款，2026-12-20 开启）：
            //   体积大头是 material-icons-extended 里没用到的图标 + 未使用的 Compose 代码 + 字符串常量池。
            //   只保留"运行时靠名字找"的东西（Room / Serializable / Receiver），其余让 R8 删。
            //   崩溃堆栈靠 proguard-rules.pro 的 SourceFile,LineNumberTable + mapping.txt 还原。
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3Api")
        optIn.add("androidx.compose.foundation.layout.ExperimentalLayoutApi")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-graphics")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ★液态玻璃：Kyant0/backdrop 2.0.2（与待办/徒步小记同款，AGSL 折射 + 色散）
    implementation("io.github.kyant0:backdrop:2.0.2")
    // ★★液态玻璃底栏底座（2026-12-28 照《底栏液态玻璃移植指南-订阅管家》引入，与待办 v1.0.5.7 同款）：
    //   Miuix blur + material（prism_ui / FlSpeak 同源渲染管线），底栏/开关/透镜用
    implementation("top.yukonga.miuix.kmp:miuix-blur:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-material:0.9.5-rc06")

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.5")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    // ★无设备自测：Robolectric 在 JVM 上真跑 Compose 绘制，验证液态玻璃不崩
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
