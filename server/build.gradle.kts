plugins {
    kotlin("jvm") version "2.0.21"
    application
}
kotlin { compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
application { mainClass.set("delo.ServerKt") }
dependencies {
    val ktor = "2.3.13"
    for (m in listOf("server-core","server-netty","server-content-negotiation",
        "serialization-gson","server-status-pages")) {
        implementation("io.ktor:ktor-$m-jvm:$ktor")
    }
    implementation("org.postgresql:postgresql:42.7.5")
    implementation("com.zaxxer:HikariCP:5.1.0")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
    testImplementation(kotlin("test-junit"))
}
