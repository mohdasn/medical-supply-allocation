import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Experimental comparison. Runs three experiments and writes CSV files to results/:
 *
 *   1) vary_n.csv        - package count n grows (capacity = 50% of total weight)
 *   2) vary_capacity.csv - n fixed at 100, capacity W grows (weights scaled up)
 *   3) brute_force.csv   - small n, exhaustive enumeration vs the exact methods
 *   4) correlated.csv    - "hard" instances (score = weight + 10): shows that Branch and
 *                          Bound is exponential in the worst case while DP stays O(nW)
 *
 * Every data point = INSTANCES random instances x REPEATS timed runs per algorithm.
 * Reported runtime is the average of all timed runs. A warm-up phase runs first so the
 * Java JIT compiler does not distort the first measurements.
 */
public final class Benchmark {

    private static final int INSTANCES = 5;
    private static final int REPEATS = 10;
    private static final long BASE_SEED = 20261L;

    private static final int[] N_VALUES = {10, 25, 50, 100, 200, 400, 800, 1600};
    private static final int FIXED_N = 100;
    private static final int[] MAX_WEIGHT_VALUES = {10, 50, 100, 250, 500, 1000, 2000};
    private static final int[] BRUTE_N_VALUES = {4, 8, 12, 16, 20};
    private static final int[] CORRELATED_N_VALUES = {10, 20, 40, 60, 80, 100};

    private final KnapsackSolver greedy = new GreedySolver();
    private final KnapsackSolver dp = new DynamicProgrammingSolver();
    private final KnapsackSolver bnb = new BranchAndBoundSolver();
    private final KnapsackSolver brute = new BruteForceSolver();

    /** One row of results for one method at one data point. */
    private static final class Row {
        String experiment, method;
        int n;
        double avgCapacity, avgMs, avgScore, avgGapPct, avgWork, maxWork, avgMemKb;
    }

    public static void runAll(String outDir) throws IOException {
        Benchmark b = new Benchmark();
        printEnvironment();
        Files.createDirectories(Paths.get(outDir));

        System.out.println("Warming up the JVM...");
        b.warmUp();

        System.out.println();
        System.out.println("Experiment 1: runtime vs number of packages n (W = 50% of total weight, weights 1..50, scores 1..100)");
        List<Row> e1 = new ArrayList<>();
        for (int n : N_VALUES) {
            e1.addAll(b.measurePoint("vary_n", n, 50, 100, 0.5,
                    new KnapsackSolver[]{b.greedy, b.dp, b.bnb}));
        }
        printTable(e1);
        writeCsv(Paths.get(outDir, "vary_n.csv"), e1);

        System.out.println("Experiment 2: runtime vs capacity W (n = " + FIXED_N
                + ", weights 1..maxW, W = 50% of total weight)");
        List<Row> e2 = new ArrayList<>();
        for (int maxW : MAX_WEIGHT_VALUES) {
            e2.addAll(b.measurePoint("vary_capacity", FIXED_N, maxW, 100, 0.5,
                    new KnapsackSolver[]{b.greedy, b.dp, b.bnb}));
        }
        printTable(e2);
        writeCsv(Paths.get(outDir, "vary_capacity.csv"), e2);

        System.out.println("Experiment 3: exhaustive enumeration vs exact methods (small n)");
        List<Row> e3 = new ArrayList<>();
        for (int n : BRUTE_N_VALUES) {
            e3.addAll(b.measurePoint("brute_force", n, 50, 100, 0.5,
                    new KnapsackSolver[]{b.greedy, b.dp, b.bnb, b.brute}));
        }
        printTable(e3);
        writeCsv(Paths.get(outDir, "brute_force.csv"), e3);

        System.out.println("Experiment 4: strongly correlated instances (score = weight + 10, weights 1..100)");
        List<Row> e4 = new ArrayList<>();
        for (int n : CORRELATED_N_VALUES) {
            e4.addAll(b.measurePoint("correlated", n, 100, -1, 0.5,
                    new KnapsackSolver[]{b.greedy, b.dp, b.bnb}));
        }
        printTable(e4);
        writeCsv(Paths.get(outDir, "correlated.csv"), e4);

        System.out.println("CSV files written to: " + Paths.get(outDir).toAbsolutePath());
    }

    /** Prints the experimental environment (needed for the report). */
    private static void printEnvironment() {
        Runtime rt = Runtime.getRuntime();
        System.out.println("=== Experimental environment ===");
        System.out.println("OS:            " + System.getProperty("os.name") + " "
                + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")");
        System.out.println("Java:          " + System.getProperty("java.version")
                + " (" + System.getProperty("java.vm.name") + ")");
        System.out.println("CPU cores:     " + rt.availableProcessors());
        System.out.println("Max JVM heap:  " + rt.maxMemory() / (1024 * 1024) + " MB");
        System.out.println("Timing:        System.nanoTime(), " + INSTANCES + " instances x "
                + REPEATS + " runs per point (average)");
        System.out.println("(Add your CPU model and RAM to the report manually.)");
    }

