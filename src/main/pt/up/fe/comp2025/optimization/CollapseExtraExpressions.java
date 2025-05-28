package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PostorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;


public class CollapseExtraExpressions extends PostorderJmmVisitor<Void,Void> {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.LOGICAL_COMPARATOR, this::visitDifferentOperator);
        addVisit(Kind.INCREMENT, this::visitDifferentOperator);
        setDefaultValue(() -> null);
    }

    private Void visitDifferentOperator(JmmNode node, Void unused) {
        var op = node.get("op");

        /*
         * In this case we just need to unfold this , only happens in the first time
         *   3. It's a unary operator and the operator is "++" or "--", which means that the value can be integer
         *   4. It's a unary operator and the operator is "+=" or "-=" or similar, and we must transform into a = a + 1 or b = b + 1 and then visit using BinaryOp
         */

        int caseType = 0;


        switch(op){
            case "++" , "--" ->  caseType = 1;
            case "+=" , "-=" , "*=" , "/=" -> caseType = 2;
            default -> {
                return null;
            }
        }

        List<String> hierarchy = new ArrayList<>();

        if (caseType == 1) {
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

            // Issue found later that if it is not an ExprStmt, it will not be generate ollir correctly
            if(node.getParent() != null) {
                JmmNode parent = node.getParent();

                // Only proceed if parent is ExprStmt
                if (parent.getKind().equals("ExprStmt")) {
                    // Replace the ExprStmt (parent) with the new AssignStmt
                    parent.replace(assignment);
                } else {
                    // Fallback: Replace the current node only
                    node.replace(assignment);
                }
            }else{
                node.replace(assignment);
            }

        }else if(caseType == 2){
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

            // Issue found later that if it is not an ExprStmt, it will not be generate ollir correctly
            if(node.getParent() != null) {
                JmmNode parent = node.getParent();

                // Only proceed if parent is ExprStmt
                if (parent.getKind().equals("ExprStmt")) {
                    // Replace the ExprStmt (parent) with the new AssignStmt
                    parent.replace(assignment);
                } else {
                    // Fallback: Replace the current node only
                    node.replace(assignment);
                }
            }else{
                node.replace(assignment);
            }

        }
        return null;
    }

}
