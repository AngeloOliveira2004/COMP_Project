package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.ClassKind;
import org.specs.comp.ollir.type.ClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;

import java.lang.annotation.ElementType;
import java.lang.reflect.Type;
import java.util.*;

public class LivenessAnalysis {

    private Map<Instruction, Set<String>> def; // Def map ,  Def: Write to a variable (e.g., instruction a = 0 will have `a` in its def set)
    private Map<Instruction, Set<String>> use; // Use map , Use: Read of a variable (e.g., instruction a = b + c will have `b` and `c` in its use set)
    private Map<Instruction, Set<String>> in; // In map , In: What variables are live in any of the incoming edges of the node
    private Map<Instruction, Set<String>> out; // Out map , Out: What variables are live in any of the outgoing edges of the node

    public LivenessAnalysis(){
        this.def = new HashMap<>();
        this.use = new HashMap<>();
        this.in = new HashMap<>();
        this.out = new HashMap<>();
    }


    public List<Map<Instruction, Set<String>>> generateLivenessSetsForMethod(Method method) {

        // Clear previous state
        this.def.clear();
        this.use.clear();
        this.in.clear();
        this.out.clear();

        // Initialize maps
        for (Instruction instruction : method.getInstructions()) {
            def.put(instruction, getDefMapping(instruction, method.getVarTable()));
            use.put(instruction, getUseMapping(instruction,method));
            in.put(instruction, new HashSet<>());
            out.put(instruction, new HashSet<>());
        }

        boolean changed;

        do {
            changed = false;

            // Deep copies of current IN and OUT for change tracking
            Map<Instruction, Set<String>> inCopy = new HashMap<>();
            Map<Instruction, Set<String>> outCopy = new HashMap<>();

            for (Instruction inst : method.getInstructions()) {
                inCopy.put(inst, new HashSet<>(in.get(inst)));
                outCopy.put(inst, new HashSet<>(out.get(inst)));
            }

            for (Instruction instruction : method.getInstructions()) {
                // OUT[n] = ∪ IN[s] for all successors s
                Set<String> newOut = new HashSet<>();

                for(Node succ : instruction.getSuccessors()) {
                    if(succ instanceof Instruction sucessorInstruction &&
                            sucessorInstruction.getNodeType() != NodeType.END) {
                        newOut.addAll(in.get(sucessorInstruction));
                    }
                }


                out.put(instruction, newOut);

                // IN[n] = USE[n] ∪ (OUT[n] − DEF[n])
                Set<String> useSet = use.getOrDefault(instruction, Set.of());
                Set<String> defSet = def.getOrDefault(instruction, Set.of());

                Set<String> outMinusDef = new HashSet<>(newOut);
                outMinusDef.removeAll(defSet);

                Set<String> newIn = new HashSet<>(useSet);
                newIn.addAll(outMinusDef);

                in.put(instruction, newIn);
            }

            // Check if IN or OUT changed
            for (Instruction instruction : method.getInstructions()) {
                if (!in.get(instruction).equals(inCopy.get(instruction)) ||
                        !out.get(instruction).equals(outCopy.get(instruction))) {
                    changed = true;
                    break;
                }
            }

        } while (changed);


        printLivenessSets(method);

        return List.of(in, out, def);
    }


    public HashSet<String> getDefMapping(Instruction instruction, HashMap<String, Descriptor> varTable){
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
                return new HashSet<>();
            }

            // If the variable is not a literal and is not a parameter or a field , then we can add it to the def set
            HashSet<String> defSet = new HashSet<>();
            String stringOperand = ((Operand) dest).getName();
            defSet.add(stringOperand);

