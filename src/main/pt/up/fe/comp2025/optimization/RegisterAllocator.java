package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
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

    public RegisterAllocator(OllirResult ollirResult, int registersCount){
        this.classUnit = ollirResult.getOllirClass();
        this.registers = registersCount; // If value is 0 , try to use the minimum possible , else it should use the number specified
    }


    public void allocateRegisters() {
        // Build the CFGs graph
        classUnit.buildCFGs();
        classUnit.buildVarTables();

        for(Method method: classUnit.getMethods()){
            if(method.isConstructMethod()) continue;

            List<Instruction> instructionList = method.getInstructions();

            // Build the interference graph
            Map<Instruction, Set<String>> def = new HashMap<>();
            Map<Instruction, Set<String>> use = new HashMap<>();

            for(Instruction instruction: instructionList){

            }

            for(Instruction instruction: method.getInstructions()){

            }
        }

    }
}
