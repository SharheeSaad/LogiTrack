package com.logitrack.engine;

import com.logitrack.algorithms.ParcelBinarySearch;
import com.logitrack.algorithms.ParcelMergeSort;
import com.logitrack.algorithms.SearchResult;
import com.logitrack.algorithms.SortCriteria;
import com.logitrack.datastructures.BayCircularQueue;
import com.logitrack.datastructures.ParcelBST;
import com.logitrack.datastructures.ParcelPriorityQueue;
import com.logitrack.model.DeliveryBay;
import com.logitrack.model.Parcel;
import com.logitrack.model.ParcelStatus;
import com.logitrack.model.PriorityLevel;

import java.util.Random;

/**
 * Shared verification and empirical Big-O benchmarking service consumed by both
 * the CLI test/benchmark runners and the Swing Diagnostics &amp; Benchmarks tab.
 *
 * <p>Uses pure raw arrays for all internal records to remain strictly compliant with
 * the custom-DSA guideline.</p>
 */
public final class DiagnosticsService {

    public static final int[] DEFAULT_BENCHMARK_SIZES = {100, 1_000, 10_000, 100_000};
    public static final int[] QUICK_BENCHMARK_SIZES = {100, 500, 2_000, 10_000};
    private static final int TIMING_TRIALS = 15;   // median of 15 runs: one GC pause cannot skew the result
    private static final int SEARCH_QUERIES_PER_SIZE = 10_000;

    private DiagnosticsService() {
    }

    /**
     * Outcome of a single automated verification test case.
     */
    public static class TestCaseResult {
        private final String name;
        private final String category;
        private final String friendlyTitle;
        private final String plainDescription;
        private final boolean passed;
        private final String detail;

        public TestCaseResult(String name, String category, String friendlyTitle,
                              String plainDescription, boolean passed, String detail) {
            this.name = name;
            this.category = category;
            this.friendlyTitle = friendlyTitle;
            this.plainDescription = plainDescription;
            this.passed = passed;
            this.detail = detail;
        }

        public String getName() {
            return name;
        }

        public String getCategory() {
            return category;
        }

        public String getFriendlyTitle() {
            return friendlyTitle;
        }

        public String getPlainDescription() {
            return plainDescription;
        }

        public boolean isPassed() {
            return passed;
        }

        public String getDetail() {
            return detail;
        }
    }

    /**
     * Single empirical timing row for a synthetic dataset size {@code n}.
     */
    public static class BenchmarkSample {
        private final int datasetSize;
        private final double mergeSortMs;
        private final double binarySearchNanos;
        private final double avgBinarySearchSteps;
        private final double priorityQueueMs;
        private final double bstSearchNanos;

        public BenchmarkSample(int datasetSize, double mergeSortMs, double binarySearchNanos,
                               double avgBinarySearchSteps, double priorityQueueMs, double bstSearchNanos) {
            this.datasetSize = datasetSize;
            this.mergeSortMs = mergeSortMs;
            this.binarySearchNanos = binarySearchNanos;
            this.avgBinarySearchSteps = avgBinarySearchSteps;
            this.priorityQueueMs = priorityQueueMs;
            this.bstSearchNanos = bstSearchNanos;
        }

        public int getDatasetSize() {
            return datasetSize;
        }

        public double getMergeSortMs() {
            return mergeSortMs;
        }

        public double getBinarySearchNanos() {
            return binarySearchNanos;
        }

        public double getBinarySearchMs() {
            return binarySearchNanos / 1_000_000.0;
        }

        public double getAvgBinarySearchSteps() {
            return avgBinarySearchSteps;
        }

        public double getPriorityQueueMs() {
            return priorityQueueMs;
        }

        public double getBstSearchNanos() {
            return bstSearchNanos;
        }
    }

