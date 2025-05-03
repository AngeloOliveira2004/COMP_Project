package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OllirErrorException;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.Instruction;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;

import java.util.*;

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
        List<Report> allReports = new ArrayList<>();

        for(Method method: classUnit.getMethods()){
            if(method.isConstructMethod()) continue;

            // Liveness analysis for the respective method
            List<Map<Instruction, Set<String>>> inAndOut = this.livenessAnalysis.generateLivenessSetsForMethod(method);

            // Get the in, out and def sets , based on the liveness analysis done before
            Map<Instruction, Set<String>> inSet = inAndOut.getFirst();
            Map<Instruction, Set<String>> outSet = inAndOut.get(1);
            Map<Instruction, Set<String>> defSet = inAndOut.getLast();


            // Build the interference graph
             InterferenceGraph interferenceGraph = new InterferenceGraph(method,defSet, inSet, outSet);


            interferenceGraph.buildGraph();
            System.out.println("Interference graph for method " + method.getMethodName() + ":");
            interferenceGraph.printGraph(); // FOR DEBUGGING ONLY

            interferenceGraph.colorGraph(registers);

            applyColoringToVarTable(method, interferenceGraph.getColoring());

            allReports.addAll(interferenceGraph.getReports());

            // Print the coloring result
            System.out.println("Coloring result for method " + method.getMethodName() + ":");
            for (Map.Entry<String, Integer> entry : interferenceGraph.getColoring().entrySet()) {
                System.out.println("Variable: " + entry.getKey() + ", Color: " + entry.getValue());
            }

            System.out.println(method.getVarTable());

        }
        if (!allReports.isEmpty()) {
            for (Report report : allReports) {
                System.err.println(report);
            }
        }
    }

    public static void applyColoringToVarTable(Method method, Map<String, Integer> coloring) {
        var varTable = method.getVarTable();
        int baseOffset = method.isStaticMethod() ? 0 : 1; // account for 'this'
        baseOffset += method.getParams().size(); // skip parameters

        for (Map.Entry<String, Integer> entry : coloring.entrySet()) {
            String varName = entry.getKey();
            int assignedColor = entry.getValue();

            if (!varTable.containsKey(varName)) continue;

            boolean isReserved = "this".equals(varName) ||
                    method.getParams().stream()
                            .filter(e -> e instanceof Operand)
                            .map(e -> ((Operand) e).getName())
                            .anyMatch(varName::equals);

            if (!isReserved) {
                var descriptor = varTable.get(varName);
                descriptor.setVirtualReg(baseOffset + assignedColor);
            }
        }
    }



}
