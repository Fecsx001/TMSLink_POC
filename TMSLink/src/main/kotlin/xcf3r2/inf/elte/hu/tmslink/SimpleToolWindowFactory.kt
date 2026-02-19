package xcf3r2.inf.elte.hu.tmslink

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessHandlerFactory
import com.intellij.execution.process.ProcessTerminatedListener
import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.content.ContentFactory
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ex.ApplicationEx
import java.awt.BorderLayout
import java.io.File
import javax.swing.BoxLayout
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.Timer
import kotlin.random.Random

class SimpleToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val toolWindowContent = SimpleToolWindowContent(project)
        val content = ContentFactory.getInstance().createContent(toolWindowContent.getContent(), "", false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project) = true
}

class SimpleToolWindowContent(private val project: Project) {
    private val mainPanel = JBPanel<JBPanel<*>>()
    private val label = JBLabel("The random number is: ?")
    private val label2 = JBLabel("Testing random shit")
    private val autoUpdateLabel = JBLabel("Auto-update: 0")
    private var counter = 0
    private val pluginManager = PluginDependencyManager(project)
    private val timer: Timer

    init {
        mainPanel.layout = BorderLayout()

        // Create timer that updates every 2 seconds (2000 milliseconds)
        timer = Timer(2000) {
            counter++
            autoUpdateLabel.text = "Auto-update: $counter"
        }
        timer.start()

        showMainView()
    }

    private fun showMainView() {
        mainPanel.removeAll()

        val contentPanel = JPanel()
        contentPanel.layout = BoxLayout(contentPanel, BoxLayout.Y_AXIS)

        contentPanel.add(label)

        val button = JButton("Shuffle")
        button.addActionListener {
            val randomNumber = Random.nextInt(1000)
            label.text = "The random number is: $randomNumber"
        }

        contentPanel.add(button)
        contentPanel.add(label2)

        // Add auto-updating label
        contentPanel.add(autoUpdateLabel)

        // Button to show Hello view
        val showHelloButton = JButton("Go to Hello View")
        showHelloButton.addActionListener {
            showHelloView()
        }
        contentPanel.add(showHelloButton)

        // Button to open Rider in a specific folder
        val openRiderButton = JButton("Open Rider")
        openRiderButton.addActionListener {
            openRiderInFolder()
        }
        contentPanel.add(openRiderButton)

        // Button to open Rider New Project wizard
        val newProjectButton = JButton("Rider New Project")
        newProjectButton.addActionListener {
            openRiderNewProject()
        }
        contentPanel.add(newProjectButton)

        val openInteliIJButton = JButton("Open Inteli IJ")
        openInteliIJButton.addActionListener {
            openIntelIj()
        }
        contentPanel.add(openInteliIJButton)

        // Button to test with Markdown plugin (known to work)
        val testMarkdownButton = JButton("Test: Install Markdown Plugin")
        testMarkdownButton.addActionListener {
            pluginManager.ensurePluginInstalled(
                PluginDependencyManager.PLUGIN_MARKDOWN,
                "Markdown"
            )
        }
        contentPanel.add(testMarkdownButton)

        // Button to install Haskell plugin with different ID attempts
        val checkPluginButton = JButton("Install Haskell Plugin")
        checkPluginButton.addActionListener {
            // Try different possible plugin IDs for Haskell LSP
            val possibleIds = listOf(
                "intellij-haskell-lsp",
                "com.github.Rockofox.intellij-haskell-lsp",
                "lsp-haskell",
                "haskell-lsp"
            )

            // Try the first one from our constant
            pluginManager.ensurePluginInstalled(
                PluginDependencyManager.PLUGIN_HASKELL,
                "Haskell LSP"
            )
        }
        contentPanel.add(checkPluginButton)

        // Button to try custom plugin ID
        val customPluginButton = JButton("Try Custom Plugin ID")
        customPluginButton.addActionListener {
            val customId = javax.swing.JOptionPane.showInputDialog(
                mainPanel,
                "Enter Plugin ID to try (check Settings > Plugins after manual install):",
                "Custom Plugin ID",
                javax.swing.JOptionPane.PLAIN_MESSAGE
            )
            if (!customId.isNullOrBlank()) {
                pluginManager.ensurePluginInstalled(customId, "Custom Plugin")
            }
        }
        contentPanel.add(customPluginButton)

        // Button to check multiple required plugins
        val checkAllPluginsButton = JButton("Check All Required Plugins")
        checkAllPluginsButton.addActionListener {
            // Check multiple plugins including Haskell
            val requiredPlugins = mapOf(
                PluginDependencyManager.PLUGIN_HASKELL to "Haskell",
                PluginDependencyManager.PLUGIN_MARKDOWN to "Markdown"
            )
            pluginManager.ensureAllPluginsInstalled(requiredPlugins) { allInstalled ->
                if (allInstalled) {
                    showNotification("All required plugins are ready!", NotificationType.INFORMATION)
                } else {
                    showNotification("Some plugins could not be installed.", NotificationType.WARNING)
                }
            }
        }
        contentPanel.add(checkAllPluginsButton)

        // Dynamic button list
        val dynamicItems = listOf("Item Alpha", "Item Beta", "Item Gamma", "Item Delta")

        dynamicItems.forEachIndexed { index, item ->
            val dynamicButton = JButton(item)
            dynamicButton.addActionListener {
                showNotification("Button clicked: $item (Index: $index)", NotificationType.INFORMATION)
            }
            contentPanel.add(dynamicButton)
        }

        mainPanel.add(contentPanel, BorderLayout.CENTER)
        mainPanel.revalidate()
        mainPanel.repaint()
    }

