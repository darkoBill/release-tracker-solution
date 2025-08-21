import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    java
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
}

group = "com.neon"
version = "1.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

configurations {
    compileOnly {
        extendsFrom(configurations.annotationProcessor.get())
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    
    implementation("org.postgresql:postgresql:42.7.3")
    implementation("org.liquibase:liquibase-core:4.29.2")
    implementation("com.github.vladimir-bukhtoyarov:bucket4j-core:7.6.0")
    
    implementation("org.mapstruct:mapstruct:1.5.5.Final")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.5.5.Final")
    
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")
    
    compileOnly("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")
    
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:junit-jupiter:1.20.1")
    testImplementation("org.testcontainers:postgresql:1.20.1")
    testImplementation("org.assertj:assertj-core:3.26.3")
    testImplementation("io.rest-assured:rest-assured:5.5.0")
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = false
    }
}

tasks.withType<JavaCompile> {
    options.compilerArgs.add("-parameters")
}

tasks.named<BootJar>("bootJar") {
    archiveFileName.set("release-tracker.jar")
}

// 12-Factor: Admin processes as one-off tasks
tasks.register("runMigration") {
    group = "admin"
    description = "Run database migrations"
    doLast {
        val bootJarTask = tasks.named<BootJar>("bootJar")
        val jarFile = bootJarTask.get().archiveFile.get().asFile
        exec {
            commandLine("java", "-jar", jarFile.absolutePath, "--spring.profiles.active=admin", "migrate")
        }
    }
    dependsOn("bootJar")
}

tasks.register("healthCheck") {
    group = "admin"
    description = "Check application health"
    doLast {
        val bootJarTask = tasks.named<BootJar>("bootJar")
        val jarFile = bootJarTask.get().archiveFile.get().asFile
        exec {
            commandLine("java", "-jar", jarFile.absolutePath, "--spring.profiles.active=admin", "health-check")
        }
    }
    dependsOn("bootJar")
}