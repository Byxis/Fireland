import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Uploads a jar to a server over SFTP.
 *
 * The server key must already be in the `known_hosts` file of the current user.
 */
@DisableCachingByDefault(because = "An upload has no local output")
abstract class SftpUpload : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val jar: RegularFileProperty

    @get:Internal
    abstract val host: Property<String>

    @get:Internal
    abstract val port: Property<Int>

    @get:Internal
    abstract val directory: Property<String>

    @get:Internal
    abstract val username: Property<String>

    @get:Internal
    abstract val password: Property<String>

    /** Sends the jar and replaces the file of the same name on the server. */
    @TaskAction
    fun upload() {
        val file = jar.get().asFile
        val client = JSch()
        client.setKnownHosts("${System.getProperty("user.home")}/.ssh/known_hosts")
        val session = client.getSession(username.get(), host.get(), port.get())
        session.setPassword(password.get())
        session.connect(TIMEOUT_MILLIS)
        try {
            val channel = session.openChannel("sftp") as ChannelSftp
            channel.connect(TIMEOUT_MILLIS)
            channel.put(file.path, "${directory.get()}/${file.name}")
        } finally {
            session.disconnect()
        }
        logger.lifecycle("Uploaded ${file.name} to ${host.get()}")
    }

    private companion object {
        const val TIMEOUT_MILLIS = 30_000
    }
}
