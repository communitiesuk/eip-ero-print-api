import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jlleitschuh.gradle.ktlint.tasks.KtLintCheckTask
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask
import org.owasp.dependencycheck.reporting.ReportGenerator.Format.HTML
import org.springframework.boot.gradle.tasks.bundling.BootBuildImage
import java.lang.ProcessBuilder.Redirect

plugins {
    id("org.springframework.boot") version "4.1.3"
    id("io.spring.dependency-management") version "1.1.7"
    kotlin("jvm") version "2.5.0"
    kotlin("kapt") version "2.5.0"
    kotlin("plugin.spring") version "2.5.0"
    kotlin("plugin.jpa") version "2.5.0"
    kotlin("plugin.allopen") version "2.5.0"
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
    id("org.openapi.generator") version "7.28.0"
    id("org.owasp.dependencycheck") version "13.0.0"
    id("org.jsonschema2dataclass") version "6.1.0"
}

group = "uk.gov.dluhc"
version = "latest"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

extra["awsSdkVersion"] = "2.54.17"
extra["springCloudAwsVersion"] = "4.1.0"
// EROPSPT-801 - Pinned versions brought in by springboot - if updating springboot, check if these are still needed.
extra["tomcat.version"] = "11.0.29"
extra["logback.version"] = "1.6.5"
extra["hibernate.version"] = "7.4.17.Final"

allOpen {
    annotations("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embedabble")
}

val awsProfile = System.getenv("AWS_PROFILE_ARG") ?: "--profile code-artifact"
val codeArtifactToken = "aws codeartifact get-authorization-token --domain erop-artifacts --domain-owner 063998039290 --query authorizationToken --output text $awsProfile".runCommand()

repositories {
    mavenCentral()
    maven {
        url = uri("https://erop-artifacts-063998039290.d.codeartifact.eu-west-2.amazonaws.com/maven/api-repo/")
        credentials {
            username = "aws"
            password = codeArtifactToken
        }
    }
}

