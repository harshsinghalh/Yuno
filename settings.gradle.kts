pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // NewPipeExtractor is only published through JitPack.
        maven("https://jitpack.io")
    }
}
rootProject.name = "Yuno"
include(":app")

 // Include the real pinned NewTube engine sources as Android library modules.
 // Run scripts/fetch-newtube-engine.sh first; no dynamic dependency versions.
 val engine = file("vendor/newtube")
 val shared = File(engine, "SharedModules")
 val media = File(engine, "MediaServiceCore")
 check(File(shared,"constants.gradle").isFile && File(media,"core_settings.gradle").isFile) {
     "Run bash scripts/fetch-newtube-engine.sh before building the NewTube preview"
 }
 listOf("sharedutils", "sharedtests", "appupdatechecker2", "j2v8").forEach { name ->
     include(":$name")
     project(":$name").projectDir = File(shared,name)
 }
 listOf("mediaserviceinterfaces", "youtubeapi").forEach { name ->
     include(":$name")
     project(":$name").projectDir = File(media,name)
 }
