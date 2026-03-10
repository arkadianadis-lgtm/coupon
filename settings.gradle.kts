pluginManagement {
    val kotlinVersion: String by settings
    val springBootVersion: String by settings
    val dependencyManagementPluginVersion: String by settings
    val spotlessVersion: String by settings
    val koverVersion: String by settings

    repositories {
        gradlePluginPortal()
        mavenCentral()
    }

    plugins {
        kotlin("jvm") version kotlinVersion
        kotlin("plugin.spring") version kotlinVersion
        kotlin("plugin.jpa") version kotlinVersion
        id("org.springframework.boot") version springBootVersion
        id("io.spring.dependency-management") version dependencyManagementPluginVersion
        id("com.diffplug.spotless") version spotlessVersion
        id("org.jetbrains.kotlinx.kover") version koverVersion
    }
}

rootProject.name = "coupon"
