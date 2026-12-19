package disksize.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.linux.statfs

// Magic numbers from linux/magic.h. tmpfs is deliberately absent: /dev/shm and /run
// hold real data that uses memory or swap.
private val PSEUDO_FILESYSTEM_TYPES = setOf(
    0x9fa0L,       // proc
    0x62656572L,   // sysfs
    0x1cd1L,       // devpts
    0x27e0ebL,     // cgroup
    0x63677270L,   // cgroup2
    0x64626720L,   // debugfs
    0x74726163L,   // tracefs
    0x73636673L,   // securityfs
    0x6165676cL,   // pstore
    0xcafe4a11L,   // bpf
    0x62656570L,   // configfs
    0x65735543L,   // fusectl
    0xde5e81eL,    // efivarfs
    0x42494e4dL,   // binfmt_misc
    0x19800202L,   // mqueue
)

@OptIn(ExperimentalForeignApi::class)
internal actual fun isPseudoFilesystem(path: String): Boolean = memScoped {
    val buf = alloc<statfs>()
    if (statfs(path, buf.ptr) != 0) return@memScoped false
    buf.f_type.toLong() in PSEUDO_FILESYSTEM_TYPES
}
