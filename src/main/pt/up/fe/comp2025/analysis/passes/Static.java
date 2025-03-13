package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class Static extends AnalysisVisitor {
    private String currentMethod;
    private Boolean isStatic;
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.THIS_REF, this::visitThisRef);
    }

    private Void visitThisRef(JmmNode thisRef, SymbolTable symbolTable) {
        if (isStatic) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    thisRef.getLine(),
                    thisRef.getColumn(),
                    " 'this' expression cannot be used in a static method\n",
                    null
            ));
        }
        return null;
    }

    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable symbolTable) {
        currentMethod = methodDecl.get("name");
        // this method is not correct but it will need grammar restructuring
        isStatic = methodDecl.hasAttribute("static");
        return null;
    }


}
