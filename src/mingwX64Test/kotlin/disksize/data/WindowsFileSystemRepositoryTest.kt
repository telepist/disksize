package disksize.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.coroutines.test.runTest
import platform.posix.getenv
import platform.posix.system
import platform.windows.GetFileAttributesW
import platform.windows.INVALID_FILE_ATTRIBUTES
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class WindowsFileSystemRepositoryTest {

    private val repository = WindowsFileSystemRepository()
    private lateinit var root: String

    @BeforeTest
    fun createTempRoot() {
        val temp = getenv("TEMP")?.toKString() ?: "C:\\Windows\\Temp"
        root = "$temp\\disksize-test-${Random.nextLong().toULong()}"
        run("mkdir \"$root\"")
    }

    @AfterTest
    fun removeTempRoot() {
        run("rmdir /s /q \"$root\"")
    }

    @Test
    fun `deleting a junction removes the link and keeps the target contents`() = runTest {
        run("mkdir \"$root\\target\"")
        run("echo keep> \"$root\\target\\important.txt\"")
        run("mkdir \"$root\\scan\"")
        run("mklink /J \"$root\\scan\\link\" \"$root\\target\" >nul")

        val result = repository.delete("$root\\scan\\link")

        assertTrue(result.isSuccess, "delete failed: ${result.exceptionOrNull()?.message}")
        assertFalse(exists("$root\\scan\\link"), "junction should be gone")
        assertTrue(exists("$root\\target\\important.txt"), "target contents must survive")
    }

    @Test
    fun `deleting a directory that contains a junction keeps the junction target contents`() = runTest {
        run("mkdir \"$root\\target\"")
        run("echo keep> \"$root\\target\\important.txt\"")
        run("mkdir \"$root\\scan\\project\"")
        run("mklink /J \"$root\\scan\\project\\node_modules\" \"$root\\target\" >nul")

        val result = repository.delete("$root\\scan\\project")

        assertTrue(result.isSuccess, "delete failed: ${result.exceptionOrNull()?.message}")
        assertFalse(exists("$root\\scan\\project"), "directory should be gone")
        assertTrue(exists("$root\\target\\important.txt"), "target contents must survive")
    }

    private fun exists(path: String): Boolean = GetFileAttributesW(path) != INVALID_FILE_ATTRIBUTES

    private fun run(command: String) {
        assertEquals(0, system("cmd /c \"$command\""), "command failed: $command")
    }
}
