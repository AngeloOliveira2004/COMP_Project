package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExpressionPass  extends AnalysisVisitor {

    private final Set<JmmNode> visitedNodes = new HashSet<>();

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS , this::visitArrayAccess);
        addVisit(Kind.NEW_ARRAY , this::visitNewArray);
        addVisit(Kind.NEW_OBJECT , this::visitNewObject);
        addVisit(Kind.VAR_REF , this::visitVarRef);
        addVisit(Kind.THIS_REF , this::visitThisRef);
        addVisit(Kind.LENGTH_ACCESS , this::visitLengthAccess);
        addVisit(Kind.ARRAY_INIT , this::visitArrayInit);

        addVisit(Kind.PARENTHESIZED_EXPR, this::visitParenthesizedExpression );
        addVisit(Kind.BINARY_OP , this::visitBinaryOp);
        addVisit(Kind.NOT_EXPR , this::visitNotExpression);
        addVisit(Kind.LOGICAL_COMPARATOR , this::visitLogical);
        addVisit(Kind.LOGICAL_AND , this::visitLogical);
        addVisit(Kind.LOGICAL_OR , this::visitLogical);
        addVisit(Kind.INCREMENT, this::visitIncrement);
    }

    public Type parseTypeString(String s) {
        s = s.replace("Type [", "").replace("]", "").trim();

        String[] parts = s.split(",");
        String name = "";
        boolean isArray = false;

        for (String part : parts) {
            String[] keyValue = part.trim().split("=");
            if (keyValue.length == 2) {
                String key = keyValue[0].trim();
                String value = keyValue[1].trim();

                if (key.equals("name")) {
                    name = value;
                } else if (key.equals("isArray")) {
                    isArray = Boolean.parseBoolean(value);
                }
            }
        }
        return new Type(name, isArray);
    }


    public JmmNode getParentMethodNode(JmmNode node) {
        while (node.getParent() != null) {
            node = node.getParent();

            String nodeType = node.getKind();

            if(nodeType.equals("MethodDecl")){
                return node;
            }
        }

        return null;
    }



    private Void visitBinaryOp(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode leftNode = jmmNode.getChild(0);
        JmmNode rightNode = jmmNode.getChild(1);
        String operator = jmmNode.get("op");

        // Process left operand
        if(leftNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(leftNode, symbolTable);
        } else if(leftNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(leftNode, symbolTable);
        } else {
            if(!visitedNodes.contains(leftNode)) {
                setNodeType(leftNode, symbolTable);
            }
        }

        // Process right operand
        if(rightNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(rightNode, symbolTable);
        } else if(rightNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(rightNode, symbolTable);
        } else {

            if(!visitedNodes.contains(rightNode)) {
                setNodeType(rightNode, symbolTable);
            }
        }

        // Get types from the nodes after they've been processed
        Type leftType = parseTypeString(leftNode.get("type"));
        Type rightType = parseTypeString(rightNode.get("type"));

        // Type checking logic
        switch (operator) {
            case "+", "-", "*", "/" -> {
                // For arithmetic operators, both operands must be integers
                if (leftType.equals(new Type("int" , false)) && rightType.equals(new Type("int" , false))) {
                    jmmNode.putObject("type", new Type("int" , false));

                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for arithmetic operation: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.putObject("type", new Type("error" , false));
                }
            }
            default -> {
                // Unknown operator
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                jmmNode.getLine(),
                                jmmNode.getColumn(),
                                "Unknown operator: " + operator,
                                null)
                );
                jmmNode.putObject("type", new Type("error" , false));
            }
        }

        return null;
    }

    private Void visitParenthesizedExpression(JmmNode jmmNode, SymbolTable symbolTable) {
        // A parenthesized expression should have exactly one child
        if (jmmNode.getNumChildren() != 1) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Parenthesized expression should have exactly one child",
                            null)
            );
            jmmNode.putObject("type", new Type("error" , false));
            return null;
        }

        JmmNode childNode = jmmNode.getChild(0);

        // Process the child node
        if(childNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(childNode, symbolTable);
        } else if(childNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(childNode, symbolTable);
        } else {
            // Handle literal or identifier directly
            setNodeType(childNode, symbolTable);
        }

        // Copy the type from child to parent
        jmmNode.putObject("type", childNode.get("type"));

        return null;
    }

    // Helper method to set the type for direct nodes (literals, identifiers)
    public void setNodeType(JmmNode node, SymbolTable symbolTable) {

        if(visitedNodes.contains(node)) {
            return;
        }

        visitedNodes.add(node);

        String currentMethod = this.getParentMethodNode(node).get("name");

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        switch (node.getKind()) {
            case "IntegerLiteral":
                node.putObject("type", new Type("int" , false));
                break;
            case "BooleanFalse":
            case "BooleanTrue":
                node.putObject("type", new Type("boolean" , false));
                break;
            case "VarRef":
                // For variables, look up their type in the symbol table
                String varName = node.get("name");

                Type variableType = jmmSymbolTable.getVariableAssignedType(varName , currentMethod);

                if(variableType.getName().equals("error")) {

                    boolean isImported = symbolTable.getImports().stream().anyMatch(imp -> imp.endsWith(varName + ']'));

                    if(isImported) {
                        //For some reason AST considers import objects method calls like import A; A.foo() like A is a variable.
                        //Variable name is in fact an import and should not give any error
                        //let's evaluate the type of the node as an object method call
                        //this is scale up until the parent variable and assign it's type to the node
                        //we should only need to
                        JmmNode parentNode = node.getParent();

                        if(parentNode.getKind().equals(Kind.WHILE_STMT.toString()) || parentNode.getKind().equals(Kind.IF_STMT.toString())) {
                            addReport(
                                    Report.newError(
                                            Stage.SEMANTIC,
                                            node.getLine(),
                                            node.getColumn(),
                                            "Method calls not suported on If and While statements " + node.get("name"),
                                            null)
                            );
                            node.putObject("type", new Type("error" , false));
                            return;
                        }

                        JmmNode grandParentNode = parentNode.getParent();

                        String assignedVariable = grandParentNode.get("value");
                        JmmNode scope = this.getParentMethodNode(grandParentNode);

                        Type assignedVariableType = jmmSymbolTable.getVariableAssignedType(assignedVariable, scope.get("name"));

                        node.putObject("type", assignedVariableType);
                        return;
                    }


                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Undefined variable: " + varName,
                                    null)
                    );
                    node.putObject("type", new Type("error" , false));
                    return;
                }else{
                    node.putObject("type", variableType);
                }

                break;
            case "ThisRef":
                node.putObject("type", new Type(symbolTable.getClassName(), false));
                break;
            case "MethodCall":

                /**
                 * In the method call we have to verify 3 things:
                 *      does the method exist? if not , does the class have superclass
                 *      is the method name imported? if yes just assume that the type is correct.
                 *      is it being called by a variable? if yes confirm if the variable is not actually an imported object
                * */
                String methodBeingCalledName = node.get("value");

                /** First let's see if the method exists*/

                if(!node.getChildren().getFirst().hasAttribute("type")){
                    this.setNodeType(node.getChildren().getFirst(), symbolTable);
                }

                Type varType = this.parseTypeString(node.getChildren().getFirst().get("type"));

                boolean doesMethodExist =
                        symbolTable.getMethods().contains(methodBeingCalledName)
                        && Objects.equals(varType.getName(), jmmSymbolTable.getClassName());


                /** If the method does not exist we have to check 2 things:
                 *  Is the object that is calling the method of an imported type?
                 *  Does the class extend another
                 * */
                if(!doesMethodExist) {
                    //Check if there is superclass
                    boolean doesSuperClassExist = !symbolTable.getSuper().isEmpty();

                    //fetch the type of the variable calling the method
                    //the variable calling the method wil always be the first child
                    JmmNode callingNode = node.getChildren().getFirst();
                    Type callingNodeType = null;

                    if(!callingNode.hasAttribute("type")){
                        this.setNodeType(callingNode, symbolTable);
                    }

                    callingNodeType = this.parseTypeString(callingNode.get("type"));
                    String callingNodeTypeName = callingNodeType.getName();

                    boolean isImported = symbolTable.getImports().stream()
                            .anyMatch(imp -> imp.endsWith(callingNodeTypeName + ']'));

                    /**
                     * In cases like a = A.foo() we have to verify if the object calling the method call is not an import itself
                     *
                     * */
                    String callerName = node.get("caller");

                    boolean isImportedMethodCalling = symbolTable.getImports().contains("[" + callerName + "]");

                    /** If the method is either imported or part of the extended class we just assume the type that we need
                     *  However method calls can only happen inside :
                     *  EXPR_STMT , ASSIGN_STMT , RETURN_STMT , ARRAY_ASSIGN_STMT
                     *  Therefore we have to use a different logic for each one
                     * */
                    if(isImported || doesSuperClassExist || isImportedMethodCalling) {

                        String parentNodeKind = node.getParent().getKind();

                        switch (parentNodeKind) {

                            case "AssignStmt":
                                //In this case we have to get the type of the variable being assigned

                                //AssignStatement Node will be the parent node
                                JmmNode parentNode = node.getParent();

                                //value of the node tells use the variable being assigned this value
                                String variableName = parentNode.get("value");

                                //Get the scope it's name
                                JmmNode scope = this.getParentMethodNode(parentNode);
                                String scopeName = scope.get("name");

                                //Get the type of the variable
                                Type assignedType = ((JmmSymbolTable) symbolTable).getVariableAssignedType(variableName , scopeName);

                                //if the value is an array acces like a[0] we just tell that it is an int. Otherwie just asign the value to the node
                                if(assignedType.equals(new Type("int" , true))){
                                    node.putObject("type", new Type("int" , false));
                                }else{
                                    node.putObject("type", assignedType);
                                }

                                return;

                            case "ArrayAssignStmt":
                                //There can only be int array therefore just put type int on node
                                node.putObject("type", new Type("int" , false));
                                return;
                            case "ExprStmt":
                                //Put the type of the variable making the method call

                                JmmNode exprNode = node.getChildren().getFirst();

                                if(!exprNode.hasAttribute("type")){
                                    this.setNodeType(exprNode, symbolTable);
                                }

                                Type exprNodeType = this.parseTypeString(exprNode.get("type"));

                                node.putObject("type", exprNodeType);
                                break;
                            case "ReturnStmt":
                                //fetch the return type of the function and assign it to the

                                JmmNode functionCallNode = this.getParentMethodNode(node);

                                Type returnType = symbolTable.getReturnType(functionCallNode.get("name"));

                                if(!returnType.getName().equals("void")){
                                    node.putObject("type", returnType);
                                }else{

                                    addReport(
                                            Report.newError(
                                                    Stage.SEMANTIC,
                                                    node.getLine(),
                                                    node.getColumn(),
                                                    "Cannot have return statement on void function",
                                                    null)
                                    );

                                    node.putObject("type", new Type("error" , false));
                                }

                                return;

                            default:
                                addReport(
                                    Report.newError(
                                        Stage.SEMANTIC,
                                        node.getLine(),
                                        node.getColumn(),
                                        "Imported call not supported when parent is of kind: " + node.getParent().getKind(),
                                        null)
                                );
                                node.putObject("type", new Type("error" , false));
                                return ;
                        }
                    }
                }else{

                    //check if the parent method is not a prohibited one

                    if(  !(node.getParent().getKind().equals(Kind.ARRAY_ASSIGN_STMT.toString())
                            || node.getParent().getKind().equals(Kind.EXPR_STMT.toString())
                            || node.getParent().getKind().equals(Kind.ASSIGN_STMT.toString())
                            || node.getParent().getKind().equals(Kind.RETURN_STMT.toString())
                    ))
                    {
                        addReport(
                                Report.newError(
                                        Stage.SEMANTIC,
                                        node.getLine(),
                                        node.getColumn(),
                                        "Imported call not supported when parent is of kind: " + node.getParent().getKind(),
                                        null)
                        );
                        node.putObject("type", new Type("error" , false));
                        return ;
                    }

                    //method exists therefore fetch the return type of the function and assign it to the node
                    Type returnType = symbolTable.getReturnType(methodBeingCalledName);

                    if(!returnType.getName().equals("void")){
                        node.putObject("type", returnType);
                    }else{

                        addReport(
                                Report.newError(
                                        Stage.SEMANTIC,
                                        node.getLine(),
                                        node.getColumn(),
                                        "Cannot have return statement on void function",
                                        null)
                        );

                        node.putObject("type", new Type("error" , false));
                    }

                    return;
                }


                node.putObject("type", new Type("error" , false));

                return;

