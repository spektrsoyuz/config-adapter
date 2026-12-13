plugins {
    id("java-library")
    id("maven-publish")
    alias(libs.plugins.lombok)
}

group = providers.gradleProperty("group").get()

val baseVersion = providers.gradleProperty("baseVersion").get()
val isCiRelease = providers.environmentVariable("GITHUB_EVENT_NAME").orNull == "release"
val isLocalRelease = providers.gradleProperty("release").isPresent
val tagVersion = providers.environmentVariable("GITHUB_REF_NAME").orNull?.removePrefix("v")

version = when {
    isCiRelease && !tagVersion.isNullOrBlank() -> tagVersion
    isLocalRelease -> baseVersion
    else -> "$baseVersion-SNAPSHOT"
}

repositories {
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    api(libs.bundles.configurate)

    compileOnly(libs.paper.api)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.core)
    testImplementation(libs.paper.api)

    testRuntimeOnly(libs.junit.platform.launcher)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))

    withSourcesJar()
    withJavadocJar()
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    jvmArgs("-Xshare:off")

    maxHeapSize = "1G"
}

tasks.named<Javadoc>("javadoc") {
    source = sourceSets.main.get().allJava
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])

            artifactId = providers.gradleProperty("artifactId").get()
        }
    }

    repositories {
        maven {
            name = "SpektrSoyuz"

            val releasesUrl = uri("https://repo.spektrsoyuz.com/releases")
            val snapshotsUrl = uri("https://repo.spektrsoyuz.com/snapshots")

            url = if (version.toString().endsWith("-SNAPSHOT")) snapshotsUrl else releasesUrl

            credentials {
                username = providers.gradleProperty("repositoryUser")
                    .orElse(providers.environmentVariable("REPOSITORY_USER"))
                    .orNull
                password = providers.gradleProperty("repositoryToken")
                    .orElse(providers.environmentVariable("REPOSITORY_TOKEN"))
                    .orNull
            }

            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }
}
