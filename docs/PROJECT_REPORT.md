# BIC2214 Technical Project Report

## LogiTrack: Smart Parcel Hub & Dynamic Dispatch Engine

**Course:** BIC2214 — Data Structures & Algorithms  
**Institution:** UCSI University Bangladesh Campus (FCSDI)  
**Semester:** September 2026  
**Lecturer:** Dr. Syed Akhter Hossain  
**Implementation Language:** Java (JDK 21, Pure Custom Implementations, Zero External Dependencies)

### Team & Module Ownership

| Member | Student ID | Modules | Report Section |
|---|---|---|---|
| `Sadika Ahmed Mahira` | `1702400196` | Heap (`ParcelPriorityQueue`) + `model/*` | §4.1 |
| `Sharhee Saad Imam` | `1702400203` | Circular Queue (`BayCircularQueue`) + `DeliveryBay` + MergeSort (`ParcelMergeSort`) | §4.2, §5.1 |
| `Adesh Khan` | `1702400220` | BST (`ParcelBST`) + Binary Search (`ParcelBinarySearch`) | §4.3, §5.2 |
| `Hossain Mohammed Alfee Shahriar` | `1702500237` | `LogiTrackEngine` + `DiagnosticsService` (Summary / Demo) | §7 |

---

## 1. Problem Statement

Modern courier sorting hubs handle continuous streams of incoming shipments with varying urgency levels, fixed loading bay infrastructure, and real-time customer tracking queries. Naive linear processing introduces three critical operational bottlenecks:

1. **Priority Bottlenecks:** Standard First-In, First-Out (FIFO) staging queues trap life-critical medical supplies (`CRITICAL`) and paid `EXPRESS` shipments behind earlier `STANDARD` parcels.
2. **Idle Loading Bays & Expensive Array Shifts:** Linear bay assignment forces delivery vans to wait while loading docks are unused or requires $O(n)$ element shifting every time a loaded van departs.
3. **Slow Package Lookups & Disorganized Manifests:** Scanning unsorted shipment records linearly takes $O(n)$ time per query, degrading customer tracking responsiveness and end-of-day dispatch reporting.

**LogiTrack** solves these three bottlenecks in a modular, object-oriented Java system strictly bounded to **3 custom Data Structures** and **2 core Algorithms**.

---

## 2. Scope & Functional Requirements (Input – Process – Output)

### 2.1 Functional Requirements
1. Register incoming parcels with validated attributes (`trackingId`, `recipientName`, `destinationZone`, `weightKg`, `priority`) and auto-assigned FIFO `arrivalSequence`.
2. Reject invalid inputs (non-positive IDs, blank names/zones, non-positive weights, null values) and duplicate `trackingId` keys.
3. Stage parcels by urgency rank (`CRITICAL` = 1, `EXPRESS` = 2, `STANDARD` = 3) while preserving FIFO order within identical urgency tiers.
4. Dispatch the highest-priority parcel into the active front loading bay (`capacity = 3`).
5. Automatically mark all loaded parcels `DISPATCHED` and rotate the full bay to the rear of a 4-bay circular ring with a fresh van ID (`VAN-101`, `VAN-102`, ...).
6. Support cancelling an `IN_QUEUE` parcel (removing it cleanly from **both** the Priority Queue Min-Heap and the BST) and deleting `DISPATCHED` records from the BST (while protecting `LOADED_IN_BAY` parcels until bay dispatch/rotation).
7. Perform dual tracking lookups comparing direct BST pointer search against Binary Search on the sorted in-order manifest, reporting step counts and nanosecond latencies.
8. Generate sorted dispatch manifests using stable MergeSort by `TRACKING_ID`, `WEIGHT_ASC`, `WEIGHT_DESC`, `DESTINATION_ZONE`, or `PRIORITY_ORDER` (preserving priority order across equal keys).

### 2.2 Input – Process – Output (IPO) Breakdown

