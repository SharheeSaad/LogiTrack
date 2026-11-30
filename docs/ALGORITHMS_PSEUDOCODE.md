# LogiTrack Algorithms & Data Structures Pseudocode

This document provides clean pseudocode matching the exact Java implementations in `src/com/logitrack/datastructures/` and `src/com/logitrack/algorithms/`.

---

## 1. `ParcelPriorityQueue` (Array-Backed Min-Heap)

### 1.1 Priority Comparator (`hasHigherPriorityThan`)
```text
FUNCTION HasHigherPriorityThan(a, b):
    IF a.priority.rank != b.priority.rank THEN
        RETURN a.priority.rank < b.priority.rank   // 1 (CRITICAL) < 2 (EXPRESS) < 3 (STANDARD)
    END IF
    RETURN a.arrivalSequence < b.arrivalSequence   // FIFO tie-breaker
END FUNCTION
```

### 1.2 `enqueue(parcel)` — $O(\log n)$ amortized
```text
PROCEDURE Enqueue(parcel):
    IF parcel == NULL THEN THROW IllegalArgumentException
    IF size == capacity THEN
        newCapacity <- capacity * 2
        expanded <- NEW Parcel[newCapacity]
        FOR i <- 0 TO size - 1 DO
            expanded[i] <- heap[i]
        END FOR
        heap <- expanded
        capacity <- newCapacity
    END IF

    heap[size] <- parcel
    size <- size + 1
    SiftUp(size - 1)
END PROCEDURE

PROCEDURE SiftUp(index):
    current <- index
    WHILE current > 0 DO
        parent <- (current - 1) / 2
        IF HasHigherPriorityThan(heap[current], heap[parent]) THEN
            SWAP(heap[current], heap[parent])
            current <- parent
        ELSE
            BREAK
        END IF
    END WHILE
END PROCEDURE
```

### 1.3 `dequeue()` — $O(\log n)$
```text
FUNCTION Dequeue():
    IF size == 0 THEN RETURN NULL
    root <- heap[0]
    heap[0] <- heap[size - 1]
    heap[size - 1] <- NULL
    size <- size - 1
    IF size > 0 THEN
        SiftDown(0)
    END IF
    RETURN root
END FUNCTION

PROCEDURE SiftDown(index):
    current <- index
    LOOP FOREVER
        left <- 2 * current + 1
        right <- 2 * current + 2
        best <- current
        IF left < size AND HasHigherPriorityThan(heap[left], heap[best]) THEN
            best <- left
        END IF
        IF right < size AND HasHigherPriorityThan(heap[right], heap[best]) THEN
            best <- right
        END IF
        IF best == current THEN BREAK
        SWAP(heap[current], heap[best])
        current <- best
    END LOOP
END PROCEDURE
```

### 1.4 `removeByTrackingId(trackingId)` — $O(n)$ scan + $O(\log n)$ heap repair
```text
FUNCTION RemoveByTrackingId(trackingId):
    targetIndex <- -1
    FOR i <- 0 TO size - 1 DO
        IF heap[i].trackingId == trackingId THEN
            targetIndex <- i
            BREAK
        END IF
    END FOR
    IF targetIndex == -1 THEN RETURN FALSE

    lastIndex <- size - 1
    IF targetIndex == lastIndex THEN
        heap[lastIndex] <- NULL
        size <- size - 1
        RETURN TRUE
    END IF

    heap[targetIndex] <- heap[lastIndex]
    heap[lastIndex] <- NULL
    size <- size - 1

    // Replacement element may belong closer to root OR lower in subtree
    SiftUp(targetIndex)
    SiftDown(targetIndex)
    RETURN TRUE
END FUNCTION
```

---

## 2. `BayCircularQueue` (Fixed Circular Array)

