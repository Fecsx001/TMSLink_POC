package xcf3r2.inf.elte.hu.tmslink

import com.intellij.ide.plugins.IdeaPluginDescriptor
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.ide.plugins.PluginNode
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ex.ApplicationEx
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.updateSettings.impl.PluginDownloader
import java.io.IOException

/**
 * Manager for handling plugin dependencies.
 * Checks if required plugins are installed and provides functionality to download and install them.
 */
class PluginDependencyManager(private val project: Project) {

    /**
     * Check if a plugin is installed and enabled.
     * @param pluginId The plugin ID (e.g., "org.jetbrains.plugins.github")
     * @return true if the plugin is installed and enabled
     */
    fun isPluginInstalled(pluginId: String): Boolean {
        val plugin = PluginManagerCore.getPlugin(PluginId.getId(pluginId))
        return plugin != null && PluginManagerCore.isPluginInstalled(plugin.pluginId)
    }

    /**
     * Get the installed plugin descriptor.
     * @param pluginId The plugin ID
     * @return The plugin descriptor or null if not found
     */
    fun getPlugin(pluginId: String): IdeaPluginDescriptor? {
        return PluginManagerCore.getPlugin(PluginId.getId(pluginId))
    }

    /**
     * Check and install a required plugin if it's not already installed.
     * @param pluginId The plugin ID to check/install
     * @param pluginName Human-readable name for notifications
     * @param onComplete Callback after installation attempt (success: Boolean)
     */
    fun ensurePluginInstalled(
        pluginId: String,
        pluginName: String,
        onComplete: (success: Boolean) -> Unit = {}
    ) {
        if (isPluginInstalled(pluginId)) {
            showNotification(
                "$pluginName is already installed and enabled.",
                NotificationType.INFORMATION
            )
            onComplete(true)
            return
        }

        // Ask user to install
        val notification = Notification(
            "TMSLink",
            "Plugin required",
            "$pluginName is required but not installed. Would you like to install it now?",
            NotificationType.WARNING
        )

        notification.addAction(NotificationAction.createSimple("Install") {
            installPlugin(pluginId, pluginName, onComplete)
        })

        notification.addAction(NotificationAction.createSimple("Cancel") {
            notification.expire()
            onComplete(false)
        })

        Notifications.Bus.notify(notification, project)
    }

