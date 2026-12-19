package disksize.cli

/** What the user asked for on the command line. */
sealed interface CliCommand {
    /** Launch the TUI. A null [path] means the current working directory. */
    data class Scan(val path: String?) : CliCommand
    data object ShowHelp : CliCommand
    data object ShowVersion : CliCommand
    data class Error(val message: String) : CliCommand
}

/**
 * Parses process arguments. Help and version take precedence over everything else,
 * so `disksize /some/path --help` still prints help. `--` ends option parsing.
 */
fun parseCommandLine(args: Array<String>): CliCommand {
    val positional = mutableListOf<String>()
    var wantsHelp = false
    var wantsVersion = false
    var unknownOption: String? = null
    var optionsEnded = false

    for (arg in args) {
        when {
            optionsEnded -> positional += arg
            arg == "--" -> optionsEnded = true
            arg == "-h" || arg == "--help" -> wantsHelp = true
            arg == "-V" || arg == "--version" -> wantsVersion = true
            arg.startsWith("-") && arg.length > 1 -> if (unknownOption == null) unknownOption = arg
            else -> positional += arg
        }
    }

    return when {
        wantsHelp -> CliCommand.ShowHelp
        wantsVersion -> CliCommand.ShowVersion
        unknownOption != null -> CliCommand.Error("unknown option: $unknownOption")
        positional.size > 1 -> CliCommand.Error("expected at most one path, got ${positional.size}")
        else -> CliCommand.Scan(positional.firstOrNull())
    }
}

fun versionText(): String = "disksize ${AppInfo.VERSION}"

fun helpText(): String = """
    |disksize ${AppInfo.VERSION} - interactive terminal disk space analyzer
    |
    |Usage: disksize [options] [path]
    |
    |Scans [path] (default: the current directory) and opens an interactive view.
    |
    |Options:
    |  -h, --help       Show this help and exit
    |  -V, --version    Show version and exit
    |  --               Treat the next argument as a path, even if it starts with '-'
    |
    |Keys:
    |  Up/Down, j/k        Move selection (PgUp/PgDn, Home/End also work)
    |  Right/l, Left/h     Expand / collapse (or go to parent)
    |  Enter               Toggle expand        Backspace   Go up one level
    |  s                   Cycle sort mode      Delete      Delete selected (asks first)
    |  r                   Refresh selected     R           Rescan everything
    |  q                   Quit
    |""".trimMargin()

/**
 * Handles every command that doesn't launch the TUI by printing and calling [exit].
 * Otherwise returns the path to scan, or null for the current directory.
 */
fun resolveScanPath(args: Array<String>, exit: (code: Int) -> Nothing): String? =
    when (val command = parseCommandLine(args)) {
        is CliCommand.Scan -> command.path
        CliCommand.ShowHelp -> { println(helpText()); exit(0) }
        CliCommand.ShowVersion -> { println(versionText()); exit(0) }
        is CliCommand.Error -> {
            println("disksize: ${command.message}")
            println("Try 'disksize --help' for more information.")
            exit(2)
        }
    }
