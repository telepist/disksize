package disksize.data

// macOS has no procfs/sysfs; /dev (devfs) only holds device nodes with no meaningful size.
internal actual fun isPseudoFilesystem(path: String): Boolean = false
