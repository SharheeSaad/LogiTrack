# LogiTrack Test Cases, Observed Results & Empirical Benchmarks

All tests and benchmarks below were executed against the compiled Java codebase on **Eclipse Temurin JDK 21.0.13**.

---

## 1. Test Coverage Matrix (`DiagnosticsService`)

| # | Test Case Name | Category | Scenario & Verification | Result |
|---:|---|---|---|---|
| 1 | Priority Overtaking & FIFO Tie-Breaking | Normal Data | Inserts mixed `STANDARD`, `EXPRESS`, `CRITICAL` parcels; verifies dequeue order strictly honors urgency rank then `arrivalSequence`. | **PASS** |
| 2 | Dynamic Capacity Resizing ($2\times$) | Boundary / Normal | Initializes heap with capacity 4 and inserts 40 parcels; verifies manual array expansion and complete ordered extraction. | **PASS** |
| 3 | Non-Mutating Snapshot & Cancellation | Normal Data | Verifies `getOrderedSnapshot()` preserves live heap size and `removeByTrackingId()` removes a middle element without violating heap order. | **PASS** |
| 4 | Priority Queue Empty & Invalid Ops | Empty / Invalid | Calls `peek()`, `dequeue()`, `removeByTrackingId()`, `getOrderedSnapshot()` on empty heap; asserts `IllegalArgumentException` on null parcel or zero capacity. | **PASS** |
| 5 | Circular Queue 14 Consecutive Rotations | Boundary / Normal | Cycles 4 bays across 14 consecutive rotations ($>3$ full laps); asserts modulo `front`/`rear` wrap without out-of-bounds errors and `DISPATCHED` status transitions. | **PASS** |
| 6 | Circular Queue Empty, Full & Invalid | Empty / Full / Invalid | Verifies `-1` pointer indices, null returns on empty queue, `IllegalStateException` on empty rotation or full enqueue, and `IllegalArgumentException` on null bay. | **PASS** |
| 7 | BST Insert, Duplicate Rejection, Search & In-Order | Normal / Duplicate | Inserts balanced keys (`5000, 3000, 7000, 2000, 4000, 6000, 8000`); verifies height `2`, rejects duplicate `4000`, verifies search step count and sorted `inOrderTraversal()`. | **PASS** |
| 8 | BST Deletion (0-Child, 1-Child, 2-Child) | Normal / Boundary | Deletes leaf (`2000`), single-child node (`6000` -> keeps `6500`), and 2-child root (`5000` -> replaced by In-Order Successor `6500`); verifies sorted order intact. | **PASS** |
| 9 | BST Empty, Single-Root Delete & Invalid | Empty / Boundary / Invalid | Tests search/delete/traversal on empty BST, null insertion guard, and deleting the sole root node. | **PASS** |
| 10 | MergeSort Criteria, Stability & Edge Arrays | Normal / Duplicate / Boundary | Verifies `PRIORITY_ORDER` + `WEIGHT_ASC` stability across equal `5.0 kg` weights, `WEIGHT_DESC`, `DESTINATION_ZONE`, `TRACKING_ID`, empty/size-1 arrays, and null guard. | **PASS** |
| 11 | Binary Search Hit/Miss & Boundaries | Normal / Empty / Boundary | Tests empty array, first element (`index 0`), exact middle (`1 step`), last element (`index 14`), miss (`-1` in $\le 4$ steps), and null guard. | **PASS** |
| 12 | Engine 4-Stage Pipeline & Auto-Rotation | Integration | Seeds 9 balanced parcels, rejects duplicate `5000`, dispatches 3 `CRITICAL` parcels filling Bay-1 (`3/3`) to trigger auto-rotation to `VAN-105`, and verifies dual lookup. | **PASS** |
| 13 | Engine `IN_QUEUE` Cancellation (Heap + BST) | Integration / Consistency | Cancels top-priority `IN_QUEUE` parcel (`1002`); verifies both BST and Heap counts drop and next dispatch skips `1002` in favor of `1003`. | **PASS** |
| 14 | Engine `LOADED_IN_BAY` Guard & `DISPATCHED` Delete | Error Handling / Guard | Asserts `removeParcel` refuses deleting a `LOADED_IN_BAY` parcel until forced bay rotation transitions it to `DISPATCHED`. | **PASS** |
| 15 | Model Validation Constraints | Invalid Input | Asserts `IllegalArgumentException` for ID `<= 0`, blank recipient, blank zone, negative weight, null priority, and bay number `<= 0`. | **PASS** |
| 16 | Engine Reset Clears All Structures | Normal / Boundary | Calls `resetAllData()`; verifies heap, BST and bays return to initial empty state; confirms no residual parcels survive. | **PASS** |
| 17 | Excel/CSV Import & Parse | Integration / I/O | Writes a `.xlsx` workbook and a CSV file programmatically; imports via `ExcelParcelImporter`; verifies tracking IDs and field values round-trip correctly. | **PASS** |
| 18 | Cached Sorted Manifest Stays Correct | Boundary / Cache | Inserts parcels, performs lookup (builds cache), inserts another parcel (invalidates cache), deletes a parcel (re-invalidates), verifies Binary Search index is correct after each mutation; confirms sorting a returned copy cannot corrupt the cache. | **PASS** |
| 19 | BST Sorted Insertion Degenerates to O(n) | Boundary / Worst-Case | Inserts 500 parcels with ascending IDs; asserts height equals 499 (straight line), last key requires 500 comparisons, and `inOrderTraversal` still returns all 500 nodes correctly. | **PASS** |

