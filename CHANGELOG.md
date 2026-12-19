# Changelog

All notable changes to this project are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-19

First stable release.

### Features
- Interactive TUI disk space analyzer for macOS (Apple Silicon & Intel), Linux (x64 & ARM64) and Windows (x64), shipped as a single native binary.
- Streaming scan: results appear and update while the scan runs, with elapsed time and throughput.
- Tree view with expandable/collapsible directories, tree connectors, percentage bars with eighth-block precision, and size-coded colors.
- Keyboard navigation with arrow keys and vim-style `hjkl`, Page Up/Down, Home/End and Backspace.
- Sort by size, name or date (`s`).
- Refresh only the selected entry (`r`) or rescan everything (`R`).
- Delete files and directories with a confirmation dialog (`Delete`).
- `--help` and `--version` command-line options.

### Fixed
- Deleting a Windows junction or directory symlink no longer deletes the contents of its target; only the link is removed. The same applies to junctions inside a directory being deleted (e.g. pnpm `node_modules`).
- On macOS and Linux, an unreadable subdirectory no longer aborts the whole scan; it is skipped and counted as a warning, matching Windows.
- Scanning a directory given as a symlink (e.g. `disksize /tmp` on macOS) now works.
- On Windows, Backspace now goes up to the parent directory, and a path with a trailing `\` (from tab-completion) is accepted.
- Deleting folders that contain read-only files (such as git repositories) now works on Windows.
- If a delete fails partway, the affected folder is rescanned so the sizes shown match what is left on disk.
- An item deleted while its folder was being refreshed no longer reappears when the refresh finishes.
- On Linux, kernel pseudo-filesystems such as `/proc` and `/sys` are no longer scanned, so `disksize /` reports real totals.

[1.0.0]: https://github.com/telepist/disksize/releases/tag/v1.0.0
