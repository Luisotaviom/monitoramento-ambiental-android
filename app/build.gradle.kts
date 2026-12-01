import java.util.Properties

plugins {
    id("com.android.application")
}

// Credenciais do Supabase ficam em local.properties (fora do Git).
// Sem elas o app abre em modo demonstração, com os dados de assets/demo.
val locais = Properties().apply {
    val arquivo = rootProject.file("local.properties")
    if (arquivo.exists()) arquivo.inputStream().use { load(it) }
}

fun texto(chave: String) = "\"" + locais.getProperty(chave, "").trim() + "\""

android {
    namespace = "br.unisc.monitoramento"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.unisc.monitoramento"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.0"

        buildConfigField("String", "SUPABASE_URL", texto("SUPABASE_URL"))
        buildConfigField("String", "SUPABASE_ANON_KEY", texto("SUPABASE_ANON_KEY"))
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.activity:activity:1.9.3")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.google.code.gson:gson:2.11.0")

    // Fila local e sincronização (AM-04)
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")
    implementation("androidx.work:work-runtime:2.9.1")

    // API, sessão cifrada, GPS, foto e mapa
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.security:security-crypto:1.0.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    testImplementation("junit:junit:4.13.2")
}
