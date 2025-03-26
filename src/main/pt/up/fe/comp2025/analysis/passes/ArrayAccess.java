package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.Objects;

/**
 * Checks if array access is done over an array and if access index is integer
 */
public class ArrayAccess extends AnalysisVisitor {
    private String currentMethod;
    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.ARRAY_ASSIGN_STMT, this::visitArrayAssign);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable symbolTable) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable symbolTable) {
        JmmNode arrayNode = arrayAccess.getChildren().get(0);  // array
        JmmNode indexNode = arrayAccess.getChildren().get(1);  // index expression
        String varName = arrayNode.get("name");
        String kind = arrayNode.getKind();

        if(!kind.equals("VarRef") || !Objects.requireNonNull(getVariableType(varName, symbolTable)).isArray()){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Array access not being done over array variable.",
                    null
            ));
            return null;
        }

        var variableType = getVariableType(varName, symbolTable);

        try {
            String varargValue = variableType.get("vararg"); // Attempt to get value , only should exist to variables of type vararg , could not exist in case not an vararg
            if ("true".equals(varargValue)) {
                Type indexType = getExpressionType(indexNode, symbolTable);
                if(indexType.getName().equals("int") && !indexType.isArray()) {
                    return null;
                }

            }
        } catch (Exception ignored) {}

        Type indexType;

        indexType = getExpressionType(indexNode, symbolTable);
        if(indexType == null) {
            indexType = getVariableType(indexNode.get("name"), symbolTable);
        }

        if (indexType == null || !indexType.getName().equals("int") || indexType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Invalid array index: Index must be an integer, found '" + indexType + "'.",
                    null
            ));
        }

        return null;
    }

    private Void visitArrayAssign(JmmNode arrayAccess, SymbolTable symbolTable) {
        JmmNode indexNode = arrayAccess.getChildren().get(0);
        String varName = arrayAccess.get("value");
        Type arrayAccessType = getVariableType(varName, symbolTable);

        if(arrayAccessType != null && !arrayAccessType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Array access not being done over array variable.",
                    null
            ));
            return null;
        }

        var variableType = getVariableType(varName, symbolTable);

        try {
            String varargValue = variableType.get("vararg"); // Attempt to get value , only should exist to variables of type vararg , could not exist in case not an vararg
            if ("true".equals(varargValue)) {
                Type indexType = getExpressionType(indexNode, symbolTable);
                if(indexType.getName().equals("int") && !indexType.isArray()) {
                    return null;
                }

            }
        } catch (Exception ignored) {}

        Type indexType;

        indexType = getExpressionType(indexNode, symbolTable);
        if(indexType == null) {
            indexType = getVariableType(indexNode.get("name"), symbolTable);
        }

        if (indexType == null || !indexType.getName().equals("int") || indexType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Invalid array index: Index must be an integer, found '" + indexType + "'.",
                    null
            ));
        }

        return null;
    }

    private Type getExpressionType(JmmNode expr, SymbolTable table) {
        if (expr.getKind().equals(Kind.INTEGER_LITERAL.name()) || expr.getKind().equals("IntegerLiteral")) {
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
        if (expr.getKind().equals(Kind.BOOLEAN_TRUE.name()) || expr.getKind().equals(Kind.BOOLEAN_FALSE.name())) {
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

}
