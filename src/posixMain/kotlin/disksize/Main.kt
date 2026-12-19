package disksize

import com.jakewharton.mosaic.runMosaic
import disksize.cli.resolveScanPath
import disksize.data.PosixFileSystemRepository
import disksize.domain.FileTreeStore
import disksize.domain.usecase.DeleteFileUseCase
import disksize.domain.usecase.ScanDirectoryUseCase
import disksize.presentation.ExplorerViewModel
import disksize.ui.DiskSizeApp
import disksize.ui.ExitException
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess
import platform.posix.PATH_MAX
import platform.posix.getcwd

/**
 * Shared entry point for POSIX native targets (macOS, Linux).
 */
@OptIn(ExperimentalForeignApi::class)
fun main(args: Array<String>) {
    val targetPath = resolveScanPath(args) { code -> exitProcess(code) } ?: getCurrentDirectory()

    runBlocking {
        val repository = PosixFileSystemRepository()
        val scanUseCase = ScanDirectoryUseCase(repository)
        val deleteUseCase = DeleteFileUseCase(repository)
        val store = FileTreeStore()
        val viewModel = ExplorerViewModel(scanUseCase, deleteUseCase, store, CoroutineScope(Dispatchers.Default))

        try {
            runMosaic {
                DiskSizeApp(
                    initialPath = targetPath,
                    viewModel = viewModel
                )
            }
        } catch (_: ExitException) {
            // HACK: Graceful exit — lets Mosaic clean up terminal state properly
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun getCurrentDirectory(): String = memScoped {
    val bufferSize = PATH_MAX + 1
    val buffer = allocArray<ByteVar>(bufferSize)
    val result = getcwd(buffer, bufferSize.toULong())
    result?.toKString() ?: "."
}
