package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class VarArgs extends AnalysisVisitor {
    @Override
    protected void buildVisitor() {
        addVisit(Kind.VARARG, this::visitVarArg);
    }

    private Void visitVarArg(JmmNode varArg, SymbolTable symbolTable) {



        return null;
    }
}
