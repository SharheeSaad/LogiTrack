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

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Central coordination controller connecting external interfaces (CLI / Swing GUI)
 * with the three custom data structures and two core algorithms.
 *
 * <p>Uses only raw expandable arrays internally for activity log storage so no hidden
 * {@code java.util} collections exist anywhere in the operational core.</p>
 */
public class LogiTrackEngine {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int INITIAL_LOG_CAPACITY = 64;

    private final ParcelPriorityQueue priorityQueue;
    private final BayCircularQueue bayCircularQueue;
    private final ParcelBST parcelBST;

    /**
     * Parcels sorted by tracking ID, built from the BST's in-order traversal (O(n)) and reused
     * by every Binary Search. It is thrown away whenever the BST changes (insert / delete / reset),
     * so each lookup is O(log n) and the O(n) rebuild only happens after a change.
     */
    private Parcel[] sortedManifestCache;

    private int nextVanNumber;
    private String[] activityLog;
    private int logSize;

    public LogiTrackEngine() {
        this.priorityQueue = new ParcelPriorityQueue();
        this.bayCircularQueue = new BayCircularQueue(BayCircularQueue.DEFAULT_BAY_COUNT);
        this.parcelBST = new ParcelBST();
        this.nextVanNumber = 101;
        this.activityLog = new String[INITIAL_LOG_CAPACITY];
        this.logSize = 0;

        initializeBays();
    }

    private void initializeBays() {
        for (int bayNum = 1; bayNum <= bayCircularQueue.getCapacity(); bayNum++) {
            String vanId = "VAN-" + (nextVanNumber++);
            bayCircularQueue.enqueue(new DeliveryBay(bayNum, vanId));
        }
        logEvent("INIT O(1): Initialized " + bayCircularQueue.getCapacity() + " circular loading bays (VAN-101..VAN-104).");
    }

    /**
     * Stage 1 (Intake &amp; Triage): Validates uniqueness in {@link ParcelBST}, inserts into the
     * BST registry, and enqueues into {@link ParcelPriorityQueue}.
     */
    public OperationResult intakeParcel(Parcel parcel) {
        if (parcel == null) {
            return new OperationResult(false, "Cannot intake a null parcel.", null);
        }
        if (parcelBST.search(parcel.getTrackingId()) != null) {
            String duplicateMsg = "Duplicate tracking ID rejected: " + parcel.getFormattedId() + " already exists.";
            logEvent("REJECT O(log n): " + duplicateMsg);
            return new OperationResult(false, duplicateMsg, null);
        }

        parcelBST.insert(parcel);
        priorityQueue.enqueue(parcel);
        sortedManifestCache = null;

        String msg = String.format("Intook %s (%s, %s, %.2f kg) -> BST + Min-Heap [queueSize=%d]",
                parcel.getFormattedId(), parcel.getPriority(), parcel.getDestinationZone(),
                parcel.getWeightKg(), priorityQueue.getSize());
        logEvent("INTAKE O(log n): " + msg);
        return new OperationResult(true, msg, parcel);
    }

