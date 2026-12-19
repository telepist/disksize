# DiskSize

A cross-platform Terminal User Interface (TUI) disk space analyzer inspired by TreeSize, built with Kotlin Multiplatform and Mosaic.

[![CI](https://github.com/telepist/disksize/actions/workflows/ci.yml/badge.svg)](https://github.com/telepist/disksize/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/telepist/disksize)](https://github.com/telepist/disksize/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## Overview

DiskSize helps you quickly identify which directories and files are consuming the most disk space. It provides a fast, intuitive terminal interface for navigating your filesystem and understanding space usage patterns.

**Features:**
- Fast directory scanning with live, streaming results
- Tree view with expandable/collapsible directory nodes
- Visual size representation with percentage bars and color-coded sizes
- Keyboard-driven interface with vim-style shortcuts, Page Up/Down and Home/End
- Multiple sort modes (size, name, date)
- Refresh only the selected entry (`r`) or rescan everything (`R`)
- Delete files and directories with confirmation (links are removed, never followed)
- Unreadable directories are skipped and counted as warnings instead of stopping the scan
- Single native binary with no runtime dependencies — macOS, Linux and Windows

## Quick Start

### Installation

**Prebuilt binaries:** download the archive for your platform from the
[latest release](https://github.com/telepist/disksize/releases/latest):

| Platform              | Download                         |
|-----------------------|----------------------------------|
| macOS (Apple Silicon) | `disksize-macos-arm64.tar.gz`    |
| macOS (Intel)         | `disksize-macos-x64.tar.gz`      |
| Linux (x64)           | `disksize-linux-x64.tar.gz`      |
| Linux (ARM64)         | `disksize-linux-arm64.tar.gz`    |
| Windows (x64)         | `disksize-windows-x64.zip`       |

```bash
# Example: Linux x64
curl -LO https://github.com/telepist/disksize/releases/latest/download/disksize-linux-x64.tar.gz
tar -xzf disksize-linux-x64.tar.gz
sudo mv disksize /usr/local/bin/
```

Each release also contains `SHA256SUMS.txt` for verifying downloads. See the
[User Manual](docs/USER_MANUAL.md#installation) for platform notes.

**From source:**
```bash
git clone https://github.com/telepist/disksize.git
cd disksize
make install        # builds the release binary and copies it to INSTALL_DIR
```

`INSTALL_DIR` defaults to `/usr/local/bin`. To change it (required on Windows), create `Makefile.local`:
```make
INSTALL_DIR = /your/preferred/path
```

### Basic Usage

```bash
disksize                  # analyze the current directory
disksize ~/Documents      # analyze a specific directory
disksize --help           # show usage and key bindings
disksize --version        # print the version
```

### Example Output
```
 disksize ─── ~/Documents
 15.2 GB · 1,234 files · 156 dirs                              Sort: Size ↓
──────────────────────────────────────────────────────────────────────────────
 ▸ ▾ Projects/                8.5 GB  55.9%  ████████▌░░░░░░░░░░░░░░░
   ├── ▸ my-app/              3.2 GB  37.6%  █████▏░░░░░░░░░░░░░░░░░░
   ├── ▸ website/             2.1 GB  24.7%  ███▎░░░░░░░░░░░░░░░░░░░░
   └── ▸ scripts/           890.5 MB  10.5%  █▍░░░░░░░░░░░░░░░░░░░░░░
   ▸ Photos/                  4.2 GB  27.6%  ████▍░░░░░░░░░░░░░░░░░░░
   ▸ Documents/               1.8 GB  11.8%  █▉░░░░░░░░░░░░░░░░░░░░░░
   ▸ Downloads/             650.0 MB   4.3%  ▋░░░░░░░░░░░░░░░░░░░░░░░
     Music/                  70.0 MB
     README.md               12.0 KB
──────────────────────────────────────────────────────────────────────────────
 ✓ 2.3s · 5 warnings  ↑↓ Navigate  Enter Expand  s Sort  r Refresh/R All  Del Delete  q Quit
```

- `▸` marks the selected entry (highlighted with a teal background)
- `▾` expanded directory, `▸` collapsed directory (press Enter to toggle)
- `├──` / `└──` tree connectors show hierarchy under expanded directories
- Eighth-block bars (▏▎▍▌▋▊▉█) show relative size with sub-character precision

### Keys

| Key                | Action                                         |
|--------------------|------------------------------------------------|
| `↑`/`↓` or `k`/`j` | Move selection                                 |
| `PgUp`/`PgDn`, `Home`/`End` | Move by page / jump to first or last  |
| `Enter`            | Expand / collapse the selected directory       |
| `→` or `l`         | Expand, or enter an already expanded directory |
| `←` or `h`         | Collapse, or go to the parent                  |
| `Backspace`        | Go up one level                                |
| `s`                | Cycle sort (Size ↓ → Name ↑ → Date ↓)          |
| `r` / `R`          | Refresh selected entry / rescan everything     |
| `Delete`           | Delete selected entry (asks for confirmation)  |
| `q`                | Quit                                           |

## Roadmap

- File type detection and icons
- Search and filter
- More command-line options (`--hidden`, `--max-depth`, …)
- Export results (CSV, JSON)
- Ignore patterns (`.gitignore` support)
- Configuration file
- Parallel scanning
- In-app help screen
- Package manager distribution (Homebrew, Scoop, …)

See [CHANGELOG.md](CHANGELOG.md) for what's in each release.

## Documentation

- **[User Manual](docs/USER_MANUAL.md)** - End-user documentation
- **[Architecture](docs/ARCHITECTURE.md)** - Technical design and structure
- **[UX Design](docs/UX_DESIGN.md)** - User interface and interaction design
- **[Testing Strategy](docs/TESTING_STRATEGY.md)** - Testing approach and guidelines
- **[Performance Testing](docs/PERFORMANCE_TESTING.md)** - Benchmarking the scanner
- **[Project Plan](docs/PROJECT_PLAN.md)** - Vision, roadmap, and development approach

## Development

### Prerequisites
- A JDK to run Gradle (17 or newer recommended)
- Gradle 8.10+ (wrapper included)
- Kotlin 2.2.20 (pulled in by Gradle)

### Project Structure
```
disksize/
├── docs/                    # Project documentation
├── src/
│   ├── commonMain/         # Platform-independent code
│   │   └── kotlin/disksize/
│   │       ├── cli/         # Command-line parsing (--help, --version)
│   │       ├── data/        # FileSystemRepository base class (shared scan/delete logic)
│   │       ├── domain/      # Business logic, models & use cases
│   │       ├── presentation/# ExplorerViewModel & UI state
│   │       ├── ui/          # TUI composable components
│   │       └── util/        # Formatting utilities
│   ├── commonTest/         # Common tests
│   ├── posixMain/          # Shared macOS/Linux code (entry point, POSIX repo)
│   ├── posixTest/          # Tests against the real POSIX filesystem
│   ├── macosArm64Main/     # macOS ARM64 platform glue
│   ├── macosX64Main/       # macOS x64 platform glue
│   ├── linuxX64Main/       # Linux x64 platform glue
│   ├── linuxX64Test/       # Linux-only tests (pseudo-filesystems)
│   ├── linuxArm64Main/     # Linux ARM64 platform glue
│   ├── mingwX64Main/       # Windows-specific code (entry point, Win API repo)
│   └── mingwX64Test/       # Tests against the real Windows filesystem
├── build.gradle.kts        # Build configuration
└── README.md               # This file
```

### Building

```bash
make build           # debug build for the current platform
make build-release   # optimized release build
make build-all       # debug builds for all five targets
```

The version number lives in `gradle.properties` (`version=`); it is compiled into the binary and shown by `disksize --version`.

### Running

**Important:** Mosaic TUI apps require a real terminal (TTY) and cannot be run through Gradle.

```bash
make run             # build and run the debug binary
make run-release     # build and run the release binary

# Or run a built binary directly
./build/bin/<platform>/debugExecutable/disksize.kexe  # macOS/Linux
./build/bin/mingwX64/debugExecutable/disksize.exe     # Windows
```

### Testing

We follow Test-Driven Development (TDD):

```bash
make test            # run all tests for the current platform
```

CI runs the test suite on Linux, macOS and Windows for every push and pull request.

**Testing stack:**
- `kotlin.test` for test framework and assertions
- `kotlinx-coroutines-test` for async testing

See [docs/TESTING_STRATEGY.md](docs/TESTING_STRATEGY.md) for details.

### Performance Testing

`perf-test.sh` benchmarks scanning on **macOS (Apple Silicon)**:

```bash
./perf-test.sh -s small -r 3                                   # quick benchmark
./perf-test.sh -s medium -r 5 -o perf-results/baseline.txt     # create baseline
./perf-test.sh -s medium -r 5 -b perf-results/baseline.txt     # compare
```

See [docs/PERFORMANCE_TESTING.md](docs/PERFORMANCE_TESTING.md) for the detailed guide.

### Releasing

1. Update `version` in `gradle.properties` and add a section to `CHANGELOG.md`.
2. Commit, then tag and push: `git tag v1.2.3 && git push origin v1.2.3`.
3. The release workflow builds all five binaries, checks that the tag matches `disksize --version`, and publishes a GitHub release with the archives and `SHA256SUMS.txt`.

## Technology Stack

- **Kotlin Multiplatform** 2.2.20 - Cross-platform development (Kotlin/Native)
- **JetBrains Compose** 1.8.0 - Compose runtime and compiler
- **Mosaic** 0.18.0 - Terminal UI library by Jake Wharton
- **Kotlinx Coroutines** 1.9.0 - Async/concurrency

## Supported Platforms

- macOS (Apple Silicon & Intel)
- Linux (x64 & ARM64)
- Windows (x64)

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Write tests for your changes
4. Ensure all tests pass (`make test`)
5. Commit your changes (`git commit -m 'Add amazing feature'`)
6. Push to the branch (`git push origin feature/amazing-feature`)
7. Open a Pull Request

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgments

- [Mosaic](https://github.com/JakeWharton/mosaic) by Jake Wharton - Terminal UI framework
- Inspired by [TreeSize](https://www.jam-software.com/treesize) and [WinDirStat](https://windirstat.net/)

## Contact

- Report issues: [GitHub Issues](https://github.com/telepist/disksize/issues)
