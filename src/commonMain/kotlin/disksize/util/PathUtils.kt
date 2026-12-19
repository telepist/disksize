package disksize.util

// Path helpers shared by all platforms. They accept both POSIX paths ("/a/b") and
// Windows paths ("C:\a\b", "\\server\share\a"); separators are preserved as given.

private fun Char.isSeparator(): Boolean = this == '/' || this == '\\'

/** "C:", "C:\" or "C:/". */
private fun isDriveRoot(path: String): Boolean =
    (path.length == 2 || (path.length == 3 && path[2].isSeparator())) &&
        path[0].isLetter() && path[1] == ':'

private fun isUncPrefix(path: String): Boolean =
    path.length >= 2 && path[0] == '\\' && path[1] == '\\'

/** "\\server\share" with no further component. */
private fun isUncShareRoot(path: String): Boolean {
    if (!isUncPrefix(path)) return false
    val rest = path.substring(2)
    return rest.count { it.isSeparator() } <= 1
}

/**
 * Returns the parent directory of [path], or null when [path] is already a root
 * ("/", "C:\", "\\server\share") or has no separator at all.
 */
fun parentPath(path: String): String? {
    if (path.isEmpty()) return null
    val normalized = normalizePath(path)
    if (normalized == "/" || isDriveRoot(normalized) || isUncShareRoot(normalized)) return null

    val separatorIndex = normalized.indexOfLast { it.isSeparator() }
    if (separatorIndex < 0) return null

    val prefix = normalized.substring(0, separatorIndex)
    return when {
        prefix.isEmpty() -> normalized[0].toString()                    // "/tmp" -> "/"
        isDriveRoot(prefix) -> prefix + normalized[separatorIndex]      // "C:\Users" -> "C:\"
        else -> prefix
    }
}

/**
 * Collapses repeated separators and removes trailing ones, keeping roots intact
 * ("/", "C:\") and the leading "\\" of UNC paths. An empty path becomes ".".
 */
fun normalizePath(path: String): String {
    if (path.isEmpty()) return "."

    val uncPrefix = if (isUncPrefix(path)) "\\\\" else ""
    val body = collapseSeparators(path.substring(uncPrefix.length))
    var result = uncPrefix + body

    while (result.length > 1 && result.last().isSeparator() && !isDriveRoot(result) && result != uncPrefix) {
        result = result.dropLast(1)
    }
    return result
}

private fun collapseSeparators(path: String): String {
    val builder = StringBuilder(path.length)
    var previousSeparator = false
    for (ch in path) {
        if (ch.isSeparator()) {
            if (!previousSeparator) builder.append(ch)
            previousSeparator = true
        } else {
            builder.append(ch)
            previousSeparator = false
        }
    }
    return builder.toString()
}
