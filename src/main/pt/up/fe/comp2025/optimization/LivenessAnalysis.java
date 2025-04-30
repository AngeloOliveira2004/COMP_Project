package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.lang.annotation.ElementType;
import java.lang.reflect.Type;
import java.util.*;

public class LivenessAnalysis {

    private Map<Instruction, List<Operand>> def; // Def map ,  Def: Write to a variable (e.g., instruction a = 0 will have `a` in its def set)
    private Map<Instruction, List<Operand>> use; // Use map , Use: Read of a variable (e.g., instruction a = b + c will have `b` and `c` in its use set)
    private Map<Instruction, List<Operand>> in; // In map , In: What variables are live in any of the incoming edges of the node
    private Map<Instruction, List<Operand>> out; // Out map , Out: What variables are live in any of the outgoing edges of the node

    public LivenessAnalysis(){
        this.def = new HashMap<>();
        this.use = new HashMap<>();
        this.in = new HashMap<>();
        this.out = new HashMap<>();
    }


    public List<Map<Instruction, List<Operand>>> generateLivenessSetsForMethod(Method method){

        // Generate the sets for each instruction
        for(Instruction instruction : method.getInstructions()){
            def.put(instruction, getDefMapping(instruction, method.getVarTable()));
            use.put(instruction, getUseMapping(instruction));
            in.put(instruction, new ArrayList<>());
            out.put(instruction, new ArrayList<>());

        }

        ArrayList<Instruction> instructionsList = method.getInstructions();

        while(true){

            // In the first operation it starts with the in and out sets empty
            // On the first on forward they should already have something from the first pass , and we try to improve it
            Map<Instruction, List<Operand>> inCopy = new HashMap<>(in);
            Map<Instruction, List<Operand>> outCopy = new HashMap<>(out);

            for(Instruction instruction: instructionsList){

                // In this we need to see if the instruction has a successor , if it has we need to add the out set of the successor to the in set
                boolean hasOnlySuccessor = instruction.getSucc1() != null;
                boolean isSuccessorLeaf = instruction.getSucc1().getNodeType() == NodeType.END;

                boolean hasTwoSucessors = instruction.getSucc2() != null;

                // If the sucessor is not a leaf, this means that the current Instruction out is the same has the successor in

                List<Operand> inst_out = new ArrayList<>();

                if(!isSuccessorLeaf && hasOnlySuccessor){
                    inst_out = in.get(instruction.getSucc1());
                    if(hasTwoSucessors){
                        inst_out.addAll(in.get(instruction.getSucc2()));
                    }
                }

                out.replace(instruction, inst_out);

                List<Operand> temp_out = out.get(instruction);

                if (!temp_out.isEmpty()) {

                    int operand_index = 0;
                    while (operand_index < method.getVarTable().size()) {

                        boolean operandNull = temp_out.get(operand_index) == null;
                        boolean isDefined = this.def.get(instruction).get(operand_index) != null;

                        if (!operandNull && isDefined) {
                            outCopy.remove(operand_index);
                            operand_index--;
                        } else {
                            temp_out.set(operand_index, null);
                        }
                        operand_index++;
                    }

                    temp_out.addAll(in.get(instruction.getSucc2()));

                    in.replace(instruction, temp_out);
                }
            }

            boolean changed = false;
            for (Instruction instruction : instructionsList) {
                if (!Objects.equals(this.in.get(instruction), inCopy.get(instruction)) ||
                        !Objects.equals(this.out.get(instruction), outCopy.get(instruction))) {
                    changed = true;
                    break;
                }
            }

            if (!changed) {
                break;
            }

        }

        List<Map<Instruction, List<Operand>>> method_in_out = new ArrayList<>();
        method_in_out.add(in);
        method_in_out.add(out);
        method_in_out.add(def);

        return method_in_out;
    }

    public List<Operand> getDefMapping(Instruction instruction, HashMap<String, Descriptor> varTable){
        // The def set contains the variables that are defined in the instruction , which means that this can only happen when the
        // instruction is an assignment (being it an array assignment or a normal assignment)

        if(instruction.getInstType().equals(InstructionType.ASSIGN)){
            AssignInstruction currentInstruction = (AssignInstruction) instruction;
            Element dest = currentInstruction.getDest();
            var destType = dest.getType();
            Descriptor descriptor = varTable.get( ((Operand) dest).getName());

            // We need to do extra verification in here , for example
            // 1. The variable is not a parameter or a field (Don't need to be in the def set , since they don't need an extra register)
            // 2. The variable is not a literal (If a literal the value should be acessed directly)

            if(dest.isLiteral() || descriptor.getScope().equals(VarScope.PARAMETER) || descriptor.getScope().equals(VarScope.FIELD)){
                return null;
            }

            // If the variable is not a literal and is not a parameter or a field , then we can add it to the def set
            List<Operand> defSet = new ArrayList<>();
            defSet.add((Operand) dest);

            return defSet;
        }

        return null;
    }

