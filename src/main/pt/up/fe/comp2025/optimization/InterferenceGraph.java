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

    public InterferenceGraph( Method method,Map<Instruction, List<Operand>> def, Map<Instruction, List<Operand>> in, Map<Instruction, List<Operand>> out) {
        this.def = def;
        this.out = out;
        this.in = in;
        this.method = method;
    }

    public void buildGraph() {
        for (Instruction instruction : def.keySet()) {
            Set<Operand> defOutUnion = new HashSet<>();
            if (def.containsKey(instruction)) {
                defOutUnion.addAll(def.get(instruction));
            }
            if (out.containsKey(instruction)) {
                defOutUnion.addAll(out.get(instruction));
            }

            List<Operand> in_operands = in.getOrDefault(instruction, Collections.emptyList());

            // Intersect in with union of def and out
            for (Operand inOp : in_operands) {
                if (defOutUnion.contains(inOp)) continue;

                graph.putIfAbsent(inOp, new HashSet<>());

                for (Operand other : defOutUnion) {
                    if (!inOp.equals(other)) {
                        graph.putIfAbsent(other, new HashSet<>());
                        graph.get(inOp).add(other);
                        graph.get(other).add(inOp); // undirected
                    }
                }
            }
        }
    }

}

