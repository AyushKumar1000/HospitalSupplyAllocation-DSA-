# DSA 3 Assignment Report: Hospital Supply Allocation Using Edmonds–Karp Maximum Flow

---

## 1. Problem Overview & Input Format

### Problem Statement
Given $S$ medical suppliers (each with a limited stock), $H$ hospitals (each with a specific demand), and $R$ allowed directed transport routes from suppliers to hospitals (each with a maximum capacity), allocate medical supplies to hospitals so that the **total units delivered** are maximized without exceeding any supplier's stock, any route's capacity, or any hospital's demand. Report the maximum allocation, the full $S \times H$ supplier-to-hospital allocation matrix, and each hospital's unmet demand.

### Console Input Format
```text
Line 1: S H R                  (number of suppliers, hospitals, and allowed routes)
Line 2: stock[1] ... stock[S]  (S non-negative integers)
Line 3: demand[1] ... demand[H](H non-negative integers)
Next R lines: u v cap          (1-based supplier u, 1-based hospital v, capacity cap >= 0)
```

> **Why edge-list input?** Listing only the $R$ allowed routes makes disconnected routes explicit (an unlisted pair $(u, v)$ does not exist in the network) while still allowing an explicit `cap = 0` route to be tested as a blocked/zero-capacity edge.

---

## 2. Graph Model (Super-Source & Super-Sink)

To reduce a **multi-source, multi-sink** distribution problem into a standard single-source, single-sink Maximum Flow problem:

1. **Vertices ($V = S + H + 2$):**
   - `0`: **Super-Source (`SS`)** — virtual node representing total supply origin.
   - `1 .. S`: **Suppliers (`S1 .. SS`)**.
   - `S+1 .. S+H`: **Hospitals (`H1 .. HH`)**.
   - `S+H+1`: **Super-Sink (`TT`)** — virtual node representing total demand destination.

2. **Directed Edges & Capacities:**
   - **Supply edges:** `SS -> Si` with capacity `stock[i]` (caps total units `Si` can send).
   - **Route edges:** `Si -> Hj` with capacity `cap(i, j)` for each allowed route (caps transport along that link).
   - **Demand edges:** `Hj -> TT` with capacity `demand[j]` (caps total units `Hj` can absorb).

### Illustrative Example (2 Suppliers, 2 Hospitals)
Consider **2 suppliers, 2 hospitals, 3 allowed routes**:
- Stocks: `S1 = 10`, `S2 = 8` (Total Supply = `18`)
- Demands: `H1 = 8`, `H2 = 12` (Total Demand = `20`)
- Allowed routes: `S1 -> H1 (cap 8)`, `S1 -> H2 (cap 10)`, `S2 -> H1 (cap 8)` (`S2 -> H2` is disconnected).

```mermaid
flowchart LR
    SS((SS: Super-Source)) -->|10| S1((S1))
    SS -->|8| S2((S2))
    S1 -->|8| H1((H1))
    S1 -->|10| H2((H2))
    S2 -->|8| H1
    H1 -->|8| TT((TT: Super-Sink))
    H2 -->|12| TT
```

ASCII representation (with vertex IDs):
```text
           10          8           8
      +---------> S1(1) ---------> H1(3) ---------+
      |            |               ^              |
      |            | 10            | 8            v
    SS(0)          +-----> H2(4)   |           TT(5)
      |                      |     |              ^
      |     8                +-----+------12------+
      +---------> S2(2) -----------+
```

---

## 3. Edmonds–Karp Algorithm, Residual Edges, and BFS Explained

### Why Residual Edges?
A regular directed graph only remembers how much capacity is left going forward. Sometimes an early flow decision blocks a better overall allocation later. **Residual (reverse) edges** act like an **"undo / reroute" button**:
- Whenever we push $f$ units along an edge $u \to v$, we:
  - **Subtract $f$** from the forward edge's remaining capacity ($u \to v$).
  - **Add $f$** to the paired reverse edge's residual capacity ($v \to u$).
- Pushing flow along a reverse edge $v \to u$ does **not** send supplies backwards in real life—it **cancels** part of the earlier flow on $u \to v$, freeing $u$'s stock or capacity to serve another hospital.

