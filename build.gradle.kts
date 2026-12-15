plugins {
    id("com.android.application") version "9.2.1" apply false
    id("com.android.library") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}

// Both engines use the com.grack.nanojson namespace. Resolve every module
// against the exact fork already required by Yuno's NewPipeExtractor, so
// there is one definition of each class at compile time and runtime.
allprojects {
    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("com.grack:nanojson"))
                .using(module("com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996"))
                .because("NewTube and the existing Yuno extractor must share one nanojson implementation")
        }
    }
}
