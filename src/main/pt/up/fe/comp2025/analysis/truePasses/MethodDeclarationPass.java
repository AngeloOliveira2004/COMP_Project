package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

//This pass will check for duplicate variable names and if the class is static and has methods that should not exist
//Main should have a return type
public class MethodDeclarationPass extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL , this::visitMethodDeclaration);
    }

    public Void visitMethodDeclaration(JmmNode node , SymbolTable symbolTable) {


        return null;
    }


}