**Coverage Summary:**

| Category | Tests |
|---|---|
| Normal Data | 1, 3, 5, 7, 8, 10, 12 |
| Empty Structure | 4, 6, 9 |
| Invalid Input | 4, 6, 9, 15 |
| Duplicate Value | 7, 12 (duplicate ID rejection) |
| Boundary Cases | 2 (heap resize), 5 (12+ rotations), 9 (single-node root delete), 18 (cache after mutations), 19 (skewed tree) |

---

## 2. Observed Test Output (`DiagnosticsService` — GUI Tab 3)

```text
=== LogiTrack Verification Test Suite ===
[PASS]  1. Priority Queue: Priority Overtaking & FIFO Tie-Breaking
[PASS]  2. Priority Queue: Dynamic Capacity Resizing (2x)
[PASS]  3. Priority Queue: Non-Mutating Snapshot & Cancellation
[PASS]  4. Priority Queue: Empty & Invalid Operations
[PASS]  5. Circular Queue: O(1) 12+ Consecutive Bay Rotations
[PASS]  6. Circular Queue: Empty, Full & Invalid Operations
[PASS]  7. BST: Insert, Duplicate Rejection, Search & In-Order Traversal
[PASS]  8. BST: Deletion Across 0-Child, 1-Child & 2-Child Cases
[PASS]  9. BST: Empty, Root Deletion & Invalid Inputs
[PASS] 10. MergeSort: All Criteria, Stability & Edge Arrays
[PASS] 11. Binary Search: Hit/Miss Step Counts & Boundary Cases
[PASS] 12. Engine: Full 4-Stage Pipeline & Bay Auto-Rotation
[PASS] 13. Engine: IN_QUEUE Deletion Removes From Both Heap & BST
[PASS] 14. Engine: LOADED_IN_BAY Deletion Guard & DISPATCHED Removal
[PASS] 15. Model: Validation Constraints for Parcel & DeliveryBay
[PASS] 16. Engine: Reset All Data Clears Heap, BST & Resets Bays
[PASS] 17. Excel Importer: Write & Parse .xlsx Workbook and CSV
[PASS] 18. Engine: Cached Sorted Manifest Stays Correct After Insert, Delete & Reset
[PASS] 19. BST: Sorted Insertion Degenerates To O(n) (Worst Case)

Test Summary: 19 passed, 0 failed (Total: 19)
```

---

## 3. Observed Empirical Benchmarks (`DiagnosticsService` — GUI Tab 3)

```text
=== LogiTrack Empirical Big-O Benchmark Runner ===
Warming up JVM JIT compiler...

N          | MergeSort (ms)  | BinarySearch (ns)  | Avg BS Steps     | PQ Heapify (ms)  | BST Search (ns)
-----------+-----------------+--------------------+------------------+------------------+----------------
100        | 0.0125          | 124.1              | 6.03             | 0.3802           | 170.9         
1000       | 0.6865          | 85.8               | 9.21             | 0.8419           | 79.5          
10000      | 1.3125          | 119.1              | 12.69            | 3.4582           | 163.4         
100000     | 17.9795         | 170.7              | 15.95            | 21.5653          | 302.6         
```
