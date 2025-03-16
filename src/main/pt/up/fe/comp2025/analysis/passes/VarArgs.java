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

        var varArgType = varArg.get("value");

        if (varArgType.equals("int")) {
            return null;
        } else {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    varArg.getLine(),
                    varArg.getColumn(),
                    "VarArgs can only be used with ints",
                    null
            ));
        }

        return null;
    }
}