    /**
     * Runs all verification tests covering Normal, Empty, Invalid, Duplicate, and Boundary cases.
     * Synchronized to avoid static sequence counter contention if triggered concurrently.
     */
    public static synchronized TestCaseResult[] runAllVerificationTests() {
        NamedTest[] tests = {
                new NamedTest("1. Priority Queue: Priority Overtaking & FIFO Tie-Breaking",
                        "Priority Queue Triage",
                        "Urgent parcels always leave before standard ones",
                        "Express and urgent items skip ahead; same-tier items keep arrival order",
                        DiagnosticsService::testPriorityQueueOrderingAndFifo),
                new NamedTest("2. Priority Queue: Dynamic Capacity Resizing (2x)",
                        "Heap Dynamic Expansion",
                        "Waiting dock expands automatically under heavy load",
                        "Handles sudden surges past initial dock capacity without dropping items",
                        DiagnosticsService::testPriorityQueueDynamicResize),
                new NamedTest("3. Priority Queue: Non-Mutating Snapshot & Cancellation",
                        "Heap Snapshot & Cancel",
                        "Viewing or cancelling queued items stays accurate",
                        "Cancelling a waiting parcel updates dispatch order cleanly",
                        DiagnosticsService::testPriorityQueueSnapshotAndCancel),
                new NamedTest("4. Priority Queue: Empty & Invalid Operations",
                        "Heap Empty/Invalid Guard",
                        "Empty dock and invalid parcels are handled safely",
                        "Never crashes when dispatching an empty queue or bad input",
                        DiagnosticsService::testPriorityQueueEmptyAndInvalid),
                new NamedTest("5. Circular Queue: O(1) 12+ Consecutive Bay Rotations",
                        "Circular Bay Wrap-Around",
                        "Loading bays rotate smoothly without getting stuck",
                        "Vans cycle continuously across bays as each van departs",
                        DiagnosticsService::testCircularQueueConsecutiveRotations),
                new NamedTest("6. Circular Queue: Empty, Full & Invalid Operations",
                        "Bay Queue Boundary Guards",
                        "Full and empty bay limits are strictly enforced",
                        "Prevents overloading bays or rotating when no vans are docked",
                        DiagnosticsService::testCircularQueueEmptyFullInvalid),
                new NamedTest("7. BST: Insert, Duplicate Rejection, Search & In-Order Traversal",
                        "BST Insert & Duplicate Guard",
                        "Duplicate tracking numbers are automatically blocked",
                        "Every parcel keeps a unique ID and stays sorted in the directory",
                        DiagnosticsService::testBstInsertDuplicateSearchInOrder),
                new NamedTest("8. BST: Deletion Across 0-Child, 1-Child & 2-Child Cases",
                        "BST 2-Child Deletion",
                        "Removing a parcel keeps the lookup directory intact",
                        "Deleting any record preserves search links for all other packages",
                        DiagnosticsService::testBstDeletionCases),
                new NamedTest("9. BST: Empty, Root Deletion & Invalid Inputs",
                        "BST Empty & Root Delete",
                        "Clearing the last parcel resets the hub cleanly",
                        "Empty directory searches and root removals behave predictably",
                        DiagnosticsService::testBstEmptyAndBoundary),
                new NamedTest("10. MergeSort: All Criteria, Stability & Edge Arrays",
                        "MergeSort Stability",
                        "Sorting by weight keeps urgent items ahead on ties",
                        "Equal-weight parcels preserve their urgency order after sorting",
                        DiagnosticsService::testMergeSortCriteriaAndStability),
                new NamedTest("11. Binary Search: Hit/Miss Step Counts & Boundary Cases",
                        "Binary Search Bounds",
                        "Missing tracking numbers are caught accurately",
                        "Searches handle first, middle, last, and non-existent IDs safely",
                        DiagnosticsService::testBinarySearchHitsMissesBoundaries),
                new NamedTest("12. Engine: Full 4-Stage Pipeline & Bay Auto-Rotation",
                        "4-Stage Hub Pipeline",
                        "Full intake-to-dispatch workflow auto-rotates vans",
                        "Filling 3/3 slots dispatches the van and advances the next bay",
                        DiagnosticsService::testEngineEndToEndPipeline),
                new NamedTest("13. Engine: IN_QUEUE Deletion Removes From Both Heap & BST",
                        "IN_QUEUE Dual Cancel",
                        "Cancelling a waiting parcel clears it everywhere",
                        "Cancelled packages never show up in search or get loaded into a van",
                        DiagnosticsService::testEngineCancelInQueueRemovesFromHeapAndBst),
                new NamedTest("14. Engine: LOADED_IN_BAY Deletion Guard & DISPATCHED Removal",
                        "Bay Load Safety Guard",
                        "Parcels inside an active van cannot be deleted early",
                        "Blocks removal while loaded until the van departs or switches bay",
                        DiagnosticsService::testEngineLoadedBayGuardAndDispatchedRemoval),
                new NamedTest("15. Model: Validation Constraints for Parcel & DeliveryBay",
                        "Input Validation",
                        "Bad weights, blank names, and invalid IDs are rejected",
                        "Protects the system from corrupted parcel or bay details",
                        DiagnosticsService::testModelValidation),
                new NamedTest("16. Engine: Reset All Data Clears Heap, BST & Resets Bays",
                        "Hub Reset Consistency",
                        "Reset Data clears all parcels and restores empty vans",
                        "Resets waiting queue, lookup directory, and bays VAN-101..104 cleanly",
                        DiagnosticsService::testEngineResetAllData),
                new NamedTest("17. Excel Importer: Write & Parse .xlsx Workbook and CSV",
                        "Excel (.xlsx / .csv) Import",
                        "Excel sheets load packages accurately into the hub",
                        "Parses .xlsx workbooks and CSV rows while catching invalid entries",
                        DiagnosticsService::testExcelWorkbookAndCsvImport),
                new NamedTest("18. Engine: Cached Sorted Manifest Stays Correct After Insert, Delete & Reset",
                        "Manifest Cache Consistency",
                        "Binary Search always sees the latest parcels",
                        "The sorted manifest is rebuilt after every add, cancel, or reset",
                        DiagnosticsService::testEngineManifestCacheStaysCorrect),
                new NamedTest("19. BST: Sorted Insertion Degenerates To O(n) (Worst Case)",
                        "BST Worst Case",
                        "IDs added in order make the tree a straight line",
                        "Shows why search is O(h): height n-1 means n comparisons",
                        DiagnosticsService::testBstSkewedWorstCase)
        };

        TestCaseResult[] results = new TestCaseResult[tests.length];
        for (int i = 0; i < tests.length; i++) {
            Parcel.resetSequenceCounter();
            try {
                tests[i].body.run();
                results[i] = new TestCaseResult(tests[i].fullName, tests[i].shortLabel,
                        tests[i].friendlyTitle, tests[i].plainDescription, true, "Passed");
            } catch (Throwable t) {
                results[i] = new TestCaseResult(tests[i].fullName, tests[i].shortLabel,
                        tests[i].friendlyTitle, tests[i].plainDescription, false, t.getMessage());
            }
        }
        return results;
    }

    /**
     * Benchmarks MergeSort, Binary Search, Priority Queue, and BST Search across {@code datasetSizes}.
     */
    public static synchronized BenchmarkSample[] runComplexityBenchmarks(int[] datasetSizes) {
        if (datasetSizes == null || datasetSizes.length == 0) {
            throw new IllegalArgumentException("Dataset sizes must not be empty.");
        }
        runWarmup();

        BenchmarkSample[] samples = new BenchmarkSample[datasetSizes.length];
        for (int idx = 0; idx < datasetSizes.length; idx++) {
            int n = datasetSizes[idx];
            Parcel[] baseDataset = generateSyntheticDataset(n, 42L + n);

            double avgMergeSortMs = benchmarkMergeSort(baseDataset);
            SearchBench binaryBench = benchmarkBinarySearch(baseDataset);
            double heapRoundTripMs = benchmarkPriorityQueue(baseDataset);
            double bstSearchNs = benchmarkBstSearch(baseDataset);

            samples[idx] = new BenchmarkSample(
                    n, avgMergeSortMs, binaryBench.avgNanosPerQuery,
                    binaryBench.avgComparisons, heapRoundTripMs, bstSearchNs
            );
        }
        return samples;
    }