### 2.1 `enqueue`, `dequeue`, and `rotateActiveBay` — $O(1)$
```text
PROCEDURE CircularEnqueue(bay):
    IF bay == NULL THEN THROW IllegalArgumentException
    IF count == capacity THEN THROW IllegalStateException
    rear <- (rear + 1) MOD capacity
    bays[rear] <- bay
    count <- count + 1
END PROCEDURE

FUNCTION CircularDequeue():
    IF count == 0 THEN RETURN NULL
    bay <- bays[front]
    bays[front] <- NULL
    front <- (front + 1) MOD capacity
    count <- count - 1
    RETURN bay
END FUNCTION

FUNCTION RotateActiveBay(nextVanId):
    IF count == 0 THEN THROW IllegalStateException
    activeBay <- CircularDequeue()
    dispatchedParcels <- activeBay.DispatchAndReset(nextVanId)
    CircularEnqueue(activeBay)
    RETURN dispatchedParcels
END FUNCTION
```

---

## 3. `ParcelBST` (Custom Node-Pointer Binary Search Tree)

### 3.1 `insert(parcel)` — $O(h)$, average $O(\log n)$

> Iterative (not recursive) so it uses O(1) stack space and cannot hit `StackOverflowError` on skewed trees.

```text
PROCEDURE Insert(parcel):
    IF parcel == NULL THEN THROW IllegalArgumentException
    newNode <- NEW BSTNode(parcel)
    IF root == NULL THEN
        root <- newNode
        nodeCount <- nodeCount + 1
        RETURN TRUE
    END IF

    id <- parcel.trackingId
    current <- root
    LOOP FOREVER
        currentId <- current.data.trackingId
        IF id == currentId THEN
            RETURN FALSE          // Reject duplicate trackingId; tree unchanged
        END IF
        IF id < currentId THEN
            IF current.left == NULL THEN
                current.left <- newNode
                BREAK
            END IF
            current <- current.left
        ELSE
            IF current.right == NULL THEN
                current.right <- newNode
                BREAK
            END IF
            current <- current.right
        END IF
    END LOOP
    nodeCount <- nodeCount + 1
    RETURN TRUE
END PROCEDURE
```

### 3.2 `searchWithMetrics(trackingId)` — $O(h)$, average $O(\log n)$

> Iterative loop uses O(1) stack space. Counts comparisons for the GUI's step-count display.

```text
FUNCTION SearchWithMetrics(trackingId):
    comparisons <- 0
    current <- root
    WHILE current != NULL DO
        comparisons <- comparisons + 1
        currentId <- current.data.trackingId
        IF trackingId == currentId THEN
            RETURN BSTSearchResult(current.data, comparisons)
        END IF
        IF trackingId < currentId THEN
            current <- current.left
        ELSE
            current <- current.right
        END IF
    END WHILE
    RETURN BSTSearchResult(NULL, comparisons)   // Not found
END FUNCTION
```

### 3.3 `delete(trackingId)` (3 Standard Cases) — $O(h)$, average $O(\log n)$
```text
FUNCTION DeleteNode(node, trackingId, deletedFlag):
    IF node == NULL THEN RETURN NULL
    IF trackingId < node.data.trackingId THEN
        node.left <- DeleteNode(node.left, trackingId, deletedFlag)
    ELSE IF trackingId > node.data.trackingId THEN
        node.right <- DeleteNode(node.right, trackingId, deletedFlag)
    ELSE
        deletedFlag <- TRUE
        // Case 1: Leaf node (0 children)
        IF node.left == NULL AND node.right == NULL THEN
            RETURN NULL
        END IF
        // Case 2: Single child
        IF node.left == NULL THEN RETURN node.right
        IF node.right == NULL THEN RETURN node.left

        // Case 3: Two children (replace with In-Order Successor)
        successor <- FindMin(node.right)
        node.data <- successor.data
        node.right <- DeleteNode(node.right, successor.data.trackingId, dummyFlag)
    END IF
    RETURN node
END FUNCTION

FUNCTION FindMin(node):
    current <- node
    WHILE current.left != NULL DO
        current <- current.left
    END WHILE
    RETURN current
END FUNCTION
```

