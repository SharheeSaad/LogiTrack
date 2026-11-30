# LogiTrack Presentation & BIC2214 Viva Defense Guide

---

## 1. Team Responsibility Matrix

| Order & Area | Modules | Owner (Name & ID) | Must Be Able to Explain |
|---|---|---|---|
| 1. Opening + BST + Binary Search | `ParcelBST`, `ParcelBinarySearch` | `Adesh Khan (1702400220)` | Problem & BIC2214 constraints, iterative insert/search ($O(1)$ stack), 3-case deletion with in-order successor, sorted-manifest cache invalidation, worst-case $O(n)$ skew |
| 2. Models + Min-Heap Priority Queue | `com.logitrack.model.*`, `ParcelPriorityQueue` | `Sadika Ahmed Mahira (1702400196)` | Sift-up / sift-down, FIFO tie-break via `arrivalSequence`, dynamic resize, why a heap beats a sorted list |
| 3. Circular Queue + Bays + MergeSort | `BayCircularQueue`, `DeliveryBay`, `ParcelMergeSort` | `Sharhee Saad Imam (1702400203)` | Modulo-wrap `(index + 1) % capacity`, full vs. empty tracking, $O(1)$ rotation with zero shifting, MergeSort stability via `<=` and merge step |
| 4. Engine + Tests Summary | `LogiTrackEngine`, `DiagnosticsService` | `Hossain Mohammed Alfee Shahriar (1702500237)` | High-level 3-DS coordination and 19/19 test & benchmark summary |
| Swing GUI & Report | `com.logitrack.ui`, `docs/*` | Shared (one panel/section each) | Each member owns their assigned report section |

---

## 2. Live Demo Script (5-Minute Presentation Flow)

1. **Opening — Problem & Constraints (30s) — *Adesh Khan*:** Explain the 3 courier hub bottlenecks (priority delays, idle vans, slow tracking) and confirm compliance with BIC2214 limits (**3 custom DS, 2 algorithms, zero `java.util` collections**).
2. **Stage 1 — Intake & Priority Queue (45s) — *Sadika Ahmed Mahira*:** Seed balanced demo data (`5000, 3000, 7000, 2000, ...`) and highlight how `CRITICAL` (`seq=2, 5, 8`) overtakes earlier `STANDARD` (`seq=1`) while keeping FIFO order within the same tier.
3. **Stage 2 — Circular Bay Rotation (60s) — *Sharhee Saad Imam*:** Dispatch 3 parcels into `Bay-1 (VAN-101)`. At `3/3`, show automatic `DISPATCHED` transition and $O(1)$ modulo pointer rotation (`front` moves to `Slot 1`, `rear` wraps to `Slot 0` with `VAN-105`).
4. **Stage 3 — Dual Search & Live BST Deletion (60s) — *Adesh Khan*:**
   - Look up `PKG-4000` showing BST comparisons vs. Binary Search comparisons over the sorted in-order manifest.
   - Demonstrate cancelling an `IN_QUEUE` parcel (`PKG-6000`), explaining how it cleanly removes from **both** the Min-Heap and the BST.
   - Explain the 0-child, 1-child, and 2-child (In-Order Successor) BST deletion cases.
5. **Stage 4 — Stable MergeSort (45s) — *Sharhee Saad Imam*:** Sort manifest by `WEIGHT_ASC` / `DESTINATION_ZONE` and show how stability preserves relative priority order.
6. **Closing — Benchmarks & Tab 3: 19/19 PASS (30s) — *Hossain Mohammed Alfee Shahriar*:** Walk through the `100` to `100,000` benchmark scaling chart confirming $O(n \log n)$ and $O(\log n)$ behavior, and summarize diagnostics: *"Test 18 guards the manifest cache: it inserts, deletes and resets while checking Binary Search indices are always correct. Test 19 shows worst-case BST: 500 ascending IDs → height 499, last key needs 500 comparisons."*

---

## 3. Expected Viva Questions & Crisp Answers

1. **Q: Why use a Priority Queue instead of an ordinary Queue?**  
   **A:** An ordinary FIFO queue forces critical medical parcels arriving later to wait behind routine standard packages. A Min-Heap dispatches the highest urgency tier first in $O(\log n)$ while `arrivalSequence` preserves FIFO fairness inside each tier.
2. **Q: How does `BayCircularQueue` avoid shifting elements when a bay rotates?**  
   **A:** It advances `front = (front + 1) % capacity` on dequeue and `rear = (rear + 1) % capacity` on re-enqueue, keeping array slots fixed and rotating bays in strict $O(1)$ time.
3. **Q: What happens if you delete an `IN_QUEUE` parcel in `LogiTrackEngine`?**  
   **A:** `removeParcel(id)` deletes the node from `ParcelBST` and calls `priorityQueue.removeByTrackingId(id)`, which replaces the removed slot with `heap[size - 1]` and executes both `siftUp` and `siftDown` so the Min-Heap never dispatches a cancelled parcel.
4. **Q: How do you handle the 2-child deletion case in `ParcelBST`?**  
   **A:** We locate the In-Order Successor (`findMin(node.right)` — the smallest key in the right subtree), copy its `Parcel` payload into the target node, and recursively delete that successor node from the right subtree (which is guaranteed to have at most one right child).
5. **Q: What is the difference between `ParcelBST.search()` and `ParcelBinarySearch.search()`?**  
   **A:** `ParcelBST.search()` traverses dynamic tree pointers in $O(h)$ ($O(\log n)$ average, $O(n)$ worst case if keys arrive strictly sorted). `ParcelBinarySearch` runs iterative interval halving (`mid = low + (high - low) / 2`) over a sorted contiguous `Parcel[]` manifest with guaranteed $O(\log n)$ worst-case steps and $O(1)$ space.
6. **Q: Why does `ParcelMergeSort` preserve priority order when sorting by weight or zone?**  
   **A:** In `merge()`, we compare using `<=` (`compare(temp[i], temp[j]) <= 0`), so ties always take the element from the left half first. That makes MergeSort **stable**, preserving relative priority order across equal weights or zones.
