package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.*;

public class ConstantPropagation extends PreorderJmmVisitor<Void,Void> {

    private final Map<String, String> constants = new HashMap<>();

    private final Set<String> taintedVars = new HashSet<>();

    private boolean change = false;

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
        addVisit(Kind.WHILE_STMT, this::visitLoop);
        addVisit(Kind.IF_STMT, this::visitConditional);
        setDefaultValue(() -> null);

    }
    private Void visitConditional(JmmNode node, Void table) {
        // method that propagates if and else separately so as to not mess up assignments
        List<JmmNode> children = node.getChildren();

        JmmNode if_clause = children.get(1);
        JmmNode else_clause = children.get(2);

        Map<String, String> initialConstants = new HashMap<>(constants);
        Set<String> assignedVars = new HashSet<>();

        // propagate if
        Map<String, String> constantsIf = new HashMap<>(initialConstants);
        constants.clear();
        constants.putAll(constantsIf);

        for (JmmNode stmt : if_clause.getChildren()) {
            if (stmt.getKind().equals("AssignStmt")){
                assignedVars.add(stmt.get("value"));
                visitAssignment(stmt, table);
            }
        }

        // propagate else
        Map<String, String> constantsElse = new HashMap<>(initialConstants);
        constants.clear();
        constants.putAll(constantsElse);

        for (JmmNode stmt : else_clause.getChildren()) {
            if (stmt.getKind().equals("AssignStmt")){
                assignedVars.add(stmt.get("value"));
                visitAssignment(stmt, table);
            }
        }

        // merge
        constants.clear();


        for (String var : initialConstants.keySet()) {
            if (constantsIf.containsKey(var) && constantsElse.containsKey(var)) {
                if (constantsIf.get(var).equals(constantsElse.get(var))) {
                    constants.put(var, constantsIf.get(var));
                }
            }
        }

        taintedVars.addAll(assignedVars);

        return null;
    }
    private Void visitLoop(JmmNode node, Void table) {
        // Get the children of the loop node
        List<JmmNode> children = node.getChildren();

        if (children.isEmpty()) {
            return null;
        }

        // remove condition
        children.removeFirst();
        // access block statement children
        List<JmmNode> statements = children.getFirst().getChildren();
        Set<String> taintedInLoop = new HashSet<>();
        // fetch children
        for (JmmNode child : statements) {
            if (child.getKind().equals("AssignStmt")) {
                String assignedVar = child.get("value");
                JmmNode op = child.getChild(0);

                if (usesVariable(op, assignedVar)) {
                    constants.remove(assignedVar);
                    taintedInLoop.add(assignedVar);
                }
            }
        }
        taintedVars.addAll(taintedInLoop);
        return null;
    }
    //Visit assigns and put on map
    //If var ref is on map and literal substitute

    private Void visitIdentifier(JmmNode node, Void table) {
        var varName = node.get("name");

        if (constants.containsKey(varName) && !taintedVars.contains(varName)) {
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
        visit(expr, null);

        var varName = node.get("value");

        // If tainted, don't propagate
        if (taintedVars.contains(varName)) {
            constants.remove(varName);
        } else {
            // If assigned value is a constant, propagate
            if (expr.getKind().startsWith("Boolean") || expr.getKind().endsWith("Literal")) {
                constants.put(varName, expr.get("name"));
            } else {
                constants.remove(varName);
            }
        }

        // untaint if tainted variables were reassigned
        for (String taintedVar : new HashSet<>(taintedVars)) {
            if (usesVariable(expr, taintedVar)) {
                taintedVars.remove(taintedVar);
            }
        }

        return null;
    }

    private Void visitMethodDeclaration(JmmNode node, Void table) {
        // In here we clear the constants map
        constants.clear();
        return null;
    }

    private boolean usesVariable(JmmNode node, String variableName) {
        if (node.getKind().equals("VarRef") && node.get("name").equals(variableName)) {
            return true;
        }

        for (JmmNode child : node.getChildren()) {
            if (usesVariable(child, variableName)) {
                return true;
            }
        }

        return false;
    }
}
