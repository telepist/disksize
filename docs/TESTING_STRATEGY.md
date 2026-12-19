# DiskSize - Testing Strategy

## Testing Philosophy
- **Test-Driven Development**: Write tests before implementation
- **High Coverage**: Target 80%+ code coverage
- **Fast Tests**: Unit tests should run in milliseconds
- **Reliable Tests**: No flaky tests, deterministic results
- **Clear Intent**: Tests serve as documentation

## Testing Pyramid

```
                 ┌─────────┐
                 │   E2E   │  5% - Full application tests
                 │  Tests  │
                ┌┴─────────┴┐
                │Integration│  15% - Component integration
                │   Tests   │
              ┌─┴───────────┴─┐
              │  Unit Tests   │  80% - Individual units
              │               │
              └───────────────┘
```

## Test Framework Setup

### Dependencies (build.gradle.kts)
```kotlin
sourceSets {
    val commonTest by getting {
        dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
```

The project uses `kotlin.test` (multiplatform test framework with built-in assertions) and `kotlinx-coroutines-test` 1.9.0 for async testing. No JUnit 5, MockK, or Truth dependencies are used.

### Test Structure
```
src/
└── commonTest/
    └── kotlin/
        └── disksize/
            ├── cli/
            │   └── CommandLineTest.kt
            ├── data/
            │   ├── FileSystemRepositoryErrorClassificationTest.kt
            │   └── fake/
            │       ├── FakeFileSystemRepository.kt
            │       └── FakeFileSystemRepositoryTest.kt
            ├── domain/
            │   ├── FileTreeStoreTest.kt
            │   ├── model/
            │   │   ├── FileNodeTest.kt
            │   │   ├── FileNodeTestHelper.kt
            │   │   └── ScanResultTest.kt
            │   └── usecase/
            │       ├── DeleteFileUseCaseTest.kt
            │       └── ScanDirectoryUseCaseTest.kt
            ├── presentation/
            │   ├── CrossPlatformPathTest.kt
            │   ├── DeriveExplorerStateTest.kt
            │   ├── ExplorerStateTest.kt
            │   ├── ExplorerStateTestHelpers.kt
            │   └── ExplorerViewModelTest.kt
            ├── ui/
            │   ├── FrameFormattingTest.kt
            │   └── FrameTextTest.kt
            └── util/
                ├── PathUtilsTest.kt
                └── SizeFormatterTest.kt

src/posixTest/kotlin/disksize/data/PosixFileSystemRepositoryTest.kt      # real filesystem, macOS/Linux
src/linuxX64Test/kotlin/disksize/data/PseudoFilesystemTest.kt            # Linux only
src/mingwX64Test/kotlin/disksize/data/WindowsFileSystemRepositoryTest.kt # real filesystem, Windows
```

## Unit Testing

### Domain Model Tests
Test pure data classes and business logic:

```kotlin
class FileNodeTest {
    @Test
    fun `should calculate total size including children`() {
        val child1 = FileNode(path = "/test/file1.txt", size = 100, isDirectory = false)
        val child2 = FileNode(path = "/test/file2.txt", size = 200, isDirectory = false)
        val parent = FileNode(
            path = "/test",
            size = 0,
            isDirectory = true,
            children = listOf(child1, child2)
        )

        assertEquals(300, parent.totalSize())
    }

    @Test
    fun `should handle empty directory`() {
        val emptyDir = FileNode(
            path = "/empty",
            size = 0,
            isDirectory = true,
            children = emptyList()
        )

        assertEquals(0, emptyDir.totalSize())
        assertTrue(emptyDir.isEmpty())
    }
}
```

### Use Case Tests
Test business logic with fake dependencies:

```kotlin
class ScanDirectoryUseCaseTest {
    private lateinit var repository: FakeFileSystemRepository
    private lateinit var useCase: ScanDirectoryUseCase

    @BeforeTest
    fun setup() {
        repository = FakeFileSystemRepository()
        useCase = ScanDirectoryUseCase(repository)
    }

    @Test
    fun `should scan directory and return result`() = runTest {
        val testNode = createFileNode("/test", "test", isDirectory = true,
            children = listOf(
                createFileNode("/test/file1.txt", "file1.txt", size = 1024),
                createFileNode("/test/file2.txt", "file2.txt", size = 2048)
            ))
        repository.addFile(testNode)

        val updates = useCase.scan("/test").toList()

        val completed = updates.filterIsInstance<ScanStatus.Completed>().single()
        assertEquals("/test", completed.result.rootPath)
        assertEquals(2, completed.result.fileCount)
    }
}
```

### ViewModel Tests
Test presentation logic with `UnconfinedTestDispatcher` for synchronous execution:

```kotlin
class ExplorerViewModelTest {
    private lateinit var repository: FakeFileSystemRepository
    private lateinit var store: FileTreeStore
    private lateinit var viewModel: ExplorerViewModel
    private lateinit var vmScope: CoroutineScope

    @BeforeTest
    fun setup() {
        repository = FakeFileSystemRepository()
        store = FileTreeStore()
        val dispatcher = UnconfinedTestDispatcher()
        val scanUseCase = ScanDirectoryUseCase(repository, dispatcher)
        val deleteUseCase = DeleteFileUseCase(repository)
        vmScope = CoroutineScope(dispatcher)
        viewModel = ExplorerViewModel(scanUseCase, deleteUseCase, store, vmScope)
    }

    @AfterTest
    fun teardown() {
        vmScope.cancel()
    }

    @Test
    fun `confirmDelete removes item from tree`() {
        // setup tree, scan, select item...
        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertFalse(viewModel.state.value.browserItems.any { it.node.name == "target.txt" })
    }
}
```

## Integration Testing

### Repository Tests with a Fake File System
`FakeFileSystemRepository` (`src/commonTest/kotlin/disksize/data/fake/`) extends the real
`FileSystemRepository` base class and keeps files in memory, so the shared scan, aggregation and
delete logic runs unchanged. It also records which delete primitive was used
(`recursiveDeletes`, `symlinkDeletes`), which lets tests assert that links are never recursed into.

```kotlin
@Test
fun `deleting a directory symlink or junction removes only the link and never the target contents`() = runTest {
    val repository = FakeFileSystemRepository()
    repository.addFile(createFileNode("/scan/link", "link", 0, isDirectory = true, isSymlink = true, emptyList(), 0L))

    val result = DeleteFileUseCase(repository).delete("/scan/link")

    assertTrue(result is DeletionResult.Success)
    assertEquals(listOf("/scan/link"), repository.symlinkDeletes)
    assertTrue(repository.recursiveDeletes.isEmpty())
}
```

## UI Component Testing

Rendering is split into pure functions that turn an `ExplorerState` into `FrameLine`s
(`ScreenBuilder`, `DirectorySection`, `StatusSection`, …), so most UI behaviour is tested without
Mosaic — see `FrameFormattingTest` and `FrameTextTest`. Presentation logic lives in
`ExplorerViewModel` and is tested directly with `UnconfinedTestDispatcher` (`ExplorerViewModelTest`).

## Platform-Specific Tests

Behaviour that depends on the real operating system is tested against temporary directories:

| Source set     | File                                  | Covers                                                  |
|----------------|---------------------------------------|---------------------------------------------------------|
| `posixTest`    | `PosixFileSystemRepositoryTest.kt`    | Unreadable subdirectories become warnings; symlinked scan root is followed, nested links are not |
| `linuxX64Test` | `PseudoFilesystemTest.kt`             | `/proc` and `/sys` are detected as pseudo-filesystems    |
| `mingwX64Test` | `WindowsFileSystemRepositoryTest.kt`  | Junction deletes never touch the target; read-only files can be deleted |

POSIX permission tests skip themselves when run as root, because root bypasses permission checks.
Windows tests create junctions with `mklink /J`, which does not require administrator rights.

## Test Coverage

Kover does not support Kotlin/Native, so there is no automated coverage report. Keep coverage
high by following TDD: every bug fix starts with a failing test, and every feature ships with tests.

## Continuous Integration

`.github/workflows/ci.yml` runs on every push and pull request:

| Runner           | Gradle tasks                                                         |
|------------------|----------------------------------------------------------------------|
| `ubuntu-latest`  | `linuxX64Test`, `linkDebugExecutableLinuxArm64` (compile check)     |
| `macos-latest`   | `macosArm64Test`, `linkDebugExecutableMacosX64` (compile check)      |
| `windows-latest` | `mingwX64Test`                                                       |

`.github/workflows/release.yml` runs on `v*` tags and builds the release binaries (see the README).

## Test Naming Convention

Use descriptive test names that explain behavior:
```kotlin
// Good
@Test
fun `should return error when directory does not exist`()

@Test
fun `should calculate size as sum of all child file sizes`()

// Bad
@Test
fun testScan()

@Test
fun test1()
```

## Assertions - kotlin.test

Use `kotlin.test` built-in assertions:
```kotlin
// kotlin.test assertions
assertEquals(expected, actual)
assertTrue(condition)
assertFalse(condition)
assertNull(value)
assertFailsWith<SomeException> { riskyOperation() }
```

## Test Execution

### Running Tests
```bash
# Run tests for current platform
make test

# Run tests for specific platform via Gradle
./gradlew macosArm64Test
./gradlew linuxX64Test
./gradlew mingwX64Test

# Run tests with output
./gradlew macosArm64Test --info
```

## Test Quality Checklist
- [ ] Tests are independent (no shared mutable state)
- [ ] Tests are deterministic (no random values, no current time)
- [ ] Tests are fast (<100ms for unit tests)
- [ ] Tests have clear Given-When-Then structure
- [ ] Tests test one thing at a time
- [ ] Tests use descriptive names
- [ ] Edge cases are covered (null, empty, large values)
- [ ] Error cases are tested
- [ ] Fake interactions are verified where behaviour depends on them
- [ ] Test data is isolated and disposable
