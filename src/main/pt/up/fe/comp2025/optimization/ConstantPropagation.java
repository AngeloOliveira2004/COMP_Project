package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConstantPropagation extends PreorderJmmVisitor<Void,Void> {

    private final Map<String, String> constants = new HashMap<>();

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
        addVisit(Kind.IF_STMT, this::visitLoop);
        addVisit(Kind.WHILE_STMT, this::visitLoop);
        setDefaultValue(() -> null);

    }

    private Void visitLoop(JmmNode node, Void table) {
        // Save the current constants state
        Map<String, String> backupConstants = new HashMap<>(constants);

        // Visit condition
        visit(node.getChild(0), null);

        // Visit the body of the loop
        for (int i = 1; i < node.getNumChildren(); i++) {
            visit(node.getChild(i), null);
        }

        // invalidate all modified variables in the loop body
        for (String var : constants.keySet()) {
            if (!backupConstants.containsKey(var) || !backupConstants.get(var).equals(constants.get(var))) {
                backupConstants.remove(var);
            }
        }

        // Restore the valid constants only
        constants.clear();
        constants.putAll(backupConstants);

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
}
