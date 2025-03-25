package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.List;

/**
 * Checks if the type of the expression in a return statement is compatible with the method return type.
 *
 * @author JBispo
 */
public class UndeclaredVariableReturn extends AnalysisVisitor {

    private String currentMethod;
    private Type currentType;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.RETURN_STMT, this::visitReturnStmt);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        currentType = table.getReturnType(currentMethod);
        if (!currentType.getName().equals("void")) {
            boolean hasReturnStmt = method.getChildren().stream()
                    .anyMatch(child -> child.getKind().equals(Kind.RETURN_STMT.getNodeName()));

            if (!hasReturnStmt) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        method.getLine(),
                        method.getColumn(),
                        "Method '" + currentMethod + "' is missing a return statement.",
                        null));
            }
        }

        return null;
    }

    private Void visitReturnStmt(JmmNode returnStmt, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        // Get the return expression
        JmmNode returnExpr = returnStmt.getChildren().getFirst();
        System.out.println("Return expression kind: " + returnExpr.getKind());


        if (returnExpr.getKind().startsWith("BinaryOp") || returnExpr.getKind().startsWith("Logical")) {
            // Extract operands
            JmmNode leftOperand = returnExpr.getChildren().get(0);
            JmmNode rightOperand = returnExpr.getChildren().get(1);
            String operator = returnExpr.get("op");

            Type leftType = getTypeFromExpression(leftOperand, table);
            Type rightType = getTypeFromExpression(rightOperand, table);


            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                if (!leftType.equals(new Type("int", false)) || !rightType.equals(new Type("int", false))) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            returnStmt.getLine(),
                            returnStmt.getColumn(),
                            "Invalid operand types for '" + operator + "'. Expected int, got " + leftType.getName() + " and " + rightType.getName(),
                            null));
                    return null;
                }
                else{
                    return null;
                }
            } else if (operator.equals("&&") || operator.equals("||")) {
                if (!leftType.equals(new Type("boolean", false)) || !rightType.equals(new Type("boolean", false))) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            returnStmt.getLine(),
                            returnStmt.getColumn(),
                            "Invalid operand types for '" + operator + "'. Expected boolean, got " + leftType.getName() + " and " + rightType.getName(),
                            null));
                    return null;
                }
                else{
                    return null;
                }
            }

            // Ensure result type matches expected return type
            Type resultType = (operator.equals("&&") || operator.equals("||")) ? new Type("boolean", false) : new Type("int", false);
            if (!resultType.equals(currentType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        returnStmt.getLine(),
                        returnStmt.getColumn(),
                        "Type mismatch: expected '" + currentType + "' but got '" + resultType + "'.",
                        null));
            }
            return null;
        }

        if (Kind.check(returnExpr, Kind.INTEGER_LITERAL, Kind.BOOLEAN_FALSE,Kind.BOOLEAN_TRUE,Kind.STRING_LITERAL, Kind.CHAR_LITERAL)) {
            Type exprType = getTypeFromLiteral(returnExpr);
            if (exprType != null && !exprType.equals(currentType)) {
                var message = String.format("Type mismatch: expected '%s' but returns '%s'.", currentType,exprType);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        returnStmt.getLine(),
                        returnStmt.getColumn(),
                        message,
                        null)
                );
            }
            return null;
        }

        if (returnExpr.getKind().equals(Kind.METHOD_CALL.getNodeName())) {
            String methodName = returnExpr.get("value");
            JmmNode caller = returnExpr.getChildren().getFirst();
            Type methodReturnType = table.getReturnType(methodName);

            if (methodReturnType == null) {
                Type callerType = getTypeFromExpression(caller, table);
                for(String imports: table.getImports()){
                    if(imports.contains(callerType.getName())){
                        return null;
                    }
                }
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        returnStmt.getLine(),
                        returnStmt.getColumn(),
                        "Method '" + methodName + "' is not declared.",
                        null));
                return null;
            }

            // Check if return type matches expected type
            if (!methodReturnType.equals(currentType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        returnStmt.getLine(),
                        returnStmt.getColumn(),
                        "Type mismatch: expected '" + currentType.getName() +
                                "' but method '" + methodName + "' returns '" + methodReturnType.getName() + "'.",
                        null));
            }
            return null;
        }

        if (returnExpr.getKind().equals(Kind.ARRAY_ACCESS.getNodeName())) {
            return null;
        }

        if (returnExpr.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varRefName = returnExpr.get("name");
            // Var is a parameter, return
            if (table.getParameters(currentMethod).stream()
                    .anyMatch(param -> param.getName().equals(varRefName))) {
                //if match check type
                Type paramType = null;
                for (Symbol param : table.getParameters(currentMethod)) {
                    if (param.getName().equals(varRefName)) {
                        paramType = param.getType();
                        if(param.getType().equals(currentType)) {
                            return null;
                        }
                        else{
                            //create error report
                            var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,paramType,varRefName);
                            addReport(Report.newError(
                                    Stage.SEMANTIC,
                                    returnStmt.getLine(),
                                    returnStmt.getColumn(),
                                    message,
                                    null)
                            );
                            return null;

                        }
                    }

                }
            }

            // Var is a declared variable, return
            if (table.getLocalVariables(currentMethod).stream()
                    .anyMatch(varDecl -> varDecl.getName().equals(varRefName))) {
                // if match check type
                Type varDeclType = null;
                for (Symbol varDecl : table.getLocalVariables(currentMethod)) {
                    if (varDecl.getName().equals(varRefName)) {
                        varDeclType = varDecl.getType();
                        if(varDecl.getType().equals(currentType)) {
                            return null;
                        }
                        else{
                            //create error report
                            var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,varDeclType,varRefName);
                            addReport(Report.newError(
                                    Stage.SEMANTIC,
                                    returnStmt.getLine(),
                                    returnStmt.getColumn(),
                                    message,
                                    null)
                            );
                            return null;
                        }
                    }

                }
            }

            // Var is in class field, return
            if (table.getFields().stream().anyMatch(field -> field.getName().equals(varRefName))) {
                Type fieldType = null;
                for (Symbol field : table.getFields()) {
                    if (field.getName().equals(varRefName)) {
                        fieldType = field.getType();

                        if(field.getType().equals(currentType)) {
                            return null;
                        }
                        else{
                            //create error report
                            var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,fieldType,varRefName);
                            addReport(Report.newError(
                                    Stage.SEMANTIC,
                                    returnStmt.getLine(),
                                    returnStmt.getColumn(),
                                    message,
                                    null)
                            );
                            return null;
                        }
                    }

                }
            }

            // Var is imported, return
            if (table.getImports().stream()
                    .map(importName -> importName.substring(importName.lastIndexOf('.') + 1))
                    .anyMatch(importedClass -> importedClass.equals(varRefName))) {
                return null;
            }
        }


        // Create error report
        String varRefName = returnExpr.get("name");
        var message = String.format("Variable '%s' does not exist.", varRefName);
        addReport(Report.newError(
                Stage.SEMANTIC,
                returnStmt.getLine(),
                returnStmt.getColumn(),
                message,
                null)
        );

        return null;
    }

    private Type getTypeFromLiteral(JmmNode literalNode) {
        if (literalNode.getKind().equals(Kind.INTEGER_LITERAL.getNodeName())) {
            return new Type("int", false);
        }
        if (literalNode.getKind().equals(Kind.BOOLEAN_FALSE.getNodeName()) || literalNode.getKind().equals(Kind.BOOLEAN_TRUE.getNodeName())) {
            return new Type("boolean", false);
        }
        if (literalNode.getKind().equals(Kind.STRING_LITERAL.getNodeName())) {
            return new Type("String", false);
        }
        if (literalNode.getKind().equals(Kind.CHAR_LITERAL.getNodeName())) {
            return new Type("char", false);
        }
        return null;
    }

    private Type getTypeFromExpression(JmmNode expr, SymbolTable table) {
        if (expr.getKind().equals(Kind.INTEGER_LITERAL.getNodeName())) {
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.BOOLEAN_FALSE.getNodeName()) || expr.getKind().equals(Kind.BOOLEAN_TRUE.getNodeName())) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals(Kind.STRING_LITERAL.getNodeName())) {
            return new Type("String", false);
        }
        if (expr.getKind().equals(Kind.CHAR_LITERAL.getNodeName())) {
            return new Type("char", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varName = expr.get("name");
            for (Symbol param : table.getParameters(currentMethod)) {
                if (param.getName().equals(varName)) {
                    return param.getType();
                }
            }
            for (Symbol varDecl : table.getLocalVariables(currentMethod)) {
                if (varDecl.getName().equals(varName)) {
                    return varDecl.getType();
                }
            }
            for (Symbol field : table.getFields()) {
                if (field.getName().equals(varName)) {
                    return field.getType();
                }
            }
        }
        return null;
    }

}
