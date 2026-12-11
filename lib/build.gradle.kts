import io.gitlab.arturbosch.detekt.Detekt
import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier
import org.jetbrains.dokka.gradle.tasks.DokkaGenerateTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import sp.kx.gradlex.GitHub
import sp.kx.gradlex.Markdown
import sp.kx.gradlex.Maven
import sp.kx.gradlex.asFile
import sp.kx.gradlex.assemble
import sp.kx.gradlex.buildDir
import sp.kx.gradlex.buildSrc
import sp.kx.gradlex.check
import sp.kx.gradlex.dir
import sp.kx.gradlex.eff
import sp.kx.gradlex.ufc
import java.net.URI

version = "0.2.2"

val maven = Maven.Artifact(
    group = "io.github.stanuseless",
    id = rootProject.name,
)

val gh = GitHub.Repository(
    owner = "stanuseless",
    name = rootProject.name,
)

val developer = Maven.Developer(
    name = "Stanley Wintergreen",
    url = URI("https://github.com/kepocnhh"),
)

data class Signing(
    val group: String,
    val alias: String,
)

repositories.mavenCentral()

plugins {
    id("io.gitlab.arturbosch.detekt") version "1.23.8"
    id("org.gradle.jacoco")
    id("org.jetbrains.dokka") version "2.3.0"
    id("org.jetbrains.kotlin.jvm")
}

tasks.getByName<JavaCompile>("compileJava") {
    targetCompatibility = "17"
}

val compileKotlinTask = tasks.getByName<KotlinCompile>("compileKotlin") {
    compilerOptions.jvmTarget = JvmTarget.fromTarget("17")
}

fun tasks(variant: String, version: String, maven: Maven.Artifact, gh: GitHub.Repository, signing: Signing) {
    tasks.register("assemble${variant.ufc()}MavenMetadata") {
        val target = buildDir().dir("yml").file("maven_metadata.yml")
        doLast {
            val file = maven.assemble(version = version, target = target)
            println("Maven metadata: ${file.absolutePath}")
        }
    }
    tasks.register<Jar>("assemble${variant.ufc()}Jar") {
        dependsOn(compileKotlinTask)
        archiveBaseName = maven.id
        archiveVersion = version
        from(compileKotlinTask.destinationDirectory.asFileTree)
    }
    tasks.register<Jar>("assemble${variant.ufc()}Source") {
        archiveBaseName = maven.id
        archiveVersion = version
        archiveClassifier = "sources"
        from(sourceSets.main.get().allSource)
    }
    tasks.register("assemble${variant.ufc()}Metadata") {
        val target = buildDir().dir("yml").file("metadata.yml")
        doLast {
            val text = """
                repository:
                 owner: '${gh.owner}'
                 name: '${gh.name}'
                build:
                 variant: '$variant'
                 version: '$version'
                signing:
                 group: '${signing.group}'
                 alias: '${signing.alias}'
            """.trimIndent()
            val file = target.assemble(text)
            println("Metadata: ${file.absolutePath}")
        }
    }
}

"unstable".also { variant ->
    val maven = maven
    val gh = gh
    val version = "${version}u-SNAPSHOT"
    val signing = Signing(
        group = "stanuseless",
        alias = "debug",
    )
    tasks(variant = variant, version = version, maven = maven, gh = gh, signing = signing)
    tasks.register("assemble${variant.ufc()}Pom") {
        val target = buildDir().dir("libs").file("${maven.name(version = version)}.pom")
        doLast {
            val text = maven.pom(version = version, packaging = "jar")
            val file = target.assemble(text = text)
            println("POM: ${file.absolutePath}")
        }
    }
    tasks.register("check${variant.ufc()}Readme") {
        val file = rootDir.resolve("README.md")
        val report = buildDir()
            .dir("reports/analysis/readme")
            .asFile("index.html")
        doLast {
            val key = GitHub.pages(signing.group, "src/main/res/${signing.group}_${signing.alias}.pub")
            val expected = setOf(
                Markdown.link(text = "GitHub", uri = gh.release(version = version)),
                Markdown.link(text = "Maven", uri = Maven.Snapshot.metadata(artifact = maven)),
                Markdown.link(text = "Key", uri = key),
                "maven(\"${Maven.Snapshot.Host}\")",
                "implementation(\"${maven.moduleName(version = version)}\")",
                "gradle lib:assemble${variant.ufc()}Jar",
            )
            file.check(
                expected = expected,
                report = report,
            )
        }
    }
}

