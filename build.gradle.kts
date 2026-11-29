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