    /**
     * Stage 2 (Dispatch &amp; Bay Allocation): Dequeues the highest-priority parcel from
     * {@link ParcelPriorityQueue} and loads it into the active front {@link DeliveryBay}.
     * When the front bay reaches capacity (3/3), dispatches its batch and rotates the bay
     * in O(1) via {@link BayCircularQueue#rotateActiveBay(String)}.
     */
    public DispatchResult dispatchNextParcel() {
        if (priorityQueue.isEmpty()) {
            String msg = "No parcels waiting in priority queue to dispatch.";
            logEvent("DISPATCH IDLE: " + msg);
            return new DispatchResult(false, null, -1, null, 0, 0, false, null, new Parcel[0], msg);
        }

        DeliveryBay frontBay = bayCircularQueue.peekFront();
        if (frontBay == null) {
            String msg = "No delivery bays available in circular queue.";
            logEvent("DISPATCH ERROR: " + msg);
            return new DispatchResult(false, null, -1, null, 0, 0, false, null, new Parcel[0], msg);
        }

        Parcel parcel = priorityQueue.dequeue();
        int bayNum = frontBay.getBayNumber();
        String activeVan = frontBay.getVanId();
        int capacity = frontBay.getCapacity();

        frontBay.loadParcel(parcel);
        int loadAfter = frontBay.getCurrentLoad();

        logEvent(String.format("DISPATCH O(log n) + O(1): Dequeued %s (%s) -> loaded into Bay-%d (%s) [%d/%d].",
                parcel.getFormattedId(), parcel.getPriority(), bayNum, activeVan, loadAfter, capacity));

        if (frontBay.isFull()) {
            String replacementVan = "VAN-" + (nextVanNumber++);
            Parcel[] dispatchedBatch = bayCircularQueue.rotateActiveBay(replacementVan);
            String msg = String.format("Loaded %s (#%d) into Bay %d (%s). Bay full (3/3) \u2014 van dispatched & rotated to %s.",
                    parcel.getCargoItem(), parcel.getTrackingId(), bayNum, activeVan, replacementVan);
            logEvent(String.format("ROTATE O(1): Bay-%d (%s) dispatched %d parcels and rotated to rear as %s [frontIdx=%d, rearIdx=%d].",
                    bayNum, activeVan, dispatchedBatch.length, replacementVan,
                    bayCircularQueue.getFrontIndex(), bayCircularQueue.getRearIndex()));
            return new DispatchResult(true, parcel, bayNum, activeVan, loadAfter, capacity,
                    true, replacementVan, dispatchedBatch, msg);
        }

        String msg = String.format("Loaded %s (#%d) into Bay %d (%s) \u2014 %d of %d slots filled.",
                parcel.getCargoItem(), parcel.getTrackingId(), bayNum, activeVan, loadAfter, capacity);
        return new DispatchResult(true, parcel, bayNum, activeVan, loadAfter, capacity,
                false, null, new Parcel[0], msg);
    }

    /**
     * Manually dispatches the front bay immediately and rotates it to the rear in O(1) time.
     */
    public DispatchResult forceRotateActiveBay() {
        DeliveryBay frontBay = bayCircularQueue.peekFront();
        if (frontBay == null) {
            return new DispatchResult(false, null, -1, null, 0, 0, false, null, new Parcel[0],
                    "Cannot rotate: no bays in circular queue.");
        }
        int bayNum = frontBay.getBayNumber();
        String oldVan = frontBay.getVanId();
        int loadBefore = frontBay.getCurrentLoad();
        int capacity = frontBay.getCapacity();
        String replacementVan = "VAN-" + (nextVanNumber++);

        Parcel[] dispatchedBatch = bayCircularQueue.rotateActiveBay(replacementVan);
        String msg = String.format("Dispatched Bay %d (%s, %d/%d loaded) early \u2014 docked %s.",
                bayNum, oldVan, loadBefore, capacity, replacementVan);
        logEvent(String.format("FORCE-ROTATE O(1): %s [frontIdx=%d, rearIdx=%d]",
                msg, bayCircularQueue.getFrontIndex(), bayCircularQueue.getRearIndex()));

        return new DispatchResult(dispatchedBatch.length > 0, null, bayNum, oldVan, 0, capacity,
                true, replacementVan, dispatchedBatch, msg);
    }

    /**
     * Stage 3 (Registry &amp; Dual Lookup): finds a parcel two ways so the results can be compared:
     * <ol>
     *   <li>{@link ParcelBST#searchWithMetrics(int)}: walks the tree, O(h).</li>
     *   <li>{@link ParcelBinarySearch#search(Parcel[], int)}: halves the sorted manifest, O(log n).
     *       The manifest is cached, so the O(n) rebuild is paid only after the registry changed.</li>
     * </ol>
     */
    public LookupResult lookupParcel(int trackingId) {
        if (trackingId <= 0) {
            return new LookupResult(trackingId, null, 0, 0L, -1, 0, 0L, parcelBST.getNodeCount());
        }

        long bstStart = System.nanoTime();
        ParcelBST.BSTSearchResult bstResult = parcelBST.searchWithMetrics(trackingId);
        long bstNanos = System.nanoTime() - bstStart;

        boolean rebuilt = (sortedManifestCache == null);
        Parcel[] manifest = sortedManifest();          // O(n) only when rebuilt, otherwise O(1)

        long bsStart = System.nanoTime();
        SearchResult bsResult = ParcelBinarySearch.search(manifest, trackingId);
        long bsNanos = System.nanoTime() - bsStart;

        LookupResult result = new LookupResult(trackingId, bstResult.getParcel(),
                bstResult.getComparisons(), bstNanos,
                bsResult.getIndex(), bsResult.getComparisons(), bsNanos, manifest.length);
        logEvent("LOOKUP: " + result.getSummary()
                + (rebuilt ? " [manifest rebuilt: O(n) once]" : " [cached manifest]"));
        return result;
    }

