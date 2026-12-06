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
├── src/
│   ├── LogiTrack.java                        # Top-level launcher (delegates to com.logitrack.Main)
│   └── com/logitrack/
│       ├── Main.java                         # Swing GUI launcher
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
│       ├── DiagnosticsService.java           # 19 verification tests + benchmark harness (used by Tab 3)
│       └── ExcelParcelImporter.java          # Optional .xlsx/.csv bulk import (convenience only, not part of the DSA)
├── sample_parcels.xlsx                       # Sample data for the optional Excel import
└── docs/
    ├── DESIGN.md                             # Architecture, DS/algorithm design, complexity analysis, limitations
    ├── ALGORITHMS_PSEUDOCODE.md              # Step-by-step pseudocode for all DS & algorithms
    ├── TEST_CASES_AND_BENCHMARKS.md          # Test matrix & observed benchmark tables
    └── screenshots/                          # GUI screenshots
```

---

## Build & Run

Requires **JDK 21** (e.g. `sudo apt install openjdk-21-jdk` on Ubuntu/Debian, or Eclipse Temurin JDK 21 on Windows/macOS).

Compile and launch the Swing Desktop GUI from the repository root:

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out LogiTrack
```

You can also launch the packaged entry point directly with `java -cp out com.logitrack.Main`.

Verification tests (19 groups) and empirical benchmarks ($N = 100 \dots 100{,}000$) are built directly into Tab 3 (**Diagnostics & Benchmarks**) of the GUI.

---

## Verified Summary

- **Automated Tests:** `19 passed, 0 failed` across Normal Data, Empty Structures, Invalid Inputs, Duplicate Keys, Boundary Cases, Bay Rotations, Heap Cancellations, and 0/1/2-Child BST Deletions.
- **Empirical Scaling (`DiagnosticsService`):**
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