    private fun showHelloView() {
        mainPanel.removeAll()

        val contentPanel = JPanel()
        contentPanel.layout = BoxLayout(contentPanel, BoxLayout.Y_AXIS)

        val helloLabel = JBLabel("Hello")
        contentPanel.add(helloLabel)

        val backButton = JButton("Back to Main View")
        backButton.addActionListener {
            showMainView()
        }
        contentPanel.add(backButton)

        mainPanel.add(contentPanel, BorderLayout.CENTER)
        mainPanel.revalidate()
        mainPanel.repaint()
    }

    private fun openIntelIj() {
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
        descriptor.title = "Select Folder to Open in IntelliJ"
        descriptor.description = "Choose the folder you want to open in IntelliJ"

        val chooseFile = FileChooser.chooseFile(descriptor, project, null)
        if (chooseFile != null) {
            val folderPath = chooseFile.path
            try {
                val intelliJExecutable = findIntelliJExecutable()

                if (intelliJExecutable != null) {
                    val tempMarker = File(folderPath, ".intellij_new_project_marker")
                    val needsCleanup = !tempMarker.exists()

                    try {
                        if (needsCleanup) {
                            tempMarker.parentFile.mkdirs()
                        }
                        val commandLine = GeneralCommandLine()
                            .withExePath(intelliJExecutable)
                            .withParameters(folderPath)
                            .withWorkDirectory(folderPath).withEnvironment("INTELLIJ_INITIAL_DIRECTORY", folderPath)

                        val processHandler: ProcessHandler =
                            ProcessHandlerFactory.getInstance().createProcessHandler(commandLine)

                        processHandler.startNotify()
                        ProcessTerminatedListener.attach(processHandler)
                        showNotification("Openind IntelliJ at: $folderPath", NotificationType.INFORMATION)

                        (ApplicationManager.getApplication() as? ApplicationEx)?.exit(true, true, false)
                    } finally {
                        if (needsCleanup && tempMarker.exists()) {
                            tempMarker.delete()
                        }
                    }

                } else {
                    showNotification(
                        "Rider executable not found. Please make sure Rider is installed.",
                        NotificationType.WARNING
                    )
                }
            } catch (e: Exception) {
                showNotification("Error opening Rider: ${e.message}", NotificationType.ERROR)
            }

        }
    }


    private fun findIntelliJExecutable(): String? {
        val possiblePaths = listOf(
            "/snap/bin/intellij-idea-ultimate",
            "/snap/bin/intellij-idea-community",
            "/usr/local/bin/idea",
            "/usr/bin/idea",
            System.getProperty("user.home") + "/.local/share/JetBrains/Toolbox/apps/IDEA-U/ch-0/*/bin/idea.sh",
            System.getProperty("user.home") + "/.local/share/JetBrains/Toolbox/apps/intellij-idea-ultimate/ch-0/*/bin/idea.sh",
            System.getProperty("user.home") + "/snap/intellij-idea-ultimate/current/bin/idea.sh",
            System.getProperty("user.home") + "/.local/share/JetBrains/Toolbox/scripts/idea",
            "/opt/idea/bin/idea.sh",
            "/opt/intellij-idea-ultimate/bin/idea.sh"
        )

        for (path in possiblePaths) {
            if (path.contains("*")) {
                // Handle wildcard paths for JetBrains Toolbox
                val parentPath = path.substringBeforeLast("/*")
                val filename = path.substringAfterLast("/")
                val parentDir = File(parentPath)

                if (parentDir.exists() && parentDir.isDirectory) {
                    parentDir.listFiles()?.forEach { versionDir ->
                        val intellijFile = File(versionDir, "bin/$filename")
                        if (intellijFile.exists() && intellijFile.canExecute()) {
                            return intellijFile.absolutePath
                        }
                    }
                }
            } else {
                // Regular path without wildcard
                val file = File(path)
                if (file.exists()) {
                    return path
                }
            }
        }

        // Try using 'which' command for various IntelliJ variants
        val commandVariants = listOf("intellij-idea-ultimate", "intellij-idea-community", "idea")
        for (command in commandVariants) {
            try {
                val process = Runtime.getRuntime().exec(arrayOf("which", command))
                val output = process.inputStream.bufferedReader().readText().trim()
                process.waitFor()
                if (output.isNotEmpty() && File(output).exists()) {
                    return output
                }
            } catch (_: Exception) {
            }
        }

        return null
    }