    /** Runs the real workloads on a mid-size dataset first, so the JIT compiler is warm before timing starts. */
    private static void runWarmup() {
        Parcel[] warmup = generateSyntheticDataset(20_000, 99L);
        for (int round = 0; round < 20; round++) {
            Parcel[] copy = copyArray(warmup);
            ParcelMergeSort.sort(copy, SortCriteria.WEIGHT_ASC);
            ParcelMergeSort.sort(copy, SortCriteria.TRACKING_ID);
            ParcelBinarySearch.search(copy, copy[round * 100].getTrackingId());
            ParcelPriorityQueue pq = new ParcelPriorityQueue(16);
            for (int i = 0; i < copy.length; i++) {
                pq.enqueue(copy[i]);
            }
            while (!pq.isEmpty()) {
                pq.dequeue();
            }
        }
    }

    private static double benchmarkMergeSort(Parcel[] baseDataset) {
        double[] trialMs = new double[TIMING_TRIALS];
        for (int t = 0; t < TIMING_TRIALS; t++) {
            Parcel[] copy = copyArray(baseDataset);
            long start = System.nanoTime();
            ParcelMergeSort.sort(copy, SortCriteria.WEIGHT_ASC);
            trialMs[t] = (System.nanoTime() - start) / 1_000_000.0;
        }
        return median(trialMs);
    }

    private static SearchBench benchmarkBinarySearch(Parcel[] baseDataset) {
        Parcel[] sorted = copyArray(baseDataset);
        ParcelMergeSort.sort(sorted, SortCriteria.TRACKING_ID);

        Random rng = new Random(12345L);
        int[] queries = new int[SEARCH_QUERIES_PER_SIZE];
        for (int i = 0; i < SEARCH_QUERIES_PER_SIZE; i++) {
            if (i % 5 == 0) {
                queries[i] = 9_000_000 + i;
            } else {
                queries[i] = sorted[rng.nextInt(sorted.length)].getTrackingId();
            }
        }

        long totalComparisons = 0L;
        long start = System.nanoTime();
        for (int q : queries) {
            SearchResult res = ParcelBinarySearch.search(sorted, q);
            totalComparisons += res.getComparisons();
        }
        long end = System.nanoTime();

        return new SearchBench(
                (end - start) / (double) SEARCH_QUERIES_PER_SIZE,
                totalComparisons / (double) SEARCH_QUERIES_PER_SIZE
        );
    }

    private static double benchmarkPriorityQueue(Parcel[] baseDataset) {
        double[] trialMs = new double[TIMING_TRIALS];
        for (int t = 0; t < TIMING_TRIALS; t++) {
            ParcelPriorityQueue pq = new ParcelPriorityQueue(16);
            long start = System.nanoTime();
            for (int i = 0; i < baseDataset.length; i++) {
                pq.enqueue(baseDataset[i]);
            }
            while (!pq.isEmpty()) {
                pq.dequeue();
            }
            trialMs[t] = (System.nanoTime() - start) / 1_000_000.0;
        }
        return median(trialMs);
    }

    /** Middle value of the trials. Benchmark harness only, so java.util.Arrays is fine here. */
    private static double median(double[] values) {
        double[] sorted = values.clone();
        java.util.Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }

    private static double benchmarkBstSearch(Parcel[] baseDataset) {
        ParcelBST bst = new ParcelBST();
        for (int i = 0; i < baseDataset.length; i++) {
            bst.insert(baseDataset[i]);
        }

        Random rng = new Random(67890L);
        int[] queries = new int[SEARCH_QUERIES_PER_SIZE];
        for (int i = 0; i < SEARCH_QUERIES_PER_SIZE; i++) {
            queries[i] = baseDataset[rng.nextInt(baseDataset.length)].getTrackingId();
        }

        long start = System.nanoTime();
        for (int q : queries) {
            bst.search(q);
        }
        long end = System.nanoTime();
        return (end - start) / (double) SEARCH_QUERIES_PER_SIZE;
    }

    private static Parcel[] generateSyntheticDataset(int count, long seed) {
        Random rng = new Random(seed);
        String[] zones = {"Zone-A", "Zone-B", "Zone-C", "Zone-D"};
        String[] cargos = {"Medical Supplies", "Electronics", "Apparel", "Documents", "Hardware Kit"};
        PriorityLevel[] priorities = PriorityLevel.values();

        int[] ids = new int[count];
        for (int i = 0; i < count; i++) {
            ids[i] = 1001 + i;
        }
        for (int i = count - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = ids[i];
            ids[i] = ids[j];
            ids[j] = tmp;
        }

        Parcel[] dataset = new Parcel[count];
        for (int i = 0; i < count; i++) {
            double weight = 0.5 + (rng.nextInt(2500) / 100.0);
            dataset[i] = new Parcel(
                    ids[i],
                    "Customer-" + ids[i],
                    cargos[rng.nextInt(cargos.length)],
                    zones[rng.nextInt(zones.length)],
                    weight,
                    priorities[rng.nextInt(priorities.length)],
                    i + 1L
            );
        }
        return dataset;
    }

