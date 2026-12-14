/**
 * Common interface for all algorithms, so they can be run, timed and compared the same way.
 */
public interface KnapsackSolver {

    /** Display name, e.g. "Dynamic Programming". */
    String name();

    /** True if the method always returns an optimal solution. */
    boolean isExact();

    /** Solves the instance. Runtime is measured outside, by SolverRunner. */
    Solution solve(ProblemInstance instance);
}
