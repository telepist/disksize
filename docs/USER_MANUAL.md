# DiskSize - User Manual

## Introduction
DiskSize is a cross-platform terminal user interface (TUI) application for analyzing disk space usage. It helps you quickly identify which directories and files are consuming the most space on your system.

## Installation

### Prerequisites
- macOS, Linux, or Windows
- Terminal emulator with ANSI color support

### Installing from Release
Prebuilt binaries for every platform are attached to each
[GitHub release](https://github.com/telepist/disksize/releases/latest), together with a
`SHA256SUMS.txt` checksum file.

| Platform              | Download                         |
|-----------------------|----------------------------------|
| macOS (Apple Silicon) | `disksize-macos-arm64.tar.gz`    |
| macOS (Intel)         | `disksize-macos-x64.tar.gz`      |
| Linux (x64)           | `disksize-linux-x64.tar.gz`      |
| Linux (ARM64)         | `disksize-linux-arm64.tar.gz`    |
| Windows (x64)         | `disksize-windows-x64.zip`       |

```bash
# macOS / Linux — pick the archive for your platform
curl -LO https://github.com/telepist/disksize/releases/latest/download/disksize-macos-arm64.tar.gz
tar -xzf disksize-macos-arm64.tar.gz
sudo mv disksize /usr/local/bin/
```

The macOS binary is not notarized. If you downloaded it with a browser and macOS refuses to
open it, remove the quarantine flag:
`xattr -d com.apple.quarantine /usr/local/bin/disksize`.

On Windows, extract `disksize.exe` from the zip into a folder on your `PATH`.

### Building from Source
```bash
git clone https://github.com/telepist/disksize.git
cd disksize
make build-release
# Binary will be in build/bin/<platform>/releaseExecutable/

# Or build and install in one step (see README for INSTALL_DIR)
make install
```

Building requires a JDK (17 or newer recommended) to run Gradle; the result is a self-contained native binary.

## Getting Started

### Basic Usage
Analyze the current directory:
```bash
disksize
```

Analyze a specific directory:
```bash
disksize /path/to/directory
```

Analyze home directory:
```bash
disksize ~
```

### Command-Line Usage
```
Usage: disksize [options] [path]

Arguments:
  [path]           Directory to analyze (default: current directory)

Options:
  -h, --help       Show help and exit
  -V, --version    Show version and exit
  --               Treat the next argument as a path, even if it starts with '-'
```

An unknown option prints an error and exits with status 2.

## User Interface

### Screen Layout
```
 disksize ─── /Users/me/Documents                                 ← Title + path
 15.2 GB · 1,234 files · 156 dirs                 Sort: Size ↓   ← Stats + sort
────────────────────────────────────────────────────────────────   ← Divider
 ▸ ▾ Projects/             8.5 GB  55.9%  ████████▌░░░░░░░░░░░   ← Selected + expanded
   ├── ▸ my-app/           3.2 GB  37.6%  █████▏░░░░░░░░░░░░░░
   ├── ▸ website/          2.1 GB  24.7%  ███▎░░░░░░░░░░░░░░░░
   └── ▸ scripts/        890.5 MB  10.5%  █▍░░░░░░░░░░░░░░░░░░
   ...
────────────────────────────────────────────────────────────────   ← Divider
 ✓ 2.3s · 5 warnings  ↑↓ Navigate  Enter Expand  s Sort  r Refresh/R All  Del Delete  q Quit
```

- `▸` marks the selected entry (teal background highlight)
- `▾` / `▸` indicate expanded / collapsed directories
- Tree connectors (`├──`, `└──`) in dim color show hierarchy under expanded directories
- Eighth-block bars (▏▎▍▌▋▊▉█) show relative size with sub-character precision
- The status bar shows the scan time and how many entries were skipped (warnings); `r Refresh/R All` is hidden while a scan is running

### Color Coding
DiskSize uses an RGB color palette to help you quickly identify large items:

- **Red** `(255, 100, 100)`: Very large items (≥1 GB) — Attention needed
- **Amber** `(255, 180, 50)`: Large items (≥100 MB)
- **Teal** `(0, 190, 190)`: Medium items (≥10 MB)
- **Gray** `(160, 160, 170)`: Small items (<10 MB)
- **Teal background**: Selected item highlight
- **Magenta bars**: Usage proportion; teal when selected

## Keyboard Controls

### Navigation
| Key                       | Action                                      |
|---------------------------|---------------------------------------------|
| `↑` or `k`                | Move selection up                           |
| `↓` or `j`                | Move selection down                         |
| `Page Up`                 | Move selection up by one page               |
| `Page Down`               | Move selection down by one page             |
| `Home`                    | Jump to the first entry                     |
| `End`                     | Jump to the last entry                      |
| `Enter`                   | Toggle expand/collapse for directories      |
| `→` or `l`                | Expand directory or enter if already expanded |
| `←` or `h`                | Collapse directory or go to parent          |
| `Backspace`               | Navigate to the parent directory            |
| `s`                       | Cycle sort order (Size ↓ → Name ↑ → Date ↓) |
| `r`                       | Refresh the selected file or folder in place |
| `R` (Shift+R)             | Refresh everything (full rescan from root)  |
| `Delete`                  | Delete the selected file or directory       |
| `q`                       | Quit the application                        |

### Planned Controls (Not Yet Implemented)
| Key         | Action                               |
|-------------|--------------------------------------|
| `/`         | Search for files/directories         |
| `f`         | Filter by file type                  |
| `v`         | Change view mode                     |
| `.`         | Toggle hidden files visibility       |
| `?` or `F1` | Show help screen                     |

## Understanding the Display

### Size Information
Sizes are displayed in human-readable format:
- **B**: Bytes (< 1 KB)
- **KB**: Kilobytes (< 1 MB)
- **MB**: Megabytes (< 1 GB)
- **GB**: Gigabytes (< 1 TB)
- **TB**: Terabytes

DiskSize uses binary units (1 KB = 1024 bytes) for accuracy.

### Percentage Bars
Each directory shows a usage bar indicating its size relative to sibling directories:
```
▾ Projects/        8.5 GB  55.9%  ████████▌░░░░░░░░░░░░░░░
▸ Photos/          4.2 GB  27.6%  ████▍░░░░░░░░░░░░░░░░░░░
▸ Documents/       1.8 GB  11.8%  █▉░░░░░░░░░░░░░░░░░░░░░░
```
Bars use eighth-block characters (▏▎▍▌▋▊▉█) for smooth sub-character precision. The filled portion is magenta with a dark background; the empty portion uses dim `░` characters. When a directory is selected, the bar turns bright teal.

### File Type Icons (Planned)
File type icons are not yet implemented. Currently, directories are shown with a `/` suffix and files are shown with their full name.

## Common Tasks

### Finding Large Directories
1. Launch DiskSize in the directory you want to analyze
2. Wait for the scan to complete
3. Directories are sorted by size by default (largest first)
4. Use `Enter` (or `→`/`l`) to expand large directories in place
5. Press `→`/`l` on an expanded directory to make it the new root of the view
6. Use `Backspace` to go back up

### Analyzing Specific Paths
```bash
# Analyze your home directory
disksize ~

# Analyze a project directory
disksize ~/Projects/my-app

# Analyze system directories (may require sudo)
sudo disksize /var/log
```

### Sorting Options
Press `s` to cycle through sort options:
- **Size ↓ (Descending)**: Largest items first (default)
- **Name ↑ (Ascending)**: Alphabetical order
- **Date ↓ (Descending)**: Recently modified first

### Filtering by Size
Size filtering via command-line flags is not yet implemented. Items are displayed in the selected sort order, with the largest items shown first by default.

## Tips and Tricks

### Quick Wins
1. **Start at /Users or C:\Users**: Home directories often accumulate large files
2. **Check Downloads**: Often contains forgotten large files
3. **Look for node_modules**: JavaScript projects can accumulate GBs
4. **Check caches**: ~/.cache, ~/Library/Caches often grow large

### Performance Tips
1. **Exclude network drives**: Scanning network drives can be slow
2. **Symlinks are never followed**: Links are listed but not descended into, so there are no loops
3. **Scan a subdirectory**: Point DiskSize at the folder you care about rather than the whole drive
4. **Let it complete**: Initial scan collects data, subsequent navigation is instant

### Working with Permission Errors
Some directories require elevated privileges:
```bash
# On macOS/Linux
sudo disksize /var
sudo disksize /Library

# DiskSize will skip inaccessible directories and continue scanning
```

## Troubleshooting

### "Permission denied" errors
**Problem**: Cannot access certain directories

**Solution**:
- Run with sudo/administrator privileges if needed
- DiskSize will automatically skip inaccessible directories

### Scan is very slow
**Problem**: Scanning takes a long time

**Possible causes**:
- Very large directory structure (millions of files)
- Network-mounted drives
- External drives (USB, Thunderbolt)

**Solutions**:
- Scan specific subdirectories instead of root
- Ensure you're scanning local drives

### Terminal displays garbled characters
**Problem**: UI doesn't render correctly

**Solution**:
- Ensure your terminal supports ANSI colors and UTF-8
- Try a different terminal emulator (iTerm2, Windows Terminal, etc.)
- Check terminal size (minimum 48 columns × 16 rows)

### Size calculations seem wrong
**Problem**: Sizes don't match other tools

**Note**:
- DiskSize shows actual file sizes (apparent size)
- Disk usage tools like `du` show allocated blocks
- Sparse files may show differently
- Hard links are counted multiple times

## FAQ

**Q: How accurate are the size calculations?**
A: DiskSize reports the actual file sizes (apparent size). This matches file managers but may differ from disk usage tools that report allocated blocks.

**Q: Can I delete files from within DiskSize?**
A: Yes! Press the `Delete` key on any selected file or directory. You'll be prompted to confirm before deletion (press `y` to confirm or `n`/`Escape` to cancel). Deleting a symlink or Windows junction removes only the link — never the files it points to. Read-only files (for example inside a `.git` folder) are deleted too. If a delete fails partway, DiskSize rescans that folder so the sizes shown match what is left.

**Q: Does it work on Windows?**
A: Yes, DiskSize is cross-platform and works on Windows, macOS, and Linux.

**Q: Can I scan network drives?**
A: Yes, but it may be slow depending on network speed.

**Q: Does it follow symbolic links?**
A: No. Symlinks (and Windows junctions) inside the scanned folder are shown in the listing but never followed, so their targets are not counted and scanning cannot loop. The folder you pass on the command line may itself be a link (e.g. `/tmp` on macOS); it is followed.

**Q: Why are /proc and /sys shown as empty on Linux?**
A: They are kernel pseudo-filesystems whose "files" don't use disk space (`/proc/kcore` alone claims about 128 TiB). DiskSize lists them but doesn't scan inside them. You can still scan one directly, e.g. `disksize /proc`.

**Q: Is my data sent anywhere?**
A: No. DiskSize runs entirely locally on your machine. No data is transmitted anywhere.

## Getting Help

- **Command-line help**: `disksize --help`
- **Report issues**: https://github.com/telepist/disksize/issues
- **Documentation**: https://github.com/telepist/disksize/tree/master/docs

Note: An in-app help screen (`?` / `F1`) is planned but not yet implemented.

## Version History

See [CHANGELOG.md](../CHANGELOG.md) for the full list of changes in each release.

### Planned
- File type detection and icons
- Search and filter
- More command-line options (--hidden, --max-depth, etc.)
- Export results (CSV, JSON)
- In-app help system