    /** Returns the cached sorted manifest, building it from the BST if the cache is empty. */
    private Parcel[] sortedManifest() {
        if (sortedManifestCache == null) {
            sortedManifestCache = parcelBST.inOrderTraversal();
        }
        return sortedManifestCache;
    }

    /**
     * Cancels or removes a parcel record cleanly:
     * <ul>
     *   <li>{@link ParcelStatus#IN_QUEUE}: removes from both {@link ParcelPriorityQueue} and {@link ParcelBST}.</li>
     *   <li>{@link ParcelStatus#DISPATCHED}: removes from {@link ParcelBST}.</li>
     *   <li>{@link ParcelStatus#LOADED_IN_BAY}: refuses removal until the active bay is dispatched/rotated.</li>
     * </ul>
     */
    public OperationResult removeParcel(int trackingId) {
        if (trackingId <= 0) {
            return new OperationResult(false, "Invalid tracking ID: " + trackingId, null);
        }
        Parcel target = parcelBST.search(trackingId);
        if (target == null) {
            String msg = "Cannot remove PKG-" + trackingId + ": not found in BST registry.";
            logEvent("REMOVE MISS O(log n): " + msg);
            return new OperationResult(false, msg, null);
        }

        if (target.getStatus() == ParcelStatus.LOADED_IN_BAY) {
            String msg = "Cannot cancel " + target.getFormattedId()
                    + " while loaded in an active delivery bay; dispatch or rotate bay first.";
            logEvent("REMOVE BLOCKED: " + msg);
            return new OperationResult(false, msg, target);
        }

        if (target.getStatus() == ParcelStatus.IN_QUEUE) {
            priorityQueue.removeByTrackingId(trackingId);
        }

        parcelBST.delete(trackingId);
        sortedManifestCache = null;
        String action = target.getStatus() == ParcelStatus.IN_QUEUE
                ? "Cancelled IN_QUEUE parcel (removed from Heap + BST)"
                : "Removed DISPATCHED parcel from BST";
        String msg = action + ": " + target.getFormattedId();
        logEvent("DELETE O(log n): " + msg);
        return new OperationResult(true, msg, target);
    }

    /**
     * Stage 4 (Manifest Sorting): Extracts the live registry and sorts via {@link ParcelMergeSort}.
     */
    public ManifestResult getSortedManifest(SortCriteria criteria) {
        if (criteria == null) {
            throw new IllegalArgumentException("SortCriteria must not be null.");
        }
        Parcel[] manifest = getInOrderManifest();
        long start = System.nanoTime();
        ParcelMergeSort.sort(manifest, criteria);
        long elapsed = System.nanoTime() - start;

        logEvent(String.format("MERGESORT O(n log n): Sorted %d manifest records by %s in %.4f ms.",
                manifest.length, criteria.name(), elapsed / 1_000_000.0));
        return new ManifestResult(manifest, criteria, elapsed);
    }

    /**
     * Sorts the manifest by {@code criteria} while strictly preserving priority order
     * across equal keys by pre-ordering by {@link SortCriteria#PRIORITY_ORDER} before
     * running stable {@link ParcelMergeSort}.
     */
    public ManifestResult getPriorityPreservingManifest(SortCriteria criteria) {
        if (criteria == null) {
            throw new IllegalArgumentException("SortCriteria must not be null.");
        }
        Parcel[] manifest = getInOrderManifest();
        long start = System.nanoTime();
        ParcelMergeSort.sort(manifest, SortCriteria.PRIORITY_ORDER);
        if (criteria != SortCriteria.PRIORITY_ORDER) {
            ParcelMergeSort.sort(manifest, criteria);
        }
        long elapsed = System.nanoTime() - start;

        logEvent(String.format("MERGESORT (Priority-Preserving) O(n log n): Sorted %d records by %s in %.4f ms.",
                manifest.length, criteria.name(), elapsed / 1_000_000.0));
        return new ManifestResult(manifest, criteria, elapsed);
    }