### Why BFS (Breadth-First Search)?
Edmonds–Karp is Ford–Fulkerson where the augmenting path is always chosen by **BFS** over edges with remaining capacity $> 0$:
- BFS explores layer by layer from `SS`, guaranteeing the augmenting path has the **fewest possible edges** (shortest unweighted path).
- Choosing the shortest augmenting path prevents pathological zig-zagging on large capacities and guarantees polynomial worst-case runtime $O(V E^2)$ regardless of how large stocks/demands are.

---

## 4. Pseudocode

```text
ALGORITHM EdmondsKarpAllocation(S, H, stocks, demands, routes):
    V <- S + H + 2
    SS <- 0
    TT <- S + H + 1
    Initialize adjacency list adj[0 .. V-1]

    PROCEDURE AddEdge(u, v, cap):
        forward <- Edge(to=v, cap=cap, originalCap=cap, isForward=true, revIndex=|adj[v]|)
        reverse <- Edge(to=u, cap=0,   originalCap=0,   isForward=false, revIndex=|adj[u]|)
        adj[u].append(forward)
        adj[v].append(reverse)

    FOR i <- 0 TO S - 1:
        AddEdge(SS, 1 + i, stocks[i])
    FOR each (u, v, cap) IN routes:       // u in 1..S, v in 1..H
        AddEdge(u, S + v, cap)
    FOR j <- 0 TO H - 1:
        AddEdge(1 + S + j, TT, demands[j])

    maxFlow <- 0
    WHILE true:
        // BFS to find shortest augmenting path from SS to TT
        parentNode[0..V-1] <- -1
        parentEdge[0..V-1] <- -1
        Queue Q <- [SS]
        parentNode[SS] <- SS

        WHILE Q is not empty AND parentNode[TT] == -1:
            u <- Q.dequeue()
            FOR idx <- 0 TO |adj[u]| - 1:
                e <- adj[u][idx]
                IF parentNode[e.to] == -1 AND e.cap > 0:
                    parentNode[e.to] <- u
                    parentEdge[e.to] <- idx
                    Q.enqueue(e.to)

        IF parentNode[TT] == -1:
            BREAK   // No augmenting path left

        // Find bottleneck capacity along the path
        bottleneck <- INFINITY
        v <- TT
        WHILE v != SS:
            u <- parentNode[v]
            e <- adj[u][parentEdge[v]]
            bottleneck <- min(bottleneck, e.cap)
            v <- u

        // Augment forward edges and credit reverse residual edges
        v <- TT
        WHILE v != SS:
            u <- parentNode[v]
            fwd <- adj[u][parentEdge[v]]
            rev <- adj[v][fwd.revIndex]
            fwd.cap <- fwd.cap - bottleneck
            rev.cap <- rev.cap + bottleneck
            v <- u

        maxFlow <- maxFlow + bottleneck

    // Extract Allocation Matrix and Unmet Demand
    Initialize allocation[0..S-1][0..H-1] <- 0
    FOR i <- 0 TO S - 1:
        FOR each e IN adj[1 + i]:
            IF e.isForward AND (1 + S <= e.to < TT):
                allocation[i][e.to - (1 + S)] += (e.originalCap - e.cap)

    FOR j <- 0 TO H - 1:
        unmet[j] <- demands[j] - SUM_{i=0..S-1} allocation[i][j]

    RETURN maxFlow, allocation, unmet
```

---

## 5. Manual Dry Run (2 Suppliers, 2 Hospitals)

**Input (`test1_dry_run_example.txt`):**
- `S = 2, H = 2, R = 3`
- Stocks: `S1 = 10`, `S2 = 8`
- Demands: `H1 = 8`, `H2 = 12`
- Routes: `S1 -> H1 (8)`, `S1 -> H2 (10)`, `S2 -> H1 (8)`

**Initial Residual Capacities `(forward | reverse)`:**
- `SS -> S1`: `10 | 0`
- `SS -> S2`: `8 | 0`
- `S1 -> H1`: `8 | 0`
- `S1 -> H2`: `10 | 0`
- `S2 -> H1`: `8 | 0`
- `H1 -> TT`: `8 | 0`
- `H2 -> TT`: `12 | 0`

