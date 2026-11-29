package com.logitrack.test;

import com.logitrack.engine.DiagnosticsService;

/**
 * Self-contained CLI runner for the LogiTrack automated verification suite.
 */
public class LogiTrackTestSuite {

    public static void main(String[] args) {
        System.out.println("=== Running LogiTrack Automated Test Suite ===");
        DiagnosticsService.TestCaseResult[] results = DiagnosticsService.runAllVerificationTests();

        int passed = 0;
        int failed = 0;
        for (DiagnosticsService.TestCaseResult result : results) {
            if (result.isPassed()) {
                passed++;
                System.out.println("[PASS] " + result.getName());
            } else {
                failed++;
                System.out.println("[FAIL] " + result.getName() + " -> " + result.getDetail());
            }
        }

        System.out.printf("%nTest Summary: %d passed, %d failed (Total: %d)%n",
                passed, failed, passed + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