            return defSet;
        }

        return new HashSet<>();
    }

    public HashSet<String> getUseMapping(Instruction instruction, Method method){
        // The use set contains the variables that are used in the instruction , which means that this can happen in any instruction
        // Which means we will have to handle all the instructions in here ; _ ;
        // Oh nevermind , we don't need to visit GOTO instruction since it doesn't use any variables , just change control flow

        var instructionType = instruction.getInstType();

        HashSet<String> operands = new HashSet<>();

        switch (instructionType) {
            case InstructionType.ASSIGN:
                // In case of an assignment , should only verify if the variables of the expr on the right side of the assignment are used
                AssignInstruction currentInstruction = (AssignInstruction) instruction;
                operands = getUseMapping(currentInstruction.getRhs(),method);
                break;

            case InstructionType.CALL: // Review this case later
                // In case of a call , should only verify if the variables of the parameters are used
                CallInstruction callInstruction = (CallInstruction) instruction;

                if(callInstruction.getInvocationKind().equals("New")){
                    break;
                }

                var argumentsCall = callInstruction.getArguments();

                if (callInstruction.getCaller() instanceof Operand && !ClassType.is(callInstruction.getCaller().getType(), ClassKind.CLASS) &&
                        !ClassType.is(callInstruction.getCaller().getType(), ClassKind.THIS)) {
                    String operandString = ((Operand) callInstruction.getCaller()).getName();

                    if(!isParameter(method, operandString)){
                        operands.add(operandString);
                    }
                }

                if(!argumentsCall.isEmpty()){

                    // Add the first argument if it is an operand if not can , be a case of a literal
                    if(argumentsCall.getFirst() instanceof Operand){
                        String operandString = ((Operand) argumentsCall.getFirst()).getName();
                        if(!isParameter(method, operandString)){
                            operands.add(operandString);
                        }
                    }

                    // Add the rest of the arguments , separated this call since I think that might have to add some cases later
                    for(var operand: argumentsCall.subList(1, argumentsCall.size())){
                        if(operand instanceof Operand){
                            String operandString = ((Operand) operand).getName();
                            if(!isParameter(method, operandString)){
                                operands.add(operandString);
                            }
                        }
                    }
                }

                break;

            case InstructionType.BRANCH:

                CondBranchInstruction branchInstruction = (CondBranchInstruction) instruction;

                for(var operand: branchInstruction.getOperands()){
                    if(operand instanceof Operand){
                        String operandString = ((Operand) operand).getName();
                        if(!isParameter(method, operandString)){
                            operands.add(operandString);
                        }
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
                        String operandString = op.getName();
                        if(!isParameter(method, operandString)){
                            operands.add(operandString);
                        }
                    }
                }

                break;

            case InstructionType.PUTFIELD:
                // In case of a putfield , should only add the third operand since the other two don't matter
                PutFieldInstruction putFieldInstruction = (PutFieldInstruction) instruction;
                var operand = putFieldInstruction.getOperands().get(2);

                // The first operand is a this , and the second is the field , so we only need to add it to the use set , only if the second operand is not a literal
                if(operand instanceof Operand){
                    String operandString = ((Operand) operand).getName();
                    if(!isParameter(method, operandString)){
                        operands.add(operandString);
                    }
                }
                break;

            case InstructionType.UNARYOPER:
                // In case of a unary operator , should add the operand with no need for extra-logic
                UnaryOpInstruction unaryOpInstruction = (UnaryOpInstruction) instruction;
                var unaryOperand = unaryOpInstruction.getOperand();

                if(unaryOperand instanceof Operand){
                    String operandString = ((Operand) unaryOperand).getName();
                    if(!isParameter(method, operandString)){
                        operands.add(operandString);
                    }
                }

                break;

            case InstructionType.BINARYOPER:
                // In a binary operator , should add the operands with no need for extra-logic

                BinaryOpInstruction binaryOpInstruction = (BinaryOpInstruction) instruction;
                if(binaryOpInstruction.getOperands() != null){
                    for(var binaryOperand : binaryOpInstruction.getOperands()){
                        if(binaryOperand instanceof Operand){
                            String operandString = ((Operand) binaryOperand).getName();
                            if(!isParameter(method, operandString)){
                                operands.add(operandString);
                            }
                        }
                    }
                }

                break;

            case InstructionType.NOPER:
                // In case of a no operation , should add the operand if it is in fact an operand

                SingleOpInstruction singleOpInstruction = (SingleOpInstruction) instruction;
                var singleOperand = singleOpInstruction.getSingleOperand();
                if(singleOperand instanceof Operand){
                    String operandString = ((Operand) singleOperand).getName();
                    if(!isParameter(method, operandString)){
                        operands.add(operandString);
                    }
                }

                break;

        }

        return operands;

    }

    public void printLivenessSets(Method method) {
        System.out.println("Liveness for method " + method.getMethodName() + ":");
        for (Instruction inst : method.getInstructions()) {
            System.out.println("Instr: " + inst);
            System.out.println("  DEF: " + def.get(inst));
            System.out.println("  USE: " + use.get(inst));
            System.out.println("  IN : " + in.get(inst));
            System.out.println("  OUT: " + out.get(inst));
            System.out.println();
        }
    }


    public boolean isParameter(Method method, String varName) {
        // Check if the variable is a parameter of the method
        for (var param : method.getParams()) {
            if (param instanceof Operand operand && operand.getName().equals(varName)) {
                return true;
            }
        }
        return false;

    }


}
