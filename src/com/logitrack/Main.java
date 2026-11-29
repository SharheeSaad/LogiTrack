package com.logitrack;

import com.logitrack.algorithms.SortCriteria;
import com.logitrack.engine.DispatchResult;
import com.logitrack.engine.LogiTrackEngine;
import com.logitrack.engine.LookupResult;
import com.logitrack.engine.ManifestResult;
import com.logitrack.engine.OperationResult;
import com.logitrack.model.DeliveryBay;
import com.logitrack.model.Parcel;
import com.logitrack.ui.MainDashboard;

import javax.swing.SwingUtilities;

/**
 * Application entry point for LogiTrack.
 * Launches the Swing Desktop Dashboard by default, or runs the 4-stage console verification
 * pipeline when invoked with {@code --cli}.
 */
public class Main {

    public static void main(String[] args) {
        if (args != null && args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            runConsolePipeline();
            return;
        }
        SwingUtilities.invokeLater(() -> {
            MainDashboard dashboard = new MainDashboard();
            dashboard.setVisible(true);
        });
    }

    private static void runConsolePipeline() {
        LogiTrackEngine engine = new LogiTrackEngine();

        System.out.println("=== LogiTrack: Smart Parcel Hub & Dynamic Dispatch Engine ===");
        int seeded = engine.seedDemoData();
        System.out.printf("Seeded %d balanced parcels | BST count=%d, height=%d, queued=%d%n%n",
                seeded, engine.getTotalParcelCount(), engine.getBSTHeight(), engine.getQueuedCount());

        System.out.println("--- Stage 1: Priority Queue Snapshot (CRITICAL -> EXPRESS -> STANDARD, FIFO) ---");
        Parcel[] queueSnapshot = engine.getQueueSnapshot();
        for (int i = 0; i < queueSnapshot.length; i++) {
            System.out.println("  " + (i + 1) + ". " + queueSnapshot[i]);
        }

        System.out.println("\n--- Stage 2: Dispatching 4 Parcels (Fills Bay-1 [3/3] -> Rotates in O(1) -> Starts Bay-2) ---");
        for (int i = 0; i < 4; i++) {
            DispatchResult dispatch = engine.dispatchNextParcel();
            System.out.println("  " + dispatch.getMessage());
        }

        printBays(engine);

        System.out.println("\n--- Cancellation Check: Removing IN_QUEUE Parcel PKG-6000 (Heap + BST) ---");
        OperationResult cancelResult = engine.removeParcel(6000);
        System.out.println("  " + cancelResult.getMessage());

        System.out.println("\n--- Stage 3: Dual Lookup (BST Search vs Binary Search over In-Order Manifest) ---");
        LookupResult foundLookup = engine.lookupParcel(4000);
        LookupResult missingLookup = engine.lookupParcel(9999);
        System.out.println("  " + foundLookup.getSummary());
        System.out.println("  " + missingLookup.getSummary());

        System.out.println("\n--- Stage 4: MergeSort Manifest by WEIGHT_ASC (Priority-Preserving Stability) ---");
        ManifestResult sorted = engine.getPriorityPreservingManifest(SortCriteria.WEIGHT_ASC);
        System.out.printf("  Sorted %d parcels in %.4f ms:%n", sorted.getParcels().length, sorted.getElapsedMillis());
        for (Parcel p : sorted.getParcels()) {
            System.out.println("  " + p);
        }
    }

    private static void printBays(LogiTrackEngine engine) {
        System.out.printf("  Circular Bay Pointers -> front=%d, rear=%d%n",
                engine.getFrontBayIndex(), engine.getRearBayIndex());
        DeliveryBay[] slots = engine.getBaySlotSnapshot();
        for (int i = 0; i < slots.length; i++) {
            String marker = "";
            if (i == engine.getFrontBayIndex()) {
                marker += " [FRONT]";
            }
            if (i == engine.getRearBayIndex()) {
                marker += " [REAR]";
            }
            System.out.println("  Slot " + i + ": " + slots[i] + marker);
        }
    }
}
