package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class Assignment extends AnalysisVisitor {
    private String currentMethod;
    @Override
    protected void buildVisitor() {
        addVisit(Kind.STMT, this::visitAssignment);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable symbolTable) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitAssignment(JmmNode assign, SymbolTable symbolTable) {
        String assigneeName = assign.get("value");
        Type assigneeType = getVariableType(assigneeName, symbolTable);

        JmmNode assignedExprNode = assign.getChildren().getFirst();
        Type assignedType = getTypeFromExpression(assignedExprNode, symbolTable);

        // deals with passing imported types
        if(assigneeType == null || assignedType == null) {
            return null;
        }

        if(!assigneeType.equals(assignedType)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    "Invalid operation: Variable '" + assigneeName + "' with type '" + assigneeType + "' cannot be assigned value of type '" + assignedType + "'.",
                    null
            ));
        }
        return null;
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
        if (expr.getKind().equals(Kind.CHAR_LITERAL.getNodeName())) {
            return new Type("char", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varName = expr.get("name");
            return getVariableType(varName,table);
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
