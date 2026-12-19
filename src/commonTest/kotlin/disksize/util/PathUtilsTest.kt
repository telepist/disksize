package disksize.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PathUtilsTest {

    @Test
    fun `normalizePath collapses separators and trims trailing slash`() {
        assertEquals("/tmp", normalizePath("/tmp/"))
        assertEquals("/tmp/data", normalizePath("/tmp//data///"))
        assertEquals("/", normalizePath("/"))
        assertEquals(".", normalizePath(""))
    }

    @Test
    fun `parentPath handles root and nested paths`() {
        assertNull(parentPath("/"))
        assertNull(parentPath(""))
        assertEquals("/", parentPath("/tmp"))
        assertEquals("/tmp", parentPath("/tmp/data"))
        assertEquals("/tmp", parentPath("/tmp/data/"))
    }

    @Test
    fun `parentPath walks up Windows drive paths to the drive root`() {
        assertEquals("C:\\Users", parentPath("C:\\Users\\me"))
        assertEquals("C:\\Users", parentPath("C:\\Users\\me\\"))
        assertEquals("C:\\", parentPath("C:\\Users"))
        assertNull(parentPath("C:\\"))
        assertNull(parentPath("C:"))
    }

    @Test
    fun `parentPath handles UNC shares`() {
        assertEquals("\\\\server\\share", parentPath("\\\\server\\share\\dir"))
        assertNull(parentPath("\\\\server\\share"))
    }

    @Test
    fun `normalizePath trims trailing backslashes but keeps the drive root`() {
        assertEquals("C:\\Users\\me", normalizePath("C:\\Users\\me\\"))
        assertEquals(".\\Downloads", normalizePath(".\\Downloads\\"))
        assertEquals("C:\\", normalizePath("C:\\"))
        assertEquals("C:\\a\\b", normalizePath("C:\\a\\\\b"))
    }

    @Test
    fun `normalizePath keeps the UNC prefix`() {
        assertEquals("\\\\server\\share", normalizePath("\\\\server\\share\\"))
    }
}