    private static Parcel[] copyArray(Parcel[] source) {
        Parcel[] copy = new Parcel[source.length];
        for (int i = 0; i < source.length; i++) {
            copy[i] = source[i];
        }
        return copy;
    }

    // --- Individual test implementations ---

    private static void testPriorityQueueOrderingAndFifo() {
        ParcelPriorityQueue pq = new ParcelPriorityQueue();
        Parcel s1 = new Parcel(1001, "User1", "Zone-A", 2.0, PriorityLevel.STANDARD);
        Parcel e1 = new Parcel(1002, "User2", "Zone-B", 3.0, PriorityLevel.EXPRESS);
        Parcel c1 = new Parcel(1003, "User3", "Zone-A", 1.0, PriorityLevel.CRITICAL);
        Parcel c2 = new Parcel(1004, "User4", "Zone-C", 1.5, PriorityLevel.CRITICAL);
        Parcel e2 = new Parcel(1005, "User5", "Zone-B", 2.5, PriorityLevel.EXPRESS);
        Parcel s2 = new Parcel(1006, "User6", "Zone-D", 4.0, PriorityLevel.STANDARD);

        pq.enqueue(s1);
        pq.enqueue(e1);
        pq.enqueue(c1);
        pq.enqueue(c2);
        pq.enqueue(e2);
        pq.enqueue(s2);

        assertEquals(6, pq.getSize(), "Heap size should be 6");
        assertEquals(1003, pq.peek().getTrackingId(), "Peek must return first CRITICAL parcel");
        assertEquals(1003, pq.dequeue().getTrackingId(), "1st dequeue: c1");
        assertEquals(1004, pq.dequeue().getTrackingId(), "2nd dequeue: c2");
        assertEquals(1002, pq.dequeue().getTrackingId(), "3rd dequeue: e1");
        assertEquals(1005, pq.dequeue().getTrackingId(), "4th dequeue: e2");
        assertEquals(1001, pq.dequeue().getTrackingId(), "5th dequeue: s1");
        assertEquals(1006, pq.dequeue().getTrackingId(), "6th dequeue: s2");
        assertTrue(pq.isEmpty(), "Heap must be empty after draining");
    }

    private static void testPriorityQueueDynamicResize() {
        ParcelPriorityQueue pq = new ParcelPriorityQueue(4);
        assertEquals(4, pq.getCapacity(), "Initial capacity should be 4");

        for (int i = 1; i <= 40; i++) {
            PriorityLevel tier = (i % 3 == 0) ? PriorityLevel.CRITICAL
                    : (i % 2 == 0) ? PriorityLevel.EXPRESS : PriorityLevel.STANDARD;
            pq.enqueue(new Parcel(2000 + i, "Recipient-" + i, "Zone-A", 1.0 + i, tier));
        }

        assertEquals(40, pq.getSize(), "Size after 40 inserts");
        assertTrue(pq.getCapacity() >= 40, "Capacity must expand dynamically past 40");

        Parcel previous = pq.dequeue();
        int count = 1;
        while (!pq.isEmpty()) {
            Parcel current = pq.dequeue();
            assertTrue(previous.hasHigherPriorityThan(current),
                    "Heap extraction must strictly obey priority/FIFO invariant");
            previous = current;
            count++;
        }
        assertEquals(40, count, "All 40 items must be dequeued");
    }

    private static void testPriorityQueueSnapshotAndCancel() {
        ParcelPriorityQueue pq = new ParcelPriorityQueue();
        pq.enqueue(new Parcel(3001, "A", "Zone-A", 1.0, PriorityLevel.STANDARD));
        pq.enqueue(new Parcel(3002, "B", "Zone-B", 2.0, PriorityLevel.CRITICAL));
        pq.enqueue(new Parcel(3003, "C", "Zone-C", 3.0, PriorityLevel.EXPRESS));
        pq.enqueue(new Parcel(3004, "D", "Zone-D", 4.0, PriorityLevel.CRITICAL));
        pq.enqueue(new Parcel(3005, "E", "Zone-A", 5.0, PriorityLevel.EXPRESS));

        Parcel[] snap = pq.getOrderedSnapshot();
        assertEquals(5, snap.length, "Snapshot length");
        assertEquals(5, pq.getSize(), "Snapshot must not mutate heap");
        assertEquals(3002, snap[0].getTrackingId(), "Snapshot 0");
        assertEquals(3004, snap[1].getTrackingId(), "Snapshot 1");
        assertEquals(3003, snap[2].getTrackingId(), "Snapshot 2");
        assertEquals(3005, snap[3].getTrackingId(), "Snapshot 3");
        assertEquals(3001, snap[4].getTrackingId(), "Snapshot 4");

        assertTrue(pq.removeByTrackingId(3003), "Removing 3003 should succeed");
        assertTrue(!pq.removeByTrackingId(9999), "Removing absent ID should return false");
        assertEquals(4, pq.getSize(), "Size after cancellation");

        int[] expectedIds = {3002, 3004, 3005, 3001};
        for (int expectedId : expectedIds) {
            assertEquals(expectedId, pq.dequeue().getTrackingId(), "Order after removal");
        }
    }

    private static void testPriorityQueueEmptyAndInvalid() {
        ParcelPriorityQueue pq = new ParcelPriorityQueue();
        assertNull(pq.peek(), "Peek on empty heap returns null");
        assertNull(pq.dequeue(), "Dequeue on empty heap returns null");
        assertEquals(0, pq.getOrderedSnapshot().length, "Empty snapshot length 0");
        assertTrue(!pq.removeByTrackingId(1001), "Cancel on empty heap returns false");

        assertThrows(IllegalArgumentException.class, () -> pq.enqueue(null), "Null enqueue must throw");
        assertThrows(IllegalArgumentException.class, () -> new ParcelPriorityQueue(0), "Zero capacity must throw");
    }

