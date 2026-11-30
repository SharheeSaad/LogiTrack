# LogiTrack: Smart Parcel Hub & Dynamic Dispatch Engine

A pure, dependency-free **Java (JDK 21)** desktop simulation of an automated courier sorting and dispatch hub, built around hand-written data structures and algorithms.

> **Status:** Complete Java 21 application including custom data structures, core algorithms, central hub controller, 3-tab Swing Desktop GUI (`com.logitrack.ui`), automated test suite, empirical benchmarks ($10^2$ to $10^5$), and technical documentation.

---

## Design Constraints

- **Zero External Dependencies:** Pure Java (`javac` / `java` on JDK 21) with no Maven/Gradle or third-party JARs.
- **No Built-In Collection Shortcuts:** None of `ArrayList`, `PriorityQueue`, `LinkedList`, `TreeMap`, or `HashMap` is used anywhere, and the data structures and algorithms never call `Arrays.sort` or any other library sort. Every structure and buffer uses raw Java arrays and custom node pointers. The only `java.util` usage in the core is supporting code: `Random` (benchmark data), `Arrays.sort` (median of timing trials in the benchmark harness only), and `java.util.zip` (optional `.xlsx` import).
- **Data Structures & Algorithms:**
  - **3 Data Structures:**
    1. `ParcelPriorityQueue` — Array-backed Min-Heap (`CRITICAL` < `EXPRESS` < `STANDARD` with FIFO `arrivalSequence` tie-breaking, dynamic $2\times$ resizing, and heap repair on cancellation).
    2. `BayCircularQueue` — Fixed 4-bay Circular Array using modulo wrapping `(index + 1) % capacity` in $O(1)$ time.
    3. `ParcelBST` — Pointer-based Binary Search Tree keyed on `trackingId` supporting recursive `insert`, `search`, 3-case `delete` (0/1/2 children via In-Order Successor), and $O(n)$ `inOrderTraversal`.
  - **2 Algorithms:**
    1. `ParcelMergeSort` — Stable recursive MergeSort ($O(n \log n)$ time, $O(n)$ space) across `TRACKING_ID`, `WEIGHT_ASC`, `WEIGHT_DESC`, `DESTINATION_ZONE`, and `PRIORITY_ORDER`.
    2. `ParcelBinarySearch` — Iterative Binary Search ($O(\log n)$ time, $O(1)$ space) returning exact index and comparison count.

---

## Repository Layout

```text
LogiTrack/
├── src/com/logitrack/
│   ├── Main.java                             # Swing GUI launcher (default) or 4-stage CLI runner (--cli)
│   ├── ui/
│   │   ├── Theme.java                        # Warm #F8F6F5 / #FF3301-#FF6100 palette & typography
│   │   ├── UiWidgets.java                    # Rounded cards, pill buttons, search pills, badges, bars
│   │   ├── SidebarPanel.java                 # Custom left navigation rail + Optimized Hub Status card
│   │   ├── AddParcelDialog.java              # Validated modal parcel intake dialog
│   │   ├── BSTCanvasPanel.java               # Custom Graphics2D BST tree map + active search ring
│   │   ├── LiveHubPanel.java                 # Tab 1: Incoming Dock + Master Registry BST + Loading Bays
│   │   ├── ManifestSortPanel.java            # Tab 2: BST Sync + MergeSort controls + Binary Search row highlight
│   │   ├── BenchmarkChartPanel.java          # Graphics2D empirical O(n log n) vs O(log n) curve chart
│   │   ├── DiagnosticsPanel.java             # Tab 3: Live benchmark runner + verification PASS/FAIL list
│   │   ├── MainDashboard.java                # Top-level Swing JFrame integrating all 3 tabs
│   │   ├── HowItWorksDialog.java             # Plain-English explainer dialog
│   │   └── ImportExcelDialog.java            # Optional .xlsx/.csv import dialog
│   ├── model/
│   │   ├── ParcelStatus.java                 # IN_QUEUE, LOADED_IN_BAY, DISPATCHED
│   │   ├── PriorityLevel.java                # CRITICAL(1), EXPRESS(2), STANDARD(3)
│   │   ├── Parcel.java                       # Domain model + FIFO arrivalSequence + priority comparator
│   │   └── DeliveryBay.java                  # Fixed-capacity (3) van loading bay
│   ├── datastructures/
│   │   ├── ParcelPriorityQueue.java          # DS 1/3: Array-backed Min-Heap
│   │   ├── BayCircularQueue.java             # DS 2/3: Modulo Circular Array
│   │   └── ParcelBST.java                    # DS 3/3: Custom Node-Pointer BST
│   ├── algorithms/
│   │   ├── SortCriteria.java                 # Manifest sorting keys
│   │   ├── ParcelMergeSort.java              # Alg 1/2: Stable recursive MergeSort
│   │   ├── SearchResult.java                 # Binary search outcome + comparison count
│   │   └── ParcelBinarySearch.java           # Alg 2/2: Iterative Binary Search
│   └── engine/
│       ├── LogiTrackEngine.java              # Central IPO coordinator (4-stage pipeline)
│       ├── OperationResult.java              # Intake/removal response
│       ├── DispatchResult.java               # Dispatch & bay rotation response
│       ├── LookupResult.java                 # Side-by-side BST vs Binary Search metrics
│       ├── ManifestResult.java               # Sorted manifest + elapsed nanoseconds
│       ├── DiagnosticsService.java           # 19 verification tests + benchmark harness (Tab 3 and test/ both use it)
│       └── ExcelParcelImporter.java          # Optional .xlsx/.csv bulk import (convenience only, not part of the DSA)
├── test/com/logitrack/test/
│   ├── LogiTrackTestSuite.java               # 19 automated test groups (normal, empty, invalid, dup, boundary)
│   └── BenchmarkRunner.java                  # Empirical System.nanoTime() scaling suite (N = 10^2 .. 10^5)
├── sample_parcels.xlsx                       # Sample data for the optional Excel import
├── LogiTrack.java                            # Cross-platform interactive CLI launcher (Windows / Linux / macOS)
└── docs/
    ├── DESIGN.md                             # Architecture, DS/algorithm design, complexity analysis, limitations
    ├── ALGORITHMS_PSEUDOCODE.md              # Step-by-step pseudocode for all DS & algorithms
    ├── TEST_CASES_AND_BENCHMARKS.md          # Test matrix, console output & observed benchmark tables
    └── screenshots/                          # GUI screenshots
```

