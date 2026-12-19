package disksize.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CommandLineTest {

    @Test
    fun `no arguments scans the current directory`() {
        assertEquals(CliCommand.Scan(path = null), parseCommandLine(emptyArray()))
    }

    @Test
    fun `a single positional argument is the path to scan`() {
        assertEquals(CliCommand.Scan(path = "/tmp/data"), parseCommandLine(arrayOf("/tmp/data")))
    }

    @Test
    fun `help flags show help`() {
        assertEquals(CliCommand.ShowHelp, parseCommandLine(arrayOf("--help")))
        assertEquals(CliCommand.ShowHelp, parseCommandLine(arrayOf("-h")))
    }

    @Test
    fun `version flags show version`() {
        assertEquals(CliCommand.ShowVersion, parseCommandLine(arrayOf("--version")))
        assertEquals(CliCommand.ShowVersion, parseCommandLine(arrayOf("-V")))
    }

    @Test
    fun `help wins when combined with a path`() {
        assertEquals(CliCommand.ShowHelp, parseCommandLine(arrayOf("/tmp", "--help")))
    }

    @Test
    fun `double dash allows a path that starts with a dash`() {
        assertEquals(CliCommand.Scan(path = "-weird"), parseCommandLine(arrayOf("--", "-weird")))
    }

    @Test
    fun `unknown option is an error that names the option`() {
        val result = parseCommandLine(arrayOf("--bogus"))
        assertIs<CliCommand.Error>(result)
        assertTrue("--bogus" in result.message)
    }

    @Test
    fun `more than one path is an error`() {
        assertIs<CliCommand.Error>(parseCommandLine(arrayOf("/a", "/b")))
    }

    @Test
    fun `help text mentions usage and both flags`() {
        val text = helpText()
        assertTrue("Usage: disksize" in text)
        assertTrue("--help" in text)
        assertTrue("--version" in text)
    }

    @Test
    fun `version text contains the app version`() {
        assertEquals("disksize ${AppInfo.VERSION}", versionText())
    }
}
