plugins {
    java
}

group = "net.ronincube"
version = "1.1.1"

val depoAdresi = "https://github.com/Ronincube/RoninFilter"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:3.4.0")
    // Velocity calisma aninda snakeyaml'i kendisi tasir; burada yalniz derleme ve test icin.
    compileOnly("org.yaml:snakeyaml:2.2")

    testImplementation("com.velocitypowered:velocity-api:3.4.0")
    testImplementation("org.yaml:snakeyaml:2.2")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    val ozellikler = mapOf("version" to project.version, "url" to depoAdresi)
    inputs.properties(ozellikler)
    filesMatching("velocity-plugin.json") { expand(ozellikler) }
}

tasks.test {
    useJUnitPlatform()
}