    private void warmUp() {
        ProblemInstance inst = ProblemInstance.random(200, 50, 100, 0.5, 1);
        ProblemInstance small = ProblemInstance.random(14, 50, 100, 0.5, 2);
        for (int i = 0; i < 30; i++) {
            greedy.solve(inst);
            dp.solve(inst);
            bnb.solve(inst);
            brute.solve(small);
        }
    }

    /**
     * Measures every solver at one data point and returns one Row per solver.
     * maxS < 0 means "use strongly correlated instances" instead of uncorrelated ones.
     */
    private List<Row> measurePoint(String experiment, int n, int maxW, int maxS, double frac,
                                   KnapsackSolver[] solvers) {
        int k = solvers.length;
        double[] sumMs = new double[k], sumScore = new double[k], sumGap = new double[k], sumWork = new double[k];
        double[] maxWork = new double[k], sumMem = new double[k];
        double sumCap = 0;

        for (int inst = 0; inst < INSTANCES; inst++) {
            long seed = BASE_SEED + 1000L * n + 7L * maxW + inst;
            ProblemInstance pi = maxS < 0
                    ? ProblemInstance.randomCorrelated(n, maxW, frac, seed)
                    : ProblemInstance.random(n, maxW, maxS, frac, seed);
            sumCap += pi.getCapacity();

            long optimum = -1;
            Solution[] last = new Solution[k];
            for (int s = 0; s < k; s++) {
                for (int r = 0; r < REPEATS; r++) {
                    Solution sol = SolverRunner.run(solvers[s], pi);
                    sumMs[s] += sol.getRuntimeMillis();
                    last[s] = sol;
                }
                if (solvers[s].isExact()) {
                    if (optimum >= 0 && optimum != last[s].getTotalScore()) {
                        throw new IllegalStateException("Exact methods disagree on " + experiment
                                + " n=" + n + " seed=" + seed);
                    }
                    optimum = last[s].getTotalScore();
                }
            }
            for (int s = 0; s < k; s++) {
                sumScore[s] += last[s].getTotalScore();
                sumWork[s] += last[s].getWork();
                maxWork[s] = Math.max(maxWork[s], last[s].getWork());
                sumMem[s] += last[s].getMemoryBytes() / 1024.0;
                sumGap[s] += optimum > 0 ? 100.0 * (optimum - last[s].getTotalScore()) / optimum : 0;
            }
        }

        List<Row> rows = new ArrayList<>();
        for (int s = 0; s < k; s++) {
            Row r = new Row();
            r.experiment = experiment;
            r.method = solvers[s].name();
            r.n = n;
            r.avgCapacity = sumCap / INSTANCES;
            r.avgMs = sumMs[s] / (INSTANCES * REPEATS);
            r.avgScore = sumScore[s] / INSTANCES;
            r.avgGapPct = sumGap[s] / INSTANCES;
            r.avgWork = sumWork[s] / INSTANCES;
            r.maxWork = maxWork[s];
            r.avgMemKb = sumMem[s] / INSTANCES;
            rows.add(r);
        }
        return rows;
    }

    private static void printTable(List<Row> rows) {
        System.out.printf("%6s %10s  %-22s %13s %12s %10s %14s %14s %14s%n",
                "n", "avg W", "Method", "avg ms", "avg score", "gap %", "avg work", "max work", "avg mem KB");
        for (Row r : rows) {
            System.out.printf(Locale.US, "%6d %10.0f  %-22s %13.4f %12.1f %10.2f %14.0f %14.0f %14.1f%n",
                    r.n, r.avgCapacity, r.method, r.avgMs, r.avgScore, r.avgGapPct, r.avgWork, r.maxWork, r.avgMemKb);
        }
        System.out.println();
    }

    private static void writeCsv(Path file, List<Row> rows) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("experiment,n,avg_capacity,method,avg_runtime_ms,avg_score,avg_gap_percent,avg_work,max_work,avg_memory_kb");
            for (Row r : rows) {
                out.printf(Locale.US, "%s,%d,%.1f,%s,%.6f,%.2f,%.4f,%.1f,%.0f,%.2f%n",
                        r.experiment, r.n, r.avgCapacity, r.method, r.avgMs, r.avgScore, r.avgGapPct, r.avgWork, r.maxWork, r.avgMemKb);
            }
        }
    }
}
