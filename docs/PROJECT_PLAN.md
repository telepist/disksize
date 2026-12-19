# DiskSize - Project Plan

## Vision
Build a TreeSize-inspired Terminal User Interface (TUI) application for scanning and analyzing disk space usage. The application will be cross-platform (macOS, Linux, Windows) and provide an intuitive, interactive way to visualize and explore disk usage.

## Goals
- **Primary**: Create a fast, accurate disk space analyzer with an intuitive TUI
- **Quality**: Clean code, Test-Driven Development (TDD), comprehensive test coverage
- **Platform**: True multiplatform support using Kotlin/Native
- **User Experience**: Responsive, keyboard-driven interface inspired by TreeSize

## Development Approach
- **Methodology**: Agile, iterative development
- **Release Strategy**: MVP-based incremental releases
- **Quality Assurance**: TDD with comprehensive unit and integration tests
- **Documentation**: Living documentation maintained alongside code

## What's Done

- Recursive directory scanning with streaming progress and elapsed time
- Tree view with expandable/collapsible directory nodes and tree-line prefixes
- Interactive keyboard navigation (arrow keys, vim-style hjkl)
- Page Up/Down and Home/End navigation
- Sort by size, name, or date with sort key hints
- Color-coded sizes with percentage bars
- Teal background highlight for selected entry
- File and directory listing with symlink detection
- Selective refresh of the selected entry (`r`) and full rescan (`R`)
- Delete files/directories with confirmation dialog and progress spinner (links removed, never followed)
- Comprehensive error handling and classification (permission denied, IO errors, not found)
- Cross-platform: macOS (ARM64/x64), Linux (x64/ARM64), Windows (x64 via MinGW)
- Adaptive progress tracking with throughput display
- Cross-platform install/uninstall via Makefile with Makefile.local support
- Command-line `--help` and `--version`
- CI on Linux, macOS and Windows; tagged releases publish binaries for all five targets

## TODO

- File type detection and icons
- Multiple view modes (tree, list, details)
- Search and filter
- Export results (CSV, JSON)
- More command-line options (--hidden, --max-depth, --min-size, etc.)
- Ignore patterns (.gitignore support)
- Configuration file
- Parallel scanning
- In-app help system
- Package manager distribution (Homebrew, Scoop, etc.)

## Technical Stack
- **Language**: Kotlin 2.2.20
- **UI Framework**: JetBrains Compose 1.8.0 + Mosaic 0.18.0 (Compose for Terminal)
- **Build System**: Gradle with Kotlin Multiplatform + Make
- **Concurrency**: Kotlinx Coroutines 1.9.0
- **Testing**: kotlin.test + kotlinx-coroutines-test
- **Target Platforms**: macOS (ARM64/x64), Linux (x64/ARM64), Windows (x64)

## Project Structure
```
disksize/
├── docs/                    # Project documentation
│   ├── PROJECT_PLAN.md     # This file
│   ├── ARCHITECTURE.md     # Technical architecture
│   ├── UX_DESIGN.md        # User experience design
│   ├── USER_MANUAL.md      # End-user documentation
│   ├── TESTING_STRATEGY.md # Testing approach
│   └── PERFORMANCE_TESTING.md # Scanner benchmarking
├── src/
│   ├── commonMain/         # Platform-independent code
│   │   └── kotlin/
│   │       └── disksize/
│   │           ├── cli/         # Command-line parsing
│   │           ├── data/        # Repository base class
│   │           ├── domain/      # Business logic & models
│   │           ├── presentation/# UI state management
│   │           ├── ui/          # TUI composable components
│   │           └── util/        # Formatting utilities
│   ├── commonTest/         # Common tests
│   ├── posixMain/          # Shared macOS/Linux code
│   ├── posixTest/          # Real-filesystem tests for macOS/Linux
│   ├── macosArm64Main/     # macOS ARM64 platform glue
│   ├── macosX64Main/       # macOS x64 platform glue
│   ├── linuxX64Main/       # Linux x64 platform glue
│   ├── linuxArm64Main/     # Linux ARM64 platform glue
│   ├── mingwX64Main/       # Windows-specific code
│   └── mingwX64Test/       # Real-filesystem tests for Windows
└── README.md               # Project overview

```

## Current Status

Version 1.0.0: core scanning, navigation, refresh and delete are complete and released for all five platforms. Next focus: advanced features (search, filter, more CLI options).

## Success Metrics
- **Performance**: Scan 100GB in under 30 seconds
- **Test Coverage**: Maintain 80%+ coverage
- **Code Quality**: Zero critical static analysis issues
- **User Satisfaction**: Clear, intuitive interface requiring minimal learning

## Risks & Mitigations
| Risk | Impact | Mitigation |
|------|--------|-----------|
| Platform-specific file system quirks | High | Abstract file system access, extensive platform testing |
| Performance on large directories | High | Streaming results and progress indicators (done); parallel scanning (planned) |
| Permission denied errors | Medium | Graceful error handling, skip inaccessible directories |
| Different path separators across platforms | Medium | Use Kotlin's platform-agnostic path handling |
