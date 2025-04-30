package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;

import java.util.*;

public class InterferenceGraph {

    private final Map<Operand, Set<Operand>> graph = new HashMap<>(); //each node represents a variable
    private final Map<Instruction, List<Operand>> def;
    private final Map<Instruction, List<Operand>> out;
    private final Map<Instruction, List<Operand>> in;
    private final Method method;

    private final Map<Operand, Integer> colorGraph = new HashMap<>(); //each variable is assigned a color

    // this is what i understood from the project description
    // constructor
    public InterferenceGraph( Method method,Map<Instruction, List<Operand>> def, Map<Instruction, List<Operand>> in, Map<Instruction, List<Operand>> out) {
        this.def = def;
        this.out = out;
        this.in = in;
        this.method = method;
    }

    public void buildGraph() {
        for (Instruction instruction : def.keySet()) {
            // compute union for out and def -> recommended in order to account for dead variables
            Set<Operand> defOutUnion = new HashSet<>();

            // add operands while avoiding NullPointerExceptions
            List<Operand> defList = def.get(instruction);
            if (defList != null) defOutUnion.addAll(defList);

            List<Operand> outList = out.get(instruction);
            if (outList != null) defOutUnion.addAll(outList);

            List<Operand> inOperands = in.getOrDefault(instruction, Collections.emptyList());

            // intersects union with the in set
            for (Operand inOp : inOperands) {
                if (defOutUnion.contains(inOp)) continue;

                graph.putIfAbsent(inOp, new HashSet<>());

                for (Operand other : defOutUnion) {
                    if (!inOp.equals(other)) {
                        graph.putIfAbsent(other, new HashSet<>());
                        graph.get(inOp).add(other);
                        graph.get(other).add(inOp); // makes graph undirected
                    }
                }
            }
        }
    }

    public void colorGraph(int k) {
        if (k == 0) {
            // this is the number input for the minimum registers -> try from 1 and increment until coloring succeeds
            for (int trialK = 1; ; trialK++) {
                if (tryColorGraph(trialK)) {
                    return;
                }
            }
        } else if ( k == -1){
            // calculate set of operands from graph to find out number of variables
            int var_num = graph.size();
            if (!tryColorGraph(var_num)) {
                System.err.println("Graph cannot be colored with " + k + " registers.");
            }
        }
        else {
            if (!tryColorGraph(k)) {
                System.err.println("Graph cannot be colored with " + k + " registers."); // throw error if register number is too small
            }
        }
    }

    private boolean tryColorGraph(int k) {
        Stack<Operand> stack = new Stack<>();
        Map<Operand, Set<Operand>> graphCopy = new HashMap<>();

        // copy original graph
        for (var entry : graph.entrySet()) {
            graphCopy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        // iteratively remove nodes with fewer than k neighbors
        while (!graphCopy.isEmpty()) {
            boolean removed = false;
            for (Operand node : new HashSet<>(graphCopy.keySet())) {
                if (graphCopy.get(node).size() < k) {
                    stack.push(node);
                    for (Operand neighbor : graphCopy.get(node)) {
                        graphCopy.get(neighbor).remove(node);
                    }
                    graphCopy.remove(node);
                    removed = true;
                    break;
                }
            }
            // no node with fewer than k neighbors
            if (!removed) {
                return false;
            }
        }

        colorGraph.clear(); // reset before assigning

        while (!stack.isEmpty()) {
            Operand node = stack.pop();
            Set<Integer> usedColors = new HashSet<>(); // colors used by neighbors
            for (Operand neighbor : graph.getOrDefault(node, Collections.emptySet())) {
                Integer reg = colorGraph.get(neighbor);
                if (reg != null) usedColors.add(reg);
            }

            // assign lowest color not used by neighbors
            for (int color = 0; color < k; color++) {
                if (!usedColors.contains(color)) {
                    colorGraph.put(node, color);
                    break;
                }
            }
        }

        return true;
    }

    // ONLY HERE FOR DEBUGGING!
    public void printGraph() {
        for (Operand node : graph.keySet()) {
            System.out.print(node.getName() + " -> ");
            for (Operand neighbor : graph.get(node)) {
                System.out.print(neighbor.getName() + " ");
            }
            System.out.println();
        }
    }

}

