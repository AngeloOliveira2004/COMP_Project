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
        * In this case we just need to unfold this , only happens in the first time
        *   3. It's a unary operator and the operator is "++" or "--", which means that the value can be integer
        *   4. It's a unary operator and the operator is "+=" or "-=" or similar, and we must transform into a = a + 1 or b = b + 1 and then visit using BinaryOp
        */

        int caseType = 0;


        switch(op){
            case "==" , "!=" -> caseType = 1;
            case "<", ">" , "<=" , ">=" -> caseType = 2;
            case "++" , "--" ->  caseType = 3;
            case "+=" , "-=" , "*=" , "/=" -> caseType = 4;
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

        } else if (caseType == 3) {
            var leftValue = node.get("name");

            // Create assignment node: x = x + 1;
            List<String> assignmentHierarchy = List.of("AssignStmt", "Stmt");
            JmmNode assignment = new JmmNodeImpl(assignmentHierarchy);
            assignment.put("value", leftValue);

            // Create binary operation node: x + 1 or x - 1
            List<String> binaryHierarchy = List.of("BinaryOp", "Expr");
            JmmNode binaryOp = new JmmNodeImpl(binaryHierarchy);
            binaryOp.put("op", op.equals("++") ? "+" : "-");

            // Create varRef node x
            List<String> idHierarchy = List.of("VarRef", "Expr");
            JmmNode identifier = new JmmNodeImpl(idHierarchy);
            identifier.put("name", leftValue);
            identifier.putObject("type", new Type("int", false));

            // Create integer literal node with value 1
            List<String> intLitHierarchy = List.of("IntegerLiteral", "Expr");
            JmmNode intLiteral = new JmmNodeImpl(intLitHierarchy);
            intLiteral.put("name", "1");
            intLiteral.putObject("type", new Type("int", false));

            // Assemble tree with first identifier then the intLiteral, then assignment (x = binaryOp)
            binaryOp.add(identifier);
            binaryOp.add(intLiteral);
            binaryOp.putObject("type", new Type("int", false));

            assignment.add(binaryOp);
            assignment.putObject("type", new Type("int", false));

            node.replace(assignment);
            change = true;

        }else {

            var nodeRawLeft = node.getChildren().get(0);
            var nodeRawRight = node.getChildren().get(1);


            boolean isOneOfThemInteger = nodeRawLeft.getKind().startsWith("IntegerLiteral") ^ nodeRawRight.getKind().startsWith("IntegerLiteral");
            boolean isOneOfThemVarRef = nodeRawLeft.getKind().startsWith("VarRef") ^ nodeRawRight.getKind().startsWith("VarRef");
            boolean areBothVarRef = nodeRawLeft.getKind().startsWith("VarRef") && nodeRawRight.getKind().startsWith("VarRef");

            // First case one can be an integer and the other one can be a varRef
            // Second case both can be varRef

            if (!((isOneOfThemInteger && isOneOfThemVarRef) || areBothVarRef)) {
                return null;
            }


            var nodeLeft = node.getChildren().get(0).get("name");
            var nodeRight = node.getChildren().get(1).get("name");

            switch(op){
                case "+=" -> op = "+";
                case "-=" -> op = "-";
                case "*=" -> op = "*";
                case "/=" -> op = "/";
            }

            // Create assignment node: x = x + nodeRightValue;
            List<String> assignmentHierarchy = List.of("AssignStmt", "Stmt");
            JmmNode assignment = new JmmNodeImpl(assignmentHierarchy);
            assignment.put("value", nodeLeft);

            // Create binary operation node: x + nodeRightValue or x - nodeRightValue or x / nodeRightValue or x * nodeRightValue
            List<String> binaryHierarchy = List.of("BinaryOp", "Expr");
            JmmNode binaryOp = new JmmNodeImpl(binaryHierarchy);
            binaryOp.put("op", op);
            binaryOp.putObject("type", new Type("int", false));

            // Create varRef node x
            List<String> idHierarchy = List.of("VarRef", "Expr");
            JmmNode identifier = new JmmNodeImpl(idHierarchy);
            identifier.put("name", nodeLeft);
            identifier.putObject("type", new Type("int", false));

            // Create integer literal node with value of the nodeRight
            List<String> intLitHierarchy = List.of(node.getChildren().get(1).getKind(), "Expr");
            JmmNode intLiteral = new JmmNodeImpl(intLitHierarchy);
            intLiteral.put("name", nodeRight);
            intLiteral.putObject("type", new Type("int", false));

            binaryOp.add(identifier);
            binaryOp.add(intLiteral);

            assignment.add(binaryOp);

            assignment.putObject("type", new Type("int", false));
            node.replace(assignment);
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