    /**
     * Pre-loads 9 realistic shipments with balanced tracking IDs
     * ({@code 5000, 3000, 7000, 2000, 4000, 6000, 8000, 1500, 6500}) and mixed urgency tiers
     * so the initial BST renders symmetrically and demonstrates priority overtaking.
     *
     * @return number of demo parcels successfully added (skips any duplicate IDs safely)
     */
    public int seedDemoData() {
        Parcel[] demoParcels = {
                new Parcel(5000, "Amina Rahman", "Apparel", "Zone-B", 4.20, PriorityLevel.STANDARD),
                new Parcel(3000, "Dr. Tariq Hasan", "Medical Supplies", "Zone-A", 1.80, PriorityLevel.CRITICAL),
                new Parcel(7000, "Nadia Islam", "Electronics", "Zone-C", 6.50, PriorityLevel.EXPRESS),
                new Parcel(2000, "Kamrul Chowdhury", "Documents", "Zone-A", 2.40, PriorityLevel.STANDARD),
                new Parcel(4000, "Square Hospital", "Cold-Chain Serum", "Zone-A", 0.95, PriorityLevel.CRITICAL),
                new Parcel(6000, "Rafiul Karim", "Hardware Kit", "Zone-D", 8.10, PriorityLevel.STANDARD),
                new Parcel(8000, "Farhana Ahmed", "Server Blade", "Zone-B", 3.15, PriorityLevel.EXPRESS),
                new Parcel(1500, "City Lab Diagnostics", "Lab Diagnostics", "Zone-C", 1.25, PriorityLevel.CRITICAL),
                new Parcel(6500, "Zayed Mahmud", "Courier Pouch", "Zone-B", 5.00, PriorityLevel.EXPRESS)
        };

        int added = 0;
        for (int i = 0; i < demoParcels.length; i++) {
            OperationResult result = intakeParcel(demoParcels[i]);
            if (result.isSuccess()) {
                added++;
            }
        }
        logEvent("DEMO SEED: Loaded " + added + " balanced demo parcels (BST height=" + parcelBST.getHeight() + ").");
        return added;
    }

    /**
     * Clears all staged, loaded, and indexed parcels, resets delivery bays to VAN-101..VAN-104,
     * and resets the activity log cleanly.
     */
    public void resetAllData() {
        priorityQueue.clear();
        bayCircularQueue.clear();
        parcelBST.clear();
        sortedManifestCache = null;
        nextVanNumber = 101;
        activityLog = new String[INITIAL_LOG_CAPACITY];
        logSize = 0;
        initializeBays();
        logEvent("RESET: Cleared all parcels and reset bays to VAN-101..VAN-104.");
    }

    /**
     * Clears all current parcels (including uploaded/custom entries), resets bays
     * to VAN-101..VAN-104, and restores the default balanced sample dataset.
     *
     * @return number of sample parcels restored
     */
    public int resetToSampleData() {
        resetAllData();
        int restored = seedDemoData();
        logEvent("RESET TO SAMPLE: Restored " + restored + " default sample parcels.");
        return restored;
    }

    /**
     * Bulk-intakes an array of parcels (e.g. parsed from an Excel sheet), returning
     * how many succeeded vs skipped due to duplicates or null entries.
     */
    public int[] importParcels(Parcel[] parcels) {
        if (parcels == null) {
            return new int[]{0, 0};
        }
        int imported = 0;
        int skipped = 0;
        for (int i = 0; i < parcels.length; i++) {
            OperationResult res = intakeParcel(parcels[i]);
            if (res.isSuccess()) {
                imported++;
            } else {
                skipped++;
            }
        }
        logEvent(String.format("EXCEL IMPORT: Imported %d parcel(s) (%d skipped/duplicate).", imported, skipped));
        return new int[]{imported, skipped};
    }

