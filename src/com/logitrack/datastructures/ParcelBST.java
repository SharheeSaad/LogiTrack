package com.logitrack.datastructures;

import com.logitrack.model.Parcel;

/**
 * Data Structure 3 of 3: Custom Pointer-Based Binary Search Tree (BST).
 *
 * <p>Acts as the master live tracking directory keyed by {@code trackingId}.
 * Supports recursive insertion (rejecting duplicate IDs), search with step metrics,
 * standard 3-case deletion (leaf, single child, two children via In-Order Successor),
 * and O(n) sorted in-order traversal into a raw {@code Parcel[]} array.</p>
 */
public class ParcelBST {

    /**
     * Custom node pointer element for the Binary Search Tree.
     */
    public static class BSTNode {
        private Parcel data;
        private BSTNode left;
        private BSTNode right;

        BSTNode(Parcel data) {
            this.data = data;
        }

        public Parcel getData() {
            return data;
        }

        public BSTNode getLeft() {
            return left;
        }

        public BSTNode getRight() {
            return right;
        }
    }

    /**
     * Diagnostic lookup response carrying both the found parcel and comparison count.
     */
    public static class BSTSearchResult {
        private final Parcel parcel;
        private final int comparisons;

        BSTSearchResult(Parcel parcel, int comparisons) {
            this.parcel = parcel;
            this.comparisons = comparisons;
        }

        public Parcel getParcel() {
            return parcel;
        }

        public boolean isFound() {
            return parcel != null;
        }

        public int getComparisons() {
            return comparisons;
        }
    }

    private BSTNode root;
    private int nodeCount;

    public ParcelBST() {
        this.root = null;
        this.nodeCount = 0;
    }

    /**
     * Inserts a parcel into the BST keyed on {@code trackingId}.
     * Rejects duplicate tracking IDs cleanly without modifying the tree.
     *
     * @param parcel non-null parcel to insert
     * @return true if inserted; false if a parcel with the same trackingId already exists
     */
    public boolean insert(Parcel parcel) {
        if (parcel == null) {
            throw new IllegalArgumentException("Cannot insert a null parcel into BST.");
        }
        boolean[] inserted = {false};
        root = insertRecursive(root, parcel, inserted);
        if (inserted[0]) {
            nodeCount++;
        }
        return inserted[0];
    }

    private BSTNode insertRecursive(BSTNode node, Parcel parcel, boolean[] inserted) {
        if (node == null) {
            inserted[0] = true;
            return new BSTNode(parcel);
        }
        int id = parcel.getTrackingId();
        int currentId = node.data.getTrackingId();
        if (id < currentId) {
            node.left = insertRecursive(node.left, parcel, inserted);
        } else if (id > currentId) {
            node.right = insertRecursive(node.right, parcel, inserted);
        } else {
            // Duplicate tracking ID rejected cleanly.
            inserted[0] = false;
        }
        return node;
    }

    /**
     * Searches the BST for {@code trackingId} in O(h) time (O(log n) average).
     *
     * @param trackingId tracking ID to look up
     * @return matching {@link Parcel}, or {@code null} if not found
     */
    public Parcel search(int trackingId) {
        return searchWithMetrics(trackingId).getParcel();
    }

    /**
     * Searches the BST while counting exact node comparisons executed.
     */
    public BSTSearchResult searchWithMetrics(int trackingId) {
        if (trackingId <= 0) {
            return new BSTSearchResult(null, 0);
        }
        int[] comparisons = {0};
        Parcel found = searchRecursive(root, trackingId, comparisons);
        return new BSTSearchResult(found, comparisons[0]);
    }

    private Parcel searchRecursive(BSTNode node, int trackingId, int[] comparisons) {
        if (node == null) {
            return null;
        }
        comparisons[0]++;
        int currentId = node.data.getTrackingId();
        if (trackingId == currentId) {
            return node.data;
        }
        if (trackingId < currentId) {
            return searchRecursive(node.left, trackingId, comparisons);
        }
        return searchRecursive(node.right, trackingId, comparisons);
    }

    /**
     * Deletes the node matching {@code trackingId} across all 3 standard BST deletion cases:
     * (1) leaf node, (2) single-child node, and (3) two-child node using In-Order Successor.
     *
     * @param trackingId target tracking key
     * @return true if found and deleted; false if not present
     */
    public boolean delete(int trackingId) {
        if (trackingId <= 0 || root == null) {
            return false;
        }
        boolean[] deleted = {false};
        root = deleteRecursive(root, trackingId, deleted);
        if (deleted[0]) {
            nodeCount--;
        }
        return deleted[0];
    }

    private BSTNode deleteRecursive(BSTNode node, int trackingId, boolean[] deleted) {
        if (node == null) {
            return null;
        }
        int currentId = node.data.getTrackingId();
        if (trackingId < currentId) {
            node.left = deleteRecursive(node.left, trackingId, deleted);
        } else if (trackingId > currentId) {
            node.right = deleteRecursive(node.right, trackingId, deleted);
        } else {
            deleted[0] = true;
            // Case 1: Leaf node
            if (node.left == null && node.right == null) {
                return null;
            }
            // Case 2: Single-child node
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            // Case 3: Two children — replace with In-Order Successor (minimum in right subtree)
            BSTNode successor = findMin(node.right);
            node.data = successor.data;
            boolean[] successorDeleted = {false};
            node.right = deleteRecursive(node.right, successor.data.getTrackingId(), successorDeleted);
        }
        return node;
    }

    private BSTNode findMin(BSTNode node) {
        BSTNode current = node;
        while (current.left != null) {
            current = current.left;
        }
        return current;
    }

    /**
     * Returns all parcels sorted in ascending {@code trackingId} order via O(n)
     * left -> root -> right traversal.
     */
    public Parcel[] inOrderTraversal() {
        Parcel[] result = new Parcel[nodeCount];
        int[] idx = {0};
        inOrderRecursive(root, result, idx);
        return result;
    }

    private void inOrderRecursive(BSTNode node, Parcel[] result, int[] idx) {
        if (node == null) {
            return;
        }
        inOrderRecursive(node.left, result, idx);
        result[idx[0]++] = node.data;
        inOrderRecursive(node.right, result, idx);
    }

    public int getNodeCount() {
        return nodeCount;
    }

    public boolean isEmpty() {
        return nodeCount == 0;
    }

    /**
     * Removes all nodes from the Binary Search Tree.
     */
    public void clear() {
        root = null;
        nodeCount = 0;
    }

    /**
     * Returns the height of the tree in edges (-1 for empty, 0 for single root node).
     */
    public int getHeight() {
        return computeHeight(root);
    }

    private int computeHeight(BSTNode node) {
        if (node == null) {
            return -1;
        }
        int leftHeight = computeHeight(node.left);
        int rightHeight = computeHeight(node.right);
        return 1 + (leftHeight > rightHeight ? leftHeight : rightHeight);
    }

    /**
     * Exposes root node read-only for visualization renderers.
     */
    public BSTNode getRoot() {
        return root;
    }
}
