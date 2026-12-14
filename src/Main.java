import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * CS311 Term 261 - Project Option 3: Emergency Medical Supply Allocation System.
 *
 * Usage (after compiling into "out"):
 *   java -cp out Main                       interactive menu (manual input, file, sample, ...)
 *   java -cp out Main --sample              run the sample input from the project sheet
 *   java -cp out Main data/sample.txt       run all methods on an input file
 *   java -cp out Main --manual              type the input with the keyboard
 *   java -cp out Main --random 30 [seed]    run on a random instance with n packages
 *   java -cp out Main --validate            correctness tests vs exhaustive enumeration
 *   java -cp out Main --benchmark           experiments; CSV files go to results/
 *   java -cp out Main --help                show this help
 */
public final class Main {

    private static final int WARMUPS = 5;
    private static final int REPEATS = 5;
    private static final long LARGE_TABLE_CELLS = 10_000_000L;   // ~40 MB DP table

    public static void main(String[] args) throws Exception {
        // Branch and Bound is recursive (depth up to n). A larger thread stack
        // lets it handle large inputs without StackOverflowError.
        Thread worker = new Thread(null, () -> {
            try {
                run(args);
            } catch (Exception | OutOfMemoryError e) {
                System.err.println("Error: " + e.getMessage());
            }
        }, "main-worker", 1L << 28);
        worker.start();
        worker.join();
    }

    private static void run(String[] args) throws Exception {
        if (args.length == 0) {
            menu(new Scanner(System.in));       // no arguments -> interactive menu
            return;
        }
        switch (args[0]) {
            case "--help":
            case "-h":
                printHelp();
                break;
            case "--sample":
                solveAndReport(ProblemInstance.sample());
                break;
            case "--manual":
                solveAndReport(InputReader.fromKeyboard(new Scanner(System.in)));
                break;
            case "--random": {
                int n = args.length > 1 ? Integer.parseInt(args[1]) : 20;
                long seed = args.length > 2 ? Long.parseLong(args[2]) : System.currentTimeMillis();
                System.out.println("Random instance: n = " + n + ", seed = " + seed
                        + " (weights 1..50, scores 1..100, W = 50% of total weight)");
                System.out.println();
                solveAndReport(ProblemInstance.random(n, 50, 100, 0.5, seed));
                break;
            }
            case "--validate":
                Validator.runAll(1000, 12345L);
                break;
            case "--benchmark":
                Benchmark.runAll("results");
                break;
            default:
                solveAndReport(InputReader.fromFile(args[0]));
        }
    }

