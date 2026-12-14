import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Correctness testing: compares DP and Branch and Bound against exhaustive enumeration
 * (brute force) on the sample input, on hand-made edge cases, and on many random small
 * instances. Also checks that every answer is feasible and that Greedy never beats the
 * optimum.
 */
public final class Validator {

    private final KnapsackSolver greedy = new GreedySolver();
    private final KnapsackSolver dp = new DynamicProgrammingSolver();
    private final KnapsackSolver bnb = new BranchAndBoundSolver();
    private final KnapsackSolver brute = new BruteForceSolver();

    private int passed = 0;
    private int failed = 0;
    private int greedyOptimal = 0;

    public static void runAll(int randomTests, long seed) {
        Validator v = new Validator();
        System.out.println("=== Correctness validation ===");

        // 1) Sample input from the project description: optimum must be 62.
        ProblemInstance sample = ProblemInstance.sample();
        boolean sampleOk = v.check("Sample input (expect 62)", sample, 62);

        // 2) Hand-made edge cases.
        v.check("Every package heavier than capacity", make(5, new int[][]{{6, 10}, {7, 20}, {9, 5}}), 0);
        v.check("Capacity fits everything", make(100, new int[][]{{4, 20}, {3, 18}, {6, 25}}), 63);
        v.check("Single package that fits", make(5, new int[][]{{5, 9}}), 9);
        v.check("Single package too heavy", make(4, new int[][]{{5, 9}}), 0);
        v.check("All ratios equal", make(10, new int[][]{{2, 4}, {3, 6}, {5, 10}, {4, 8}}), 20);
        v.check("Greedy trap (one big item is best)", make(10, new int[][]{{1, 2}, {10, 15}}), 15);
        v.check("Exact fill needed", make(7, new int[][]{{3, 4}, {4, 5}, {5, 7}, {2, 3}}), 10);
        v.check("Duplicate packages", make(6, new int[][]{{3, 5}, {3, 5}, {3, 5}}), 10);

        // 3) Random small instances (n <= 15 so brute force is fast).
        Random rnd = new Random(seed);
        for (int t = 0; t < randomTests; t++) {
            int n = 1 + rnd.nextInt(15);
            int maxW = 1 + rnd.nextInt(30);
            int maxS = 1 + rnd.nextInt(100);
            double frac = 0.1 + 0.8 * rnd.nextDouble();
            ProblemInstance inst = ProblemInstance.random(n, maxW, maxS, frac, rnd.nextLong());
            v.checkQuiet(inst);
        }
        System.out.println("Random instances tested: " + randomTests + " (n = 1..15)");
        System.out.println();
        System.out.println("PASSED: " + v.passed + "   FAILED: " + v.failed);
        System.out.printf("Greedy was optimal in %d of %d tests (%.1f%%)%n",
                v.greedyOptimal, v.passed + v.failed,
                100.0 * v.greedyOptimal / Math.max(1, v.passed + v.failed));
        System.out.println(v.failed == 0 && sampleOk
                ? "RESULT: all exact methods match exhaustive enumeration."
                : "RESULT: SOME TESTS FAILED - see above.");
        System.out.println();
    }

    /** Builds a small instance from {weight, score} pairs. */
    private static ProblemInstance make(int capacity, int[][] ws) {
        List<SupplyPackage> list = new ArrayList<>();
        for (int i = 0; i < ws.length; i++) {
            list.add(new SupplyPackage(i, "P" + (i + 1), ws[i][0], ws[i][1]));
        }
        return new ProblemInstance(list, capacity);
    }

    /** Named test with a known expected optimum; prints one line. */
    private boolean check(String label, ProblemInstance inst, long expected) {
        boolean ok = compare(inst, expected);
        System.out.printf("[%s] %s%n", ok ? "PASS" : "FAIL", label);
        return ok;
    }

    /** Random test: expected value comes from brute force; prints only on failure. */
    private void checkQuiet(ProblemInstance inst) {
        if (!compare(inst, -1)) {
            System.out.println("[FAIL] random instance n=" + inst.size() + " W=" + inst.getCapacity());
        }
    }

    private boolean compare(ProblemInstance inst, long expected) {
        Solution bf = SolverRunner.run(brute, inst);
        Solution d = SolverRunner.run(dp, inst);
        Solution b = SolverRunner.run(bnb, inst);
        Solution g = SolverRunner.run(greedy, inst);

        long opt = bf.getTotalScore();
        boolean ok = (expected < 0 || opt == expected)
                && d.getTotalScore() == opt
                && b.getTotalScore() == opt
                && g.getTotalScore() <= opt
                && SolverRunner.isFeasible(bf, inst)
                && SolverRunner.isFeasible(d, inst)
                && SolverRunner.isFeasible(b, inst)
                && SolverRunner.isFeasible(g, inst);
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("    brute=" + opt + " dp=" + d.getTotalScore()
                    + " bnb=" + b.getTotalScore() + " greedy=" + g.getTotalScore()
                    + (expected >= 0 ? " expected=" + expected : ""));
        }
        if (g.getTotalScore() == opt) {
            greedyOptimal++;
        }
        return ok;
    }
}
