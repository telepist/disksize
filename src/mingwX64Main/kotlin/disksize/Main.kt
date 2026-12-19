package disksize

import com.jakewharton.mosaic.runMosaic
import disksize.cli.resolveScanPath
import disksize.data.WindowsFileSystemRepository
import disksize.domain.FileTreeStore
import disksize.domain.usecase.DeleteFileUseCase
import disksize.domain.usecase.ScanDirectoryUseCase
import disksize.presentation.ExplorerViewModel
import disksize.ui.DiskSizeApp
import disksize.ui.ExitException
import kotlinx.cinterop.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess
import platform.windows.GetCurrentDirectoryW
import platform.windows.MAX_PATH

/**
 * Entry point for Windows native target.
 */
@OptIn(ExperimentalForeignApi::class)
fun main(args: Array<String>) {
    val targetPath = resolveScanPath(args) { code -> exitProcess(code) } ?: getCurrentDirectory()

    runBlocking {
        val repository = WindowsFileSystemRepository()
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
    val bufferSize = MAX_PATH.toInt()
    val buffer: CPointer<UShortVar> = allocArray(bufferSize)
    val length = GetCurrentDirectoryW(bufferSize.toUInt(), buffer)
    if (length == 0u) {
        "."
    } else {
        buffer.toKString()
    }
}
