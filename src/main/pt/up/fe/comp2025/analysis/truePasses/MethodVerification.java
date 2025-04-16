package pt.up.fe.comp2025.analysis.truePasses;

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

public class MethodVerification extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit("MethodCall", this::visitMethodCall);
    }

    //Inside this method call we want to do the following:
    //1. Check if the method being called has the type of arguments that match the method declaration (DONE)
    //2. If the method being called accepts Varargs, it can accept both a variable number of args of the same type as an array or directly an array
    //3. In case the method does not exist, verify if the class extends an imported class , if not report error , else assume the method exists in super class (DONE)
    //4. If class is being imported assume the method exists in the imported class and the method exists with the return type and args being what it has on the call (DONE)
    private Void visitMethodCall(JmmNode node, SymbolTable table){
        //Get the method being called
        String methodName = node.get("value");

        //Get the parent method name , useful to get information about local parameters when trying to access the function later
        // We need to assure that our parent method is not a return , if it is we must ascend another level in the AST to reach our method

        JmmNode current = node.getParent(); // Start with the immediate parent

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up one level in the AST and reach the method
        }

        String parentMethodName = current.get("name");

         if(verifyMethodExistence(methodName, node, table) == 1){

             //Method exists in current class
             var parametersMethod = table.getParameters(methodName);

             //Get the arguments of the method call
             var parametersCaller = node.getChildren().subList(1, node.getNumChildren());

             if(parametersMethod == null){
                 addReport(Report.newError(
                         Stage.SEMANTIC,
                         node.getLine(),
                         node.getColumn(),
                         "Method " + methodName + " does not exist.",
                         null
                 ));
                 return null;
             }

             var parametersMethodSize = parametersMethod.size();

             //Check if the number of arguments is the same
             if(parametersMethodSize != parametersCaller.size()){
                 addReport(Report.newError(
                         Stage.SEMANTIC,
                         node.getLine(),
                         node.getColumn(),
                         "Method " + methodName + " has " + parametersMethodSize + " arguments, but " + parametersCaller.size() + " were provided.",
                         null
                 ));
                 return null;
             }

             //Check if the arguments have the same type
             for(int i = 0; i < parametersCaller.size(); i++){ //Step 1, done here

                 var parameterCaller = parametersCaller.get(i);
                 var parameterCallerType = getExpressionType(parameterCaller, table, parentMethodName);

                 var parameterMethod = parametersMethod.get(i);

                 var isVarArg = Objects.requireNonNull(parameterMethod).getType().get("vararg").equals("true");

                 if (isVarArg){
                     var reducedNodeChildren = node.getChildren().subList(i+1, node.getNumChildren());
                     varArgMethodVerification(reducedNodeChildren , table);
                     break;
                 }else{

                     if(!(Objects.requireNonNull(parameterCallerType).getName().equals(parameterMethod.getType().getName()) && (parameterCallerType.isArray() == parameterMethod.getType().isArray()))){
                         addReport(Report.newError(
                                 Stage.SEMANTIC,
                                 parameterCaller.getLine(),
                                 parameterCaller.getColumn(),
                                 "Method " + methodName + " expects argument of type " + parameterMethod.getType() + ", but " + new Type(parameterCallerType.getName() , parameterCallerType.isArray())  + " was provided.",
                                 null
                         ));
                     }
                 }
             }
         }

        return null;
    }


    private int verifyMethodExistence(String methodName, JmmNode node, SymbolTable table) {
        // We must verify if the method is "this", "className" or the "return function that gives the className object"
        // This must be useful to ask the teacher since if the return method of a call returns an object of that type, it can be called by that method

        JmmNode caller = node.getChild(0); // Get caller expression (before '.')

        // 1. Check if the method is declared in the current class
        for (String method : table.getMethods()) {
            if (method.equals(methodName)) {
                return 1;
            }
        }

        // 2. If the method does not exist, check if the class extends another class
        String parentClass = table.getSuper();

        if (!parentClass.equals("None")) {
            return 2; // Assume method exists in superclass
        }

        // 3. If no superclass, check if the caller's class is imported
        var imports = table.getImports();

        JmmNode current = node.getParent(); // Start with the immediate parent

        if (current == null) return 0;

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up one level in the AST and reach the method
        }

        if (current == null || !current.hasAttribute("name")) return 0;

        Type callerType = getVariableType(caller.get("name"), table, current.get("name"));


        for (String importedClass : imports) {
            String[] elements = importedClass.replaceAll("[\\[\\]]", "").split(",\\s*"); // Remove brackets and split

            String lastElement = elements[elements.length - 1];

            assert callerType != null;
            if (lastElement.equals(callerType.getName())) {
                return 3;
            }
        }

        addReport(Report.newError(
                Stage.SEMANTIC, node.getLine(), node.getColumn(),
                "Method '" + methodName + "' is called on an unknown object.",
                null
        ));

        return 0;

    }

    private static Type getVariableType(String varName, SymbolTable table, String currentMethod) {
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

    private void varArgMethodVerification(List<JmmNode> node, SymbolTable table) {

        // Check the first element: must be either "ArrayInit" or "IntegerLiteral"
        JmmNode firstNode = node.getFirst();
        if (!firstNode.getKind().equals("ArrayInit") && !firstNode.getKind().equals("IntegerLiteral")) {
            addReport(Report.newError(
                    Stage.SEMANTIC, firstNode.getLine(), firstNode.getColumn(),
                    "The first VarArg argument must be either an ArrayInit or an IntegerLiteral.",
                    null
            ));
        }

        // Check all subsequent elements: must be "IntegerLiteral"
        for (int i = 1; i < node.size(); i++) {
            JmmNode current = node.get(i);
            if (!current.getKind().equals("IntegerLiteral")) {
                addReport(Report.newError(
                        Stage.SEMANTIC, current.getLine(), current.getColumn(),
                        "All VarArg arguments after the first must be of type IntegerLiteral.",
                        null
                ));
            }
        }
    }

    private Type getExpressionType(JmmNode expr, SymbolTable table, String currMethod) {

        if (expr.getKind().equals(Kind.INTEGER_LITERAL.name()) || expr.getKind().equals("IntegerLiteral")) {
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.name()) || expr.getKind().equals("VarRef")) {
            String varName = expr.get("name");
            return getVariableType(varName, table, currMethod);
        }

        if (expr.getKind().equals(Kind.BINARY_OP.name())) {
            String operator = expr.get("op");
            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                return new Type("int", false);
            }
        }

        if (expr.getKind().equals("BooleanTrue") || expr.getKind().equals("BooleanFalse")) {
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

        if(expr.getKind().equals("ArrayInit")){
            return new Type("int", true);
        }

        return null;
    }


}
