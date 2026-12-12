plugins {
    `java-library`
    `maven-publish`
}

dependencies {
    compileOnlyApi("org.jspecify:jspecify:1.0.0")
    compileOnlyApi("net.kyori:adventure-api:4.8.1")

    annotationProcessor(project(":fibre-processor"))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