//
//                String methodName = node.get("value");
//
//
//                if(!node.getChildren().isEmpty() && node.getChildren().getFirst().getKind().equals(Kind.VAR_REF.toString())) {
//                    if(!node.getChildren().getFirst().hasAttribute("type")){
//                        this.setNodeType(node.getChildren().getFirst(), symbolTable);
//                    }
//                    Type varRefType = parseTypeString(node.getChildren().getFirst().get("type"));
//
////                    if(varRefType.getName().equals("int") || varRefType.getName().equals("boolean")) {
////
////                        if(varRefType.equals(new Type("int" , true))){
////                            node.putObject("type", new Type("int" , false));
////                            return;
////                        }
////
////                        node.putObject("type", varRefType);
////                        return;
////                    }
//
//                    methodName = varRefType.getName();
//                }
//
//                String finalMethodName = methodName;
//                boolean isImported = symbolTable.getImports().stream()
//                        .anyMatch(imp -> imp.endsWith(finalMethodName + ']'));
//
//                if(isImported || (finalMethodName.equals(symbolTable.getClassName()) && !symbolTable.getSuper().isEmpty() )) {
//                    if(!(node.getParent().getKind().equals(Kind.EXPR_STMT.toString()) || node.getParent().getKind().equals(Kind.ASSIGN_STMT.toString()) || node.getParent().getKind().equals(Kind.RETURN_STMT.toString()) || node.getParent().getKind().equals(Kind.ARRAY_ASSIGN_STMT.toString()))) {
//                        addReport(
//                                Report.newError(
//                                        Stage.SEMANTIC,
//                                        node.getLine(),
//                                        node.getColumn(),
//                                        "Imported call not supported when parent is of kind: " + node.getParent().getKind(),
//                                        null)
//                        );
//                        node.putObject("type", new Type("error" , false));
//                        return ;
//                    }
//
//                    if(node.getParent().getKind().equals(Kind.RETURN_STMT.toString())) {
//                        JmmNode function = this.getParentMethodNode(node);
//
//                        String functionName = function.get("name");
//
//                        Type functionReturnType = ((JmmSymbolTable) symbolTable).getFunctionReturnType(functionName);
//
//                        node.putObject("type", functionReturnType);
//                        return;
//                    }
//
//                    //If the method call is from an import variable, we have to climb up to the parent node and assign the proper variable type
//
//                    JmmNode value = node.getParent();
//                    JmmNode scope = this.getParentMethodNode(node);
//                    String scopeName = scope.get("name");
//                    String parentName;
//                    if(value.hasAttribute("value")){
//                        parentName = value.get("value");
//                    }else{ //This case is made keeping in mind it can be an ExprStmt
//                        parentName = this.getParentMethodNode(value).get("name");
//                    }
//
//                    Type parentType = jmmSymbolTable.getVariableAssignedType(parentName, scopeName);
//
//                    node.putObject("type", parentType);
//                    break;
//                };
//
//                Type returnType = symbolTable.getReturnType(methodName);
//
//                if(returnType == null){
//                    addReport(
//                            Report.newError(
//                                    Stage.SEMANTIC,
//                                    node.getLine(),
//                                    node.getColumn(),
//                                    "Undefined method call: " + methodName,
//                                    null)
//                    );
//                    node.putObject("type", new Type("error" , false));
//                    return;
//                }
//
//                node.putObject("type", returnType);
//                break;
            case "ArrayAccess":

                JmmNode offset = node.getChildren().get(1);
                JmmNode variable = node.getChildren().get(0);

                String variableName = variable.get("name");
                Type variableAssignedType = jmmSymbolTable.getVariableAssignedType(variableName , currentMethod);
                String variableAssignedTypeName = variableAssignedType.getName();
                var offsetType = offset.getKind();

                switch (offsetType) {
                    case "VarRef":
                        String secondVariableName = offset.get("name");

                        Type secondVariableAssignedType = jmmSymbolTable.getVariableAssignedType(secondVariableName , currentMethod);

                        if(secondVariableAssignedType.getName().equals("int")) {

                            node.putObject("type", new Type("int" , false));

                        }else{
                            addReport(
                                    Report.newError(
                                            Stage.SEMANTIC,
                                            node.getLine(),
                                            node.getColumn(),
                                            "Array Access must be done with Integer.  " + secondVariableAssignedType.getName() + " encountered",
                                            null)
                            );
                            node.putObject("type", new Type("error" , false));
                        }

                        break;
                    case "IntegerLiteral":
                        node.putObject("type", new Type(variableAssignedTypeName , false));
                        break;
                    case "ArrayAccess":
                        this.setNodeType(offset, symbolTable);

                        Type offsetValue = parseTypeString(offset.get("type"));

                        if(offsetValue.getName().equals("int")) {
                            node.putObject("type", new Type("int" , false));
                        }else{
                            addReport(
                                    Report.newError(
                                            Stage.SEMANTIC,
                                            node.getLine(),
                                            node.getColumn(),
                                            "Array Access must be done with Integer.  " + offsetValue.getName() + " encountered",
                                            null)
                            );
                        }
                        break;
                    case "BinaryOp":
                        visitBinaryOp(offset,symbolTable);
                        if(offset.getObject("type", Type.class).equals(new Type("int",false))){
                            node.putObject("type", new Type("int", false));
                        }
                        break;
                    default:
                        addReport(
                                Report.newError(
                                        Stage.SEMANTIC,
                                        node.getLine(),
                                        node.getColumn(),
                                        "Array Access must be done with Integer.  " + offsetType + " encountered",
                                        null)
                        );
                        node.putObject("type", new Type("error" , false));
                }
                break;
            case "ParenthesizedExpr":
                this.visitParenthesizedExpression(node, symbolTable);
                break;
            case "BinaryOp":
                this.visitBinaryOp(node, symbolTable);
                break;
            case "AssignStmt":
                Type secondVariableAssignedType = jmmSymbolTable.getVariableAssignedType(node.get("value") , currentMethod);
                node.putObject("type", secondVariableAssignedType);
                break;
            case "LogicalAnd":
            case "LogicalOr":
            case "LogicalComparator":
                this.visitLogical(node, symbolTable);
                break;
            case "LengthAccess":
                this.visitLengthAccess(node, symbolTable);
                break;
            default:
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "Unknown expression type: " + node.getKind(),
                                null)
                );
                node.putObject("type", new Type("error" , false));
                break;
        }
    }

    private Void visitArrayAccess(JmmNode jmmNode, SymbolTable symbolTable) {

        this.setNodeType(jmmNode, symbolTable);

        Type nodeType = parseTypeString(jmmNode.get("type"));

        if(nodeType.getName().equals("error")) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Cannot assign type " + jmmNode.getKind() + "on ArrayAccess",
                            null)
            );
        }

        JmmNode array = jmmNode.getChild(0);

        this.setNodeType(array,symbolTable);

        Type arrayType = parseTypeString(array.get("type"));

        if(!arrayType.isArray()) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Cannot access length of non-array type " + nodeType.getName(),
                            null)
            );
        }

        if(!nodeType.getName().equals("int")) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Array must be of type int but got" + nodeType.getName() + " instead",
                            null)
            );
        }

        return null;
    }

    private Void visitNewArray(JmmNode jmmNode, SymbolTable symbolTable) {

        String varName = jmmNode.getParent().get("value");
        JmmNode scope = this.getParentMethodNode(jmmNode);

        JmmSymbolTable table = (JmmSymbolTable) symbolTable;

        Type varType = table.getVariableAssignedType(varName , scope.get("name"));

        JmmNode child = jmmNode.getChildren().getFirst();

        if(!child.hasAttribute("type")) {
            this.setNodeType(child , symbolTable);
        }

        var childType = parseTypeString(child.get("type"));

        if(!childType.getName().equals("int") && childType.isArray()) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Integer Expected. " + childType + " found",
                            null)
            );
        }

        jmmNode.putObject("type", varType);

        return null;
    }


    //New Object can either be import or super class
    private Void visitNewObject(JmmNode jmmNode, SymbolTable symbolTable) {

        //Let's verify if the object is imported or it is the superclass or if it is the current class
        String obejectName = jmmNode.get("name");

        String superClassName = symbolTable.getSuper();
        String className = symbolTable.getClassName();

        List<String> imports = symbolTable.getImports();

        if(superClassName.isEmpty()) {
            if(obejectName.equals(superClassName)) {
                jmmNode.putObject("type", new Type(obejectName , false));
                return null;
            }
        }

        if(className.equals(obejectName)){
            jmmNode.putObject("type", new Type(className , false));
            return null;
        }

        for(var importValue : imports){
            if(importValue.contains( obejectName + "]")) {
                jmmNode.putObject("type", new Type(obejectName , false));
                return null;
            }

        }

        addReport(
                Report.newError(
                        Stage.SEMANTIC,
                        jmmNode.getLine(),
                        jmmNode.getColumn(),
                        "Undeclared type " + obejectName,
                        null)
        );


        return null;
    }

    private Void visitLengthAccess(JmmNode jmmNode, SymbolTable symbolTable) {

        JmmNode parent = jmmNode.getParent();
        JmmNode scope = this.getParentMethodNode(jmmNode);
        JmmSymbolTable table = (JmmSymbolTable) symbolTable;
        Type parentType = null;

        if(!jmmNode.get("name").equals("length")){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "To access length you should use, .length",
                            null)
            );
        }



        if(parent.getKind().equals(Kind.WHILE_STMT.toString())
                || parent.getKind().equals(Kind.IF_STMT.toString())
                || parent.getKind().equals(Kind.BINARY_OP.toString())) {
            String input = jmmNode.get("caller");
            Pattern pattern = Pattern.compile(".*?([a-zA-Z_][a-zA-Z0-9_]*)\\.length");
            Matcher matcher = pattern.matcher(input);
            String variableName = null;
            if (matcher.find()) {
                variableName = matcher.group(1);
            }

            if(variableName == null) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                jmmNode.getLine(),
                                jmmNode.getColumn(),
                                "Null variable name " + input,
                                null)
                );
                jmmNode.putObject("type", new Type("error" , false));
                return null;
            }

            parentType = table.getVariableAssignedType(variableName , scope.get("name"));

