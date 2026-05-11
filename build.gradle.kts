// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
}

tasks.register("cleanCorruptedCache") {
    doLast {
        val corruptedDir = file("/home/user/.gradle/caches/9.3.1/transforms/21a9c43ec3523f856e9c2c4aabac28c2")
        if (corruptedDir.exists()) {
            println("Deleting corrupted cache directory: ${corruptedDir.absolutePath}")
            corruptedDir.deleteRecursively()
        } else {
            println("Corrupted cache directory not found.")
        }
    }
}