### 3.4 `inOrderTraversal()` — $O(n)$
```text
PROCEDURE InOrder(node, resultArray, idx):
    IF node == NULL THEN RETURN
    InOrder(node.left, resultArray, idx)
    resultArray[idx] <- node.data
    idx <- idx + 1
    InOrder(node.right, resultArray, idx)
END PROCEDURE
```

### 3.5 `lookupParcel(id)` with Sorted-Manifest Cache — amortized $O(\log n)$ per lookup

```text
// Invariant: sortedManifestCache is NULL whenever BST has changed since last build.
// It is set to NULL in intakeParcel(), removeParcel(), and resetAllData().

FUNCTION LookupParcel(id):
    bstResult <- SearchWithMetrics(id)              // O(h) ≈ O(log n) average

    IF sortedManifestCache == NULL THEN
        sortedManifestCache <- BST.inOrderTraversal()   // O(n) — paid once per change
    END IF
    // All subsequent lookups until the next change use the cached array: O(1) access
    bsResult <- BinarySearch(sortedManifestCache, id)   // O(log n)

    RETURN LookupResult(bstResult, bsResult)

ON intakeParcel / removeParcel / resetAllData:
    sortedManifestCache <- NULL           // Invalidate: forces rebuild on next lookup
END FUNCTION
```

---

## 4. `ParcelMergeSort` (Algorithm 1 of 2) — $O(n \log n)$ Time, $O(n)$ Space

```text
PROCEDURE MergeSort(parcels, temp, left, right, criteria):
    IF left >= right THEN RETURN
    mid <- left + (right - left) / 2
    MergeSort(parcels, temp, left, mid, criteria)
    MergeSort(parcels, temp, mid + 1, right, criteria)
    Merge(parcels, temp, left, mid, right, criteria)
END PROCEDURE

PROCEDURE Merge(parcels, temp, left, mid, right, criteria):
    FOR i <- left TO right DO
        temp[i] <- parcels[i]
    END FOR

    i <- left
    j <- mid + 1
    k <- left

    WHILE i <= mid AND j <= right DO
        // <= guarantees stability: equal keys preserve earlier relative order
        IF Compare(temp[i], temp[j], criteria) <= 0 THEN
            parcels[k] <- temp[i]
            i <- i + 1
        ELSE
            parcels[k] <- temp[j]
            j <- j + 1
        END IF
        k <- k + 1
    END WHILE

    WHILE i <= mid DO
        parcels[k] <- temp[i]
        i <- i + 1; k <- k + 1
    END WHILE

    WHILE j <= right DO
        parcels[k] <- temp[j]
        j <- j + 1; k <- k + 1
    END WHILE
END PROCEDURE
```

---

## 5. `ParcelBinarySearch` (Algorithm 2 of 2) — $O(\log n)$ Time, $O(1)$ Space

```text
FUNCTION BinarySearch(sortedManifest, targetTrackingId):
    IF sortedManifest.length == 0 OR targetTrackingId <= 0 THEN
        RETURN SearchResult(-1, NULL, 0, sortedManifest.length)
    END IF

    low <- 0
    high <- sortedManifest.length - 1
    comparisons <- 0

    WHILE low <= high DO
        mid <- low + (high - low) / 2
        comparisons <- comparisons + 1
        midId <- sortedManifest[mid].trackingId

        IF midId == targetTrackingId THEN
            RETURN SearchResult(mid, sortedManifest[mid], comparisons, sortedManifest.length)
        ELSE IF midId < targetTrackingId THEN
            low <- mid + 1
        ELSE
            high <- mid - 1
        END IF
    END WHILE

    RETURN SearchResult(-1, NULL, comparisons, sortedManifest.length)
END FUNCTION
```
