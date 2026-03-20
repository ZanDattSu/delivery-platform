plugins {
	java
	id("org.springframework.boot")
	id("io.spring.dependency-management")
}

version = "1.0.0"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}


dependencies {
	val logbackAppenderVersion = "2.21.0-alpha"
	val mapstructVersion: String by project
	val springdocVersion: String by project
	val lombokMapstructBindingVersion: String by project

	implementation(project(":platform-libs"))
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-liquibase")
	implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
	implementation("io.opentelemetry.instrumentation:opentelemetry-logback-appender-1.0:$logbackAppenderVersion")
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springdocVersion")


	runtimeOnly("org.postgresql:postgresql")
	compileOnly("org.projectlombok:lombok")
	compileOnly("org.mapstruct:mapstruct:$mapstructVersion")

	annotationProcessor("org.mapstruct:mapstruct-processor:$mapstructVersion")
	annotationProcessor("org.projectlombok:lombok-mapstruct-binding:$lombokMapstructBindingVersion")
	annotationProcessor("org.projectlombok:lombok")

	testImplementation("org.springframework.boot:spring-boot-starter-test")

	testCompileOnly("org.projectlombok:lombok")
	testAnnotationProcessor("org.projectlombok:lombok")
}

tasks.withType<Test> {
	useJUnitPlatform()
}