| Stage | Input | Process | Output |
|---|---|---|---|
| **1. Intake & Triage** | `Parcel` (`trackingId`, `recipientName`, `destinationZone`, `weightKg`, `priority`) | Validate fields & uniqueness via `ParcelBST.search()`; insert into `ParcelBST` and enqueue into `ParcelPriorityQueue` (`siftUp`). | `OperationResult` (`success`, message) + updated Min-Heap, BST, and timestamped log entry. |
| **2. Bay Allocation & Dispatch** | Dispatch command (or Force Rotate command) | Dequeue root parcel from `ParcelPriorityQueue` (`siftDown`); load into `bayCircularQueue.peekFront()`; if `3/3`, mark batch `DISPATCHED` and call `rotateActiveBay(nextVanId)`. | `DispatchResult` (loaded parcel, bay number, van ID, load `x/3`, rotation status, rotated batch). |
| **3. Tracking Registry & Cancellation** | Target `trackingId` | **Lookup:** Run `ParcelBST.searchWithMetrics(id)` + `ParcelBinarySearch.search(inOrderManifest, id)`. **Cancel/Delete:** Remove `IN_QUEUE` from Heap & BST, or `DISPATCHED` from BST via 0/1/2-child BST deletion. | `LookupResult` (found parcel, BST steps/ns, Binary Search index/steps/ns) or `OperationResult` + restructured BST. |
| **4. Manifest Reporting** | `SortCriteria` (`TRACKING_ID`, `WEIGHT_ASC`, `WEIGHT_DESC`, `DESTINATION_ZONE`, `PRIORITY_ORDER`) | Traverse BST `inOrderTraversal()` into `Parcel[]` and sort via recursive stable `ParcelMergeSort.sort()`. | `ManifestResult` (sorted `Parcel[]` manifest and measured sort latency in ns/ms). |

---

## 3. System Architecture

LogiTrack enforces clean separation between domain models, raw data structures, stateless algorithms, and orchestration logic (`com.logitrack.engine.LogiTrackEngine`):

- **`com.logitrack.model`**: `ParcelStatus`, `PriorityLevel`, `Parcel`, `DeliveryBay`
- **`com.logitrack.datastructures`**: `ParcelPriorityQueue`, `BayCircularQueue`, `ParcelBST` *(zero `java.util` collection imports)*
- **`com.logitrack.algorithms`**: `SortCriteria`, `ParcelMergeSort`, `SearchResult`, `ParcelBinarySearch`
- **`com.logitrack.engine`**: `LogiTrackEngine`, `OperationResult`, `DispatchResult`, `LookupResult`, `ManifestResult`
- **`com.logitrack.Main`**: Console pipeline verifier
- **`com.logitrack.test`**: `LogiTrackTestSuite`, `BenchmarkRunner`

All internal activity logs and snapshots inside `LogiTrackEngine` use raw expandable Java arrays (`String[]`, `Parcel[]`) rather than `ArrayList`, ensuring no hidden fourth data structure exists.

---

## 4. Data Structure Design & Justification (Max 3 DS)

### 4.1 DS 1: `ParcelPriorityQueue` (Array-Backed Min-Heap)
- **Design:** Dynamic array `Parcel[] heap` starting at capacity 16 and doubling manually via a `for` loop on overflow. Root `heap[0]` always stores the highest-urgency parcel determined by `PriorityLevel.getRank()` (`1=CRITICAL`, `2=EXPRESS`, `3=STANDARD`) and `arrivalSequence` FIFO tie-breaking. Supports `removeByTrackingId(int)` via linear index scan followed by `siftUp` + `siftDown` heap restoration.
- **Justification (Why Min-Heap vs. Ordinary FIFO Queue?):** An ordinary FIFO queue traps urgent `CRITICAL` shipments behind earlier `STANDARD` parcels, violating courier SLA tiers. Checking a sorted linked list would cost $O(n)$ per prioritized insertion. A Min-Heap achieves $O(\log n)$ enqueue and $O(\log n)$ dequeue with $O(1)$ `peek()`.

### 4.2 DS 2: `BayCircularQueue` (Fixed-Capacity Circular Array)
- **Design:** Fixed `DeliveryBay[4]` buffer tracking `front`, `rear`, and `count` using modulo arithmetic (`(index + 1) % capacity`). `rotateActiveBay(nextVanId)` dequeues the front bay, resets its 3 parcel slots to `DISPATCHED` with the incoming van ID, and re-enqueues it at `rear` in $O(1)$.
- **Justification (Why Circular Queue vs. Linear Array Queue?):** Shifting elements forward in a linear array after every van dispatch wastes $O(n)$ operations per rotation or exhausts array bounds after $n$ dispatches. Modulo pointer wrapping reuses physical bay slots continuously in guaranteed $O(1)$ time with zero shifting.

### 4.3 DS 3: `ParcelBST` (Custom Node-Pointer Binary Search Tree)
- **Design:** Linked `BSTNode` objects (`Parcel data`, `BSTNode left`, `BSTNode right`) keyed on `trackingId`. Implements duplicate rejection, search with comparison counter, full 3-case deletion (leaf = `null`, 1-child = bypass, 2-child = In-Order Successor replacement), and $O(n)$ recursive `inOrderTraversal()`.
- **Justification (Why BST vs. Linked List or Unsorted Array?):** Searching or deleting by `trackingId` in a singly linked list or unsorted array requires $O(n)$ linear traversal, and an unsorted structure cannot produce a sorted ID manifest without a separate sort pass. A BST provides $O(\log n)$ average search/insertion/deletion and yields a sorted `Parcel[]` manifest directly in $O(n)$ via in-order traversal.

