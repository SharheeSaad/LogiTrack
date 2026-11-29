package com.logitrack.test;

import com.logitrack.engine.DiagnosticsService;

/**
 * CLI empirical performance benchmark runner measuring execution times across
 * N = 100, 1,000, 10,000, and 100,000 synthetic parcels using {@code System.nanoTime()}.
 */
public class BenchmarkRunner {

    public static void main(String[] args) {
        System.out.println("=== LogiTrack Empirical Big-O Benchmark Runner ===");
        System.out.println("Warming up JVM JIT compiler...");

        DiagnosticsService.BenchmarkSample[] samples =
                DiagnosticsService.runComplexityBenchmarks(DiagnosticsService.DEFAULT_BENCHMARK_SIZES);

        System.out.println();
        System.out.printf("%-10s | %-15s | %-18s | %-16s | %-16s | %-14s%n",
                "N", "MergeSort (ms)", "BinarySearch (ns)", "Avg BS Steps", "PQ Heapify (ms)", "BST Search (ns)");
        System.out.println("-----------+-----------------+--------------------+------------------+------------------+----------------");

        for (DiagnosticsService.BenchmarkSample sample : samples) {
            System.out.printf("%-10d | %-15.4f | %-18.1f | %-16.2f | %-16.4f | %-14.1f%n",
                    sample.getDatasetSize(),
                    sample.getMergeSortMs(),
                    sample.getBinarySearchNanos(),
                    sample.getAvgBinarySearchSteps(),
                    sample.getPriorityQueueMs(),
                    sample.getBstSearchNanos());
        }
    }
}
