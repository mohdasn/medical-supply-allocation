import java.util.ArrayList;
import java.util.List;

/**
 * Exact 0/1 Knapsack using bottom-up Dynamic Programming, with solution reconstruction.
 *
 * Table: dp[i][w] = best total importance using only the first i packages with capacity w.
 *
 * Recurrence (package i has weight wi and score vi):
 *   dp[0][w] = 0
 *   dp[i][w] = dp[i-1][w]                                  if wi > w   (cannot take it)
 *   dp[i][w] = max(dp[i-1][w], dp[i-1][w - wi] + vi)       otherwise   (skip it or take it)
 *
 * Reconstruction: start at dp[n][W]. If dp[i][w] != dp[i-1][w], package i was taken,
 * so move to w - wi. Otherwise it was skipped.
 *
 * Time:  O(n * W)   (pseudo-polynomial: it depends on the numeric value of W)
 * Space: O(n * W)   (the full table is kept so the solution can be reconstructed)
 */
public final class DynamicProgrammingSolver implements KnapsackSolver {

    /** Hard upper limit on the table size (about 1.2 GB of ints). */
    public static final long MAX_CELLS = 300_000_000L;

    /** Bytes per table cell (one Java int). */
    public static final int BYTES_PER_CELL = 4;

    @Override public String name()     { return "Dynamic Programming"; }
    @Override public boolean isExact() { return true; }

    /** Number of table cells this instance needs. Computed in long so it cannot overflow. */
    public static long cellsNeeded(ProblemInstance instance) {
        return ((long) instance.size() + 1) * ((long) instance.getCapacity() + 1);
    }

    /**
     * Largest table this JVM can allocate: at most 70% of the MAXIMUM heap (by default 1/4
     * of the computer's RAM), and never more than MAX_CELLS.
     *
     * The maximum heap is used, not the currently free memory: tables from earlier timing
     * runs are garbage that the JVM collects before a new allocation fails, so "free memory
     * right now" would wrongly report the heap as full.
     */
    public static long maxCellsAllowed() {
        long maxHeap = Runtime.getRuntime().maxMemory();
        return Math.min(MAX_CELLS, (long) (maxHeap * 0.7) / BYTES_PER_CELL);
    }

    /** True if the DP table for this instance fits in memory. */
    public static boolean fitsInMemory(ProblemInstance instance) {
        return cellsNeeded(instance) <= maxCellsAllowed();
    }

    @Override
    public Solution solve(ProblemInstance instance) {
        List<SupplyPackage> items = instance.getPackages();
        int n = items.size();
        int capacity = instance.getCapacity();

        long cells = cellsNeeded(instance);
        long limit = maxCellsAllowed();
        if (cells > limit) {
            throw new IllegalStateException("DP table would need " + cells + " cells (about "
                    + (cells * BYTES_PER_CELL / (1024 * 1024)) + " MB), but only " + limit
                    + " cells fit in memory. Capacity is too large for DP.");
        }

        int[][] dp = new int[n + 1][capacity + 1];   // row 0 is all zeros

        // Fill the table row by row.
        for (int i = 1; i <= n; i++) {
            int wi = items.get(i - 1).getWeight();
            int vi = items.get(i - 1).getScore();
            int[] prev = dp[i - 1];
            int[] cur = dp[i];
            for (int w = 0; w <= capacity; w++) {
                int skip = prev[w];
                if (wi <= w) {
                    int take = prev[w - wi] + vi;
                    cur[w] = Math.max(skip, take);
                } else {
                    cur[w] = skip;
                }
            }
        }

        // Walk back through the table to find which packages were chosen.
        List<SupplyPackage> chosen = new ArrayList<>();
        int w = capacity;
        for (int i = n; i >= 1; i--) {
            if (dp[i][w] != dp[i - 1][w]) {
                SupplyPackage p = items.get(i - 1);
                chosen.add(p);
                w -= p.getWeight();
            }
        }
        // Memory: the (n+1) x (W+1) table of ints.
        return new Solution(name(), isExact(), chosen, cells, "table cells", cells * BYTES_PER_CELL);
    }
}