"snapshot".also { variant ->
    val maven = maven
    val gh = gh
    val version = "$version-SNAPSHOT"
    val signing = Signing(
        group = "stanuseless",
        alias = "debug",
    )
    tasks(variant = variant, version = version, maven = maven, gh = gh, signing = signing)
    tasks.register("assemble${variant.ufc()}Pom") {
        val target = buildDir().dir("libs").file("${maven.name(version = version)}.pom")
        doLast {
            val text = maven.pom(version = version, packaging = "jar")
            val file = target.assemble(text = text)
            println("POM: ${file.absolutePath}")
        }
    }
    tasks.register("check${variant.ufc()}Readme") {
        val file = rootDir.resolve("README.md")
        val report = buildDir()
            .dir("reports/analysis/readme")
            .asFile("index.html")
        doLast {
            val key = GitHub.pages(signing.group, "src/main/res/${signing.group}_${signing.alias}.pub")
            val expected = setOf(
                Markdown.link(text = "GitHub", uri = gh.release(version = version)),
                Markdown.link(text = "Maven", uri = Maven.Snapshot.metadata(artifact = maven)),
                Markdown.link(text = "Key", uri = key),
                "maven(\"${Maven.Snapshot.Host}\")",
                "implementation(\"${maven.moduleName(version = version)}\")",
                "gradle lib:assemble${variant.ufc()}Jar",
            )
            file.check(
                expected = expected,
                report = report,
            )
        }
    }
    taskCheckCoverage(variant = variant, minimum = BigDecimal("0.75"))
}

tasks.getByName<JavaCompile>("compileTestJava") {
    targetCompatibility = "17"
}

tasks.getByName<KotlinCompile>("compileTestKotlin") {
    compilerOptions.jvmTarget = JvmTarget.fromTarget("17")
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter-api:6.1.3")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
}

fun Test.getExecutionData(): File {
    return buildDir()
        .dir("jacoco")
        .asFile("$name.exec")
}

val taskUnitTest = tasks.register<Test>("checkUnitTest") {
    useJUnitPlatform()
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    val file = getExecutionData()
    doLast {
        file.eff()
    }
}

jacoco.toolVersion = "0.8.16"

val taskCoverageReport = tasks.register<JacocoReport>("assembleCoverageReport") {
    dependsOn(taskUnitTest)
    reports {
        csv.required = false
        html.required = true
        xml.required = false
    }
    sourceDirectories.setFrom(file("src/main/kotlin"))
    classDirectories.setFrom(sourceSets.main.get().output.classesDirs)
    executionData(taskUnitTest.get().getExecutionData())
    val dir = buildDir().dir("reports/jacoco/$name/html")
    doLast {
        val report = dir.eff("index.html")
        println("Coverage report: ${report.absolutePath}")
    }
}

fun taskCheckCoverage(variant: String, minimum: BigDecimal) {
    tasks.register<JacocoCoverageVerification>("check${variant.ufc()}Coverage") {
        dependsOn(taskCoverageReport)
        violationRules {
            rule {
                limit {
                    this.minimum = minimum
                }
            }
        }
        classDirectories.setFrom(taskCoverageReport.get().classDirectories)
        executionData(taskCoverageReport.get().executionData)
    }
}

tasks.register<Detekt>("checkCodeQuality") {
    buildUponDefaultConfig = true
    allRules = true
    jvmTarget = "17"
    val sourceSet = sourceSets.getByName("main")
    source = sourceSet.allSource
    val configs = setOf(buildSrc.dir("src/main/resources").eff("detekt_config.yml"))
    config.setFrom(configs)
    val report = buildDir()
        .dir("reports/analysis/code/quality/${sourceSet.name}/html")
        .asFile("index.html")
    reports {
        html {
            required = true
            outputLocation = report
        }
        md.required = false
        sarif.required = false
        txt.required = false
        xml.required = false
    }
    val detektTask = tasks.getByName<Detekt>("detekt${sourceSet.name.ufc()}")
    classpath.setFrom(detektTask.classpath)
    doFirst {
        println("Analysis report: ${report.absolutePath}")
    }
}

