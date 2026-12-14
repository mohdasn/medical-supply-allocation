import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A problem instance: the list of packages and the vehicle capacity.
 */
public final class ProblemInstance {

    private final List<SupplyPackage> packages;
    private final int capacity;

    public ProblemInstance(List<SupplyPackage> packages, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be a positive integer.");
        }
        long totalScore = 0;
        for (SupplyPackage p : packages) {
            totalScore += p.getScore();
        }
        if (totalScore > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Sum of all scores is too large (max " + Integer.MAX_VALUE + ").");
        }
        this.packages = Collections.unmodifiableList(new ArrayList<>(packages));
        this.capacity = capacity;
    }

    public List<SupplyPackage> getPackages() { return packages; }
    public int getCapacity()                 { return capacity; }
    public int size()                        { return packages.size(); }

    public long totalWeight() {
        long sum = 0;
        for (SupplyPackage p : packages) {
            sum += p.getWeight();
        }
        return sum;
    }

    /** The sample input given in the project description (optimal answer = 62). */
    public static ProblemInstance sample() {
        List<SupplyPackage> list = new ArrayList<>();
        list.add(new SupplyPackage(0, "First-aid kits", 4, 20));
        list.add(new SupplyPackage(1, "Antibiotics", 3, 18));
        list.add(new SupplyPackage(2, "Surgical equipment", 6, 25));
        list.add(new SupplyPackage(3, "IV fluids", 5, 24));
        list.add(new SupplyPackage(4, "Diagnostic kits", 2, 12));
        return new ProblemInstance(list, 12);
    }

    /**
     * Generates a random (uncorrelated) instance.
     * Weights are uniform in [1, maxWeight], scores uniform in [1, maxScore],
     * and the capacity is capacityFraction * (sum of all weights), at least 1.
     */
    public static ProblemInstance random(int n, int maxWeight, int maxScore,
                                         double capacityFraction, long seed) {
        Random rnd = new Random(seed);
        List<SupplyPackage> list = new ArrayList<>();
        long total = 0;
        for (int i = 0; i < n; i++) {
            int w = 1 + rnd.nextInt(maxWeight);
            int s = 1 + rnd.nextInt(maxScore);
            total += w;
            list.add(new SupplyPackage(i, "Package-" + (i + 1), w, s));
        }
        int cap = (int) Math.max(1, Math.round(total * capacityFraction));
        return new ProblemInstance(list, cap);
    }

    /**
     * Generates a strongly correlated instance: score = weight + maxWeight/10.
     * All ratios are almost equal, so the fractional upper bound is weak and
     * Branch and Bound has to explore many more nodes (a known hard case).
     */
    public static ProblemInstance randomCorrelated(int n, int maxWeight,
                                                   double capacityFraction, long seed) {
        Random rnd = new Random(seed);
        List<SupplyPackage> list = new ArrayList<>();
        long total = 0;
        int bonus = Math.max(1, maxWeight / 10);
        for (int i = 0; i < n; i++) {
            int w = 1 + rnd.nextInt(maxWeight);
            total += w;
            list.add(new SupplyPackage(i, "Package-" + (i + 1), w, w + bonus));
        }
        int cap = (int) Math.max(1, Math.round(total * capacityFraction));
        return new ProblemInstance(list, cap);
    }
}
