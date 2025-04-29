package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;

import java.util.*;

public class InterferenceGraph {

    private final Map<Operand, Set<Operand>> graph = new HashMap<>();
    private final Map<Instruction, List<Operand>> def;
    private final Map<Instruction, List<Operand>> out;

    public InterferenceGraph( Map<Instruction, List<Operand>> def, Map<Instruction, List<Operand>> out) {
        this.def = def;
        this.out = out;
        buildGraph();
    }

    private void buildGraph() {
        for (Instruction instruction : def.keySet()) {
            Set<Operand> defOutUnion = new HashSet<>();

            // Union of def and out sets
            if (def.containsKey(instruction)) {
                defOutUnion.addAll(def.get(instruction));
            }
            if (out.containsKey(instruction)) {
                defOutUnion.addAll(out.get(instruction));
            }

            // For every pair of variables in the union, add undirected edge
            for (Operand op1 : defOutUnion) {
                graph.putIfAbsent(op1, new HashSet<>());

                for (Operand op2 : defOutUnion) {
                    if (!op1.equals(op2)) {
                        graph.putIfAbsent(op2, new HashSet<>());
                        graph.get(op1).add(op2);
                        graph.get(op2).add(op1); // non directed graph
                    }
                }
            }
        }
    }

}

