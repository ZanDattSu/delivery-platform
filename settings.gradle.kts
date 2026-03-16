pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    plugins {
        val springBootVersion = providers.gradleProperty("springBootVersion").get()
        val springDependencyManagementVersion = providers.gradleProperty("springDependencyManagementVersion").get()
        id("org.springframework.boot") version springBootVersion
        id("io.spring.dependency-management") version springDependencyManagementVersion
    }
}

rootProject.name = "delivery-platform"

include(
    "api-gateway",
    "order-service",
    "payment-service",
    "delivery-service",
    "platform-libs"
)
