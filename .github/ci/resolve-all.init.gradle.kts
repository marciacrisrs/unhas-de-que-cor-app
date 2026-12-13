// Temporary: resolve every resolvable configuration so Gradle records checksums.
allprojects {
    tasks.register("resolveAllForVerification") {
        notCompatibleWithConfigurationCache("resolves configurations at execution time")
        doLast {
            project.configurations.filter { it.isCanBeResolved }.forEach { cfg ->
                try {
                    cfg.incoming.artifactView { lenient(true) }.files.files
                } catch (e: Exception) {
                    logger.lifecycle("skip ${project.path}:${cfg.name}: ${e.message?.lineSequence()?.firstOrNull()}")
                }
            }
        }
    }
}
