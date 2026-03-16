plugins {
    id("java")
    id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
    group = "dev.zandattsu"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "io.spring.dependency-management")
}