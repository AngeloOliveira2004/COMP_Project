package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class Assignment extends AnalysisVisitor {
    private String currentMethod;

    @Override
    protected void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignment);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable symbolTable) {
        currentMethod = method.get("name");
        return null;
    }

    //In this visitor we need to add the following logic:
    //1. Check if the variable being assigned has the same type as the expression being assigned to it, must add extra verification in case is an array
    //2. If the variable is an object, check if the object being assigned is a subclass of the object being assigned to it
    private Void visitAssignment(JmmNode assign, SymbolTable symbolTable) {

        String assigneeName = assign.get("value");
        Type assigneeType = getVariableType(assigneeName, symbolTable);

        JmmNode expressionNode = assign.getChildren().getFirst();

        if(expressionNode.getKind().equals("VarRef")){
            treatVariablesAssignements(assign, symbolTable, expressionNode.get("name"));
        }

        JmmNode assignedExprNode = assign.getChildren().getFirst();
        Type assignedType = getExpressionType(assignedExprNode, symbolTable);

        if(assigneeType == null || assignedType == null) {
            return null;
        }

        if(assignedType.getName().equals("NewObject")) {
            treatDifferentAssigneTypes(assign , symbolTable);
        }else{

            if(!assigneeType.equals(assignedType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        assign.getLine(),
                        assign.getColumn(),
                        "Invalid operation: Variable '" + assigneeName + "' with type '" + assigneeType + "' cannot be assigned value of type '" + assignedType + "'.",
                        null
                ));
            }
        }

        return null;
    }

    private Type getExpressionType(JmmNode expr, SymbolTable table) {

        // In this we need to get the type of the variable , so we can return it and also verify objects
        // Probably better to add a more robust check on visit Assignment function
        // Also need to add the check for the array type , this is commented for now
        if(expr.getKind().equals("NewObject")) {
            return new Type("NewObject", false);
        }

        if (expr.getKind().equals("IntegerLiteral")) {
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.name())) {
            String varName = expr.get("name");
            return getVariableType(varName, table);
        }
        if (expr.getKind().equals(Kind.BINARY_OP.name())) {
            String operator = expr.get("op");
            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                return new Type("int", false);
            }
        }
        if (expr.getKind().equals("BooleanFalse") || expr.getKind().equals("BooleanTrue")) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals(Kind.STRING_LITERAL.name())) {
            return new Type("String", false);
        }
        if (expr.getKind().equals(Kind.CHAR_LITERAL.name())) {
            return new Type("char", false);
        }
        if (expr.getKind().startsWith("Logical")) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals("ArrayInit")) {
            List<JmmNode> children = expr.getChildren();
            Type childType = getExpressionType(children.get(0), table);
            Type childTypecurr = null;
            for(JmmNode child : children) {
                childTypecurr = getExpressionType(child, table);
                if (!childTypecurr.equals(childType)) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            expr.getLine(),
                            expr.getColumn(),
                            "Invalid array assignment (mixed types).",
                            null
                    ));
                    return null;
                }
            }
            String name = childType.getName();
            return new Type(name, true);
        }

        return null;
    }

    private Type getVariableType(String varName, SymbolTable table) {
        // Check method parameters
        for (Symbol param : table.getParameters(currentMethod)) {
            if (param.getName().equals(varName)) {
                return param.getType();
            }
        }

        // Check local variables
        for (Symbol varDecl : table.getLocalVariables(currentMethod)) {
            if (varDecl.getName().equals(varName)) {
                return varDecl.getType();
            }
        }

        // Check class fields
        for (Symbol field : table.getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }

        return null;
    }

    private Void treatDifferentAssigneTypes(JmmNode assign, SymbolTable symbolTable) {
        String assigneeName = assign.get("value");
        Type assigneeType = getVariableType(assigneeName, symbolTable);

        JmmNode current = assign.getParent(); // Start with the immediate parent

        if (current == null) return null;

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up one level in the AST and reach the method
        }

        if(current == null){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    "Variable was not initialized" +  assigneeName,
                    null
            ));
        }

        String functionName = current.get("name");
        Type assignedVarType = new Type(assign.getChildren().getFirst().get("name") , false);
        String declaredVarType = getDeclareVarType(symbolTable , assigneeName , functionName);

        if(declaredVarType == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    "Null assigned type on vairable" +  assigneeName,
                    null
            ));
        }


        if(Objects.equals(declaredVarType, assignedVarType.getName())) {
            return null;
        }else{

            String superClass = symbolTable.getSuper();

            if(superClass != null && superClass.equals(declaredVarType)) {
                return null;
            }

            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    "Invalid operation: Variable '" + assigneeName + "' with type '" + assigneeType + "' cannot be assigned value of type '" + assignedVarType.getName() + "'.",
                    null
            ));
        }

        return null;
    }

    private Void treatVariablesAssignements(JmmNode assign, SymbolTable symbolTable , String assignedVarName) {

        String assigneeName = assign.get("value");
        String functionName = assign.getParent().get("name");
        Type assigneeType = getVariableType(assigneeName, symbolTable);

        JmmNode expressionNode = assign.getChildren().getFirst();

        String assigned_assignee_VarName = getDeclareVarType(symbolTable , assigneeName , functionName);
        String assignedClassName = getDeclareVarType(symbolTable , assignedVarName , functionName);

        if (Objects.equals(assigned_assignee_VarName, assignedClassName)) {
            return null;
        }else{

            String superClass = symbolTable.getSuper();

            if(superClass != null && superClass.equals(assignedClassName)) {
                return null;
            }

            if(doesClassExtendX(assignedClassName , assigned_assignee_VarName , symbolTable) || areBothImports(assignedClassName , assigned_assignee_VarName , symbolTable)) {
                return null;
            }

            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    "Invalid operation: Variable '" + assigneeName + "' with type '" + assigneeType + "' cannot be assigned value of type '" + assignedClassName + "'.",
                    null
            ));
        }

        return null;
    }

    private String getDeclareVarType(SymbolTable symbolTable ,  String assignmentName , String functionName) {

        List<Symbol> values = symbolTable.getLocalVariables(functionName);

        for(Symbol value : values) {
            if(value.getName().equals(assignmentName)) {
                var a = value.getType().getName();
                return value.getType().getName();
            }
        }

        return null;
    }

    private boolean doesClassExtendX(String className , String X , SymbolTable symbolTable){
        return symbolTable.getSuper().equals(X) && symbolTable.getClassName().equals(className);
    }

    private boolean areBothImports(String className , String X , SymbolTable symbolTable){

        List<String> imports = symbolTable.getImports();

        return imports.contains("[" + className + "]") && imports.contains("[" + X + "]");
    }


}