---

## 5. Algorithm Selection & Design (Max 2 Algorithms)

### 5.1 Algorithm 1: `ParcelMergeSort` (Divide-and-Conquer Sorting)
- **Design:** Stateless recursive MergeSort splitting at `mid = left + (right - left) / 2` over a single pre-allocated `Parcel[n]` auxiliary buffer. Merges halves with `<=` comparisons.
- **Justification:** Unlike QuickSort (which degrades to $O(n^2)$ on already-sorted inputs and is unstable), MergeSort guarantees $O(n \log n)$ worst-case performance and **stability**. Because it is stable, pre-ordering by `PRIORITY_ORDER` and then sorting by `WEIGHT_ASC` or `DESTINATION_ZONE` preserves priority order across parcels with identical weight or zone.

### 5.2 Algorithm 2: `ParcelBinarySearch` (Interval Halving Search)
- **Design:** Stateless iterative loop over a manifest sorted ascending by `trackingId`, computing `mid = low + (high - low) / 2` and counting comparisons into a `SearchResult`.
- **Justification:** Reduces manifest lookup from $O(n)$ linear scans (up to 100,000 checks) to at most $\lfloor \log_2 n \rfloor + 1$ steps (~17 comparisons for 100,000 records) in $O(1)$ extra space.

---

## 6. Complexity Analysis

| Operation | Structure / Algorithm | Best Case | Average Case | Worst Case | Space | Implementation Basis |
|---|---|---|---|---|---|---|
| `enqueue(Parcel)` | `ParcelPriorityQueue` | $O(1)$ | $O(\log n)$ | $O(\log n)$ amortized ($O(n)$ on resize) | $O(n)$ | Appends to `heap[size]` and sifts up along tree height $\lfloor \log_2 n \rfloor$; manual `for`-loop resize doubles capacity infrequently. |
| `dequeue()` | `ParcelPriorityQueue` | $O(1)$ | $O(\log n)$ | $O(\log n)$ | $O(1)$ aux | Swaps root with `heap[size-1]` and sifts down at most $\lfloor \log_2 n \rfloor$ levels. |
| `peek()` | `ParcelPriorityQueue` | $O(1)$ | $O(1)$ | $O(1)$ | $O(1)$ | Direct array read at `heap[0]`. |
| `removeByTrackingId(id)` | `ParcelPriorityQueue` | $O(\log n)$ | $O(n)$ | $O(n)$ | $O(1)$ aux | Linear scan to locate ID in backing heap array plus $O(\log n)$ `siftUp`/`siftDown` repair. |
| `enqueue` / `dequeue` / `rotateActiveBay` | `BayCircularQueue` | $O(1)$ | $O(1)$ | $O(1)$ | $O(1)$ aux | Constant-time `(front + 1) % capacity` and `(rear + 1) % capacity` index updates; no element shifting. |
| `insert` / `search` / `delete` | `ParcelBST` | $O(1)$ (root hit) | $O(\log n)$ | $O(n)$ (skewed) | $O(h)$ stack | Traverses one root-to-leaf path of height $h$ ($\approx \log_2 n$ for random/balanced keys, $n$ if inserted strictly sorted). |
| `inOrderTraversal()` | `ParcelBST` | $O(n)$ | $O(n)$ | $O(n)$ | $O(n)$ | Visits every node exactly once (`left -> root -> right`) into `new Parcel[nodeCount]`. |
| `sort(Parcel[], criteria)` | `ParcelMergeSort` | $O(n \log n)$ | $O(n \log n)$ | $O(n \log n)$ | $O(n)$ | Recursively halves array $\log_2 n$ levels deep and performs $O(n)$ linear merge per level. |
| `search(Parcel[], id)` | `ParcelBinarySearch` | $O(1)$ | $O(\log n)$ | $O(\log n)$ | $O(1)$ | Iterative interval halving halves search range each step; zero recursion stack overhead. |
| Build sorted manifest | `ParcelBST.inOrderTraversal` | $O(n)$ | $O(n)$ | $O(n)$ | $O(n)$ | Visits each node once; runs **only after a change** (insert / delete / reset) due to caching. |
| `lookupParcel(id)` — cache hot | `ParcelBinarySearch` on cached array | $O(1)$ | $O(\log n)$ | $O(\log n)$ | $O(1)$ | Interval halving on the already-built, ID-sorted array. No rebuild cost. |
| `lookupParcel(id)` — after change | Rebuild + Binary Search | $O(n)$ | $O(n)$ | $O(n)$ | $O(n)$ | One-off $O(n)$ rebuild of sorted array from BST, then $O(\log n)$ lookup. Paid once per change. |
| Skewed `insert` / `search` | `ParcelBST` (ascending keys) | $O(n)$ | $O(n)$ | $O(n)$ | $O(n)$ stack | Ascending inserts produce height $n-1$ (a straight line); test 19 demonstrates with 500 nodes. |

