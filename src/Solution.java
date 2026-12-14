import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The output of one algorithm on one instance.
 */
public final class Solution {

    private final String method;
    private final boolean exact;               // true = guaranteed optimal, false = heuristic
    private final List<SupplyPackage> selected;
    private final long totalWeight;
    private final long totalScore;
    private final long work;                   // DP table cells / B&B nodes / subsets checked / items scanned
    private final String workLabel;
    private final long memoryBytes;            // estimated extra memory of the main data structures
    private long runtimeNanos;                 // filled in by SolverRunner

    public Solution(String method, boolean exact, List<SupplyPackage> selected,
                    long work, String workLabel, long memoryBytes) {
        this.method = method;
        this.exact = exact;
        List<SupplyPackage> copy = new ArrayList<>(selected);
        copy.sort((a, b) -> Integer.compare(a.getId(), b.getId()));   // show in input order
        this.selected = Collections.unmodifiableList(copy);
        long w = 0, s = 0;
        for (SupplyPackage p : copy) {
            w += p.getWeight();
            s += p.getScore();
        }
        this.totalWeight = w;
        this.totalScore = s;
        this.work = work;
        this.workLabel = workLabel;
        this.memoryBytes = memoryBytes;
    }

    public String getMethod()                { return method; }
    public boolean isExact()                 { return exact; }
    public List<SupplyPackage> getSelected() { return selected; }
    public long getTotalWeight()             { return totalWeight; }
    public long getTotalScore()              { return totalScore; }
    public long getWork()                    { return work; }
    public String getWorkLabel()             { return workLabel; }
    public long getMemoryBytes()             { return memoryBytes; }
    public long getRuntimeNanos()            { return runtimeNanos; }
    public double getRuntimeMillis()         { return runtimeNanos / 1_000_000.0; }

    void setRuntimeNanos(long nanos)         { this.runtimeNanos = nanos; }

    /** Formats a byte count as B, KB or MB. */
    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }
}