    private static void testCircularQueueConsecutiveRotations() {
        BayCircularQueue cq = new BayCircularQueue(4);
        for (int i = 1; i <= 4; i++) {
            cq.enqueue(new DeliveryBay(i, "VAN-10" + i));
        }

        assertEquals(0, cq.getFrontIndex(), "Initial front index");
        assertEquals(3, cq.getRearIndex(), "Initial rear index");

        for (int step = 0; step < 14; step++) {
            DeliveryBay active = cq.peekFront();
            int expectedBay = (step % 4) + 1;
            assertEquals(expectedBay, active.getBayNumber(), "Expected active bay number before rotation");

            active.loadParcel(new Parcel(4000 + step, "Client-" + step, "Zone-A", 1.5, PriorityLevel.EXPRESS));
            Parcel[] dispatched = cq.rotateActiveBay("VAN-" + (200 + step));

            assertEquals(1, dispatched.length, "Rotated bay should dispatch 1 parcel");
            assertEquals(ParcelStatus.DISPATCHED, dispatched[0].getStatus(), "Parcel status must become DISPATCHED");
            assertEquals(4, cq.getCount(), "Queue count remains constant across rotation");
            assertEquals((step + 1) % 4, cq.getFrontIndex(), "Front index wraps modulo 4");
            assertEquals(step % 4, cq.getRearIndex(), "Rear index wraps modulo 4");
        }
    }

    private static void testCircularQueueEmptyFullInvalid() {
        BayCircularQueue cq = new BayCircularQueue(2);
        assertTrue(cq.isEmpty(), "New queue is empty");
        assertEquals(-1, cq.getFrontIndex(), "Empty front index is -1");
        assertEquals(-1, cq.getRearIndex(), "Empty rear index is -1");
        assertNull(cq.dequeue(), "Empty dequeue returns null");
        assertNull(cq.peekFront(), "Empty peek returns null");
        assertThrows(IllegalStateException.class, () -> cq.rotateActiveBay("VAN-999"), "Rotating empty queue throws");

        cq.enqueue(new DeliveryBay(1, "VAN-1"));
        cq.enqueue(new DeliveryBay(2, "VAN-2"));
        assertTrue(cq.isFull(), "Queue of size 2 is full");
        assertThrows(IllegalStateException.class, () -> cq.enqueue(new DeliveryBay(3, "VAN-3")), "Enqueue on full throws");
        assertThrows(IllegalArgumentException.class, () -> cq.enqueue(null), "Null bay throws");
    }

    private static void testBstInsertDuplicateSearchInOrder() {
        ParcelBST bst = new ParcelBST();
        int[] ids = {5000, 3000, 7000, 2000, 4000, 6000, 8000};
        for (int id : ids) {
            assertTrue(bst.insert(new Parcel(id, "User-" + id, "Zone-A", 2.0, PriorityLevel.STANDARD)),
                    "Insert " + id + " succeeds");
        }

        assertEquals(7, bst.getNodeCount(), "BST node count");
        assertEquals(2, bst.getHeight(), "Balanced 7-node BST height should be 2");

        assertTrue(!bst.insert(new Parcel(4000, "Dup", "Zone-B", 9.0, PriorityLevel.CRITICAL)),
                "Duplicate tracking ID 4000 must return false");
        assertEquals(7, bst.getNodeCount(), "Node count unchanged after duplicate rejection");

        ParcelBST.BSTSearchResult hit = bst.searchWithMetrics(6000);
        assertTrue(hit.isFound(), "6000 should be found");
        assertEquals(3, hit.getComparisons(), "Comparisons for 6000: 5000 -> 7000 -> 6000");

        ParcelBST.BSTSearchResult miss = bst.searchWithMetrics(6500);
        assertTrue(!miss.isFound(), "6500 should not be found");
        assertEquals(3, miss.getComparisons(), "Miss comparisons for 6500: 5000 -> 7000 -> 6000");

        Parcel[] sorted = bst.inOrderTraversal();
        int[] expectedOrder = {2000, 3000, 4000, 5000, 6000, 7000, 8000};
        assertEquals(expectedOrder.length, sorted.length, "In-order length");
        for (int i = 0; i < expectedOrder.length; i++) {
            assertEquals(expectedOrder[i], sorted[i].getTrackingId(), "In-order element " + i);
        }
    }

