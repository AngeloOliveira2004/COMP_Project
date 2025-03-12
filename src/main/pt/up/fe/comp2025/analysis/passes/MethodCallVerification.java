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

public class MethodCallVerification extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode methodCall, SymbolTable symbolTable) {
        String methodName = methodCall.get("name");
        List<JmmNode> arguments = methodCall.getChildren();

        if (isImportedMethod(methodName, symbolTable)) {
            return null;
        }

        List<Symbol> methodParams = symbolTable.getParameters(methodName);

        if (methodParams == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    methodCall.getLine(),
                    methodCall.getColumn(),
                    "Method '" + methodName + "' is not declared and is not part of an import.",
                    null
            ));
            return null;
        }

        if (arguments.size() != methodParams.size()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    methodCall.getLine(),
                    methodCall.getColumn(),
                    "Method '" + methodName + "' expects " + methodParams.size() + " arguments, but got " + arguments.size() + ".",
                    null
            ));
            return null;
        }

        for (int i = 0; i < arguments.size(); i++) {
            Type expectedType = methodParams.get(i).getType();
            Type actualType = getTypeFromExpression(arguments.get(i), symbolTable);

            if (!expectedType.equals(actualType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        arguments.get(i).getLine(),
                        arguments.get(i).getColumn(),
                        "Type mismatch: Argument " + (i + 1) + " of method '" + methodName + "' expects '" + expectedType + "' but got '" + actualType + "'.",
                        null
                ));
            }
        }
        return null;
    }

    private boolean isImportedMethod(String methodName, SymbolTable symbolTable) {

        return symbolTable.getImports().stream()
                .anyMatch(methodName::startsWith);
    }

    private Type getTypeFromExpression(JmmNode expr, SymbolTable table) {

        if (expr.getKind().equals(Kind.INTEGER_LITERAL.getNodeName())) {
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.BOOLEAN_LITERAL.getNodeName())) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals(Kind.STRING_LITERAL.getNodeName())) {
            return new Type("String", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varName = expr.get("name");
            return getVariableType(varName, table);
        }

        return null;
    }

    private Type getVariableType(String varName, SymbolTable table) {
        for (Symbol param : table.getParameters(null)) {
            if (param.getName().equals(varName)) {
                return param.getType();
            }
        }
        for (Symbol varDecl : table.getLocalVariables(null)) {
            if (varDecl.getName().equals(varName)) {
                return varDecl.getType();
            }
        }
        for (Symbol field : table.getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }
        return null;
    }
}