---

## 6b. Algorithm Count & Justification

The project uses **two algorithms**: **Stable Merge Sort** (`ParcelMergeSort`) and **Binary Search** (`ParcelBinarySearch`). Insert, search, delete and in-order traversal are *operations* of the **Binary Search Tree** data structure — analogous to how enqueue/dequeue are operations of the heap, not separate algorithms. This aligns with the brief's "Required Tree Operations / Functions" categorisation in Projects 5 and 9.

**Why both the BST and Binary Search?** The BST holds the *live registry*: it changes constantly, so it needs O(log n) insert and delete. Binary Search works on a *sorted manifest snapshot* used for reporting: read-heavy, so a flat array is ideal. The manifest is built once from the BST's in-order traversal in O(n) and **cached** until the registry changes — so each lookup in between costs O(log n). The GUI shows both side-by-side so examiners can compare step counts.

---

## 7. Testing & Validation Summary

All **19** automated test groups in `com.logitrack.engine.DiagnosticsService` passed (`19 passed, 0 failed`) covering normal flows, empty structures, invalid inputs, duplicate tracking IDs, and boundary edge cases. Tests 18 and 19 specifically verify the sorted-manifest cache (§4.1) and worst-case BST skew. See [TEST_CASES_AND_BENCHMARKS.md](TEST_CASES_AND_BENCHMARKS.md) for the complete test matrix and console transcript.

---

## 8. Empirical Benchmark Results (`System.nanoTime()`)

Executed via `com.logitrack.test.BenchmarkRunner` on Eclipse Temurin JDK 21.0.13 after JVM warm-up (median of 15 trials for MergeSort; 10,000 queries including 20% misses for Binary Search and BST Search). **Re-run `java LogiTrack.java benchmark` three times on your machine and record the median; timings vary a few percent between runs due to JIT compilation and garbage collection.** The Binary Search step counts below are deterministic and machine-independent:

| Dataset Size ($N$) | MergeSort Avg (ms) | BinarySearch Avg (ns) | BinarySearch Avg Steps | PQ Enqueue+Dequeue All (ms) | BST Search Avg (ns) |
|---:|---:|---:|---:|---:|---:|
| **100** | 0.0125 | 124.1 | 6.03 | 0.3802 | 170.9 |
| **1,000** | 0.6865 | 85.8 | 9.21 | 0.8419 | 79.5 |
| **10,000** | 1.3125 | 119.1 | 12.69 | 3.4582 | 163.4 |
| **100,000** | 17.9795 | 170.7 | 15.95 | 21.5653 | 302.6 |

**Observations:**
- Increasing $N$ by $1000\times$ (from $100$ to $100{,}000$) increased average Binary Search step count from **6.03** to **15.95** ($\approx +9.92$ steps, closely matching $\log_2(1000) \approx 9.97$), demonstrating true $O(\log n)$ complexity.
- MergeSort sorted **100,000** `Parcel` objects in **17.98 ms** with predictable $O(n \log n)$ scaling.

---

## 9. Visual Demo & GUI Screenshots

- **CLI Verification:** Captured in [TEST_CASES_AND_BENCHMARKS.md](TEST_CASES_AND_BENCHMARKS.md).
- **Swing GUI Screenshots (`com.logitrack.ui`):**
  - Tab 1 (Live Hub Operations — Priority Queue, BST Visualizer & Circular Loading Bays): [tab1_live_hub.png](screenshots/tab1_live_hub.png)
  - Tab 2 (Manifest & Sort — MergeSort & Binary Search Highlight): [tab2_manifest_sort.png](screenshots/tab2_manifest_sort.png)
  - Tab 3 (Diagnostics & Benchmarks — Complexity Scaling Chart & 19/19 Verification Cases): [tab3_diagnostics.png](screenshots/tab3_diagnostics.png)


---

## 10. Limitations & Future Work

- **Unbalanced BST:** The `ParcelBST` is not self-balancing. Inserting tracking IDs in strictly ascending order degenerates it to a linked list of height $n-1$, making `search` and `delete` $O(n)$. **Test 19** demonstrates this: 500 ascending inserts → height 499, last key needs 500 comparisons. A self-balancing tree (AVL or red-black) is the natural next step.
- **Single-threaded engine:** `Parcel.arrivalSequence` is a static counter, so the engine is single-threaded by design. Concurrent intake would require an `AtomicInteger` or external synchronization.
- **In-memory only:** All data structures live in JVM heap memory. A production system would persist the registry to a database with transactional BST updates.
