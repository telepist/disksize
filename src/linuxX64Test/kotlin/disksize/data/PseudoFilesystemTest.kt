package disksize.data

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PseudoFilesystemTest {

    @Test
    fun `kernel pseudo filesystems are detected`() {
        // /proc/kcore alone reports ~128 TiB, which made `disksize /` totals meaningless.
        assertTrue(isPseudoFilesystem("/proc"))
        assertTrue(isPseudoFilesystem("/sys"))
    }

    @Test
    fun `ordinary directories are not pseudo filesystems`() {
        assertFalse(isPseudoFilesystem("/tmp"))
        assertFalse(isPseudoFilesystem("/usr"))
    }

    @Test
    fun `a path that cannot be inspected is not treated as a pseudo filesystem`() {
        assertFalse(isPseudoFilesystem("/definitely/not/here"))
    }
}