### Iteration 1 (BFS #1)
- Queue starts at `SS(0)`:
  - Discovers `S1(1)` (`cap=10`), `S2(2)` (`cap=8`).
  - From `S1(1)`: discovers `H1(3)` (`cap=8`), `H2(4)` (`cap=10`).
  - From `S2(2)`: `H1(3)` is already visited.
  - From `H1(3)`: discovers `TT(5)` (`cap=8`) -> **stop BFS**.
- **Augmenting Path:** `SS -> S1 -> H1 -> TT`
- **Bottleneck:** $\min(10, 8, 8) = 8$
- **Residual Updates:**
  - `SS -> S1`: `2 | 8`
  - `S1 -> H1`: `0 | 8` (forward saturated, **reverse `H1 -> S1` now has residual capacity `8`**)
  - `H1 -> TT`: `0 | 8` (saturated)
- **Cumulative Flow:** `8`

### Iteration 2 (BFS #2)
- Queue starts at `SS(0)`:
  - Discovers `S1(1)` (`cap=2`), `S2(2)` (`cap=8`).
  - From `S1(1)`: `S1 -> H1` has `cap=0` (skipped); discovers `H2(4)` (`cap=10`).
  - From `S2(2)`: `S2 -> H1` has `cap=8`, so discovers `H1(3)`.
  - From `H2(4)`: discovers `TT(5)` (`cap=12`) -> **stop BFS**.
- **Augmenting Path:** `SS -> S1 -> H2 -> TT`
- **Bottleneck:** $\min(2, 10, 12) = 2$
- **Residual Updates:**
  - `SS -> S1`: `0 | 10` (saturated!)
  - `S1 -> H2`: `8 | 2`
  - `H2 -> TT`: `10 | 2`
- **Cumulative Flow:** `8 + 2 = 10`

### Iteration 3 (BFS #3 — Residual Reverse Edge in Action!)
- Queue starts at `SS(0)`:
  - `SS -> S1` has `cap=0` (cannot go directly to `S1`).
  - Discovers `S2(2)` (`cap=8`).
  - From `S2(2)`: discovers `H1(3)` (`cap=8`).
  - From `H1(3)`: `H1 -> TT` has `cap=0`, **BUT reverse edge `H1 -> S1` has `cap=8`!** Discovers `S1(1)`.
  - From `S1(1)`: `S1 -> H2` has `cap=8`, discovers `H2(4)`.
  - From `H2(4)`: `H2 -> TT` has `cap=10`, discovers `TT(5)` -> **stop BFS**.
- **Augmenting Path:** `SS -> S2 -> H1 -> S1 -> H2 -> TT`
- **Bottleneck:** $\min(8, 8, 8, 8, 10) = 8$
- **Residual Updates:**
  - `SS -> S2`: `0 | 8`
  - `S2 -> H1`: `0 | 8`
  - `H1 -> S1` (reverse): `8 - 8 = 0`, while `S1 -> H1` (forward) becomes `0 + 8 = 8` (cancels the 8 units `S1` previously sent to `H1`!)
  - `S1 -> H2`: `8 - 8 = 0 | 10`
  - `H2 -> TT`: `10 - 8 = 2 | 10`
- **Cumulative Flow:** `10 + 8 = 18`

### Iteration 4 (BFS #4 — Termination)
- From `SS(0)`: `SS -> S1` has `cap=0`, `SS -> S2` has `cap=0`. Queue empties without reaching `TT`. **Algorithm terminates.**

### Final Extracted Result
- **Maximum Allocation:** `18`
- **Allocation Matrix (`originalCap - remainingCap`):**
  - `S1 -> H1`: `8 - 8 = 0`
  - `S1 -> H2`: `10 - 0 = 10`
  - `S2 -> H1`: `8 - 0 = 8`
  - `S2 -> H2`: `0` (not allowed)
- **Hospital Unmet Demand:**
  - `H1`: Demand `8` − Allocated `8` = **`0`** (Fulfilled)
  - `H2`: Demand `12` − Allocated `10` = **`2`** (Partially Fulfilled)

---

## 6. Test Report (Verified Executions)

All tests were compiled with `javac -Xlint:all HospitalSupplyAllocation.java` (OpenJDK 21.0.13.1, 0 warnings/errors) and executed against [HospitalSupplyAllocation.java](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/HospitalSupplyAllocation.java).

