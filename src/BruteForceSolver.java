import java.util.ArrayList;
import java.util.List;

/**
 * Exhaustive enumeration: checks all 2^n subsets. Used only to VALIDATE the exact
 * methods on small inputs.
 *
 * Each subset is a bitmask: bit i = 1 means package i is taken.
 *
 * Time:  O(n * 2^n)
 * Space: O(n)
 */
public final class BruteForceSolver implements KnapsackSolver {

    /** 2^25 subsets is already ~33 million; larger inputs are refused. */
    public static final int MAX_N = 25;

    @Override public String name()     { return "Brute Force"; }
    @Override public boolean isExact() { return true; }

    @Override
    public Solution solve(ProblemInstance instance) {
        List<SupplyPackage> items = instance.getPackages();
        int n = items.size();
        if (n > MAX_N) {
            throw new IllegalStateException("Brute force is limited to n <= " + MAX_N + " (got " + n + ").");
        }
        int capacity = instance.getCapacity();

        long bestValue = -1;
        long bestMask = 0;
        long subsets = 1L << n;
        for (long mask = 0; mask < subsets; mask++) {
            long weight = 0, value = 0;
            for (int i = 0; i < n; i++) {
                if ((mask & (1L << i)) != 0) {
                    weight += items.get(i).getWeight();
                    value += items.get(i).getScore();
                }
            }
            if (weight <= capacity && value > bestValue) {
                bestValue = value;
                bestMask = mask;
            }
        }

        List<SupplyPackage> chosen = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if ((bestMask & (1L << i)) != 0) {
                chosen.add(items.get(i));
            }
        }
        // Memory: only a few counters and the best bitmask (constant extra space).
        return new Solution(name(), isExact(), chosen, subsets, "subsets checked", 32);
    }
}