//            if(parentType.isArray() != true){
//                addReport(
//                    Report.newError(
//                            Stage.SEMANTIC,
//                            jmmNode.getLine(),
//                            jmmNode.getColumn(),
//                            "Length access must be done over an array. " + parentType + " found",
//                            null)
//                );
//            }

            jmmNode.putObject("type", new Type("int" , false));
            return null;
        }else{
            parentType = table.getVariableAssignedType(parent.get("value") , scope.get("name"));
        }

        if(!(Objects.equals(parentType, new Type("int", false))) ) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            ".length returns type int but " + parent.get("value") + " encountered",
                            null)
            );
        }

        jmmNode.putObject("type", new Type("int" , false));

        return null;
    }

    private Void visitArrayInit(JmmNode jmmNode, SymbolTable symbolTable) {

        JmmSymbolTable table = (JmmSymbolTable) symbolTable;

        JmmNode parent = jmmNode.getParent();

        //if the parent is a method call, the array init is being passed directly as an argument
        if(parent.getKind().equals(Kind.METHOD_CALL.toString())){
            //So only have to check if all child nodes are the same type
            //if so the type of the object will be the type of the child nodes. Otherwise error

            if(jmmNode.getChildren().isEmpty()){
                jmmNode.putObject("type", new Type("int", true));
                return null;
            }

            JmmNode firstChild = jmmNode.getChildren().getFirst();

            if(!firstChild.hasAttribute("type")) {
                setNodeType(firstChild , symbolTable);
            }

            Type firstChildType = parseTypeString(firstChild.get("type"));

            for(JmmNode child : jmmNode.getChildren()) {
                if(!child.hasAttribute("type")) {
                    setNodeType(child , symbolTable);
                }

                Type childType = parseTypeString(child.get("type"));

                if(!childType.equals(firstChildType)) {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "All array elements must have the same type",
                                    null)
                    );
                    jmmNode.putObject("type", new Type("error" , false));
                    return null;
                }
            }

            jmmNode.putObject("type", new Type(firstChildType.getName() , true));
            return null;
        }

        JmmNode scope = this.getParentMethodNode(jmmNode);

        Type parentAssignedType = table.getVariableAssignedType(parent.get("value") , scope.get("name"));

        for(JmmNode child : jmmNode.getChildren()) {
            if(!child.hasAttribute("type")) {
                setNodeType(child, symbolTable);
            }

            Type childType = parseTypeString(child.get("type"));

            if(!(childType.getName().equals(parentAssignedType.getName()) && !childType.isArray())) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                jmmNode.getLine(),
                                jmmNode.getColumn(),
                                "Cannot assign type " + childType + "on ArrayAccess. Expected " + parentAssignedType,
                                null)
                );
            }
        }

        jmmNode.putObject("type", new Type(parentAssignedType.getName(),true));

        return null;
    }

    private Void visitVarRef(JmmNode jmmNode, SymbolTable symbolTable) {
        this.setNodeType(jmmNode, symbolTable);
        return null;
    }

    private Void visitThisRef(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode methodDeclarationParentNode = getParentMethodNode(jmmNode);
        if(methodDeclarationParentNode.get("isStatic").equals("true")){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Cannot use 'this' in a static context",
                            null)
            );
            jmmNode.putObject("type", new Type("error" , false));
            return null;
        }
        this.setNodeType(jmmNode, symbolTable);
        return null;
    }

    private Void visitNotExpression(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode childNode = jmmNode.getChild(0);

        if (childNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(childNode, symbolTable);
        } else if (childNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(childNode, symbolTable);
        } else {
            setNodeType(childNode, symbolTable);
        }

        Type childType = parseTypeString(childNode.get("type"));
        if (childType.getName().equals("boolean")) {
            jmmNode.putObject("type", new Type("boolean", false));
        } else {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Logical NOT operator can only be applied to boolean types. Found: " + childType,
                            null)
            );
            jmmNode.putObject("type", new Type("error", false));
        }

        return null;
    }

    private Void visitLogical(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode leftNode = null;
        JmmNode rightNode = null;
        Type leftType = null;
        Type rightType = null;

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        String operator = jmmNode.get("op");

        leftNode = jmmNode.getChild(0);
        rightNode = jmmNode.getChild(1);

        // Process left operand
        if (leftNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(leftNode, symbolTable);
        } else if (leftNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(leftNode, symbolTable);
        } else if (!visitedNodes.contains(leftNode)) {
            setNodeType(leftNode, symbolTable);
        }

        // Process right operand
        if (rightNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(rightNode, symbolTable);
        } else if (rightNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(rightNode, symbolTable);
        } else if (!visitedNodes.contains(rightNode)) {
            setNodeType(rightNode, symbolTable);
        }

        leftType = parseTypeString(leftNode.get("type"));
        rightType = parseTypeString(rightNode.get("type"));


        switch (operator) {
            case "<", ">", "<=", ">=", "==", "!=" -> {
                if ((leftType.getName().equals("int") && rightType.getName().equals("int")) ||
                        (leftType.getName().equals("boolean") && rightType.getName().equals("boolean"))) {
                    jmmNode.putObject("type", new Type("boolean", false));
                } else {
                    reportIncompatibleTypes(jmmNode, operator, leftType, rightType);
                }
            }
            case "&&", "||" -> {
                if (leftType.getName().equals("boolean") && rightType.getName().equals("boolean")) {
                    jmmNode.putObject("type", new Type("boolean", false));
                } else {
                    reportIncompatibleTypes(jmmNode, operator, leftType, rightType);
                }
            }
            case "+=", "-=", "*=", "/=" -> {
                if (leftType.getName().equals("int") && rightType.getName().equals("int")) {
                    jmmNode.putObject("type", new Type("int", false));
                } else {
                    reportIncompatibleTypes(jmmNode, operator, leftType, rightType);
                }
            }
            default -> {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                jmmNode.getLine(),
                                jmmNode.getColumn(),
                                "Unsupported logical operator: " + operator,
                                null)
                );
                jmmNode.putObject("type", new Type("error", false));
            }
        }

        return null;
    }

    private void reportIncompatibleTypes(JmmNode node, String operator, Type left, Type right) {
        addReport(
                Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Incompatible types for operator '" + operator + "': " + left + " and " + right,
                        null)
        );
        node.putObject("type", new Type("error", false));
    }


    private Void visitIncrement(JmmNode jmmNode, SymbolTable symbolTable) {
        String name = jmmNode.get("name");
        String methodName = getParentMethodNode(jmmNode).get("name");

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        Type varType = jmmSymbolTable.getVariableAssignedType(name, methodName);

        if (varType.getName().equals("int") && !varType.isArray()) {
            jmmNode.putObject("type", new Type("int", false));
        } else {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Increment/Decrement operator can only be applied to integers. Found: " + varType,
                            null
                    )
            );
            jmmNode.putObject("type", new Type("error", false));
        }

        return null;
    }

}
