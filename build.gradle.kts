import sp.kx.gradlex.asFile
import sp.kx.gradlex.buildDir
import sp.kx.gradlex.check

buildscript {
    repositories.mavenCentral()

    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.21")
    }
}

tasks.register<Delete>("clean") {
    delete = setOf("build")
}

tasks.register("checkLicense") {
    val file = file("LICENSE")
    val report = buildDir()
        .dir("reports/analysis/license")
        .asFile("index.html")
    doLast {
        val author = "Stanley Wintergreen" // todo
        file.check(
            expected = emptySet(),
            regexes = setOf("^Copyright 2\\d{3} $author$".toRegex()),
            report = report,
        )
    }
}

repositories.mavenCentral()

val ktlint by configurations.creating

dependencies {
    ktlint("com.pinterest:ktlint:0.50.0") {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
}

tasks.register<JavaExec>("checkCodeStyle") {
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    val reporter = "html"
    val output = buildDir()
        .dir("reports/analysis/code/style/html")
        .asFile("index.html")
    args(
        "build.gradle.kts",
        "settings.gradle.kts",
        "buildSrc/build.gradle.kts",
        "lib/src/main/kotlin/**/*.kt",
        "lib/src/test/kotlin/**/*.kt",
        "lib/build.gradle.kts",
        "--reporter=$reporter,output=${output.absolutePath}",
    )
}
