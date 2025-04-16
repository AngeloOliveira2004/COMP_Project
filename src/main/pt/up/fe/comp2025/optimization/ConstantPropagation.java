package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.Map;

public class ConstantPropagation extends PreorderJmmVisitor<SymbolTable,Void> {

    private final Map<String, JmmNode> constants = new HashMap<>();

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDeclaration);
        addVisit(Kind.VAR_DECL, this::visitVarDeclaration);
        addVisit(Kind.ASSIGN_STMT, this::visitAssignment);
        addVisit(Kind.WHILE_STMT, this::visitWhileStmt);
        addVisit(Kind.VAR_REF, this::visitIdentifier);
        addVisit(Kind.BOOLEAN_FALSE, this::visitIdentifier);
        addVisit(Kind.BOOLEAN_TRUE, this::visitIdentifier);

    }

    private Void visitIdentifier(JmmNode node, SymbolTable table) {
        return null;
    }

    private Void visitWhileStmt(JmmNode node, SymbolTable table) {
        return null;
    }

    private Void visitAssignment(JmmNode node, SymbolTable table) {
        return null;
    }

    private Void visitVarDeclaration(JmmNode node, SymbolTable table) {
        return null;
    }

    private Void visitMethodDeclaration(JmmNode node, SymbolTable table) {
        return null;
    }

    // In this part , we need to have a way to track constants for each variable , when they are in scope
}