    private fun openRiderInFolder() {
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
        descriptor.title = "Select Folder to Open in Rider"
        descriptor.description = "Choose the folder you want to open in Rider"

        val chosenFile = FileChooser.chooseFile(descriptor, project, null)

        if (chosenFile != null) {
            val folderPath = chosenFile.path
            try {
                val riderExecutable = findRiderExecutable()

                if (riderExecutable != null) {
                    val commandLine = GeneralCommandLine()
                        .withExePath(riderExecutable)
                        .withParameters("nosplash", folderPath)
                        .withWorkDirectory(folderPath)

                    val processHandler: ProcessHandler = ProcessHandlerFactory.getInstance()
                        .createProcessHandler(commandLine)

                    processHandler.startNotify()

                    ProcessTerminatedListener.attach(processHandler)
                    // closing the intellIJ process for saving resources, since opening rider is very resource intensive
                    (ApplicationManager.getApplication() as? ApplicationEx)?.exit(true, true, false)
                } else {
                    showNotification("Rider executable not found. Please make sure Rider is installed.", NotificationType.WARNING)
                }
            } catch (e: Exception) {
                showNotification("Error opening Rider: ${e.message}", NotificationType.ERROR)
            }
        }
    }

    private fun openRiderNewProject() {
        val descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor()
        descriptor.title = "Select Default Location for New Project"
        descriptor.description = "Choose the folder where you want to create a new project"

        val chosenFile = FileChooser.chooseFile(descriptor, project, null)

        if (chosenFile != null) {
            val folderPath = chosenFile.path
            try {
                val riderExecutable = findRiderExecutable()

                if (riderExecutable != null) {
                    // Create a temporary directory marker to force new project dialog
                    val tempMarker = File(folderPath, ".rider_new_project_marker")
                    val needsCleanup = !tempMarker.exists()

                    try {
                        if (needsCleanup) {
                            tempMarker.parentFile.mkdirs()
                        }

                        val commandLine = GeneralCommandLine()
                            .withExePath(riderExecutable)
                            .withParameters(folderPath)
                            .withWorkDirectory(folderPath)
                            .withEnvironment("RIDER_INITIAL_DIRECTORY", folderPath)

                        val processHandler: ProcessHandler = ProcessHandlerFactory.getInstance()
                            .createProcessHandler(commandLine)

                        processHandler.startNotify()
                        ProcessTerminatedListener.attach(processHandler)

                        showNotification(
                            "Opening Rider at: $folderPath\nUse File → New Solution to create a new project here.",
                            NotificationType.INFORMATION
                        )

                        // closing the IntelliJ process for saving resources
                        (ApplicationManager.getApplication() as? ApplicationEx)?.exit(true, true, false)

                    } finally {
                        if (needsCleanup && tempMarker.exists()) {
                            tempMarker.delete()
                        }
                    }
                } else {
                    showNotification("Rider executable not found. Please make sure Rider is installed.", NotificationType.WARNING)
                }
            } catch (e: Exception) {
                showNotification("Error opening Rider: ${e.message}", NotificationType.ERROR)
            }
        }
    }

    private fun findRiderExecutable(): String? {
        // Common Rider installation paths on Linux
        val possiblePaths = listOf(
            "/usr/local/bin/rider",
            "/usr/bin/rider",
            System.getProperty("user.home") + "/.local/share/JetBrains/Toolbox/apps/Rider/ch-0/*/bin/rider.sh",
            System.getProperty("user.home") + "/snap/rider/current/bin/rider.sh",
            "/snap/bin/rider",
            System.getProperty("user.home") + "/.local/share/JetBrains/Toolbox/scripts/rider"
        )

        for (path in possiblePaths) {
            if (path.contains("*")) {
                // Handle wildcard paths for JetBrains Toolbox
                val parentPath = path.substringBeforeLast("/*")
                val fileName = path.substringAfterLast("/")
                val parentDir = File(parentPath)

                if (parentDir.exists() && parentDir.isDirectory) {
                    parentDir.listFiles()?.forEach { versionDir ->
                        val riderFile = File(versionDir, "bin/$fileName")
                        if (riderFile.exists() && riderFile.canExecute()) {
                            return riderFile.absolutePath
                        }
                    }
                }
            } else {
                val file = File(path)
                if (file.exists() && file.canExecute()) {
                    return path
                }
            }
        }

        try {
            val process = Runtime.getRuntime().exec(arrayOf("which", "rider"))
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            if (output.isNotEmpty() && File(output).exists()) {
                return output
            }
        } catch (_: Exception) {
        }

        return null
    }

    private fun showNotification(content: String, type: NotificationType = NotificationType.INFORMATION) {
        val notification = Notification(
            "TMSLink",
            "TMSLink",
            content,
            type
        )
        Notifications.Bus.notify(notification, project)
    }

    fun getContent() = mainPanel
}

