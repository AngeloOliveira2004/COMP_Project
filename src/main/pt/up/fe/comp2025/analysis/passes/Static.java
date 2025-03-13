package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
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
        addVisit(Kind.ASSIGN_STMT, this::visitAssignThis);
    }

    private Void visitAssignThis(JmmNode assign, SymbolTable symbolTable) {
        String assigneeName = assign.get("value");
        Type assigneeType = getVariableType(assigneeName, symbolTable);

        JmmNode assignedExprNode = assign.getChildren().getFirst();
        if(!assignedExprNode.getKind().equals(Kind.THIS_REF.name())){
            return null;
        }

        if (symbolTable.getClassName().equals(assigneeType) || symbolTable.getSuper().equals(assigneeType)) {
            return null;
        }
        else{
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    " 'this' can't be used as object because " + assigneeName + " isn't an instance of " + symbolTable.getClassName() +  "or of an extended class. \n",
                    null
            ));
        }

        return null;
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