tasks.register<Detekt>("checkDocs") {
    buildUponDefaultConfig = false
    allRules = false
    jvmTarget = "17"
    val sourceSet = sourceSets.getByName("main")
    source = sourceSet.allSource
    val res = buildSrc.dir("src/main/resources")
    val configs = setOf(res.eff("detekt_config.yml"), res.eff("detekt_docs.yml"))
    config.setFrom(configs)
    val report = buildDir()
        .dir("reports/analysis/docs/html")
        .asFile("index.html")
    reports {
        html {
            required = true
            outputLocation = report
        }
        md.required = false
        sarif.required = false
        txt.required = false
        xml.required = false
    }
    val detektTask = tasks.getByName<Detekt>("detekt${sourceSet.name.ufc()}")
    classpath.setFrom(detektTask.classpath)
    doFirst {
        println("Analysis report: ${report.absolutePath}")
    }
}

"release".also { variant ->
    val maven = maven
    val gh = gh
    val version = version.toString()
    val signing = Signing(
        group = "stanuseless",
        alias = "release",
    )
    val developers = setOf(developer)
    tasks(variant = variant, version = version, maven = maven, gh = gh, signing = signing)
    tasks.register("assemble${variant.ufc()}Pom") {
        val target = buildDir().dir("libs").file("${maven.name(version = version)}.pom")
        doLast {
            val license = gh.uri("blob/$version/LICENSE")
            val text = maven.pom(
                version = version,
                packaging = "jar",
                uri = gh.uri(),
                licenses = setOf(license),
                scm = gh.uri(),
                tag = version,
                developers = developers,
            )
            val file = target.assemble(text = text)
            println("POM: ${file.absolutePath}")
        }
    }
    tasks.register("check${variant.ufc()}Readme") {
        val file = rootDir.resolve("README.md")
        val report = buildDir()
            .dir("reports/analysis/readme")
            .asFile("index.html")
        doLast {
            val key = GitHub.pages(signing.group, "src/main/res/${signing.group}_${signing.alias}.pub")
            val expected = setOf(
                Markdown.link(text = "GitHub", uri = gh.release(version = version)),
                Markdown.link(text = "Maven", uri = maven.uri(version = version)),
                Markdown.link(text = "Docs", uri = gh.pages("docs/$version")),
                Markdown.link(text = "Key", uri = key),
                "implementation(\"${maven.moduleName(version = version)}\")",
                "gradle lib:assemble${variant.ufc()}Jar",
            )
            file.check(
                expected = expected,
                report = report,
            )
        }
    }
    taskCheckCoverage(variant = variant, minimum = BigDecimal("0.96"))
    dokka {
        dokkaPublications.html {
            enabled.set(true)
            failOnWarning.set(false)
            moduleName.set(gh.name)
            moduleVersion.set(version)
            offlineMode.set(false)
            outputDirectory.set(buildDir().dir("docs/$variant"))
            suppressInheritedMembers.set(true)
            suppressObviousFunctions.set(true)
        }
        dokkaSourceSets.main {
            apiVersion.set("2.3")
            displayName.set(name)
            documentedVisibilities.set(setOf(VisibilityModifier.Public))
            enableAndroidDocumentationLink.set(false)
            enableJdkDocumentationLink.set(true)
            enableKotlinStdLibDocumentationLink.set(true)
            jdkVersion.set(17)
            languageVersion.set("2.3")
            reportUndocumented.set(false)
            skipDeprecated.set(false)
            skipEmptyPackages.set(true)
            suppress.set(false)
            suppressGeneratedFiles.set(true)
            val path = "src/$name/kotlin"
            sourceLink {
                localDirectory.set(file(path))
                remoteUrl.set(gh.uri("tree/${dokka.dokkaPublications.html.get().moduleVersion.get()}/lib/$path"))
                remoteLineSuffix.set("#L")
            }
        }
    }
    val docsTask = tasks.getByName<DokkaGenerateTask>("dokkaGeneratePublicationHtml") {
        val dir = dokka.dokkaPublications.html.get().outputDirectory.get()
        doLast {
            val file = dir.eff("index.html")
            println("Docs: ${file.absolutePath}")
        }
    }
    tasks.register<Jar>("assemble${variant.ufc()}Javadoc") {
        dependsOn(docsTask)
        archiveBaseName = maven.id
        archiveVersion = version
        archiveClassifier = "javadoc"
        from(docsTask.outputDirectory)
    }
}