### Test Case 1: Supply < Demand & Residual Re-routing (Dry-Run Network)
- **Input File:** [test1_dry_run_example.txt](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/test_cases/test1_dry_run_example.txt)
```text
2 2 3
10 8
8 12
1 1 8
1 2 10
2 1 8
```
- **Observed Output:**
```text
=== Allocation Summary ===
Total Available Supply : 18
Total Hospital Demand  : 20
Maximum Allocation     : 18
Total Unmet Demand     : 2

=== Supplier-to-Hospital Allocation Matrix ===
Supplier            H1        H2   Allocated       Stock
S1                   0        10          10          10
S2                   8         0           8           8
Received             8        10          18          18

=== Hospital Demand & Unmet Demand ===
Hospital        Demand   Allocated  Unmet Demand  Status
H1                   8           8             0  Fulfilled
H2                  12          10             2  Partially Fulfilled
```

### Test Case 2: Total Supply > Total Demand (3 Suppliers, 3 Hospitals)
- **Input File:** [test2_supply_gt_demand.txt](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/test_cases/test2_supply_gt_demand.txt)
```text
3 3 6
25 20 15
15 20 10
1 1 10
1 2 15
2 2 10
2 3 5
3 1 5
3 3 10
```
- **Observed Output:**
```text
=== Allocation Summary ===
Total Available Supply : 60
Total Hospital Demand  : 45
Maximum Allocation     : 45
Total Unmet Demand     : 0

=== Supplier-to-Hospital Allocation Matrix ===
Supplier            H1        H2        H3   Allocated       Stock
S1                  10        15         0          25          25
S2                   0         5         5          10          20
S3                   5         0         5          10          15
Received            15        20        10          45          60

=== Hospital Demand & Unmet Demand ===
Hospital        Demand   Allocated  Unmet Demand  Status
H1                  15          15             0  Fulfilled
H2                  20          20             0  Fulfilled
H3                  10          10             0  Fulfilled
```

### Test Case 3: Boundary Case — Zero Capacity Edge, Zero Stock, & Disconnected Nodes
- **Input File:** [test3_boundary_zero_and_disconnected.txt](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/test_cases/test3_boundary_zero_and_disconnected.txt)
```text
3 3 3
12 0 10
10 8 5
1 1 0
1 2 6
2 1 10
```
*(Tests: `S1->H1` has explicit capacity `0`; `S2` has stock `0`; `S3` and `H3` have no routes at all.)*
- **Observed Output:**
```text
=== Allocation Summary ===
Total Available Supply : 22
Total Hospital Demand  : 23
Maximum Allocation     : 6
Total Unmet Demand     : 17

=== Supplier-to-Hospital Allocation Matrix ===
Supplier            H1        H2        H3   Allocated       Stock
S1                   0         6         0           6          12
S2                   0         0         0           0           0
S3                   0         0         0           0          10
Received             0         6         0           6          22

=== Hospital Demand & Unmet Demand ===
Hospital        Demand   Allocated  Unmet Demand  Status
H1                  10           0            10  Unmet
H2                   8           6             2  Partially Fulfilled
H3                   5           0             5  Unmet
```

### Test Case 4: Boundary Case — Completely Disconnected Network (`R = 0`)
- **Input File:** [test4_zero_routes_edge.txt](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/test_cases/test4_zero_routes_edge.txt)
```text
2 2 0
50 40
30 20
```
- **Observed Output:**
```text
=== Allocation Summary ===
Total Available Supply : 90
Total Hospital Demand  : 50
Maximum Allocation     : 0
Total Unmet Demand     : 50

=== Supplier-to-Hospital Allocation Matrix ===
Supplier            H1        H2   Allocated       Stock
S1                   0         0           0          50
S2                   0         0           0          40
Received             0         0           0          90

=== Hospital Demand & Unmet Demand ===
Hospital        Demand   Allocated  Unmet Demand  Status
H1                  30           0            30  Unmet
H2                  20           0            20  Unmet
```

---

## 7. Theoretical Analysis & Comparison

