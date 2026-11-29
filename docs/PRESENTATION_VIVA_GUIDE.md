# LogiTrack Presentation & BIC2214 Viva Defense Guide

---

## 1. Team Responsibility Matrix

| Project Module | 2-Member Split | 3-Member Split | 4-Member Split (Guideline Option) |
|---|---|---|---|
| `com.logitrack.model` + `ParcelPriorityQueue` + `BayCircularQueue` | Member A | Member A | Member A (Models + Priority Queue) / Member B (Circular Queue) |
| `ParcelBST` + `ParcelMergeSort` + `ParcelBinarySearch` | Member B | Member B | Member C (`ParcelBST`) / Member D (MergeSort + Binary Search) |
| `LogiTrackEngine` + `LogiTrackTestSuite` + `BenchmarkRunner` | Member A & B (Joint) | Member C | Joint integration & testing |
| Future Swing GUI (`com.logitrack.ui`) & Report/Slides | Member A (West/East) & B (Center/South) | Member C (Frame/Theme) & A/B (Panels) | One panel/presenter per member |

---

## 2. Live Demo Script (5-Minute Presentation Flow)

1. **Problem & Constraints (30s):** Explain the 3 courier hub bottlenecks (priority delays, idle vans, slow tracking) and confirm compliance with BIC2214 limits (**3 custom DS, 2 algorithms, zero `java.util` collections**).
2. **Stage 1 — Intake & Priority Queue (45s):** Seed balanced demo data (`5000, 3000, 7000, 2000, ...`) and highlight how `CRITICAL` (`seq=2, 5, 8`) overtakes earlier `STANDARD` (`seq=1`) while keeping FIFO order within the same tier.
3. **Stage 2 — Circular Bay Rotation (60s):** Dispatch 3 parcels into `Bay-1 (VAN-101)`. At `3/3`, show automatic `DISPATCHED` transition and $O(1)$ modulo pointer rotation (`front` moves to `Slot 1`, `rear` wraps to `Slot 0` with `VAN-105`).
4. **Stage 3 — Dual Search & Live BST Deletion (60s):**
   - Look up `PKG-4000` showing BST comparisons vs. Binary Search comparisons over the sorted in-order manifest.
   - Demonstrate cancelling an `IN_QUEUE` parcel (`PKG-6000`), explaining how it cleanly removes from **both** the Min-Heap and the BST.
   - Explain the 0-child, 1-child, and 2-child (In-Order Successor) BST deletion cases.
5. **Stage 4 — Stable MergeSort & Benchmarks (45s):** Sort manifest by `WEIGHT_ASC` / `DESTINATION_ZONE` and show the `100` to `100,000` benchmark scaling table confirming $O(n \log n)$ and $O(\log n)$ behavior.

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
