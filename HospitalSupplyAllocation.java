import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.Scanner;

/**
 * Hospital Supply Allocation using the Edmonds-Karp Maximum Flow Algorithm.
 *
 * <p>Graph Model:
 * <ul>
 *   <li>Vertex 0: Super-Source (SS)</li>
 *   <li>Vertices 1 .. S: Suppliers (S1 .. SS)</li>
 *   <li>Vertices S+1 .. S+H: Hospitals (H1 .. HH)</li>
 *   <li>Vertex S+H+1: Super-Sink (TT)</li>
 * </ul>
 *
 * <p>Directed Edges & Capacities:
 * <ul>
 *   <li>SS -> Supplier i: capacity = stock[i]</li>
 *   <li>Supplier i -> Hospital j: capacity = allowed route capacity (only for allowed routes)</li>
 *   <li>Hospital j -> TT: capacity = demand[j]</li>
 * </ul>
 *
 * <p>Every directed edge has a corresponding reverse residual edge initialized with capacity 0.
 * Edmonds-Karp repeatedly uses Breadth-First Search (BFS) to find the shortest augmenting path
 * (fewest edges) in the residual graph and pushes bottleneck flow along it until no path remains.
 */
public class HospitalSupplyAllocation {

    /**
     * Represents a directed edge in the residual flow network.
     */
    static class Edge {
        final int to;             // Destination vertex index
        final int rev;            // Index of the matching reverse edge in adj.get(to)
        final long originalCap;   // Initial capacity (0 for reverse residual edges)
        final boolean isForward;  // True for original network edges, false for reverse edges
        long cap;                 // Current remaining (residual) capacity

        Edge(int to, int rev, long cap, boolean isForward) {
            this.to = to;
            this.rev = rev;
            this.originalCap = cap;
            this.cap = cap;
            this.isForward = isForward;
        }
    }

    /**
     * Encapsulates the flow network and Edmonds-Karp solver.
     */
    static class FlowNetwork {
        final int numVertices;
        final List<List<Edge>> adj;

        FlowNetwork(int numVertices) {
            this.numVertices = numVertices;
            this.adj = new ArrayList<>(numVertices);
            for (int i = 0; i < numVertices; i++) {
                this.adj.add(new ArrayList<>());
            }
        }

        /**
         * Adds a directed edge u -> v with the given capacity and its paired
         * reverse residual edge v -> u with initial capacity 0.
         */
        void addEdge(int u, int v, long capacity) {
            Edge forward = new Edge(v, adj.get(v).size(), capacity, true);
            Edge backward = new Edge(u, adj.get(u).size(), 0L, false);
            adj.get(u).add(forward);
            adj.get(v).add(backward);
        }

        /**
         * Computes the maximum flow from source to sink using Edmonds-Karp.
         *
         * @param source Super-source vertex index
         * @param sink   Super-sink vertex index
         * @return total maximum flow (maximum supply units allocated)
         */
        long edmondsKarp(int source, int sink) {
            if (source == sink) {
                return 0L;
            }

            long maxFlow = 0L;
            int[] parentNode = new int[numVertices];
            int[] parentEdgeIdx = new int[numVertices];

            // Repeat while BFS finds a shortest augmenting path from source to sink
            while (bfs(source, sink, parentNode, parentEdgeIdx)) {
                // Step 1: Determine bottleneck (minimum residual capacity) along the found path
                long bottleneck = Long.MAX_VALUE;
                for (int v = sink; v != source; v = parentNode[v]) {
                    int u = parentNode[v];
                    Edge edge = adj.get(u).get(parentEdgeIdx[v]);
                    bottleneck = Math.min(bottleneck, edge.cap);
                }

                // Step 2: Augment flow along the path and update reverse residual edges
                for (int v = sink; v != source; v = parentNode[v]) {
                    int u = parentNode[v];
                    Edge forward = adj.get(u).get(parentEdgeIdx[v]);
                    Edge reverse = adj.get(v).get(forward.rev);

                    forward.cap -= bottleneck;
                    reverse.cap += bottleneck;
                }

                maxFlow += bottleneck;
            }

            return maxFlow;
        }

