package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PostorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;

public class ConstantFolding extends PostorderJmmVisitor<Void, Void> {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.BINARY_OP, this::visitBinaryOp);
        addVisit(Kind.LOGICAL_COMPARATOR, this::visitDifferentOperator);
        addVisit(Kind.INCREMENT, this::visitDifferentOperator);
        addVisit(Kind.LOGICAL_AND, this::visitLogical);
        addVisit(Kind.LOGICAL_OR, this::visitLogical);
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

            node.replace(newNode);
        }

        return null;
    }

    private Void visitDifferentOperator(JmmNode node, Void unused) {
        var op = node.get("op");

        // Can be different types:
        // 1. It's a binary operator and the operator is "==" or "!=" , which means that the value can be integer or boolean
        // 2. It's a binary operator and the operator is "<" or ">" or "<=" or ">=", which means that the value can be integer

        // In this case we just need to unfold this , only happens in the first time
        // 3. It's a unary operator and the operator is "++" or "--", which means that the value can be integer
        // 4. It's a unary operator and the operator is "+=" or "-=" or similar, and we must transform into a = a + 1 or b = b + 1 and then visit using BinaryOp

        int caseType = 0;


        switch(op){
            case "==" , "!=" -> caseType = 1;
            case "<", ">" , "<=" , ">=" -> caseType = 2;
            case "++" , "--" ->  caseType = 3;
            case "+=" , "-=" , "*=" , "/=" -> caseType = 4;
        }

        return null;
    }

    private Void visitBinaryOp(JmmNode node, Void table) {
        return null;
    }
}
