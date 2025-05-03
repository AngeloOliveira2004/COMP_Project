package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;

import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.ReportType;
import pt.up.fe.comp.jmm.report.Stage;


import java.util.*;

public class InterferenceGraph {

    private final Map<String, Set<String>> graph = new HashMap<>(); // Each node is a variable name
    private final Map<Instruction, Set<String>> def;
    private final Map<Instruction, Set<String>> out;
    private final Map<Instruction, Set<String>> in;
    private final Method method;
    private final List<Report> reports = new ArrayList<>();

    private final Map<String, Integer> colorGraph = new HashMap<>(); // Variable name to register

    public InterferenceGraph(Method method,
                             Map<Instruction, Set<String>> def,
                             Map<Instruction, Set<String>> in,
                             Map<Instruction, Set<String>> out) {
        this.def = def;
        this.in = in;
        this.out = out;
        this.method = method;
    }

    public void buildGraph() {
        for (Instruction instruction : def.keySet()) {
            // union of DEF and OUT
            Set<String> defOutUnion = new HashSet<>();
            defOutUnion.addAll(def.getOrDefault(instruction, Set.of()));
            defOutUnion.addAll(out.getOrDefault(instruction, Set.of()));

            for (String var1 : defOutUnion) {
                graph.putIfAbsent(var1, new HashSet<>());
                for (String var2 : defOutUnion) {
                    if (!var1.equals(var2)) {
                        graph.get(var1).add(var2);
                        graph.putIfAbsent(var2, new HashSet<>());
                        graph.get(var2).add(var1);
                    }
                }
            }
        }
    }

    public void colorGraph(int k) {
        // Remove variables that don't need color
        for (String var : new HashSet<>(graph.keySet())) {
            if (!isAllocatableVariable(method, var)) {
                graph.remove(var);
            }
        }

        if (k == 0) {
            for (int trialK = 0; ; trialK++) {
                if (tryColorGraph(trialK)) return;
            }
        } else {
            int trialK;
            // Try to color with k registers
            for(trialK = 0; trialK <= k; trialK++) {
                if (tryColorGraph(trialK)) return;
            }

            // If it fails, try to color with k+1 registers , until it reaches so we can print the value inside the error
            for(trialK = k + 1; ; trialK++) {
                if (tryColorGraph(trialK)){

                reports.add(new Report(
                        ReportType.ERROR,
                        Stage.OPTIMIZATION,
                        -1, -1,
                        "Graph for method " + method.getMethodName() +" cannot be colored with " + k + " registers. It need at least " + trialK + " registers."
                        ));

                return;

                }
            }
        }
    }

    private boolean tryColorGraph(int k) {
        Stack<String> stack = new Stack<>();
        Map<String, Set<String>> graphCopy = new HashMap<>();

        // Deep copy
        for (var entry : graph.entrySet()) {
            graphCopy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        // Simplify
        while (!graphCopy.isEmpty()) {
            boolean removed = false;
            for (String node : new HashSet<>(graphCopy.keySet())) {
                if (graphCopy.get(node).size() < k) {
                    stack.push(node);
                    for (String neighbor : graphCopy.get(node)) {
                        Set<String> neighborSet = graphCopy.get(neighbor);
                        if (neighborSet != null) {
                            neighborSet.remove(node);
                        }
                    }
                    graphCopy.remove(node);
                    removed = true;
                    break;
                }
            }

            if (!removed) return false; // graph can't be simplified for given k
        }

        colorGraph.clear();

        // Assign colors
        while (!stack.isEmpty()) {
            String var = stack.pop();
            Set<Integer> usedColors = new HashSet<>();

            for (String neighbor : graph.getOrDefault(var, Set.of())) {
                Integer color = colorGraph.get(neighbor);
                if (color != null) usedColors.add(color);
            }

            for (int color = 0; color < k; color++) {
                if (!usedColors.contains(color)) {
                    colorGraph.put(var, color);
                    break;
                }
            }
        }

        return true;
    }

    public void printGraph() {
        System.out.println("Interference Graph:");
        for (String var : graph.keySet()) {
            System.out.print(var + " -> ");
            for (String neighbor : graph.get(var)) {
                System.out.print(neighbor + " ");
            }
            System.out.println();
        }
    }

    public Map<String, Integer> getColoring() {
        return colorGraph;
    }

    private boolean isAllocatableVariable(Method method, String varName) {
        if ("this".equals(varName)) return false;

        return method.getParams().stream()
                .filter(e -> e instanceof Operand)
                .map(e -> ((Operand) e).getName())
                .noneMatch(varName::equals);
    }

    public List<Report> getReports() {
        return reports;
    }


}
