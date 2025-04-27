package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.*;

public class ConstantPropagation extends PreorderJmmVisitor<Void,Void> {

    private Map<String, String> constants = new HashMap<>();

    private boolean change = false;

    private Set<String> varsModifiedIfStmt = new HashSet<>();

    private boolean insideIfStmt = false;

    private int ifStmtCounter = 0;

    public boolean getChange() {
        return change;
    }

    public void setChange(boolean change) {
        this.change = change;
    }

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDeclaration);
        addVisit(Kind.ASSIGN_STMT, this::visitAssignment);
        addVisit(Kind.VAR_REF, this::visitIdentifier);
        addVisit(Kind.IF_STMT, this::visitIfStmt);
        addVisit(Kind.WHILE_STMT, this::visitWhileStmt);
        setDefaultValue(() -> null);

    }

    private Void visitIfStmt(JmmNode node, Void unused){
        this.insideIfStmt = true;
        this.ifStmtCounter++;

        // Get the first part of the if statement (condition) to see if it can be constant folded
        visit(node.getChild(0));

        // Visit the if block
        Map<String, String> backupConstants = new HashMap<>(this.constants);

        visit(node.getChild(1)); // Visit the if part of the code

        // Restore constants before visiting else block
        this.constants = new HashMap<>(backupConstants);

        visit(node.getChild(2)); // Visit the else part of the code

        // Restore constants after both branches
        this.constants = new HashMap<>(backupConstants);

        this.ifStmtCounter--;

        getVariablesUsedInWhileAndIf(node, varsModifiedIfStmt);

        for (var variable : varsModifiedIfStmt){
            this.constants.remove(variable);
        }

        if(this.ifStmtCounter == 0){
            this.insideIfStmt = false;
            this.varsModifiedIfStmt.clear();
        }

        return null;
    }

    private Void visitWhileStmt(JmmNode node, Void unused) {

        Set<String> variables = new HashSet<>();

        // Get all variables used in the while condition
        getVariablesUsedInWhileAndIf(node, variables);

        // Remove variables that are modified inside the while from the propagation map
        for (var variable : variables){
            constants.remove(variable);
        }

        // Backup current propagation state before visiting loop body
        var lastConstants = new HashMap<>(this.constants);

        // Visit the while condition , we must not change this since it's value might depend of the things inside the loop
        // Visit the body of the while
        JmmNode whileCondition = node.getChild(0);
        JmmNode whileBody = node.getChild(1);

        visit(whileCondition);
        visit(whileBody);

        // Remove variables that are modified inside the while from the propagation map
        this.constants = lastConstants;

        return null;
    }



    //Visit assigns and put on map
    //If var ref is on map and literal substitute
    private Void visitIdentifier(JmmNode node, Void table) {
        var varName = node.get("name");

        if (constants.containsKey(varName)) {
            String constValue = constants.get(varName);

            String newKind;
            if (constValue.equals("true")) {
                newKind = "BooleanTrue";
            } else if (constValue.equals("false")) {
                newKind = "BooleanFalse";
            } else {
                newKind = "IntegerLiteral";
            }

            JmmNode literal = new JmmNodeImpl(List.of(newKind, "Expr"));
            literal.putObject("type", node.getObject("type", Type.class));
            literal.put("name", constValue);
            node.replace(literal);

            change = true;

        }

        return null;
    }


    private Void visitAssignment(JmmNode node, Void table) {
        var expr = node.getChild(0);
        visit(expr, null); // Visit children before to propagate constants
        var varName = node.get("value");

        if(insideIfStmt) {
            // If the variable is changed inside the if statement, we need to remove it from the constants map
            varsModifiedIfStmt.add(varName);
        }

        if(expr.getKind().startsWith("Boolean") || expr.getKind().endsWith("Literal")) {
            constants.put(varName, expr.get("name"));
        }else{
            constants.remove(varName);
        }

        return null;
    }

    private Void visitMethodDeclaration(JmmNode node, Void table) {
        // In here we clear the constants map
        constants.clear();
        return null;
    }

    private void getVariablesUsedInWhileAndIf(JmmNode whileStmtNode, Set<String> variables){
        for (var directChild : whileStmtNode.getChildren()){

            if(directChild.getKind().equals(Kind.ASSIGN_STMT.toString())){
                variables.add(directChild.get("value"));
            }

            // We must also check not directly connected children, calling it recursively
            getVariablesUsedInWhileAndIf(directChild, variables);
        }
    }

    @Override
    public Void visit(JmmNode node, Void unused) {

        // Avoid re-processing the same while statement , since preorder traversal will visit the children of the while statement
        // before visiting the while statement itself, we need to check if the parent is a while statement and if it has already been visited
        // If the parent is a while statement and it has already been visited, we skip this node.

        this.getVisit(node).apply(node, unused);

        if(node.getKind().equals(Kind.WHILE_STMT.toString()) || node.getKind().equals(Kind.IF_STMT.toString())){
            return null;
        }

        for(JmmNode child : node.getChildren()) {
            this.visit(child);
        }

        return null;
    }
}