### Why Edmonds–Karp Fits This Problem
- **Exact Global Optimality:** By the **Max-Flow Min-Cut Theorem**, when no augmenting path exists in the residual network, the flow equals the capacity of a minimum cut—guaranteeing no higher allocation is physically possible.
- **Integral Solutions:** When all supplier stocks, hospital demands, and route capacities are integers, Edmonds–Karp guarantees integer allocations in the matrix (vital for indivisible supply crates/kits).
- **Multi-Source/Multi-Sink Reduction:** Adding `SS` and `TT` handles arbitrary numbers of suppliers and hospitals uniformly without modifying the core algorithm.
- **Predictable Polynomial Time:** Unlike generic DFS-based Ford–Fulkerson ($O(E \cdot f^*)$), BFS guarantees termination independent of the magnitude of stocks or demands.

### Assumptions
1. **Uniform / Fungible Commodity:** All suppliers provide the same type of medical supply (or aggregate supply units).
2. **Non-negative Integer Capacities, Stocks, and Demands:** Supports integer arithmetic without floating-point rounding error.
3. **Single-Hop Directed Routes:** Supplies move directly along allowed `Supplier -> Hospital` edges (though intermediate warehouses could easily be added as vertices).
4. **Equal Hospital Priority:** Objective is purely to maximize total units delivered; it does not weight one hospital's priority or transport cost higher than another (which would require Min-Cost Max-Flow).

### Time and Space Complexity
Let $V = S + H + 2$ be the number of vertices and $E = S + H + R$ be the number of forward directed edges (storing $2E$ directed entries counting reverse edges):
- **Time Complexity:**
  - General bound: **$O(V \cdot E^2)$**.
  - Each BFS takes $O(V + E)$ time. Because BFS picks shortest paths, the distance from `SS` to every vertex never decreases, and each of the $2E$ edges can become the bottleneck at most $O(V)$ times, giving $O(V \cdot E)$ augmentations total.
  - In terms of problem parameters: **$O\big((S + H) \cdot (S + H + R)^2\big)$**.
  - *(Note: In this bipartite-like network with `SS` and `TT`, paths have length 3 initially and remain very short in practice, so actual runtime is typically much faster than the worst-case bound.)*
- **Space Complexity:**
  - **$O(V + E) = O(S + H + R)$** for the adjacency list (storing $2E$ `Edge` objects), the BFS queue, and the `parentNode` / `parentEdgeIdx` arrays of size $V$, plus $O(S \cdot H)$ if storing the full output allocation matrix.

### Comparison: Edmonds–Karp vs. Straightforward Greedy Approach

| Aspect | Straightforward Greedy | Edmonds–Karp (Max Flow) |
| :--- | :--- | :--- |
| **Strategy** | Assign each supplier to the first available hospital with unmet demand and route capacity. | Repeatedly find shortest augmenting paths in the **residual graph** (including reverse edges) via BFS. |
| **Optimality** | **Not guaranteed.** Early greedy choices can trap later suppliers against saturated hospitals. | **Guaranteed optimal** (Max-Flow Min-Cut Theorem). |
| **Backtracking / Rerouting** | None—once allocated, a unit cannot be reassigned. | Uses reverse residual edges to undo suboptimal early allocations when needed. |
| **Concrete Failure Example** | On Test Case 1 (`S1=10, S2=8, H1=8, H2=12`), greedy assigns `S1->H1 (8)` and `S1->H2 (2)`. Then `S2` (only connected to `H1`) cannot send anything because `H1` is full. **Greedy delivers only `10` units.** | Reroutes `S1` away from `H1` onto `H2` via reverse edge `H1 -> S1`, letting `S2` supply `H1`. **Delivers `18` units (optimal).** |
| **Complexity** | $O(S + H + R)$ (faster single pass, but wrong answer on coupled bottlenecks). | $O(V \cdot E^2)$ (polynomial, exact). |

---

## 8. Submission Organization Checklist
- [HospitalSupplyAllocation.java](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/HospitalSupplyAllocation.java) — Complete, commented console-based Java source code.
- [HospitalSupplyAllocation_Report.md](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/HospitalSupplyAllocation_Report.md) — Full assignment report (input format, graph diagram, pseudocode, dry run, test report, complexity & greedy comparison).
- [test_cases/](file:///Users/ayushkumar/Desktop/DSA%203%20Sem%205/test_cases) — Reproducible test input files (`test1_dry_run_example.txt`, `test2_supply_gt_demand.txt`, `test3_boundary_zero_and_disconnected.txt`, `test4_zero_routes_edge.txt`).
