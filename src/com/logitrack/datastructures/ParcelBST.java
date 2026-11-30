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
     * Inserts a parcel, keyed on {@code trackingId}. Walks down one root-to-leaf path: O(h).
     * Duplicate tracking IDs are rejected and the tree is left unchanged.
     *
     * @param parcel non-null parcel to insert
     * @return true if inserted; false if the tracking ID already exists
     */
    public boolean insert(Parcel parcel) {
        if (parcel == null) {
            throw new IllegalArgumentException("Cannot insert a null parcel into BST.");
        }
        BSTNode newNode = new BSTNode(parcel);
        if (root == null) {
            root = newNode;
            nodeCount++;
            return true;
        }

        int id = parcel.getTrackingId();
        BSTNode current = root;
        while (true) {
            int currentId = current.data.getTrackingId();
            if (id == currentId) {
                return false;                       // duplicate key
            }
            if (id < currentId) {
                if (current.left == null) {
                    current.left = newNode;
                    break;
                }
                current = current.left;
            } else {
                if (current.right == null) {
                    current.right = newNode;
                    break;
                }
                current = current.right;
            }
        }
        nodeCount++;
        return true;
    }

    /**
     * Searches the BST for {@code trackingId} in O(h) time (O(log n) when the tree is balanced).
     *
     * @return the matching {@link Parcel}, or {@code null} if not found
     */
    public Parcel search(int trackingId) {
        return searchWithMetrics(trackingId).getParcel();
    }

    /**
     * Same as {@link #search(int)} but also counts how many nodes were compared,
     * so the GUI and benchmarks can show the real step count.
     */
    public BSTSearchResult searchWithMetrics(int trackingId) {
        int comparisons = 0;
        BSTNode current = root;
        while (current != null) {
            comparisons++;
            int currentId = current.data.getTrackingId();
            if (trackingId == currentId) {
                return new BSTSearchResult(current.data, comparisons);
            }
            current = (trackingId < currentId) ? current.left : current.right;
        }
        return new BSTSearchResult(null, comparisons);
    }

    /**
     * Deletes the node matching {@code trackingId}, handling the 3 standard cases:
     * (1) leaf, (2) one child, (3) two children (replace with the in-order successor).
     *
     * @return true if found and deleted; false if not present
     */
    public boolean delete(int trackingId) {
        if (search(trackingId) == null) {
            return false;
        }
        root = deleteNode(root, trackingId);
        nodeCount--;
        return true;
    }

    /** Removes {@code trackingId} from the subtree at {@code node}; returns the new subtree root. */
    private BSTNode deleteNode(BSTNode node, int trackingId) {
        int currentId = node.data.getTrackingId();
        if (trackingId < currentId) {
            node.left = deleteNode(node.left, trackingId);
            return node;
        }
        if (trackingId > currentId) {
            node.right = deleteNode(node.right, trackingId);
            return node;
        }

        // Found the node to delete.
        if (node.left == null) {
            return node.right;                      // case 1 (leaf) and case 2 (right child only)
        }
        if (node.right == null) {
            return node.left;                       // case 2 (left child only)
        }
        BSTNode successor = findMin(node.right);    // case 3: smallest key in right subtree
        node.data = successor.data;
        node.right = deleteNode(node.right, successor.data.getTrackingId());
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
