package disksize.data

import disksize.domain.model.ErrorType
import disksize.domain.model.FileNode
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toCValues
import kotlinx.cinterop.toKString
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import platform.posix.chmod
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.geteuid
import platform.posix.mkdir
import platform.posix.mkdtemp
import platform.posix.mode_t
import platform.posix.symlink
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalForeignApi::class)
class PosixFileSystemRepositoryTest {

    private val repository = PosixFileSystemRepository()
    private lateinit var root: String

    @BeforeTest
    fun createTempRoot() {
        root = memScoped {
            val template = "/tmp/disksize-test-XXXXXX".cstr.ptr
            mkdtemp(template)?.toKString() ?: error("mkdtemp failed")
        }
    }

    @AfterTest
    fun removeTempRoot() = runTest {
        chmod("$root/locked", mode("755"))
        chmod("$root/open/deep/locked", mode("755"))
        repository.delete(root)
    }

    @Test
    fun `an unreadable subdirectory is reported as a warning and the scan continues`() = runTest {
        // Root bypasses permission checks, so the directory would not be unreadable.
        if (geteuid() == 0u) return@runTest

        mkdir("$root/locked", mode("755"))
        mkdir("$root/open", mode("755"))
        mkdir("$root/open/deep", mode("755"))
        mkdir("$root/open/deep/locked", mode("755"))
        writeFile("$root/open/deep/data.bin", size = 1000)
        // One unreadable directory directly under the root, one further down the tree.
        chmod("$root/locked", mode("000"))
        chmod("$root/open/deep/locked", mode("000"))

        val complete = repository.scanDirectory(root)
            .filterIsInstance<DirectoryScanUpdate.Complete>()
            .last()

        val result = complete.result
        val dataFile = result.root.find("$root/open/deep/data.bin")
        assertEquals(1000L, dataFile?.size, "files beside the locked directories are still scanned")
        for (lockedPath in listOf("$root/locked", "$root/open/deep/locked")) {
            val error = result.errors.single { it.path == lockedPath }
            assertEquals(ErrorType.PERMISSION_DENIED, error.type, lockedPath)
        }
    }

    @Test
    fun `scanning a root that is a symlink to a directory scans the target`() = runTest {
        mkdir("$root/real", mode("755"))
        writeFile("$root/real/data.bin", size = 10)
        symlink("$root/real", "$root/link")

        val result = repository.scanDirectory("$root/link")
            .filterIsInstance<DirectoryScanUpdate.Complete>()
            .last()
            .result

        assertEquals(emptyList(), result.errors)
        assertEquals("$root/link", result.root.path, "the path the user typed is kept")
        assertEquals(10L, result.root.find("$root/link/data.bin")?.size)
    }

    @Test
    fun `symlinks below the root are listed but not followed`() = runTest {
        mkdir("$root/scan", mode("755"))
        mkdir("$root/elsewhere", mode("755"))
        writeFile("$root/elsewhere/big.bin", size = 5000)
        symlink("$root/elsewhere", "$root/scan/link")

        val result = repository.scanDirectory("$root/scan")
            .filterIsInstance<DirectoryScanUpdate.Complete>()
            .last()
            .result

        val link = result.root.find("$root/scan/link")
        assertEquals(true, link?.isSymlink)
        assertEquals(null, result.root.find("$root/scan/link/big.bin"))
    }

    // mode_t is UShort on macOS and UInt on Linux; convert() picks the right one per target.
    private fun mode(octal: String): mode_t = octal.toUInt(8).convert()

    private fun FileNode.find(path: String): FileNode? =
        if (this.path == path) this else children.firstNotNullOfOrNull { it.find(path) }

    private fun writeFile(path: String, size: Int) {
        val file = fopen(path, "wb") ?: error("fopen failed: $path")
        try {
            val bytes = ByteArray(size)
            memScoped {
                fwrite(bytes.toCValues(), 1u, size.toULong(), file)
            }
        } finally {
            fclose(file)
        }
    }
}