    /**
     * Suggests the next unused 4-digit tracking ID starting from 1001.
     */
    public int suggestNextTrackingId() {
        int candidate = 1001 + parcelBST.getNodeCount() * 13;
        while (parcelBST.search(candidate) != null) {
            candidate++;
        }
        return candidate;
    }

    public Parcel[] getQueueSnapshot() {
        return priorityQueue.getOrderedSnapshot();
    }

    public DeliveryBay[] getBaySlotSnapshot() {
        return bayCircularQueue.getSlotSnapshot();
    }

    public DeliveryBay[] getBayLogicalOrder() {
        return bayCircularQueue.getLogicalOrderSnapshot();
    }

    public int getFrontBayIndex() {
        return bayCircularQueue.getFrontIndex();
    }

    public int getRearBayIndex() {
        return bayCircularQueue.getRearIndex();
    }

    /** Returns a copy of the manifest sorted by tracking ID, safe for callers to modify or re-sort. */
    public Parcel[] getInOrderManifest() {
        Parcel[] cached = sortedManifest();
        Parcel[] copy = new Parcel[cached.length];
        System.arraycopy(cached, 0, copy, 0, cached.length);
        return copy;
    }

    public ParcelBST.BSTNode getBSTRoot() {
        return parcelBST.getRoot();
    }

    public int getTotalParcelCount() {
        return parcelBST.getNodeCount();
    }

    public int getQueuedCount() {
        return priorityQueue.getSize();
    }

    /**
     * Returns total parcels currently loaded inside all active delivery bays.
     */
    public int getLoadedInBayCount() {
        int sum = 0;
        DeliveryBay[] slots = bayCircularQueue.getSlotSnapshot();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) {
                sum += slots[i].getCurrentLoad();
            }
        }
        return sum;
    }

    /**
     * Returns total indexed parcels already dispatched out of the hub.
     */
    public int getDispatchedCount() {
        int count = getTotalParcelCount() - getQueuedCount() - getLoadedInBayCount();
        return count < 0 ? 0 : count;
    }

    /**
     * Returns a plain-English live status, including bay and van identifiers when loaded.
     */
    public String getParcelFriendlyStatus(Parcel parcel) {
        if (parcel == null) {
            return "";
        }
        if (parcel.getStatus() == ParcelStatus.LOADED_IN_BAY) {
            DeliveryBay bay = findBayHolding(parcel);
            if (bay != null) {
                return "In Bay " + bay.getBayNumber() + " (" + bay.getVanId() + ")";
            }
        }
        return parcel.getStatus().getFriendlyLabel();
    }

    /** Scans the (at most 4) bays for the one currently holding {@code parcel}; null if none. */
    private DeliveryBay findBayHolding(Parcel parcel) {
        DeliveryBay[] slots = bayCircularQueue.getSlotSnapshot();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                continue;
            }
            Parcel[] loaded = slots[i].getLoadedParcelsSnapshot();
            for (int j = 0; j < loaded.length; j++) {
                if (loaded[j].getTrackingId() == parcel.getTrackingId()) {
                    return slots[i];
                }
            }
        }
        return null;
    }

    /**
     * Returns a summary of the currently active front loading bay.
     */
    public String getActiveBaySummary() {
        DeliveryBay bay = bayCircularQueue.peekFront();
        if (bay == null) {
            return "No active bay";
        }
        return "Bay " + bay.getBayNumber() + " (" + bay.getVanId() + ") \u2014 "
                + bay.getCurrentLoad() + "/" + bay.getCapacity();
    }

    public int getBSTHeight() {
        return parcelBST.getHeight();
    }

    public String[] getActivityLog() {
        String[] snapshot = new String[logSize];
        for (int i = 0; i < logSize; i++) {
            snapshot[i] = activityLog[i];
        }
        return snapshot;
    }

    private void logEvent(String entry) {
        if (logSize == activityLog.length) {
            String[] expanded = new String[activityLog.length * 2];
            for (int i = 0; i < logSize; i++) {
                expanded[i] = activityLog[i];
            }
            activityLog = expanded;
        }
        String timestamp = LocalTime.now().format(TIME_FORMAT);
        activityLog[logSize++] = "[" + timestamp + "] " + entry;
    }
}
