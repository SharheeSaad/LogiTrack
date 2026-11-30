import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

/**
 * Cross-platform single-file launcher for LogiTrack (Windows, Linux, macOS).
 * Run with JDK 21+:
 *   java LogiTrack.java
 *   java LogiTrack.java [build|gui|cli|test|benchmark|clean]
 */
public class LogiTrack {

    private static final Path ROOT = Paths.get("").toAbsolutePath();
    private static final Path OUT_DIR = ROOT.resolve("out");
    private static final boolean IS_WINDOWS = System.getProperty("os.name", "")
            .toLowerCase().contains("win");

    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            int code = dispatchAction(args[0].trim().toLowerCase());
            System.exit(code);
        }

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                printMenu();
                System.out.print("Select an option [0-6]: ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                if ("0".equals(choice) || "q".equalsIgnoreCase(choice) || "exit".equalsIgnoreCase(choice)) {
                    System.out.println("Bye.");
                    break;
                }
                System.out.println();
                int code = dispatchMenuChoice(choice);
                if (code != 0) {
                    System.out.println("\n[Exited with code " + code + "]");
                }
                System.out.println();
            }
        }
    }

    private static void printMenu() {
        System.out.println("========================================");
        System.out.println("   LogiTrack Cross-Platform Launcher");
        System.out.println("========================================");
        System.out.println("  1. Build (compile src + test -> out/)");
        System.out.println("  2. Run Swing GUI");
        System.out.println("  3. Run CLI Demo (--cli)");
        System.out.println("  4. Run Verification Tests (19 tests)");
        System.out.println("  5. Run Benchmarks (N = 100 .. 100,000)");
        System.out.println("  6. Clean (delete out/)");
        System.out.println("  0. Exit");
        System.out.println("----------------------------------------");
    }

    private static int dispatchMenuChoice(String choice) throws IOException, InterruptedException {
        return switch (choice) {
            case "1" -> build();
            case "2" -> buildAndRun("com.logitrack.Main");
            case "3" -> buildAndRun("com.logitrack.Main", "--cli");
            case "4" -> buildAndRun("com.logitrack.test.LogiTrackTestSuite");
            case "5" -> buildAndRun("com.logitrack.test.BenchmarkRunner");
            case "6" -> clean();
            default -> {
                System.out.println("Invalid option: " + choice);
                yield 1;
            }
        };
    }

    private static int dispatchAction(String action) throws IOException, InterruptedException {
        return switch (action) {
            case "build" -> build();
            case "gui" -> buildAndRun("com.logitrack.Main");
            case "cli" -> buildAndRun("com.logitrack.Main", "--cli");
            case "test", "tests" -> buildAndRun("com.logitrack.test.LogiTrackTestSuite");
            case "benchmark", "bench" -> buildAndRun("com.logitrack.test.BenchmarkRunner");
            case "clean" -> clean();
            default -> {
                System.out.println("Usage: java LogiTrack.java [build|gui|cli|test|benchmark|clean]");
                yield 1;
            }
        };
    }

    private static int build() throws IOException, InterruptedException {
        cleanQuietly();
        Files.createDirectories(OUT_DIR);

        List<String> sources = new ArrayList<>();
        collectJavaFiles(ROOT.resolve("src"), sources);
        collectJavaFiles(ROOT.resolve("test"), sources);
        if (sources.isEmpty()) {
            System.err.println("No .java files found under src/ or test/.");
            return 1;
        }

        List<String> cmd = new ArrayList<>();
        cmd.add(resolveJdkTool("javac"));
        cmd.add("-encoding");
        cmd.add("UTF-8");
        cmd.add("-d");
        cmd.add(OUT_DIR.toString());
        cmd.addAll(sources);

        int exit = new ProcessBuilder(cmd).directory(ROOT.toFile()).inheritIO().start().waitFor();
        if (exit == 0) {
            System.out.println("Compiled " + sources.size() + " Java source files into " + OUT_DIR);
        }
        return exit;
    }

    private static int buildAndRun(String mainClass, String... extraArgs)
            throws IOException, InterruptedException {
        int buildExit = build();
        if (buildExit != 0) {
            return buildExit;
        }
        List<String> cmd = new ArrayList<>();
        cmd.add(resolveJdkTool("java"));
        cmd.add("-cp");
        cmd.add(OUT_DIR.toString());
        cmd.add(mainClass);
        for (String arg : extraArgs) {
            cmd.add(arg);
        }
        return new ProcessBuilder(cmd).directory(ROOT.toFile()).inheritIO().start().waitFor();
    }

    private static int clean() throws IOException {
        if (!Files.exists(OUT_DIR)) {
            System.out.println("out/ does not exist (already clean).");
            return 0;
        }
        cleanQuietly();
        System.out.println("Removed " + OUT_DIR);
        return 0;
    }

    private static void cleanQuietly() throws IOException {
        if (!Files.exists(OUT_DIR)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(OUT_DIR)) {
            walk.sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);
        }
    }

    private static void collectJavaFiles(Path dir, List<String> out) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                .sorted()
                .map(Path::toString)
                .forEach(out::add);
        }
    }

    private static String resolveJdkTool(String toolName) {
        String exe = IS_WINDOWS ? toolName + ".exe" : toolName;
        String javaHome = System.getProperty("java.home");
        if (javaHome != null) {
            Path candidate = Paths.get(javaHome, "bin", exe);
            if (Files.isExecutable(candidate)) {
                return candidate.toString();
            }
        }
        return exe;
    }
}
