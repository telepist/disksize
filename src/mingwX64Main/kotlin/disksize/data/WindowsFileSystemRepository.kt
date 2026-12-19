package disksize.data

import disksize.domain.model.ErrorType
import disksize.domain.model.FileNode
import disksize.domain.model.ScanError
import disksize.domain.model.ScanProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.cinterop.*
import platform.windows.*
import kotlin.Exception

@OptIn(ExperimentalForeignApi::class)
class WindowsFileSystemRepository : FileSystemRepository() {

    override fun classifyError(error: Throwable): ErrorType {
        val code = GetLastError().toInt()
        return when (code) {
            ERROR_ACCESS_DENIED -> ErrorType.PERMISSION_DENIED
            ERROR_FILE_NOT_FOUND, ERROR_PATH_NOT_FOUND -> ErrorType.NOT_FOUND
            else -> super.classifyError(error)
        }
    }

    override suspend fun listDirectoryChildren(
        path: String,
        errors: MutableList<ScanError>
    ): List<FileNode> {
        val children = mutableListOf<FileNode>()
        val searchPath = WindowsPathUtils.toSearchPath(path)

        memScoped {
            val findData = alloc<WIN32_FIND_DATAW>()
            val handle = FindFirstFileW(searchPath, findData.ptr)

            if (handle == INVALID_HANDLE_VALUE) {
                throw Exception("Cannot open directory: $path")
            }

            try {
                do {
                    val name = findData.cFileName.toKString()
                    if (name == "." || name == "..") continue

                    val childPath = WindowsPathUtils.joinPath(path, name)
                    try {
                        val childNode = createFileNode(childPath)
                        children.add(childNode)
                    } catch (e: Exception) {
                        errors += ScanError(
                            path = childPath,
                            message = e.message ?: "Unable to access $childPath",
                            type = classifyError(e)
                        )
                    }
                } while (FindNextFileW(handle, findData.ptr) != 0)
            } finally {
                FindClose(handle)
            }
        }

        return children
    }

    override suspend fun scanDirectoryRecursive(
        path: String,
        errors: MutableList<ScanError>,
        tracker: AdaptiveProgressTracker,
        isRoot: Boolean,
        onSubdirScanned: (suspend (FileNode) -> Unit)?,
        scannedPaths: MutableSet<String>?
    ): FileNode {
        val baseNode = createFileNode(path)

        if (!baseNode.isDirectory) {
            tracker.onFileProcessed(baseNode.path, baseNode.size)
            return baseNode.copy(children = emptyList())
        }

        tracker.startDirectory(baseNode.path, isRoot)

        // --- Phase 1: list all immediate children ---
        val children = mutableListOf<FileNode>()
        val dirIndices = mutableListOf<Int>()
        var filesInDir = 0
        var directoriesInDir = 0

        val searchPath = WindowsPathUtils.toSearchPath(path)

        memScoped {
            val findData = alloc<WIN32_FIND_DATAW>()
            val handle = FindFirstFileW(searchPath, findData.ptr)

            if (handle == INVALID_HANDLE_VALUE) {
                tracker.onDirectoryProcessed(baseNode.path, isRoot, filesInDir = 0, directoriesInDir = 0)
                val exception = Exception("Cannot open directory: $path")
                errors += ScanError(
                    path = path,
                    message = exception.message ?: "Cannot open directory: $path",
                    type = classifyError(exception)
                )
                return baseNode.copy(children = emptyList())
            }

            try {
                do {
                    val name = findData.cFileName.toKString()
                    if (name == "." || name == "..") continue

                    val childPath = WindowsPathUtils.joinPath(path, name)

                    try {
                        val childNode = createFileNode(childPath)

                        if (childNode.isDirectory && !childNode.isSymlink) {
                            dirIndices += children.size
                            children.add(childNode.copy(
                                children = emptyList(),
                                cachedTotalSize = childNode.size,
                                cachedFileCount = 0,
                                cachedDirectoryCount = 0
                            ))
                            directoriesInDir++
                        } else {
                            tracker.onFileProcessed(childNode.path, childNode.size)
                            children.add(childNode)
                            filesInDir++
                        }
                    } catch (e: Exception) {
                        errors += ScanError(
                            path = childPath,
                            message = e.message ?: "Unable to access $childPath",
                            type = classifyError(e)
                        )
                    }
                } while (FindNextFileW(handle, findData.ptr) != 0)
            } finally {
                FindClose(handle)
            }
        }

        // Emit initial aggregate with all children visible (dirs as placeholders)
        onSubdirScanned?.invoke(calculateAggregates(baseNode, children))

        // --- Phase 2: scan each child directory ---
        for (dirIndex in dirIndices) {
            val placeholder = children[dirIndex]

            val wrappedCallback: (suspend (FileNode) -> Unit)? =
                if (onSubdirScanned != null) {
                    { innerPartialNode ->
                        children[dirIndex] = innerPartialNode
                        onSubdirScanned(calculateAggregates(baseNode, children))
                    }
                } else null

            val scannedChild = scanDirectoryRecursive(
                placeholder.path, errors, tracker, isRoot = false, wrappedCallback, scannedPaths
            )
            children[dirIndex] = scannedChild
            scannedPaths?.add(placeholder.path)
            onSubdirScanned?.invoke(calculateAggregates(baseNode, children))
        }

        tracker.onDirectoryProcessed(baseNode.path, isRoot, filesInDir, directoriesInDir)

        return calculateAggregates(baseNode, children)
    }