dependencies {
    // framework
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("tools.jackson.module:jackson-module-kotlin:3.3.0")
    implementation("tools.jackson.core:jackson-databind:3.3.0")
    implementation("tools.jackson.core:jackson-core:3.3.0")
    // Jackson 3.2.x requires jackson-annotations 2.22, but Spring Boot 4.1 manages 2.21
    // Can be removed once Spring Boot manages 2.22+.
    implementation("com.fasterxml.jackson.core:jackson-annotations:2.23")
    implementation("io.github.oshai:kotlin-logging-jvm:8.0.7")
    implementation("org.apache.commons:commons-lang3:3.22.0")
    implementation("org.mapstruct:mapstruct:1.6.3")
    kapt("org.mapstruct:mapstruct-processor:1.6.3")

    // internal libs
    implementation("uk.gov.dluhc:logging-library:4.7.0")
    implementation("uk.gov.dluhc:bank-holidays-data-client-library:2.8.0")
    implementation("uk.gov.dluhc:messaging-support-library:3.9.0")
    implementation("uk.gov.dluhc:email-client:1.6.0")
    implementation("uk.gov.dluhc:internal-auth-library:2.8.0")

    // api
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("io.swagger.core.v3:swagger-annotations:3.0.0")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.integration:spring-integration-sftp")
    implementation("org.apache.sshd:sshd-sftp:2.20.1")
    implementation("com.opencsv:opencsv:5.12.0")

    // Logging
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:9.0")

    // spring security
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")

    // mysql
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-liquibase")
    runtimeOnly("com.mysql:mysql-connector-j")
    // AWS Advanced JDBC Wrapper (replaces the unsupported aws-mysql-jdbc). Requires software.amazon.awssdk:rds for IAM auth.
    runtimeOnly("software.amazon.jdbc:aws-advanced-jdbc-wrapper:4.7.0")
    // TODO EROPSPT-802: aws-mysql-jdbc is deprecated and only kept until the infra config has switched to
    // software.amazon.jdbc.Driver / jdbc:aws-wrapper:mysql:// in all environments. Remove it afterwards.
    runtimeOnly("software.aws.rds:aws-mysql-jdbc:1.1.15")
    runtimeOnly("software.amazon.awssdk:rds")

    // AWS dependencies
    implementation(platform("io.awspring.cloud:spring-cloud-aws-dependencies:${property("springCloudAwsVersion")}"))
    testImplementation(platform("software.amazon.awssdk:bom:${property("awsSdkVersion")}"))
    implementation("io.awspring.cloud:spring-cloud-aws-starter")
    implementation("io.awspring.cloud:spring-cloud-aws-starter-sqs")
    implementation("io.awspring.cloud:spring-cloud-aws-starter-s3")

    // AWS library
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:cloudwatch")
    testImplementation("software.amazon.awssdk:auth")
    testImplementation("software.amazon.awssdk:sts")

    // email
    implementation("software.amazon.awssdk:ses")

    // mongo core datatypes, so that we can generate a Mongo ObjectId (a 12 byte/24 char hex string ID)
    implementation("org.mongodb:bson:5.15.0")

    // Scheduling
    implementation("net.javacrumbs.shedlock:shedlock-spring:7.12.0")
    implementation("net.javacrumbs.shedlock:shedlock-provider-jdbc-template:7.12.0")

    // OpenPDF
    // TODO: EROPSPT-822 Dependabot may suggest upgrading to >v3, versions from 2.1 onwards require Java 21 which we do not use.
    implementation("com.github.librepdf:openpdf:2.0.3")

    // caching
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("com.github.ben-manes.caffeine:caffeine")

    // Test implementations
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-webtestclient")
    testImplementation("org.springframework.security:spring-security-test")

    testImplementation("org.testcontainers:testcontainers-junit-jupiter:2.0.5")
    testImplementation("org.testcontainers:testcontainers:2.0.5")
    testImplementation("org.testcontainers:testcontainers-mysql:2.0.5")

    testImplementation("org.awaitility:awaitility-kotlin:4.4.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:6.4.0")

    testImplementation("org.wiremock:wiremock-standalone:3.13.2")
    testImplementation("net.datafaker:datafaker:3.0.0")

    // Libraries to support creating JWTs in tests
    testImplementation("io.jsonwebtoken:jjwt-impl:0.13.0")
    testImplementation("io.jsonwebtoken:jjwt-jackson:0.13.0")
    // EROPSPT-767: Jackson v2 packages used by jjwt, should be reviewed if upgrading jjwt-jackson
    testImplementation("com.fasterxml.jackson.core:jackson-databind:2.23.0")
    testImplementation("com.fasterxml.jackson.core:jackson-core:2.23.0")
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
kotlin {
    compilerOptions {
        freeCompilerArgs = listOf("-Xjsr305=strict")
        jvmTarget = JvmTarget.JVM_17
    }

    // Kotlin 2.5.0 enables the unused return value checker by default, we disable this for tests.
    returnValueCheckerModeForTests = ReturnValueCheckerMode.Disabled
}

tasks.withType<KotlinCompile> {
    dependsOn(tasks.withType<GenerateTask>())

    // Cannot use "withType" notation like above as Task class is internal
    dependsOn("generateJsonSchema2DataClassConfigMain")
}

tasks.withType<Test> {
    dependsOn(tasks.withType<GenerateTask>())
    useJUnitPlatform()
    jvmArgs("--add-opens", "java.base/java.time=ALL-UNNAMED")
}

tasks.withType<GenerateTask> {
    enabled = false
    validateSpec.set(true)
    outputDir.set("$projectDir/build/generated")
    generatorName.set("kotlin-spring")
    generateModelTests.set(false)
    generateModelDocumentation.set(false)
    globalProperties.set(
        mapOf(
            "apis" to "false",
            "invokers" to "false",
            "models" to "",
        )
    )
    configOptions.set(
        mapOf(
            "dateLibrary" to "java8",
            "enumPropertyNaming" to "UPPERCASE",
            "useBeanValidation" to "true",
            "useSpringBoot3" to "true",
        )
    )
}

tasks.register("generate-models-from-openapi-document-PrintAPIs.yaml", GenerateTask::class) {
    enabled = true
    inputSpec.set("$projectDir/src/main/resources/openapi/PrintAPIs.yaml")
    packageName.set("uk.gov.dluhc.printapi")
}

tasks.register("generate-models-from-openapi-document-print-api-sqs-messaging.yaml", GenerateTask::class) {
    enabled = true
    inputSpec.set("$projectDir/src/main/resources/openapi/sqs/print-api-sqs-messaging.yaml")
    packageName.set("uk.gov.dluhc.printapi.messaging")
}

tasks.register("generate-models-from-openapi-document-shared-stats-update-sqs-messaging.yaml", GenerateTask::class) {
    enabled = true
    inputSpec.set("$projectDir/src/main/resources/openapi/sqs/shared-stats-update-sqs-messaging.yaml")
    packageName.set("uk.gov.dluhc.applicationsapi.messaging")
}

tasks.register("generate-models-from-openapi-document-EROManagementAPIs.yaml", GenerateTask::class) {
    enabled = true
    inputSpec.set("$projectDir/src/main/resources/openapi/external/EROManagementAPIs.yaml")
    packageName.set("uk.gov.dluhc.eromanagementapi")
}

// Codegen the Print Provider schemas from yamlschema into java pojos
jsonSchema2Pojo {
    executions {
        create("main") {
            klass {
                targetPackage.set("uk.gov.dluhc.printapi.printprovider.models")
                nameUseTitle.set(true)
                annotateSerializable.set(true)
                annotateGenerated.set(false)
            }

            io {
                source.setFrom("$projectDir/src/main/resources/yamlschema")
                sourceType.set("yamlschema")
            }

            constructors {
                requiredProperties.set(true)
                copyConstructor.set(true)
            }

            methods {
                additionalProperties.set(false)
                builders.set(true)
                buildersInnerClass.set(true)
                annotateJsr303.set(true)
                toStringMethod.set(false)
                annotateJsr303Jakarta.set(true)
            }

            dateTime {
                dateTimeType.set("java.time.OffsetDateTime")
                dateType.set("java.time.LocalDate")
                dateTimeFormat.set(true)
                dateFormat.set(true)
            }
        }
    }
}

// Add the generated code to the source sets
sourceSets["main"].java {
    this.srcDir("$projectDir/build/generated")
}

// Linting is dependent on GenerateTask
tasks.withType<KtLintCheckTask> {
    dependsOn(tasks.withType<GenerateTask>())

    // Cannot use "withType" notation like above as Task class is internal
    dependsOn("generateJsonSchema2DataClassConfigMain")
}

tasks.withType<BootBuildImage> {
    builder.set("paketobuildpacks/builder-jammy-base")
    environment.set(
        mapOf(
            "BP_HEALTH_CHECKER_ENABLED" to "true",
            // Netty's native epoll transport interferes with unrelated Apache MINA SSHD NIO2 SFTP sessions,
            // causing intermittent "Broken pipe"/session reset failures when polling the print provider's SFTP server.
            // Forcing pure-Java NIO for netty (reactor-netty + AWS SDK netty-nio-client) resolves this;
            // the performance cost is negligible given this service's low connection volume.
            // Netty 4.2 defaults to the adaptive allocator; pin to the pooled allocator
            "BPE_DELIM_JAVA_TOOL_OPTIONS" to " ",
            "BPE_APPEND_JAVA_TOOL_OPTIONS" to "-Dio.netty.transport.noNative=true -Dio.netty.allocator.type=pooled",
        )
    )
    buildpacks.set(
        listOf(
            "docker.io/paketobuildpacks/amazon-corretto:9.8.4",
            "urn:cnb:builder:paketo-buildpacks/java",
            "docker.io/paketobuildpacks/health-checker",
        )
    )
}

// Exclude generated code from linting
ktlint {
    filter {
        exclude { projectDir.toURI().relativize(it.file.toURI()).path.contains("/generated/") }
    }
}
// ktlint 1.8.0 runs on the Kotlin 2.2.21 compiler which is incompatible with our project's Kotlin version.
// TODO: EROPSPT-786 Migrate to ktfmt and detekt
configurations.matching { it.name.startsWith("ktlint") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.2.21")
        }
    }
}

kapt {
    arguments {
        arg("mapstruct.defaultComponentModel", "spring")
        arg("mapstruct.unmappedTargetPolicy", "IGNORE")
    }
}

fun String.runCommand(): String {
    val parts = this.split("\\s".toRegex())
    val process = ProcessBuilder(*parts.toTypedArray())
        .redirectOutput(Redirect.PIPE)
        .start()
    process.waitFor()
    return process.inputStream.bufferedReader().readText().trim()
}

// Configuration for the OWASP dependency check
dependencyCheck {
    autoUpdate = true
    failOnError = true
    failBuildOnCVSS = 0.toFloat()
    analyzers.assemblyEnabled = false
    analyzers.centralEnabled = true
    format = HTML.name
    suppressionFiles = listOf("owasp.suppressions.xml")
}