---

## Build, Test & Run (Cross-Platform — Windows, Linux, macOS)

Requires **JDK 21** (e.g. `sudo apt install openjdk-21-jdk` on Ubuntu/Debian, or Eclipse Temurin JDK 21 on Windows/macOS).

Run the interactive cross-platform launcher from the repository root:

```bash
java LogiTrack.java
```

This opens a selectable menu for **Build**, **Run Swing GUI**, **Run CLI Demo**, **Run Verification Tests (19)**, **Run Benchmarks**, and **Clean**. You can also pass an action directly:

```bash
java LogiTrack.java gui        # Compile and launch Swing Desktop GUI
java LogiTrack.java test       # Compile and run all 19 automated test groups
java LogiTrack.java benchmark  # Compile and run empirical Big-O benchmarks (N = 100..100,000)
java LogiTrack.java cli        # Compile and run the 4-stage console demonstration
java LogiTrack.java build      # Compile all source and test files into out/
```

Or compile and run manually from the repository root with JDK 21 on `PATH` (PowerShell example):

```powershell
mkdir out -Force
javac -encoding UTF-8 -d out (Get-ChildItem src, test -Filter *.java -Recurse).FullName
java -cp out com.logitrack.test.LogiTrackTestSuite
java -cp out com.logitrack.test.BenchmarkRunner
java -cp out com.logitrack.Main
```

---

## Verified Summary

- **Automated Tests:** `19 passed, 0 failed` across Normal Data, Empty Structures, Invalid Inputs, Duplicate Keys, Boundary Cases, Bay Rotations, Heap Cancellations, and 0/1/2-Child BST Deletions.
- **Empirical Scaling (`BenchmarkRunner`):**
  - `ParcelMergeSort`: `0.0125 ms` ($N=100$) → `0.6865 ms` ($N=1{,}000$) → `1.3125 ms` ($N=10{,}000$) → `17.9795 ms` ($N=100{,}000$).
  - `ParcelBinarySearch`: `6.03` avg steps ($N=100$) → `9.21` ($N=1{,}000$) → `12.69` ($N=10{,}000$) → `15.95` ($N=100{,}000$), confirming logarithmic $O(\log n)$ growth.

---

## Screenshots

| Dispatch Hub | Manifest & Sort | Diagnostics & Benchmarks |
|---|---|---|
| ![Dispatch Hub](docs/screenshots/tab1_live_hub.png) | ![Manifest & Sort](docs/screenshots/tab2_manifest_sort.png) | ![Diagnostics & Benchmarks](docs/screenshots/tab3_diagnostics.png) |

## Documentation

- [`docs/DESIGN.md`](docs/DESIGN.md) — architecture, data structure and algorithm design, complexity analysis, limitations
- [`docs/ALGORITHMS_PSEUDOCODE.md`](docs/ALGORITHMS_PSEUDOCODE.md) — pseudocode matching the Java implementations
- [`docs/TEST_CASES_AND_BENCHMARKS.md`](docs/TEST_CASES_AND_BENCHMARKS.md) — test matrix and benchmark results
