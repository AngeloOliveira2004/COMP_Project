package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PostorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;

public class ConstantFolding extends PostorderJmmVisitor<Void, Void> {

    private boolean change = false;

    public boolean getChange() {
        return change;
    }

    public void setChange(boolean change) {
        this.change = change;
    }

    @Override
    protected void buildVisitor() {
        addVisit(Kind.BINARY_OP, this::visitBinaryOp);
        addVisit(Kind.LOGICAL_COMPARATOR, this::visitDifferentOperator);
        addVisit(Kind.INCREMENT, this::visitDifferentOperator);
        addVisit(Kind.LOGICAL_AND, this::visitLogical);
        addVisit(Kind.LOGICAL_OR, this::visitLogical);
        addVisit(Kind.EXPR_STMT, this::visitExprStmt);
        setDefaultValue(() -> null);
    }

    private Void visitLogical(JmmNode node, Void table) {
        var nodeLeft = node.getChildren().get(0);
        var nodeRight = node.getChildren().get(1);


        if(nodeLeft.getKind().startsWith("Boolean") && nodeRight.getKind().startsWith("Boolean")) {
            var leftValue = Boolean.parseBoolean(nodeLeft.get("name"));
            var rightValue = Boolean.parseBoolean(nodeRight.get("name"));

            var result = switch (node.getKind()) {
                case "LogicalOr" -> leftValue || rightValue;
                case "LogicalAnd" -> leftValue && rightValue;
                default -> leftValue;
            };

            List<String> hierarchy = new ArrayList<>();

            if(result){
                hierarchy.add("BooleanTrue");
                hierarchy.add("Expr");
            }else{
                hierarchy.add("BooleanFalse");
                hierarchy.add("Expr");
            }

            var newNode = new JmmNodeImpl(hierarchy);
            newNode.putObject("type", new Type("boolean", false));
            newNode.put("name", String.valueOf(result));
            node.replace(newNode);
            change = true;
        }

        return null;
    }

    private Void visitBinaryOp(JmmNode node, Void table) {
        var nodeLeft = node.getChildren().get(0);
        var nodeRight = node.getChildren().get(1);
        var op = node.get("op");


        if(nodeLeft.getKind().startsWith("IntegerLiteral") && nodeRight.getKind().startsWith("IntegerLiteral")){
            var leftValue = Integer.parseInt(nodeLeft.get("name"));
            var rightValue = Integer.parseInt(nodeRight.get("name"));

            var result = switch (op) {
                case "+" -> leftValue + rightValue;
                case "-" -> leftValue - rightValue;
                case "/" -> leftValue / rightValue;
                case "*" -> leftValue * rightValue;
                default -> false;
            };

            List<String> hierarchy = new ArrayList<>();

            hierarchy.add("IntegerLiteral");
            hierarchy.add("Expr");

            var newNode = new JmmNodeImpl(hierarchy);

            newNode.put("name", String.valueOf(result));


            newNode.putObject("type", new Type("int", false));
            node.replace(newNode);
            change = true;
        }

        return null;
    }

    private Void visitDifferentOperator(JmmNode node, Void unused) {
        var op = node.get("op");

        /*
        * Can be different types:
        *   1. It's a binary operator and the operator is "==" or "!=" , which means that the value can be integer or boolean
        *   2. It's a binary operator and the operator is "<" or ">" or "<=" or ">=", which means that the value can be integer
        */

        int caseType = 0;


        switch(op){
            case "==" , "!=" -> caseType = 1;
            case "<", ">" , "<=" , ">=" -> caseType = 2;
        }

        List<String> hierarchy = new ArrayList<>();

        if(caseType == 1 || caseType == 2){
            var nodeLeft = node.getChildren().get(0);
            var nodeRight = node.getChildren().get(1);
            boolean areBothIntegers = nodeLeft.getKind().startsWith("IntegerLiteral") && nodeRight.getKind().startsWith("IntegerLiteral");;
            boolean areBothBooleans;

             if(caseType == 1){
                 areBothBooleans = nodeLeft.getKind().startsWith("Boolean") && nodeRight.getKind().startsWith("Boolean");

                 if(!areBothIntegers && !areBothBooleans) {
                     return null;
                 }

             }else{
                 if(!areBothIntegers) {
                     return null;
                 }
             }

            var leftValue = Integer.parseInt(nodeLeft.get("name"));
            var rightValue = Integer.parseInt(nodeRight.get("name"));

            var result = switch (op) {
                case "==" -> leftValue == rightValue;
                case "!=" -> leftValue != rightValue;
                case "<" -> leftValue < rightValue;
                case ">" -> leftValue > rightValue;
                case "<=" -> leftValue <= rightValue;
                case ">=" -> leftValue >= rightValue;
                default -> false;
            };

            if(result){
                hierarchy.add("BooleanTrue");
                hierarchy.add("Expr");
            }else {
                hierarchy.add("BooleanFalse");
                hierarchy.add("Expr");
            }

            var newNode = new JmmNodeImpl(hierarchy);

            newNode.putObject("type", new Type(areBothIntegers ? "int" : "boolean", false));
            newNode.put("name", String.valueOf(result));
            node.replace(newNode);
            change = true;

        }

        return null;
    }

    private Void visitExprStmt(JmmNode node, Void unused){
        if (node.getChildren().size() == 1 && node.getChild(0).getKind().equals("AssignStmt")) {
            JmmNode assignStmt = node.getChild(0);
            node.replace(assignStmt);
            change = true;
        }
        return null;
    }
}
