package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OllirErrorException;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RegisterAllocator {

    private int registers;
    private ClassUnit classUnit;
    private LivenessAnalysis livenessAnalysis;

    public RegisterAllocator(OllirResult ollirResult, int registersCount){
        this.classUnit = ollirResult.getOllirClass();
        this.registers = registersCount; // If value is 0 , try to use the minimum possible , else it should use the number specified
        this.livenessAnalysis = new LivenessAnalysis();
    }


    public void allocateRegisters() {
        // Build the CFGs graph

        try {
            classUnit.checkMethodLabels();
        } catch (OllirErrorException e) {
            throw new RuntimeException(e);
        }

        classUnit.buildCFGs();
        classUnit.buildVarTables();

        for(Method method: classUnit.getMethods()){
            if(method.isConstructMethod()) continue;

            var a = method.getInstructions();

            // Liveness analysis for the respective method
            List<Map<Instruction, List<Operand>>> inAndOut = this.livenessAnalysis.generateLivenessSetsForMethod(method);

            // Get the in, out and def sets , based on the liveness analysis done before
            Map<Instruction, List<Operand>> inSet = inAndOut.getFirst();
            Map<Instruction, List<Operand>> outSet = inAndOut.get(1);
            Map<Instruction, List<Operand>> defSet = inAndOut.getLast();

            // Build the interference graph
            InterferenceGraph interferenceGraph = new InterferenceGraph(method,defSet, inSet, outSet);

            interferenceGraph.buildGraph();
            System.out.println("Interference graph for method " + method.getMethodName() + ":");
            interferenceGraph.printGraph(); // FOR DEBUGGING ONLY

            interferenceGraph.colorGraph(registers);

            // Allocate registers

            // Map<Instruction, Set<Operand>> interferenceMap = interferenceGraph.getInterferenceMap();









        }

    }
}
