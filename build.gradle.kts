plugins {
    id("java")
    id("io.spring.dependency-management") apply false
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
