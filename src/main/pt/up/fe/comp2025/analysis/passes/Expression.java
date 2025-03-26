package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class Expression extends AnalysisVisitor{
    @Override
    protected void buildVisitor() {
        addVisit(Kind.EXPR_STMT, this::visitExprStmt);
    }

    private Void visitExprStmt(JmmNode node, SymbolTable table) {
        if(node.getParent().getKind().equals("MethodDecl")){
            if(!node.getChild(0).getKind().equals("NewObject") && !node.getChild(0).getKind().equals("MethodCall") && !node.getChild(0).getKind().equals("Increment")){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Not a statement",
                        null)
                );
            }
        }

        return null;
    }
}
