/**
 * One indivisible medical supply package.
 * A package is either taken whole or left behind (0/1 knapsack).
 */
public final class SupplyPackage {

    private final int id;       // position in the original input (0-based)
    private final String name;
    private final int weight;   // kg, positive integer
    private final int score;    // importance score, positive integer

    public SupplyPackage(int id, String name, int weight, int score) {
        if (weight <= 0 || score <= 0) {
            throw new IllegalArgumentException("Weight and score must be positive integers.");
        }
        this.id = id;
        this.name = name;
        this.weight = weight;
        this.score = score;
    }

    public int getId()       { return id; }
    public String getName()  { return name; }
    public int getWeight()   { return weight; }
    public int getScore()    { return score; }

    /** Importance-to-weight ratio (used by Greedy and by the Branch and Bound upper bound). */
    public double ratio()    { return (double) score / weight; }

    /**
     * Compares two packages by ratio in DESCENDING order without floating-point error:
     * a.score/a.weight > b.score/b.weight  <=>  a.score*b.weight > b.score*a.weight.
     * Ties are broken by input order so every run gives the same result.
     */
    public static int compareByRatioDesc(SupplyPackage a, SupplyPackage b) {
        long left = (long) a.score * b.weight;
        long right = (long) b.score * a.weight;
        if (left != right) {
            return left > right ? -1 : 1;
        }
        return Integer.compare(a.id, b.id);
    }

    @Override
    public String toString() {
        return name + " (" + weight + " kg, score " + score + ")";
    }
}
