import java.util.List;

/**
 * Runs a solver, measures its runtime, and prints results.
 */
public final class SolverRunner {

    private SolverRunner() { }

    /** Runs the solver once and records the wall-clock runtime (System.nanoTime). */
    public static Solution run(KnapsackSolver solver, ProblemInstance instance) {
        long start = System.nanoTime();
        Solution s = solver.solve(instance);
        long end = System.nanoTime();
        s.setRuntimeNanos(end - start);
        return s;
    }

    /**
     * Runs the solver "warmups" times without timing (so JVM class loading and JIT
     * compilation are not counted), then "repeats" timed runs. The returned solution
     * carries the AVERAGE runtime of the timed runs.
     */
    public static Solution runAveraged(KnapsackSolver solver, ProblemInstance instance,
                                       int warmups, int repeats) {
        for (int i = 0; i < warmups; i++) {
            solver.solve(instance);
        }
        long total = 0;
        Solution last = null;
        for (int i = 0; i < repeats; i++) {
            last = run(solver, instance);
            total += last.getRuntimeNanos();
        }
        last.setRuntimeNanos(total / repeats);
        return last;
    }

    /** Checks that a solution is feasible: no duplicates and total weight <= capacity. */
    public static boolean isFeasible(Solution s, ProblemInstance instance) {
        boolean[] seen = new boolean[instance.size()];
        long weight = 0;
        for (SupplyPackage p : s.getSelected()) {
            if (seen[p.getId()]) {
                return false;
            }
            seen[p.getId()] = true;
            weight += p.getWeight();
        }
        return weight == s.getTotalWeight() && weight <= instance.getCapacity();
    }

    /** Prints one solution in a readable block. */
    public static void print(Solution s, ProblemInstance instance) {
        System.out.println("=== " + s.getMethod() + (s.isExact() ? " (exact)" : " (heuristic)") + " ===");
        System.out.println("Selected packages:");
        List<SupplyPackage> sel = s.getSelected();
        if (sel.isEmpty()) {
            System.out.println("  (none)");
        }
        for (SupplyPackage p : sel) {
            System.out.println("  - " + p);
        }
        System.out.println("Total weight:     " + s.getTotalWeight() + " / " + instance.getCapacity() + " kg");
        System.out.println("Total importance: " + s.getTotalScore());
        System.out.printf("Runtime:          %.4f ms%n", s.getRuntimeMillis());
        System.out.println("Work done:        " + s.getWork() + " " + s.getWorkLabel());
        System.out.println("Memory (est.):    " + Solution.formatBytes(s.getMemoryBytes()));
        System.out.println();
    }

    /** Prints a side-by-side comparison table. "optimum" < 0 means unknown. */
    public static void printSummary(List<Solution> solutions, long optimum) {
        System.out.println("=== Summary ===");
        System.out.printf("%-22s %-10s %10s %12s %12s %14s %14s%n",
                "Method", "Type", "Weight", "Importance", "% of best", "Runtime (ms)", "Memory (est.)");
        for (Solution s : solutions) {
            String pct = optimum > 0 ? String.format("%.2f%%", 100.0 * s.getTotalScore() / optimum) : "-";
            System.out.printf("%-22s %-10s %10d %12d %12s %14.4f %14s%n",
                    s.getMethod(), s.isExact() ? "exact" : "heuristic",
                    s.getTotalWeight(), s.getTotalScore(), pct, s.getRuntimeMillis(),
                    Solution.formatBytes(s.getMemoryBytes()));
        }
        System.out.println();
    }
}
