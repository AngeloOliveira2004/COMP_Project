package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

/*
* In this class we must visit all EXPRESSION.
* */

public class ExprVerification extends AnalysisVisitor{

    @Override
    protected void buildVisitor() {
        addVisit(Kind.INTEGER_LITERAL, this::visitIntegerLiteral);
        addVisit(Kind.BOOLEAN_LITERAL, this::visitBooleanLiteral);
        addVisit(Kind.VAR_REF, this::visitVarRef);
        addVisit(Kind.THIS_REF, this::visitThisRef);
        addVisit(Kind.PARENTHESIZED_EXPR, this::visitParenExpr);
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.NEW_ARRAY, this::visitNewArray);
        addVisit(Kind.NEW_OBJECT, this::visitNewObject);
        addVisit(Kind.NOT_EXPR, this::visitNotExpr);
        addVisit(Kind.BINARY_OP_MULT_DIV, this::visitBinaryOpMultDiv);
        addVisit(Kind.BINARY_OP_ADD_SUB, this::visitBinaryOpAddSub);
        addVisit(Kind.LOGICAL_COMPARATOR, this::visitLogicalComparator);
        addVisit(Kind.LOGICAL_OPERATORS, this::visitLogicalOperators);
        addVisit(Kind.LENGTH_ACCESS, this::visitLengthAccess);
        addVisit(Kind.FUNCTIONAL_CALL, this::visitFunctionalCall);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
        addVisit(Kind.ARRAY_INIT, this::visitArrayInit);
        addVisit(Kind.INCREMENT, this::visitIncrement);
    }

    private Void visitIntegerLiteral(JmmNode node, SymbolTable table) {
        node.put("type", "int");
        node.put("array", "false");
        return null;
    }

    private Void visitBooleanLiteral(JmmNode node, SymbolTable table) {
        node.put("type", "boolean");
        node.put("array", "false");
        return null;
    }

    private Void visitVarRef(JmmNode node, SymbolTable table) {
        String varName = node.get("name");
        String varType = table.

        if (varType == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Variable '" + varName + "' does not exist.",
                    null
            ));
        }
        node.put("type", varType);
        node.put("array", "false");
        return null;
    }



}
