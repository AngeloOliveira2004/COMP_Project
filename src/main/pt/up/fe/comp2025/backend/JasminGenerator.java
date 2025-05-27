package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;

    Method currentMethod;

    boolean hasIaLoad = true;

    boolean canBeiinc = false;

    private final JasminUtils types;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;

        types = new JasminUtils(ollirResult);

        hasIaLoad = true;

        canBeiinc = false;

        types.resetStackCounter();

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(CallInstruction.class, this::generateCall);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCondInstruction);
        generators.put(OpCondInstruction.class, this::generateOpCondInstruction);
    }

    private String generateSingleOpCondInstruction(SingleOpCondInstruction instruction) {

        StringBuilder code = new StringBuilder();

        code.append(apply(instruction.getCondition()));

        code.append("ifne ").append(instruction.getLabel()).append(NL);

        return code.toString();
    }

    private String generateGoto(GotoInstruction gotoInstruction) {

        StringBuilder code = new StringBuilder();

        code.append("goto ").append(gotoInstruction.getLabel()).append(NL);

        return code.toString();
    }

    private String generateOpCondInstruction(OpCondInstruction instruction) {

        StringBuilder code = new StringBuilder();

        code.append(apply(instruction.getCondition()));

        code.append("ifne ").append(instruction.getLabel()).append(NL);

        return code.toString();
    }

    private String generateGetField(GetFieldInstruction getFieldInstruction) {
        StringBuilder code = new StringBuilder();

        // Load the object from which we are getting the field
        var object = getFieldInstruction.getObject();
        code.append(apply(object));

        String fieldName = getFieldInstruction.getField().getName();
        String className = ollirResult.getOllirClass().getClassName();

        Type fieldType = getFieldInstruction.getField().getType();
        String fieldTypeJasmin = types.toJasminType(fieldType.toString());

        // Generate the putfield instruction
        code.append("getfield ").append(className).append("/").append(fieldName).append(" ").append(fieldTypeJasmin).append(NL);

        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putFieldInstruction) {
        StringBuilder code = new StringBuilder();

        // Load the object from which we are getting the field
        var object = putFieldInstruction.getObject();
        code.append(apply(object));

        // Load the value to be put in the field
        code.append(apply(putFieldInstruction.getValue()));

        // Get the field name and class name
        String fieldName = putFieldInstruction.getField().getName();
        String className = ollirResult.getOllirClass().getClassName();


        Type fieldType = putFieldInstruction.getField().getType();
        String fieldTypeJasmin = types.toJasminType(fieldType.toString());

        // Generate the putfield instruction
        code.append("putfield ").append(className).append("/").append(fieldName).append(" ").append(fieldTypeJasmin).append(NL);

        return code.toString();
    }

    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        var superClass = classUnit.getSuperClass();
        var fullSuperClass = "java/lang/Object";

        if(superClass != null){
            fullSuperClass = types.getFullImportName(superClass);
        }

        code.append(".super ").append(fullSuperClass).append(NL).append(NL);

        // generate fields
        for (var field : classUnit.getFields()) {
            String fieldName = field.getFieldName();
            String fieldType = types.toJasminType(field.getFieldType().toString());
            String fieldModifier = types.getModifier(field.getFieldAccessModifier());

            code.append(".field ").append(fieldModifier).append("'").append(fieldName).append("'").append(" ").append(fieldType).append(NL);
        }

        code.append(NL);

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }

    private String generateMethod(Method method) {
        //Example:
        // .method <PUBLIC> <Static> ([ARGS])? ([RETURN])
        // .limit stack n
        // .limit locals n
        // <code>
        // .end method

        types.resetStackCounter();
        //System.out.println("STARTING METHOD " + method.getMethodName());
        // set method
        currentMethod = method;

        StringBuilder code = new StringBuilder();
        StringBuilder initialCode = new StringBuilder();

        // calculate modifier
        var modifier = types.getModifier(method.getMethodAccessModifier());

        if(method.isStaticMethod()){
            modifier += "static ";
        }

        var methodName = method.getMethodName();

        var paramTypes = new StringBuilder();

        // Get the specific parameter types for that method
        for (var param : method.getParams()) {
            var paramType = types.toJasminType(param.getType().toString());
            paramTypes.append(paramType);
        }

        var params = paramTypes.toString();
        var returnType = types.toJasminType(method.getReturnType().toString());

        // generate method signature : .method <PUBLIC,PRIVATE,PROTECTED> <STATIC> ([ARGS])? ([RETURN])
        initialCode.append("\n.method ").append(modifier)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);

        for (var inst : method.getInstructions()) {
            method.getLabels().entrySet().stream()
                    .filter(entry -> entry.getValue().equals(inst))
                    .findFirst()
                    .ifPresent(entry -> code.append(entry.getKey()).append(":").append(NL));
            String instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            String[] instructionLines = instCode.split("\\r?\\n");
            for (String line : instructionLines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.endsWith(":") && !trimmed.startsWith(";")) {
                    types.updateStack(trimmed);
                }
            }

            code.append(instCode);

            if(inst.getInstType().equals(InstructionType.CALL)){
                CallInstruction callInstruction = (CallInstruction) inst;
                if(!callInstruction.getReturnType().toString().equals("VOID")){
                    // If the call instruction is a void method we pop the stack
                    code.append(TAB).append("pop").append(NL);
                }
            }
        }

        code.append(".end method\n");

        // Add limits
        initialCode.append(TAB).append(".limit stack ").append(types.getMaxStackCounter()).append(NL); // Like this for now , might need to discover how stack works later on
        initialCode.append(TAB).append(".limit locals ").append(types.getLimitLocals(method)).append(NL);


        initialCode.append(code);

        // unset method
        currentMethod = null;
        return  initialCode.toString();
    }

    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();


        // store value in the stack in destination
        var lhs = assign.getDest();


        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;


        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        if(assign.getRhs().getInstType().equals(InstructionType.BINARYOPER)){
            // If the right-hand side is a binary operation, we can check if it is an iinc pattern
            BinaryOpInstruction binaryOp = (BinaryOpInstruction) assign.getRhs();
            boolean isleftVariable = binaryOp.getLeftOperand() instanceof Operand op && currentMethod.getVarTable().get(op.getName()).getVirtualReg() == reg.getVirtualReg();
            boolean isRightVariable = binaryOp.getRightOperand() instanceof Operand op && currentMethod.getVarTable().get(op.getName()).getVirtualReg() == reg.getVirtualReg();
            if(isleftVariable || isRightVariable){
                canBeiinc = true;
            }
        }

        var codeRhs = apply(assign.getRhs());

        // Check if we are dealing with an iinc instruction, if we are we do not need to load nothing , just use the instruction directly
        if(codeRhs.startsWith("iinc")){
            canBeiinc = false;
            return codeRhs;
        }


        String storeInstr;

        if(operand instanceof ArrayOperand arrayOperand) {
            this.hasIaLoad = false;
            code.append(apply(lhs));
            this.hasIaLoad = true;
            code.append(codeRhs);
            code.append("iastore").append(NL); // Store the array element

        }else{
            code.append(codeRhs);
            storeInstr = types.getStoreInstruction(operand.getType().toString(), reg.getVirtualReg());
            code.append(storeInstr).append(reg.getVirtualReg()).append(NL);
        }

        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        var literalValue = literal.getLiteral();

        try {
            int value = Integer.parseInt(literalValue);

            if (value >= -1 && value <= 5) {
                return "iconst_" + (value == -1 ? "m1" : value ) + NL;
            } else if (value >= -128 && value <= 127) {
                return "bipush " + value + NL;
            } else if (value >= -32768 && value <= 32767) {
                return "sipush " + value + NL;
            } else {
                return "ldc " + value + NL;
            }

        } catch (NumberFormatException e) {
            return "ldc " + literalValue + NL;
        }
    }

    private String generateOperand(Operand operand) {
        //get register
        StringBuilder code = new StringBuilder();

        var reg = currentMethod.getVarTable().get(operand.getName());
        int index = reg.getVirtualReg();
        String type = reg.getVarType().toString();

        String instruction;

        instruction = types.getLoadInstruction(type, index);

        code.append(instruction).append(index).append(NL);

        if(operand instanceof ArrayOperand arrayOperand){
            code.append(apply(arrayOperand.getIndexOperands().getFirst()));
            if(this.hasIaLoad) code.append("iaload").append(NL); // Load the array element
        }

        return code.toString();

    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        var left = binaryOp.getLeftOperand();
        var right = binaryOp.getRightOperand();

        // Only consider INT32 , for this case
        if ((left.getType().toString().equals("INT32") || right.getType().toString().equals("INT32")) && (binaryOp.getOperation().getOpType() == OperationType.ADD || binaryOp.getOperation().getOpType() == OperationType.SUB) && this.canBeiinc) {

            // Check for iinc pattern: variable + constant
            if (left instanceof Operand && right instanceof LiteralElement) {
                int increment = Integer.parseInt(((LiteralElement) right).getLiteral());

                if(binaryOp.getOperation().getOpType() == OperationType.SUB){
                    increment = -increment;
                }

                if(increment > -128 && increment < 127){
                    // Get variable index
                    int varIndex = currentMethod.getVarTable().get(((Operand) left).getName()).getVirtualReg();

                    return "iinc " + varIndex + " " + increment + NL;
                }
            }

            // Also check if constant is on the left side
            if (right instanceof Operand && left instanceof LiteralElement) {
                int increment = Integer.parseInt(((LiteralElement) left).getLiteral());

                if(binaryOp.getOperation().getOpType() == OperationType.SUB){
                    increment = -increment;
                }

                if(increment > -128 && increment < 127){
                    // Get variable index
                    int varIndex = currentMethod.getVarTable().get(((Operand) right).getName()).getVirtualReg();

                    return "iinc " + varIndex + " " + increment + NL;
                }
            }
        }

        // Load values on the left and on the right
        code.append(apply(left));
        code.append(apply(right));

        // verify operation type
        String op;
        switch (binaryOp.getOperation().getOpType()) {
            case ADD:
                op = "add";
                break;
            case SUB:
                op = "sub";
                break;
            case MUL:
                op = "mul";
                break;
            case DIV:
                op = "div";
                break;
            default:
                code.append(generateOtherBinaryOps(binaryOp));
                return code.toString();
        }

        // TODO: Hardcoded for int type, needs to be expanded
        var typePrefix = "i";

        code.append(typePrefix + op).append(NL);

        return code.toString();
    }

    private String generateOtherBinaryOps(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();
        int currentBinaryCounter = types.getCurrentBinaryCounter();

        var left = binaryOp.getLeftOperand();
        var right = binaryOp.getRightOperand();

        // Check if right operand is 0 -> in order to use more efficient stack ops
        boolean rightIsZero = right instanceof LiteralElement && "0".equals(((LiteralElement) right).getLiteral());
        boolean leftIsZero = left instanceof LiteralElement && "0".equals(((LiteralElement) left).getLiteral());

        switch (binaryOp.getOperation().getOpType()) {
            case LTH -> {
                if (rightIsZero) {
                    code.append("iflt ");
                } else if (leftIsZero) {
                    code.append("ifgt ");
                } else {
                    code.append("if_icmplt ");
                }
            }
            case GTH -> {
                if (rightIsZero) {
                    code.append("ifgt ");
                } else if (leftIsZero) {
                    code.append("iflt ");
                } else {
                    code.append("if_icmpgt ");
                }
            }
            case EQ -> {
                if (rightIsZero || leftIsZero) {
                    code.append("ifeq ");
                } else {
                    code.append("if_icmpeq ");
                }
            }
            case NEQ -> {
                if (rightIsZero || leftIsZero) {
                    code.append("ifne ");
                } else {
                    code.append("if_icmpne ");
                }
            }
            case LTE -> {
                if (rightIsZero) {
                    code.append("ifle ");
                } else if (leftIsZero) {
                    code.append("ifge ");
                } else {
                    code.append("if_icmple ");
                }
            }
            case GTE -> {
                if (rightIsZero) {
                    code.append("ifge ");
                } else if (leftIsZero) {
                    code.append("ifle ");
                } else {
                    code.append("if_icmpge ");
                }
            }
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        }

        code.append("j_true_").append(currentBinaryCounter).append(NL)
                .append("iconst_0").append(NL)
                .append("goto j_end_").append(currentBinaryCounter).append(NL)
                .append("j_true_").append(currentBinaryCounter).append(":").append(NL)
                .append("iconst_1").append(NL)
                .append("j_end_").append(currentBinaryCounter).append(":").append(NL);

        return code.toString();
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOpInstruction) {
        var code = new StringBuilder();

        // Load value
        code.append(apply(unaryOpInstruction.getOperand()));

        code.append("iconst_1").append(NL); // Load 1 to the stack

        code.append("ixor").append(NL); // XOR with -1

        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        var returnType = returnInst.getReturnType().toString();

        // If the return values has an operand and is not empty it should be also added to the code
        if(returnInst.getOperand().isPresent()){
            // load return value
            code.append(apply(returnInst.getOperand().get()));
        }

        if(returnType.equals("VOID")){
            code.append("return").append(NL); // In case the return type is void we put "return"
        }else if(returnType.equals("INT32") || returnType.equals("BOOLEAN")){
            code.append("ireturn").append(NL); //The case where i return an int or a boolean
        }else{
            code.append("areturn").append(NL); //The other case types
        }

        return code.toString();
    }

    private String loadArrayVariable(ArrayOperand operand) {
        var reg = currentMethod.getVarTable().get(operand.getName());
        int regNum = reg.getVirtualReg();
        String type = operand.getType().toString();

        // Choose correct store instruction
        String storeInstr;

        storeInstr = types.getStoreInstruction(type, regNum);

        return storeInstr;

    }

    private String generateCall(CallInstruction callInstruction) {
        String invocationKind = callInstruction.getInvocationKind().toLowerCase();

        return switch (invocationKind) {
            case "arraylength" -> generateCallArrayLength( (ArrayLengthInstruction) callInstruction);
            case "invokestatic" -> generateCallStatic( (InvokeStaticInstruction) callInstruction);
            case "invokevirtual" -> generateCallVirtual( (InvokeVirtualInstruction) callInstruction);
            case "invokespecial" -> generateCallSpecial( (InvokeSpecialInstruction) callInstruction);
            case "new" -> generateCallNew((NewInstruction) callInstruction);
            default -> throw new UnsupportedOperationException("Unsupported invocation kind: " + invocationKind);
        };
    }

    private String generateCallArrayLength(ArrayLengthInstruction callInstruction) {
        StringBuilder code = new StringBuilder();
        code.append(apply(callInstruction.getCaller()));
        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generateCallStatic(InvokeStaticInstruction callInstruction) {
        StringBuilder code = new StringBuilder();

        LiteralElement element = (LiteralElement) callInstruction.getMethodName();
        String methodName = element.getLiteral();

        Operand operandCall = (Operand) callInstruction.getCaller();
        String className = types.getFullImportName(operandCall.getName());

        String returnType = types.toJasminType(callInstruction.getReturnType().toString());

        StringBuilder argumentTypes = new StringBuilder();
        for (var arg : callInstruction.getArguments()) {
            code.append(apply(arg));
            argumentTypes.append(types.toJasminType(arg.getType().toString()));
        }

        code.append("invokestatic ")
                .append(className).append("/")
                .append(methodName)
                .append("(").append(argumentTypes).append(")")
                .append(returnType).append(NL);

        return code.toString();
    }

    private String generateCallVirtual(InvokeVirtualInstruction callInstruction) {
        StringBuilder code = new StringBuilder();

        LiteralElement element = (LiteralElement) callInstruction.getMethodName();
        String methodName = element.getLiteral();

        String operandString = callInstruction.getCaller().getType().toString();
        String className = types.getFullImportName(types.getTextObjectRef(operandString));


        String returnType = types.toJasminType(callInstruction.getReturnType().toString());


        // Load the caller object
        code.append(apply(callInstruction.getCaller()));

        StringBuilder argumentTypes = new StringBuilder();
        for (var arg : callInstruction.getArguments()) {
            code.append(apply(arg));
            argumentTypes.append(types.toJasminType(arg.getType().toString()));
        }

        code.append("invokevirtual ")
                .append(className).append("/")
                .append(methodName)
                .append("(").append(argumentTypes).append(")")
                .append(returnType).append(NL);

        return code.toString();
    }

    private String generateCallSpecial(InvokeSpecialInstruction callInstruction) {
        StringBuilder code = new StringBuilder();

        // Load the caller (for constructor call like new X(); invokespecial <init>)
        code.append(apply(callInstruction.getCaller()));

        Operand operandCall = (Operand) callInstruction.getCaller();
        String importName = types.getFullImportName(types.getTextObjectRef(operandCall.getType().toString()));


        code.append("invokenonvirtual ")
                .append(importName).append("/<init>()V").append(NL);

        return code.toString();
    }

    private String generateCallNew(NewInstruction callInstruction) {

        Operand operandCall = (Operand) callInstruction.getCaller();

        if(operandCall.getName().equals("array")){
            return apply(callInstruction.getArguments().getFirst()) + "newarray int" + NL;
        }else{
            String className = types.getFullImportName(operandCall.getName());
            return "new " + className + NL;
        }
    }
}