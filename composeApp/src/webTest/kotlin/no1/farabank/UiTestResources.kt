package no1.farabank

import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.configureWebResources

@OptIn(ExperimentalResourceApi::class)
internal fun configureUiTestResources() {
    configureWebResources {
        // Karma serves files from its base path at /base/.
        resourcePathMapping { path -> "/base/$path" }
    }
}
