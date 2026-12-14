# Emergency Medical Supply Allocation System
CS311 – Term 261 – Project Option 3 (Prince Sultan University)

Group: Mohammed Alsuhaibani, Saud Albarrak — Section 502

An emergency vehicle has a limited carrying capacity. Each medical supply package has a
weight and an importance score and cannot be split. The program chooses packages that
maximize total importance without exceeding the capacity (the 0/1 Knapsack problem) using:

| Method | Type | Time | Space |
|---|---|---|---|
| Greedy ratio heuristic | heuristic (not always optimal) | O(n log n) | O(n) |
| Dynamic Programming (with reconstruction) | exact | O(nW) | O(nW) |
| Branch and Bound (fractional-knapsack bound) | exact | O(n·2ⁿ) worst case | O(n) |
| Brute force (validation only, n ≤ 25) | exact | O(n·2ⁿ) | O(n) |

n = number of packages, W = vehicle capacity.

## Requirements
- Java 11 or newer (JDK). Check with `java -version` and `javac -version`.
- No external libraries.

## Compile
From the project folder:

```
javac -d out src/*.java
```

On Windows Command Prompt use `javac -d out src\*.java`.
You can also run `run.bat` (Windows) or `./run.sh` (macOS/Linux), which compile first and
then open the menu.

**IDE (IntelliJ / NetBeans / Eclipse):** create a Java project, copy the files from `src/`
into its source folder (they use the default package), and run `Main`. With no program
arguments the interactive menu opens in the Run window, so no extra setup is needed.

## Run

| Command | What it does |
|---|---|
| `java -cp out Main` | Opens the interactive menu (manual input, file, sample, random, validation, benchmark) |
| `java -cp out Main --sample` | Runs the sample input from the project sheet |
| `java -cp out Main data/sample.txt` | Runs all methods on an input file |
| `java -cp out Main --manual` | Lets you type the input with the keyboard |
| `java -cp out Main --random 30 7` | Random instance with 30 packages (seed 7) |
| `java -cp out Main --validate` | Correctness tests against exhaustive enumeration |
| `java -cp out Main --benchmark` | Runs the experiments and writes CSV files to `results/` |
| `java -cp out Main --help` | Shows the options |

For each method the program shows the selected packages, total weight, total importance,
runtime (average of 5 runs after 5 warm-up runs), the work done (table cells, tree nodes,
or subsets), and the estimated memory of its main data structures:

| Method | Memory counted |
|---|---|
| Greedy | sorted copy of the package list (8 bytes per package) |
| Dynamic Programming | the (n+1) × (W+1) table of ints (4 bytes per cell) |
| Branch and Bound | 26 bytes per package for its arrays; recursion depth ≤ n + 1 (max depth is shown) |
| Brute force | a few counters (constant) |

For inputs with n ≤ 20 it also checks DP and Branch and Bound against brute force.
If the DP table would not fit in the Java heap (for example, a capacity in the tens of
millions), DP is skipped with a message and the other methods still run.

## Input file format
- Lines starting with `#` and empty lines are ignored.
- First data line: vehicle capacity (positive integer, kg).
- Each following line: `name, weight, score` (weight and score are positive integers).

```
# capacity
12
First-aid kits, 4, 20
Antibiotics, 3, 18
Surgical equipment, 6, 25
IV fluids, 5, 24
Diagnostic kits, 2, 12
```

Invalid input (missing values, non-numbers, zero or negative values) is rejected with the
line number of the error. Files saved as "UTF-8 with BOM" are also accepted.

Test files in `data/`:

| File | Purpose |
|---|---|
| `sample.txt` | Sample from the project sheet (optimal = 62) |
| `greedy_trap.txt` | Greedy = 2 but optimal = 15 |
| `bad_input.txt` | Invalid value on line 4, shows the error message |

## Expected output for the sample
- Dynamic Programming and Branch and Bound: First-aid kits, Antibiotics, IV fluids —
  12 kg, importance **62** (optimal).
- Greedy: First-aid kits, Antibiotics, Diagnostic kits — 9 kg, importance **50**
  (80.6% of optimal). This shows that the greedy heuristic is not always optimal.

## Experiments (`--benchmark`)
Each data point averages 5 random instances × 10 timed runs per algorithm, after a JVM
warm-up. All instances use fixed seeds, so they are identical on every machine.

| File | Experiment |
|---|---|
| `results/vary_n.csv` | n = 10 … 1600, capacity = 50% of total weight |
| `results/vary_capacity.csv` | n = 100, capacity grows from ~280 to ~50,000 |
| `results/brute_force.csv` | n = 4 … 20, exhaustive enumeration vs exact methods |
| `results/correlated.csv` | Hard instances (score = weight + 10), n = 10 … 100 |

CSV columns: `experiment, n, avg_capacity, method, avg_runtime_ms, avg_score,
avg_gap_percent, avg_work, max_work, avg_memory_kb`. `avg_gap_percent` is how far the
method is below the optimum (always 0 for exact methods).

The benchmark also prints the experimental environment (OS, Java version, CPU cores).
Runtimes below about 0.1 ms are affected by timer and JVM noise.

## Project structure
```
src/
  Main.java                     command-line entry point
  SupplyPackage.java            one package (name, weight, score)
  ProblemInstance.java          packages + capacity, sample and random generators
  InputReader.java              file and keyboard input with validation
  KnapsackSolver.java           common interface for all algorithms
  Solution.java                 result of one algorithm
  GreedySolver.java             greedy ratio heuristic
  DynamicProgrammingSolver.java exact DP with solution reconstruction
  BranchAndBoundSolver.java     exact depth-first Branch and Bound
  BruteForceSolver.java         exhaustive enumeration (validation)
  SolverRunner.java             timing, feasibility check, printing
  Validator.java                correctness tests
  Benchmark.java                experiments and CSV output
data/                           sample.txt, greedy_trap.txt, bad_input.txt
```

Note: importance scores are synthetic educational inputs, not clinical prioritization
recommendations.