        /**
         * Breadth-First Search over edges with positive residual capacity (cap > 0).
         * Records parent vertex and edge index to reconstruct the shortest augmenting path.
         */
        private boolean bfs(int source, int sink, int[] parentNode, int[] parentEdgeIdx) {
            Arrays.fill(parentNode, -1);
            Arrays.fill(parentEdgeIdx, -1);

            Queue<Integer> queue = new ArrayDeque<>();
            queue.offer(source);
            parentNode[source] = source; // Mark source visited

            while (!queue.isEmpty()) {
                int u = queue.poll();
                List<Edge> edges = adj.get(u);

                for (int i = 0; i < edges.size(); i++) {
                    Edge edge = edges.get(i);
                    // Traverse only unvisited neighbors across edges with remaining capacity > 0
                    if (parentNode[edge.to] == -1 && edge.cap > 0) {
                        parentNode[edge.to] = u;
                        parentEdgeIdx[edge.to] = i;

                        if (edge.to == sink) {
                            return true; // Shortest augmenting path to super-sink found
                        }
                        queue.offer(edge.to);
                    }
                }
            }

            return false; // No augmenting path exists in the residual network
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Hospital Supply Allocation (Edmonds-Karp Max Flow) ===");
        System.out.print("Enter number of suppliers (S), hospitals (H), and allowed routes (R): ");
        if (!scanner.hasNextInt()) {
            System.out.println("Invalid input: expected integers S, H, R.");
            return;
        }
        int numSuppliers = scanner.nextInt();
        int numHospitals = scanner.nextInt();
        int numRoutes = scanner.nextInt();

        if (numSuppliers < 0 || numHospitals < 0 || numRoutes < 0) {
            System.out.println("Error: S, H, and R must be non-negative integers.");
            return;
        }

        long[] stocks = new long[numSuppliers];
        long totalSupply = 0L;
        if (numSuppliers > 0) {
            System.out.print("Enter stock available at each of the " + numSuppliers + " supplier(s): ");
            for (int i = 0; i < numSuppliers; i++) {
                stocks[i] = scanner.nextLong();
                if (stocks[i] < 0) {
                    System.out.println("Error: Supplier stock cannot be negative.");
                    return;
                }
                totalSupply += stocks[i];
            }
        }

        long[] demands = new long[numHospitals];
        long totalDemand = 0L;
        if (numHospitals > 0) {
            System.out.print("Enter demand required at each of the " + numHospitals + " hospital(s): ");
            for (int j = 0; j < numHospitals; j++) {
                demands[j] = scanner.nextLong();
                if (demands[j] < 0) {
                    System.out.println("Error: Hospital demand cannot be negative.");
                    return;
                }
                totalDemand += demands[j];
            }
        }

        // Vertex indexing:
        // 0                  -> Super-Source (SS)
        // 1 .. S             -> Suppliers (0-based index i maps to 1 + i)
        // S+1 .. S+H         -> Hospitals (0-based index j maps to 1 + S + j)
        // S+H+1              -> Super-Sink (TT)
        final int superSource = 0;
        final int superSink = 1 + numSuppliers + numHospitals;
        FlowNetwork network = new FlowNetwork(superSink + 1);

        // 1. Connect Super-Source -> each Supplier with capacity = supplier stock
        for (int i = 0; i < numSuppliers; i++) {
            network.addEdge(superSource, 1 + i, stocks[i]);
        }

        // 2. Connect allowed Supplier -> Hospital routes
        if (numRoutes > 0) {
            System.out.println("Enter " + numRoutes + " allowed route(s) as: <supplierId 1..S> <hospitalId 1..H> <capacity>");
        }
        for (int r = 0; r < numRoutes; r++) {
            int u = scanner.nextInt(); // 1-based supplier ID
            int v = scanner.nextInt(); // 1-based hospital ID
            long cap = scanner.nextLong();

            if (u < 1 || u > numSuppliers || v < 1 || v > numHospitals) {
                System.out.println("Error: Route (" + u + " -> " + v + ") has an out-of-range ID.");
                return;
            }
            if (cap < 0) {
                System.out.println("Error: Route capacity cannot be negative.");
                return;
            }

            int supplierIdx = u - 1;
            int hospitalIdx = v - 1;
            network.addEdge(1 + supplierIdx, 1 + numSuppliers + hospitalIdx, cap);
        }

        // 3. Connect each Hospital -> Super-Sink with capacity = hospital demand
        for (int j = 0; j < numHospitals; j++) {
            network.addEdge(1 + numSuppliers + j, superSink, demands[j]);
        }

        // Run Edmonds-Karp to find maximum supply allocation
        long maxAllocation = network.edmondsKarp(superSource, superSink);

        // Extract supplier-to-hospital allocation matrix from forward route edges:
        // flow on an edge = originalCap - remainingCap
        long[][] allocationMatrix = new long[numSuppliers][numHospitals];
        long[] supplierSent = new long[numSuppliers];
        long[] hospitalReceived = new long[numHospitals];

        for (int i = 0; i < numSuppliers; i++) {
            int supplierVertex = 1 + i;
            for (Edge edge : network.adj.get(supplierVertex)) {
                if (edge.isForward && edge.to >= 1 + numSuppliers && edge.to < superSink) {
                    int hospitalIdx = edge.to - (1 + numSuppliers);
                    long flowUsed = edge.originalCap - edge.cap;
                    allocationMatrix[i][hospitalIdx] += flowUsed;
                    supplierSent[i] += flowUsed;
                    hospitalReceived[hospitalIdx] += flowUsed;
                }
            }
        }

        // Print Summary
        System.out.println();
        System.out.println("=== Allocation Summary ===");
        System.out.println("Total Available Supply : " + totalSupply);
        System.out.println("Total Hospital Demand  : " + totalDemand);
        System.out.println("Maximum Allocation     : " + maxAllocation);
        System.out.println("Total Unmet Demand     : " + (totalDemand - maxAllocation));

        // Print Supplier-to-Hospital Allocation Matrix
        System.out.println();
        System.out.println("=== Supplier-to-Hospital Allocation Matrix ===");
        if (numSuppliers == 0 || numHospitals == 0) {
            System.out.println("(No suppliers or hospitals to display in matrix)");
        } else {
            System.out.printf("%-12s", "Supplier");
            for (int j = 0; j < numHospitals; j++) {
                System.out.printf("%10s", "H" + (j + 1));
            }
            System.out.printf("%12s%12s%n", "Allocated", "Stock");

            for (int i = 0; i < numSuppliers; i++) {
                System.out.printf("%-12s", "S" + (i + 1));
                for (int j = 0; j < numHospitals; j++) {
                    System.out.printf("%10d", allocationMatrix[i][j]);
                }
                System.out.printf("%12d%12d%n", supplierSent[i], stocks[i]);
            }

            System.out.printf("%-12s", "Received");
            for (int j = 0; j < numHospitals; j++) {
                System.out.printf("%10d", hospitalReceived[j]);
            }
            System.out.printf("%12d%12d%n", maxAllocation, totalSupply);
        }

        // Print Each Hospital's Unmet Demand
        System.out.println();
        System.out.println("=== Hospital Demand & Unmet Demand ===");
        if (numHospitals == 0) {
            System.out.println("(No hospitals)");
        } else {
            System.out.printf("%-12s%10s%12s%14s  %s%n",
                    "Hospital", "Demand", "Allocated", "Unmet Demand", "Status");
            for (int j = 0; j < numHospitals; j++) {
                long unmet = demands[j] - hospitalReceived[j];
                String status;
                if (unmet == 0) {
                    status = "Fulfilled";
                } else if (hospitalReceived[j] == 0) {
                    status = "Unmet";
                } else {
                    status = "Partially Fulfilled";
                }
                System.out.printf("%-12s%10d%12d%14d  %s%n",
                        "H" + (j + 1), demands[j], hospitalReceived[j], unmet, status);
            }
        }

        scanner.close();
    }
}