    /**
     * Install a plugin from the JetBrains Marketplace.
     * @param pluginId The plugin ID to install
     * @param pluginName Human-readable name for notifications
     * @param onComplete Callback after installation attempt
     */
    private fun installPlugin(
        pluginId: String,
        pluginName: String,
        onComplete: (success: Boolean) -> Unit
    ) {
        ProgressManager.getInstance().run(object : Task.Backgroundable(
            project,
            "Installing $pluginName...",
            true
        ) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    indicator.text = "Searching marketplace for $pluginName..."
                    indicator.isIndeterminate = true

                    // Create a plugin node for the marketplace plugin
                    val pluginNode = PluginNode(PluginId.getId(pluginId))
                    pluginNode.name = pluginName
                    // Set required fields for marketplace download
                    pluginNode.version = "latest"
                    pluginNode.description = "Plugin from JetBrains Marketplace"

                    indicator.text = "Downloading $pluginName from marketplace..."

                    // Create downloader with marketplace host and current build number
                    val downloader = PluginDownloader.createDownloader(
                        pluginNode,
                        "https://plugins.jetbrains.com",
                        com.intellij.openapi.application.ApplicationInfo.getInstance().build
                    )

                    val prepared = try {
                        downloader.prepareToInstall(indicator)
                    } catch (e: Exception) {
                        showManualInstallNotification(
                            pluginId,
                            pluginName,
                            "Failed to download $pluginName: ${e.message}\nPlugin ID: '$pluginId'\nPlease verify this is the correct plugin ID from the marketplace."
                        )
                        onComplete(false)
                        return
                    }

                    if (!prepared) {
                        showManualInstallNotification(
                            pluginId,
                            pluginName,
                            "Failed to prepare $pluginName for installation.\nPlugin ID: $pluginId\nThe plugin may not exist in the marketplace or the ID is incorrect."
                        )
                        onComplete(false)
                        return
                    }

                    indicator.text = "Installing $pluginName..."

                    try {
                        downloader.install()

                        ApplicationManager.getApplication().invokeLater {
                            val restartNotification = Notification(
                                "TMSLink",
                                "Plugin installed",
                                "$pluginName has been installed successfully. Restart is required to enable it.",
                                NotificationType.INFORMATION
                            )

                            restartNotification.addAction(NotificationAction.createSimple("Restart now") {
                                (ApplicationManager.getApplication() as? ApplicationEx)?.restart(true)
                            })

                            restartNotification.addAction(NotificationAction.createSimple("Later") {
                                restartNotification.expire()
                            })

                            Notifications.Bus.notify(restartNotification, project)
                            onComplete(true)
                        }
                    } catch (e: Exception) {
                        showManualInstallNotification(
                            pluginId,
                            pluginName,
                            "Failed to install $pluginName: ${e.message}"
                        )
                        onComplete(false)
                    }
                } catch (e: IOException) {
                    showManualInstallNotification(
                        pluginId,
                        pluginName,
                        "Network error while downloading $pluginName: ${e.message}\nPlease check your internet connection or install the plugin manually."
                    )
                    onComplete(false)
                } catch (e: Exception) {
                    showManualInstallNotification(
                        pluginId,
                        pluginName,
                        "Unexpected error installing $pluginName: ${e.message}"
                    )
                    onComplete(false)
                }
            }
        })
    }

    /**
     * Check multiple required plugins and prompt to install any that are missing.
     * @param requiredPlugins Map of plugin ID to human-readable name
     * @param onAllInstalled Callback when all plugins are installed (or user declines)
     */
    fun ensureAllPluginsInstalled(
        requiredPlugins: Map<String, String>,
        onAllInstalled: (allInstalled: Boolean) -> Unit = {}
    ) {
        val missingPlugins = requiredPlugins.filter { (pluginId, _) ->
            !isPluginInstalled(pluginId)
        }

        if (missingPlugins.isEmpty()) {
            showNotification(
                "All required plugins are installed.",
                NotificationType.INFORMATION
            )
            onAllInstalled(true)
            return
        }

        val pluginNames = missingPlugins.values.joinToString(", ")
        val notification = Notification(
            "TMSLink",
             "Plugins required",
            "The following plugins are required but not installed: $pluginNames\nWould you like to install them?",
            NotificationType.WARNING
        )

        notification.addAction(NotificationAction.createSimple("Install all") {
            installPluginsSequentially(missingPlugins.toList(), 0, onAllInstalled)
        })

        notification.addAction(NotificationAction.createSimple("Cancel") {
            notification.expire()
            onAllInstalled(false)
        })

        Notifications.Bus.notify(notification, project)
    }

    /**
     * Install multiple plugins one by one.
     */
    private fun installPluginsSequentially(
        plugins: List<Pair<String, String>>,
        index: Int,
        onComplete: (allSuccess: Boolean) -> Unit,
        failedPlugins: MutableList<Pair<String, String>> = mutableListOf()
    ) {
        if (index >= plugins.size) {
            if (failedPlugins.isNotEmpty()) {
                val failedNames = failedPlugins.joinToString(", ") { it.second }
                showManualInstallNotification(
                    failedPlugins.map { it.first }.joinToString(", "),
                    "Some plugins",
                    "Failed to automatically install the following plugins: $failedNames\n\n" +
                            "These plugins need to be installed manually."
                )
                onComplete(false)
            } else {
                showNotification(
                    "All plugins were installed successfully!",
                    NotificationType.INFORMATION
                )
                onComplete(true)
            }
            return
        }

        val (pluginId, pluginName) = plugins[index]
        installPlugin(pluginId, pluginName) { success ->
            if (!success) {
                failedPlugins.add(pluginId to pluginName)
            }
            // Continue with next plugin even if current one failed
            installPluginsSequentially(plugins, index + 1, onComplete, failedPlugins)
        }
    }

    /**
     * Show a notification for when automatic installation fails and manual installation is needed.
     * @param pluginId The plugin ID that failed to install
     * @param pluginName Human-readable plugin name
     * @param errorMessage The error message to display
     */
    private fun showManualInstallNotification(
        pluginId: String,
        pluginName: String,
        errorMessage: String
    ) {
        val notification = Notification(
            "TMSLink",
            "Cannot download plugin - Manual installation required",
            "$errorMessage\n\nTo install manually:\n" +
                    "1. Go to File → Settings → Plugins\n" +
                    "2. Click on 'Marketplace' tab\n" +
                    "3. Search for '$pluginName'\n" +
                    "4. Click 'Install' and restart the IDE\n\n" +
                    "Plugin ID: $pluginId",
            NotificationType.ERROR
        )

        notification.addAction(NotificationAction.createSimple("Open plugin settings") {
            ApplicationManager.getApplication().invokeLater {
                com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                    .showSettingsDialog(project, "Plugins")
            }
            notification.expire()
        })

        Notifications.Bus.notify(notification, project)
    }

    private fun showNotification(
        content: String,
        type: NotificationType = NotificationType.INFORMATION
    ) {
        val notification = Notification(
            "TMSLink",
            "Plugin manager",
            content,
            type
        )
        Notifications.Bus.notify(notification, project)
    }

    companion object {
        /**
         * Common plugin IDs you might want to use:
         * - GitHub: "org.jetbrains.plugins.github"
         * - GitLab: "org.jetbrains.plugins.gitlab"
         * - Docker: "Docker"
         * - Database Tools: "com.intellij.database" (Ultimate only)
         * - Python: "Pythonid" or "PythonCore"
         * - JavaScript: "JavaScript"
         * - Markdown: "org.intellij.plugins.markdown"
         * - Haskell LSP: "intellij-haskell-lsp" (Haskell LSP plugin by Rockofox)
         *
         * NOTE: To find correct plugin IDs:
         * 1. Visit https://plugins.jetbrains.com/
         * 2. Search for the plugin
         * 3. Click on the plugin page
         * 4. Look for "Plugin ID" in the sidebar or check the plugin.xml on GitHub
         * 5. For Haskell LSP, try installing manually first and checking Settings > Plugins
         */
        const val PLUGIN_GITHUB = "org.jetbrains.plugins.github"
        const val PLUGIN_GITLAB = "org.jetbrains.plugins.gitlab"
        const val PLUGIN_DOCKER = "Docker"
        const val PLUGIN_MARKDOWN = "org.intellij.plugins.markdown"
        const val PLUGIN_HASKELL = "intellij-haskell-lsp"
    }
}


