import java.util.ArrayList;
import java.util.List;

/**
 * Greedy ratio heuristic.
 *
 * Idea: sort packages by importance-to-weight ratio (highest first), then scan the list
 * once and take every WHOLE package that still fits in the remaining capacity.
 *
 * Time:  O(n log n) for sorting + O(n) for the scan  = O(n log n)
 * Space: O(n) for the sorted copy
 *
 * Fast, but NOT always optimal (for the sample input it returns 50 instead of 62).
 */
public final class GreedySolver implements KnapsackSolver {

    @Override public String name()     { return "Greedy (ratio)"; }
    @Override public boolean isExact() { return false; }

    @Override
    public Solution solve(ProblemInstance instance) {
        List<SupplyPackage> sorted = new ArrayList<>(instance.getPackages());
        sorted.sort(SupplyPackage::compareByRatioDesc);

        int remaining = instance.getCapacity();
        List<SupplyPackage> chosen = new ArrayList<>();
        for (SupplyPackage p : sorted) {
            if (p.getWeight() <= remaining) {      // whole packages only
                chosen.add(p);
                remaining -= p.getWeight();
            }
        }
        // Memory: the sorted copy holds n references (about 8 bytes each).
        long memory = 8L * sorted.size();
        return new Solution(name(), isExact(), chosen, sorted.size(), "items scanned", memory);
    }
}