    private static void testBstDeletionCases() {
        ParcelBST bst = new ParcelBST();
        int[] ids = {5000, 3000, 7000, 2000, 4000, 6000, 8000, 6500};
        for (int id : ids) {
            bst.insert(new Parcel(id, "User-" + id, "Zone-A", 1.5, PriorityLevel.EXPRESS));
        }

        assertTrue(bst.delete(2000), "Delete 0-child leaf 2000");
        assertNull(bst.search(2000), "2000 must be gone");
        assertEquals(7, bst.getNodeCount(), "Count after leaf delete");

        assertTrue(bst.delete(6000), "Delete 1-child node 6000");
        assertNull(bst.search(6000), "6000 must be gone");
        assertNotNull(bst.search(6500), "Child 6500 must remain reachable");
        assertEquals(6, bst.getNodeCount(), "Count after 1-child delete");

        assertTrue(bst.delete(5000), "Delete 2-child root 5000");
        assertNull(bst.search(5000), "5000 must be gone");
        assertEquals(5, bst.getNodeCount(), "Count after 2-child delete");
        assertEquals(6500, bst.getRoot().getData().getTrackingId(), "Root replaced by in-order successor 6500");

        int[] expected = {3000, 4000, 6500, 7000, 8000};
        Parcel[] inOrder = bst.inOrderTraversal();
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], inOrder[i].getTrackingId(), "Post-deletion in-order index " + i);
        }
    }

    private static void testBstEmptyAndBoundary() {
        ParcelBST bst = new ParcelBST();
        assertTrue(bst.isEmpty(), "New BST is empty");
        assertEquals(-1, bst.getHeight(), "Empty BST height is -1");
        assertNull(bst.search(1001), "Search empty BST returns null");
        assertTrue(!bst.delete(1001), "Delete on empty BST returns false");
        assertEquals(0, bst.inOrderTraversal().length, "Empty in-order traversal");
        assertThrows(IllegalArgumentException.class, () -> bst.insert(null), "Null insert throws");

        bst.insert(new Parcel(5000, "Solo", "Zone-A", 1.0, PriorityLevel.STANDARD));
        assertEquals(0, bst.getHeight(), "Single-node height is 0");
        assertTrue(bst.delete(5000), "Delete sole root node");
        assertTrue(bst.isEmpty(), "BST empty after deleting sole root");
        assertNull(bst.getRoot(), "Root must be null");
    }

    private static void testMergeSortCriteriaAndStability() {
        Parcel p1 = new Parcel(1003, "C", "Zone-B", 5.0, PriorityLevel.CRITICAL);
        Parcel p2 = new Parcel(1001, "A", "Zone-A", 2.5, PriorityLevel.STANDARD);
        Parcel p3 = new Parcel(1002, "B", "Zone-B", 5.0, PriorityLevel.STANDARD);
        Parcel p4 = new Parcel(1004, "D", "Zone-A", 1.0, PriorityLevel.EXPRESS);

        Parcel[] arr = {p2, p3, p1, p4};
        ParcelMergeSort.sort(arr, SortCriteria.PRIORITY_ORDER);
        ParcelMergeSort.sort(arr, SortCriteria.WEIGHT_ASC);

        assertEquals(1004, arr[0].getTrackingId(), "Lightest 1.0 kg first");
        assertEquals(1001, arr[1].getTrackingId(), "Next 2.5 kg");
        assertEquals(1003, arr[2].getTrackingId(), "5.0 kg CRITICAL preserves priority over 5.0 kg STANDARD");
        assertEquals(1002, arr[3].getTrackingId(), "5.0 kg STANDARD comes after CRITICAL");

        ParcelMergeSort.sort(arr, SortCriteria.WEIGHT_DESC);
        assertEquals(1003, arr[0].getTrackingId(), "WEIGHT_DESC keeps 5.0 kg CRITICAL before 5.0 kg STANDARD via stability");
        assertEquals(1002, arr[1].getTrackingId(), "WEIGHT_DESC second 5.0 kg");
        assertEquals(1004, arr[3].getTrackingId(), "Lightest last in WEIGHT_DESC");

        ParcelMergeSort.sort(arr, SortCriteria.DESTINATION_ZONE);
        assertEquals("Zone-A", arr[0].getDestinationZone(), "Zone-A first");
        assertEquals("Zone-A", arr[1].getDestinationZone(), "Zone-A second");

        ParcelMergeSort.sort(arr, SortCriteria.TRACKING_ID);
        assertEquals(1001, arr[0].getTrackingId(), "Sorted by ID 0");
        assertEquals(1004, arr[3].getTrackingId(), "Sorted by ID 3");

        Parcel[] empty = new Parcel[0];
        ParcelMergeSort.sort(empty, SortCriteria.TRACKING_ID);
        Parcel[] single = {p1};
        ParcelMergeSort.sort(single, SortCriteria.TRACKING_ID);
        assertThrows(IllegalArgumentException.class, () -> ParcelMergeSort.sort(null, SortCriteria.TRACKING_ID), "Null array throws");
    }

    private static void testBinarySearchHitsMissesBoundaries() {
        Parcel[] empty = new Parcel[0];
        SearchResult emptyRes = ParcelBinarySearch.search(empty, 5000);
        assertTrue(!emptyRes.isFound(), "Empty array miss");
        assertEquals(0, emptyRes.getComparisons(), "0 comparisons on empty array");

        Parcel[] sorted = new Parcel[15];
        for (int i = 0; i < 15; i++) {
            sorted[i] = new Parcel(1000 + (i * 100), "U" + i, "Zone-A", 1.0, PriorityLevel.STANDARD);
        }

        SearchResult first = ParcelBinarySearch.search(sorted, 1000);
        SearchResult mid = ParcelBinarySearch.search(sorted, 1700);
        SearchResult last = ParcelBinarySearch.search(sorted, 2400);
        SearchResult miss = ParcelBinarySearch.search(sorted, 1750);

        assertEquals(0, first.getIndex(), "First element index 0");
        assertEquals(7, mid.getIndex(), "Middle element index 7");
        assertEquals(1, mid.getComparisons(), "Exact middle takes 1 step");
        assertEquals(14, last.getIndex(), "Last element index 14");
        assertTrue(!miss.isFound(), "Absent element miss");
        assertEquals(-1, miss.getIndex(), "Miss index is -1");
        assertTrue(miss.getComparisons() <= 4, "Binary search on 15 items takes at most 4 steps");

        assertThrows(IllegalArgumentException.class, () -> ParcelBinarySearch.search(null, 1000), "Null array throws");
    }

    private static void testEngineEndToEndPipeline() {
        LogiTrackEngine engine = new LogiTrackEngine();
        int seeded = engine.seedDemoData();
        assertEquals(9, seeded, "Demo seed count");
        assertEquals(9, engine.getTotalParcelCount(), "BST count");
        assertEquals(9, engine.getQueuedCount(), "Queue count");

        OperationResult dup = engine.intakeParcel(new Parcel(5000, "Dup", "Zone-A", 1.0, PriorityLevel.STANDARD));
        assertTrue(!dup.isSuccess(), "Engine rejects duplicate tracking ID");

        DispatchResult d1 = engine.dispatchNextParcel();
        DispatchResult d2 = engine.dispatchNextParcel();
        DispatchResult d3 = engine.dispatchNextParcel();

        assertEquals(3000, d1.getParcel().getTrackingId(), "First dispatch is earliest CRITICAL (3000)");
        assertEquals(4000, d2.getParcel().getTrackingId(), "Second dispatch is next CRITICAL (4000)");
        assertEquals(1500, d3.getParcel().getTrackingId(), "Third dispatch is last CRITICAL (1500)");
        assertTrue(!d1.isBayRotated(), "Bay-1 not full at 1/3");
        assertTrue(!d2.isBayRotated(), "Bay-1 not full at 2/3");
        assertTrue(d3.isBayRotated(), "Bay-1 must auto-rotate at 3/3");
        assertEquals("VAN-105", d3.getReplacementVanId(), "Bay-1 receives VAN-105");
        assertEquals(1, engine.getFrontBayIndex(), "Front pointer advances to slot 1 (Bay-2)");
        assertEquals(0, engine.getRearBayIndex(), "Rear pointer advances to slot 0 (rotated Bay-1)");

        LookupResult lookup = engine.lookupParcel(3000);
        assertTrue(lookup.isFound(), "Dispatched parcel 3000 remains searchable in BST/BinarySearch");
        assertEquals(ParcelStatus.DISPATCHED, lookup.getParcel().getStatus(), "Status updated to DISPATCHED");
    }

    private static void testEngineCancelInQueueRemovesFromHeapAndBst() {
        LogiTrackEngine engine = new LogiTrackEngine();
        engine.intakeParcel(new Parcel(1001, "Alpha", "Zone-A", 2.0, PriorityLevel.STANDARD));
        engine.intakeParcel(new Parcel(1002, "Bravo", "Zone-B", 2.0, PriorityLevel.CRITICAL));
        engine.intakeParcel(new Parcel(1003, "Charlie", "Zone-C", 2.0, PriorityLevel.EXPRESS));

        OperationResult cancel = engine.removeParcel(1002);
        assertTrue(cancel.isSuccess(), "Cancelling IN_QUEUE parcel succeeds");
        assertEquals(2, engine.getTotalParcelCount(), "BST count decremented to 2");
        assertEquals(2, engine.getQueuedCount(), "Heap count decremented to 2");
        assertTrue(!engine.lookupParcel(1002).isFound(), "Cancelled 1002 must not exist in BST");

        DispatchResult next = engine.dispatchNextParcel();
        assertEquals(1003, next.getParcel().getTrackingId(), "Next dispatched parcel after cancelling 1002 must be 1003");
    }

    private static void testEngineLoadedBayGuardAndDispatchedRemoval() {
        LogiTrackEngine engine = new LogiTrackEngine();
        engine.intakeParcel(new Parcel(1101, "One", "Zone-A", 1.0, PriorityLevel.CRITICAL));
        engine.dispatchNextParcel();

        OperationResult blocked = engine.removeParcel(1101);
        assertTrue(!blocked.isSuccess(), "Cannot delete parcel currently loaded in active bay");
        assertTrue(engine.lookupParcel(1101).isFound(), "Parcel 1101 remains in BST");

        engine.forceRotateActiveBay();
        OperationResult allowed = engine.removeParcel(1101);
        assertTrue(allowed.isSuccess(), "Dispatched parcel can be removed from BST");
        assertEquals(0, engine.getTotalParcelCount(), "BST empty after removal");
    }

    private static void testModelValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel(0, "Test", "Zone-A", 1.0, PriorityLevel.STANDARD), "ID <= 0 throws");
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel(1001, "   ", "Zone-A", 1.0, PriorityLevel.STANDARD), "Blank name throws");
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel(1001, "Test", "", 1.0, PriorityLevel.STANDARD), "Blank zone throws");
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel(1001, "Test", "Zone-A", -2.5, PriorityLevel.STANDARD), "Negative weight throws");
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel(1001, "Test", "Zone-A", 1.0, null), "Null priority throws");
        assertThrows(IllegalArgumentException.class,
                () -> new DeliveryBay(0, "VAN-101"), "Bay number <= 0 throws");
    }

    private static void testEngineResetAllData() {
        LogiTrackEngine engine = new LogiTrackEngine();
        engine.seedDemoData();
        engine.dispatchNextParcel();
        assertTrue(engine.getTotalParcelCount() > 0, "Engine should have data before reset");

        engine.resetAllData();
        assertEquals(0, engine.getTotalParcelCount(), "BST count must be 0 after reset");
        assertEquals(0, engine.getQueuedCount(), "Heap count must be 0 after reset");
        assertEquals(0, engine.getLoadedInBayCount(), "Loaded bay count must be 0 after reset");
        assertEquals(0, engine.getFrontBayIndex(), "Front bay index resets to 0");
        assertEquals(3, engine.getRearBayIndex(), "Rear bay index resets to 3");
        assertEquals("VAN-101", engine.getBaySlotSnapshot()[0].getVanId(), "Slot 0 resets to VAN-101");

        // Verify resetToSampleData() reverts extra uploaded/custom parcels back to the 9 default sample parcels
        engine.intakeParcel(new Parcel(8888, "Extra Client", "Extra Item", "Zone-D", 3.5, PriorityLevel.CRITICAL));
        engine.dispatchNextParcel();
        int restored = engine.resetToSampleData();
        assertEquals(9, restored, "resetToSampleData restores 9 default parcels");
        assertEquals(9, engine.getTotalParcelCount(), "BST count reverts to 9");
        assertEquals(9, engine.getQueuedCount(), "Heap count reverts to 9");
        assertEquals(0, engine.getLoadedInBayCount(), "Bay load resets to 0");
        assertNull(engine.lookupParcel(8888).getParcel(), "Extra parcel 8888 is removed on reset");
    }

    private static void testExcelWorkbookAndCsvImport() {
        try {
            java.io.File tempXlsx = java.io.File.createTempFile("logitrack_test_", ".xlsx");
            tempXlsx.deleteOnExit();
            ExcelParcelImporter.writeSampleWorkbook(tempXlsx);

            ExcelParcelImporter.ImportPreview xlsxPreview = ExcelParcelImporter.parseFile(tempXlsx);
            assertEquals(10, xlsxPreview.getValidCount(), "Sample .xlsx must parse 10 valid parcels");
            assertEquals(0, xlsxPreview.getInvalidCount(), "Sample .xlsx must have 0 invalid rows");

            LogiTrackEngine engine = new LogiTrackEngine();
            int[] imported = engine.importParcels(xlsxPreview.extractValidParcels());
            assertEquals(10, imported[0], "All 10 parcels imported into engine");
            assertEquals(0, imported[1], "0 skipped on clean hub");
            assertEquals(10, engine.getTotalParcelCount(), "BST contains all 10 imported parcels");

            // Also verify CSV parsing with 1 valid + 1 invalid row
            java.io.File tempCsv = java.io.File.createTempFile("logitrack_test_", ".csv");
            tempCsv.deleteOnExit();
            java.nio.file.Files.writeString(tempCsv.toPath(),
                    "Tracking ID,Cargo Item,Recipient,Zone,Weight,Priority\n"
                            + "PKG-7777,Vaccine Box,City Hospital,Zone-A,2.5,URGENT\n"
                            + "bad-id,Broken,,Zone-B,-1,STANDARD\n");
            ExcelParcelImporter.ImportPreview csvPreview = ExcelParcelImporter.parseFile(tempCsv);
            assertEquals(1, csvPreview.getValidCount(), "CSV valid count");
            assertEquals(1, csvPreview.getInvalidCount(), "CSV invalid count");
            assertEquals(7777, csvPreview.extractValidParcels()[0].getTrackingId(), "Parsed PKG-7777");
        } catch (Exception ex) {
            throw new AssertionError("Excel/CSV import test failed: " + ex.getMessage(), ex);
        }
    }

    private static void testEngineManifestCacheStaysCorrect() {
        LogiTrackEngine engine = new LogiTrackEngine();
        engine.intakeParcel(new Parcel(2000, "Alpha", "Zone-A", 2.0, PriorityLevel.STANDARD));
        engine.intakeParcel(new Parcel(1000, "Bravo", "Zone-B", 3.0, PriorityLevel.STANDARD));
        assertTrue(engine.lookupParcel(1000).isFound(), "First lookup builds the manifest cache");

        engine.intakeParcel(new Parcel(1500, "Charlie", "Zone-C", 1.0, PriorityLevel.EXPRESS));
        assertEquals(1, engine.lookupParcel(1500).getBinarySearchIndex(),
                "Insert must invalidate the cache: 1500 sits at index 1 of [1000, 1500, 2000]");

        engine.removeParcel(1000);
        LookupResult removed = engine.lookupParcel(1000);
        assertTrue(!removed.isFound(), "Removed parcel is gone from the BST");
        assertEquals(-1, removed.getBinarySearchIndex(), "Delete must invalidate the cache for Binary Search too");
        assertEquals(1, engine.lookupParcel(2000).getBinarySearchIndex(), "2000 shifts to index 1 of [1500, 2000]");

        Parcel[] copy = engine.getInOrderManifest();
        ParcelMergeSort.sort(copy, SortCriteria.WEIGHT_DESC);
        assertEquals(1, engine.lookupParcel(2000).getBinarySearchIndex(),
                "Sorting a returned copy must never corrupt the cached manifest");

        engine.resetAllData();
        assertEquals(-1, engine.lookupParcel(1500).getBinarySearchIndex(), "Reset must clear the cache");
    }

    private static void testBstSkewedWorstCase() {
        ParcelBST bst = new ParcelBST();
        int n = 500;
        for (int i = 0; i < n; i++) {
            bst.insert(new Parcel(1001 + i, "P" + i, "Zone-A", 1.0, PriorityLevel.STANDARD));
        }
        assertEquals(n - 1, bst.getHeight(), "Ascending inserts build a straight line of height n-1");
        assertEquals(n, bst.searchWithMetrics(1001 + n - 1).getComparisons(), "Last key needs n comparisons");
        assertEquals(n, bst.inOrderTraversal().length, "In-order traversal still returns every node");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertNull(Object actual, String message) {
        if (actual != null) {
            throw new AssertionError(message + " (expected null, got " + actual + ")");
        }
    }

    private static void assertNotNull(Object actual, String message) {
        if (actual == null) {
            throw new AssertionError(message + " (expected non-null)");
        }
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expectedType.isInstance(thrown)) {
                return;
            }
            throw new AssertionError(message + " (expected " + expectedType.getSimpleName()
                    + ", got " + thrown.getClass().getSimpleName() + ")");
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + " to be thrown)");
    }

    private static class NamedTest {
        final String fullName;
        final String shortLabel;
        final String friendlyTitle;
        final String plainDescription;
        final Runnable body;

        NamedTest(String fullName, String shortLabel, String friendlyTitle, String plainDescription, Runnable body) {
            this.fullName = fullName;
            this.shortLabel = shortLabel;
            this.friendlyTitle = friendlyTitle;
            this.plainDescription = plainDescription;
            this.body = body;
        }
    }

    private static class SearchBench {
        final double avgNanosPerQuery;
        final double avgComparisons;

        SearchBench(double avgNanosPerQuery, double avgComparisons) {
            this.avgNanosPerQuery = avgNanosPerQuery;
            this.avgComparisons = avgComparisons;
        }
    }
}