    override suspend fun exists(path: String): Boolean = memScoped {
        val attrs = GetFileAttributesW(path)
        attrs != INVALID_FILE_ATTRIBUTES
    }

    override suspend fun isAccessible(path: String): Boolean {
        // On Windows, if we can get attributes, the file is accessible
        return exists(path)
    }

    override fun deleteFile(path: String) {
        if (!retryIfReadOnly(path) { DeleteFileW(path) != 0 }) {
            throw Exception("Failed to delete file: $path")
        }
    }

    /**
     * Runs [action]; if it fails because [path] is read-only (e.g. files under .git\objects),
     * clears the read-only attribute and tries once more. The user has already confirmed
     * the delete, so this matches what Explorer does after its own confirmation.
     */
    private inline fun retryIfReadOnly(path: String, action: () -> Boolean): Boolean {
        if (action()) return true
        val attrs = GetFileAttributesW(path)
        val readOnly = FILE_ATTRIBUTE_READONLY.toUInt()
        if (attrs == INVALID_FILE_ATTRIBUTES || (attrs and readOnly) == 0u) return false
        if (SetFileAttributesW(path, attrs and readOnly.inv()) == 0) return false
        return action()
    }

    override fun deleteSymlink(path: String) {
        val attrs = GetFileAttributesW(path)
        if (attrs == INVALID_FILE_ATTRIBUTES) {
            throw Exception("Cannot get file info: $path")
        }
        // A directory junction/symlink is removed with RemoveDirectoryW, which deletes
        // only the reparse point; DeleteFileW handles file symlinks.
        val isDirectoryLink = (attrs and FILE_ATTRIBUTE_DIRECTORY.toUInt()) != 0u
        val ok = retryIfReadOnly(path) {
            (if (isDirectoryLink) RemoveDirectoryW(path) else DeleteFileW(path)) != 0
        }
        if (!ok) {
            throw Exception("Failed to delete link: $path")
        }
    }

    override fun deleteDirectoryRecursive(path: String): Int {
        var deletedCount = 0

        val searchPath = WindowsPathUtils.toSearchPath(path)

        memScoped {
            val findData = alloc<WIN32_FIND_DATAW>()
            val handle = FindFirstFileW(searchPath, findData.ptr)

            if (handle == INVALID_HANDLE_VALUE) {
                throw Exception("Cannot open directory for deletion: $path")
            }

            try {
                // Delete all children first
                do {
                    val name = findData.cFileName.toKString()
                    if (name == "." || name == "..") continue

                    val childPath = WindowsPathUtils.joinPath(path, name)

                    try {
                        val childNode = createFileNode(childPath)
                        when {
                            // Remove links themselves; never descend into a junction's target
                            childNode.isSymlink -> deleteSymlink(childPath)
                            childNode.isDirectory -> {
                                deletedCount += deleteDirectoryRecursive(childPath)
                                continue
                            }
                            else -> deleteFile(childPath)
                        }
                        deletedCount++
                    } catch (e: Exception) {
                        // Include partial deletion count in error message
                        throw Exception("Failed to delete child: $childPath - ${e.message} ($deletedCount items deleted before failure)")
                    }
                } while (FindNextFileW(handle, findData.ptr) != 0)
            } finally {
                FindClose(handle)
            }
        }

        // Finally, delete the directory itself
        if (!retryIfReadOnly(path) { RemoveDirectoryW(path) != 0 }) {
            throw Exception("Failed to delete directory: $path")
        }

        return deletedCount + 1  // +1 for the directory itself
    }

    override fun createFileNode(path: String): FileNode = platformCreateFileNode(path)
}
