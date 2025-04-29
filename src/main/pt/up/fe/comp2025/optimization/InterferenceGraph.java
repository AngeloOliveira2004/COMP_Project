package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;

import java.util.*;

public class InterferenceGraph {

    private final Map<Operand, Set<Operand>> graph = new HashMap<>();
    private final Map<Instruction, List<Operand>> def;
    private final Map<Instruction, List<Operand>> out;
    private final Map<Instruction, List<Operand>> in;
    private final Method method;

    // this is what i understood from the project description
    public InterferenceGraph( Method method,Map<Instruction, List<Operand>> def, Map<Instruction, List<Operand>> in, Map<Instruction, List<Operand>> out) {
        this.def = def;
        this.out = out;
        this.in = in;
        this.method = method;
    }

    public void buildGraph() {
        for (Instruction instruction : def.keySet()) {
            Set<Operand> defOutUnion = new HashSet<>();

            List<Operand> defList = def.get(instruction);
            if (defList != null) defOutUnion.addAll(defList);

            List<Operand> outList = out.get(instruction);
            if (outList != null) defOutUnion.addAll(outList);

            List<Operand> inOperands = in.getOrDefault(instruction, Collections.emptyList());

            for (Operand inOp : inOperands) {
                if (defOutUnion.contains(inOp)) continue;

                graph.putIfAbsent(inOp, new HashSet<>());

                for (Operand other : defOutUnion) {
                    if (!inOp.equals(other)) {
                        graph.putIfAbsent(other, new HashSet<>());
                        graph.get(inOp).add(other);
                        graph.get(other).add(inOp);
                    }
                }
            }
        }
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

