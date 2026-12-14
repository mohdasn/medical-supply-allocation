import java.util.ArrayList;
import java.util.List;

/**
 * Exact 0/1 Knapsack using depth-first Branch and Bound.
 *
 * State-space tree: level i decides package i (in descending ratio order):
 * left child = take it, right child = skip it.
 *
 * Upper bound (fractional-knapsack relaxation): from the current node, keep adding the
 * remaining packages in ratio order while they fit; then add the FRACTION of the next
 * package that fills the leftover capacity. No 0/1 solution below this node can beat
 * this value, so it is a valid upper bound. Because all scores are integers we use
 * floor(bound), which is still a valid bound and avoids floating-point problems.
 *
 * Pruning: if bound <= best value found so far, the subtree cannot contain a better
 * solution, so it is not explored.
 *
 * Time:  O(2^n) in the worst case (every node explored), each node costs O(n) for the
 *        bound -> O(n * 2^n) worst case. In practice pruning removes most of the tree.
 * Space: O(n) — recursion depth is at most n, plus the "taken" arrays.
 */
public final class BranchAndBoundSolver implements KnapsackSolver {

    private int n;
    private int capacity;
    private int[] w;               // weights in ratio order
    private int[] v;               // scores  in ratio order
    private SupplyPackage[] order; // packages in ratio order
    private boolean[] taken;       // decisions on the current path
    private boolean[] bestTaken;   // decisions of the best solution so far
    private long bestValue;
    private long nodes;            // number of tree nodes visited
    private int maxDepth;          // deepest level reached (recursion depth)

    @Override public String name()     { return "Branch and Bound"; }
    @Override public boolean isExact() { return true; }

    @Override
    public Solution solve(ProblemInstance instance) {
        List<SupplyPackage> sorted = new ArrayList<>(instance.getPackages());
        sorted.sort(SupplyPackage::compareByRatioDesc);

        n = sorted.size();
        capacity = instance.getCapacity();
        order = sorted.toArray(new SupplyPackage[0]);
        w = new int[n];
        v = new int[n];
        for (int i = 0; i < n; i++) {
            w[i] = order[i].getWeight();
            v[i] = order[i].getScore();
        }
        taken = new boolean[n];
        bestTaken = new boolean[n];
        bestValue = 0;          // the empty selection is always feasible
        nodes = 0;
        maxDepth = 0;

        explore(0, 0, 0);

        List<SupplyPackage> chosen = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (bestTaken[i]) {
                chosen.add(order[i]);
            }
        }
        // Memory: arrays w, v (4 bytes each), order + sorted list (8-byte references),
        // taken, bestTaken (1 byte each) = 26 bytes per package. The recursion stack is
        // also O(n): at most n + 1 frames deep (maxDepth is measured).
        long memory = 26L * n;
        return new Solution(name(), isExact(), chosen, nodes,
                "nodes explored, max depth " + maxDepth, memory);
    }

    /**
     * Visits the node at depth "level" where the current path has weight curWeight and
     * value curValue (both always feasible: curWeight <= capacity).
     */
    private void explore(int level, long curWeight, long curValue) {
        nodes++;
        if (level > maxDepth) {
            maxDepth = level;
        }

        // Every node is a feasible solution (skip all remaining packages).
        if (curValue > bestValue) {
            bestValue = curValue;
            System.arraycopy(taken, 0, bestTaken, 0, n);
            for (int i = level; i < n; i++) {
                bestTaken[i] = false;
            }
        }
        if (level == n) {
            return;                                   // leaf
        }
        if (upperBound(level, curWeight, curValue) <= bestValue) {
            return;                                   // prune: cannot beat the best
        }

        // Branch 1: take package "level" (only if it fits).
        if (curWeight + w[level] <= capacity) {
            taken[level] = true;
            explore(level + 1, curWeight + w[level], curValue + v[level]);
            taken[level] = false;
        }
        // Branch 2: skip package "level".
        explore(level + 1, curWeight, curValue);
    }

    /** floor of the fractional-knapsack value for packages level..n-1. */
    private long upperBound(int level, long curWeight, long curValue) {
        long remaining = capacity - curWeight;
        long bound = curValue;
        int i = level;
        while (i < n && w[i] <= remaining) {          // whole packages that fit
            remaining -= w[i];
            bound += v[i];
            i++;
        }
        if (i < n && remaining > 0) {                 // fraction of the next package
            bound += (remaining * v[i]) / w[i];       // integer division = floor
        }
        return bound;
    }
}