    /** Interactive menu shown when the program is started without arguments (e.g. from an IDE). */
    private static void menu(Scanner sc) {
        while (true) {
            System.out.println("==============================================");
            System.out.println(" Emergency Medical Supply Allocation System");
            System.out.println("==============================================");
            System.out.println(" 1) Enter packages manually");
            System.out.println(" 2) Load packages from a file");
            System.out.println(" 3) Run the sample input (project sheet)");
            System.out.println(" 4) Generate a random input");
            System.out.println(" 5) Run correctness validation");
            System.out.println(" 6) Run benchmark experiments");
            System.out.println(" 0) Exit");
            System.out.print("Choose an option: ");
            if (!sc.hasNextLine()) {
                return;
            }
            String choice = sc.nextLine().trim();
            System.out.println();
            try {
                switch (choice) {
                    case "1":
                        solveAndReport(InputReader.fromKeyboard(sc));
                        break;
                    case "2": {
                        System.out.print("File path [data/sample.txt]: ");
                        String path = sc.nextLine().trim();
                        solveAndReport(InputReader.fromFile(path.isEmpty() ? "data/sample.txt" : path));
                        break;
                    }
                    case "3":
                        solveAndReport(ProblemInstance.sample());
                        break;
                    case "4": {
                        System.out.print("Number of packages [20]: ");
                        String t = sc.nextLine().trim();
                        int n = t.isEmpty() ? 20 : Integer.parseInt(t);
                        if (n <= 0) {
                            throw new IllegalArgumentException("Number of packages must be positive.");
                        }
                        long seed = System.currentTimeMillis();
                        System.out.println("Random instance: n = " + n + ", seed = " + seed
                                + " (weights 1..50, scores 1..100, W = 50% of total weight)");
                        System.out.println();
                        solveAndReport(ProblemInstance.random(n, 50, 100, 0.5, seed));
                        break;
                    }
                    case "5":
                        Validator.runAll(1000, 12345L);
                        break;
                    case "6":
                        Benchmark.runAll("results");
                        break;
                    case "0":
                        System.out.println("Goodbye.");
                        return;
                    default:
                        System.out.println("Invalid option, please choose 0-6.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: please enter a whole number.");
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            } catch (OutOfMemoryError e) {
                System.out.println("Error: not enough memory for this input.");
            }
            System.out.println();
        }
    }

    /** Runs Greedy, DP and Branch and Bound (plus brute force for small n) and prints everything. */
    private static void solveAndReport(ProblemInstance instance) {
        System.out.println("Packages: " + instance.size() + ", vehicle capacity: " + instance.getCapacity() + " kg");
        if (instance.size() <= 30) {
            for (SupplyPackage p : instance.getPackages()) {
                System.out.printf("  %-25s weight %4d kg   score %4d   ratio %.2f%n",
                        p.getName(), p.getWeight(), p.getScore(), p.ratio());
            }
        }
        System.out.println();

        // Each runtime = average of "repeats" timed runs after "warmups" untimed runs.
        // Very large DP tables take long to fill, so fewer runs are used for them.
        boolean large = DynamicProgrammingSolver.cellsNeeded(instance) > LARGE_TABLE_CELLS;
        int warmups = large ? 1 : WARMUPS;
        int repeats = large ? 3 : REPEATS;
        System.out.println("(Runtime = average of " + repeats + " runs after " + warmups + " warm-up run"
                + (warmups == 1 ? "" : "s") + ")");
        System.out.println();
        List<Solution> results = new ArrayList<>();
        results.add(SolverRunner.runAveraged(new GreedySolver(), instance, warmups, repeats));

        // DP needs an (n+1) x (W+1) table; skip it if that table cannot fit in memory.
        // Any DP failure is caught here so Greedy and B&B results are still shown.
        if (DynamicProgrammingSolver.fitsInMemory(instance)) {
            try {
                results.add(SolverRunner.runAveraged(new DynamicProgrammingSolver(), instance, warmups, repeats));
            } catch (OutOfMemoryError | IllegalStateException e) {
                System.out.println("Dynamic Programming skipped: not enough memory for the DP table.");
                System.out.println();
            }
        } else {
            long mb = DynamicProgrammingSolver.cellsNeeded(instance) * DynamicProgrammingSolver.BYTES_PER_CELL / (1024 * 1024);
            System.out.println("Dynamic Programming skipped: the DP table would need about " + mb
                    + " MB, which does not fit in memory (DP space is O(nW)).");
            System.out.println();
        }
        results.add(SolverRunner.runAveraged(new BranchAndBoundSolver(), instance, warmups, repeats));

        for (Solution s : results) {
            SolverRunner.print(s, instance);
        }

        long optimum = -1;
        for (Solution s : results) {
            if (s.isExact()) {
                optimum = Math.max(optimum, s.getTotalScore());
            }
        }

        // Validation against exhaustive enumeration for small inputs.
        if (instance.size() <= 20) {
            Solution bf = SolverRunner.runAveraged(new BruteForceSolver(), instance, 1, 1);
            boolean allMatch = true;
            for (Solution s : results) {
                if (s.isExact() && s.getTotalScore() != bf.getTotalScore()) {
                    allMatch = false;
                }
            }
            System.out.println("Check vs brute force (" + bf.getWork() + " subsets): optimum = "
                    + bf.getTotalScore() + " -> " + (allMatch ? "OK, exact methods match" : "MISMATCH!"));
            System.out.println();
            results.add(bf);
        }
        SolverRunner.printSummary(results, optimum);
    }

    private static void printHelp() {
        System.out.println("Emergency Medical Supply Allocation (0/1 Knapsack)");
        System.out.println("  java -cp out Main                     interactive menu");
        System.out.println("  java -cp out Main --sample            sample input from the project sheet");
        System.out.println("  java -cp out Main <file>              run on an input file (see data/sample.txt)");
        System.out.println("  java -cp out Main --manual            type the input");
        System.out.println("  java -cp out Main --random <n> [seed] random instance with n packages");
        System.out.println("  java -cp out Main --validate          correctness tests vs brute force");
        System.out.println("  java -cp out Main --benchmark         experiments -> results/*.csv");
    }
}