    public List<Operand> getUseMapping(Instruction instruction){
        // The use set contains the variables that are used in the instruction , which means that this can happen in any instruction
        // Which means we will have to handle all the instructions in here ; _ ;
        // Oh nevermind , we don't need to visit GOTO instruction since it doesn't use any variables , just change control flow

        var instructionType = instruction.getInstType();

        List<Operand> operands = new ArrayList<>();

        switch (instructionType) {
            case InstructionType.ASSIGN:
                // In case of an assignment , should only verify if the variables of the expr on the right side of the assignment are used
                AssignInstruction currentInstruction = (AssignInstruction) instruction;
                operands = getUseMapping(currentInstruction.getRhs());
                break;

            case InstructionType.CALL: // Review this case later
                // In case of a call , should only verify if the variables of the parameters are used
                CallInstruction callInstruction = (CallInstruction) instruction;

                var argumentsCall = callInstruction.getArguments();

                if (callInstruction.getCaller() instanceof Operand) {
                    operands.add((Operand) callInstruction.getCaller());
                }

                if(!argumentsCall.isEmpty()){

                    // Add the first argument if it is an operand if not can , be a case of a literal
                    if(argumentsCall.getFirst() instanceof Operand){
                        operands.add((Operand) argumentsCall.getFirst());
                    }

                    // Add the rest of the arguments , separated this call since I think that might have to add some cases later
                    for(var operand: argumentsCall.subList(1, argumentsCall.size())){
                        if(operand instanceof Operand){
                            operands.add((Operand) operand);
                        }
                    }
                }

                break;

            case InstructionType.BRANCH:

                CondBranchInstruction branchInstruction = (CondBranchInstruction) instruction;

                for(var operand: branchInstruction.getOperands()){
                    if(operand instanceof Operand){
                        operands.add((Operand) operand);
                    }
                }

                break;

            case InstructionType.RETURN:

                // In case of a return , should only verify if the variables of the return value are used
                ReturnInstruction returnInstruction = (ReturnInstruction) instruction;
                var optionalOperand = returnInstruction.getOperand();

                // Has to be done this way since this is an optional operand
                if (returnInstruction.hasReturnValue() && optionalOperand.isPresent()) {
                    Element operand = optionalOperand.get();
                    if (operand instanceof Operand op) {
                        operands.add(op);
                    }
                }

                break;

            case InstructionType.PUTFIELD:
                // In case of a putfield , should only add the third operand since the other two don't matter
                PutFieldInstruction putFieldInstruction = (PutFieldInstruction) instruction;
                var operand = putFieldInstruction.getOperands().get(2);
                if(operand instanceof Operand){
                    operands.add((Operand) operand);
                }
                break;

            case InstructionType.GETFIELD:

                // In case of a getfield , should only add the first two operands since the other last doesn't matter
                GetFieldInstruction getFieldInstruction = (GetFieldInstruction) instruction;
                var firstOperand = getFieldInstruction.getOperands().get(0);
                var secondOperand = getFieldInstruction.getOperands().get(1);
                if(firstOperand instanceof Operand){
                    operands.add((Operand) firstOperand);
                }

                if(secondOperand instanceof Operand){
                    operands.add((Operand) secondOperand);
                }

                break;

            case InstructionType.UNARYOPER:
                // In case of a unary operator , should add the operand with no need for extra-logic
                UnaryOpInstruction unaryOpInstruction = (UnaryOpInstruction) instruction;
                var unaryOperand = unaryOpInstruction.getOperand();

                if(unaryOperand instanceof Operand){
                    operands.add((Operand) unaryOperand);
                }

                break;

            case InstructionType.BINARYOPER:
                // In a binary operator , should add the operands with no need for extra-logic

                BinaryOpInstruction binaryOpInstruction = (BinaryOpInstruction) instruction;
                if(binaryOpInstruction.getOperands() != null){
                    for(var binaryOperand : binaryOpInstruction.getOperands()){
                        if(binaryOperand instanceof Operand){
                            operands.add((Operand) binaryOperand);
                        }
                    }
                }

                break;

            case InstructionType.NOPER:
                // In case of a no operation , should add the operand if it is in fact an operand

                SingleOpInstruction singleOpInstruction = (SingleOpInstruction) instruction;
                var singleOperand = singleOpInstruction.getSingleOperand();
                if(singleOperand instanceof Operand){
                    operands.add((Operand) singleOperand);
                }

                break;

        }

        return operands;

    }

}
