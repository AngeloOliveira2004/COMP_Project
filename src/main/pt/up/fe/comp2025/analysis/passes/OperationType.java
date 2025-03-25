package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.List;
import java.util.Objects;

public class OperationType extends AnalysisVisitor{
    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_OP, this::visitBinaryExpr);
        addVisit(Kind.EXPR, this::visitBinaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable symbolTable) {
        if(!(binaryExpr.getKind().equals(Kind.BINARY_OP) || binaryExpr.getKind().startsWith("Logical") || binaryExpr.getKind().equals("Increment"))) {
            return null;
        }

        boolean isValid;

        if( binaryExpr.getKind().equals("Increment")){
            String operand = binaryExpr.get("name");
            Type operandType = null;

            for (Symbol var : symbolTable.getLocalVariables("")) {
                if (var.getName().equals(operand)) {
                    operandType = var.getType();
                }
            }

            // Check parameters
            for (String method : symbolTable.getMethods()) {
                for (Symbol param : symbolTable.getParameters(method)) {
                    if (param.getName().equals(operand)) {
                        operandType = param.getType();
                    }
                }
            }

            // Check fields
            for (Symbol field : symbolTable.getFields()) {
                if (field.getName().equals(operand)) {
                    operandType =  field.getType();
                }
            }

            if(operandType == null || operandType.getName().equals("int")){
                return null;
            }
            else{
                var message = String.format("Elements of type '%s' can't be used with ++/-- operators", operandType.getName());
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
                return null;
            }

        }
        else{
            SpecsCheck.checkArgument(binaryExpr.getChildren().size() == 2, () -> "Binary expressions should have two operands.");
            JmmNode leftOperand = binaryExpr.getChildren().get(0);
            JmmNode rightOperand = binaryExpr.getChildren().get(1);
            String operator = binaryExpr.get("op");

            Type leftType = getType(leftOperand, symbolTable);
            Type rightType = getType(rightOperand, symbolTable);

            if (leftType == null || rightType == null) {
                var message = String.format("'%s' does not allow null elements.", binaryExpr);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
                return null;
            }

            isValid = switch (operator) {
                case "+", "-", "*", "/" -> leftType.getName().equals("int") && rightType.getName().equals("int");
                case "&&", "||" -> leftType.getName().equals("boolean") && rightType.getName().equals("boolean");
                case "<", ">", "<=", ">=", "==", "!=" -> leftType.getName().equals(rightType.getName());
                default -> false;
            };

            if (!isValid) {
                var message = String.format("Type mismatch: Operator '%s' cannot be applied to types '%s' and '%s'.",
                        operator, leftType, rightType);
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        binaryExpr.getLine(),
                        binaryExpr.getColumn(),
                        message,
                        null)
                );
            }
        }

        return null;
    }

    private Type getType(JmmNode node, SymbolTable table) {
        // Handle integer literals
        if (Kind.INTEGER_LITERAL.check(node)) {
            return new Type("int", false);
        }

        // Handle boolean literals
        if (Kind.BOOLEAN_FALSE.check(node) || Kind.BOOLEAN_TRUE.check(node)) {
            return new Type("boolean", false);
        }

        if (Kind.BINARY_OP.check(node) && node.getKind().startsWith("Logical")) {
            String operator = node.get("op");
            Type leftType = getType(node.getChildren().get(0), table);
            Type rightType = getType(node.getChildren().get(1), table);

            if (leftType == null || rightType == null) {
                return null;
            }

            // Arithmetic operators should return int
            if (operator.equals("+") || operator.equals("-") || operator.equals("*") || operator.equals("/")) {
                if (leftType.getName().equals("int") && rightType.getName().equals("int")) {
                    return new Type("int", false);
                }
            }

            // Logical operators should return boolean
            if (operator.equals("&&") || operator.equals("||")) {
                if (leftType.getName().equals("boolean") && rightType.getName().equals("boolean")) {
                    return new Type("boolean", false);
                }
            }

            // Comparison operators return boolean
            if (operator.equals("<") || operator.equals(">") || operator.equals("<=") || operator.equals(">=") ||
                    operator.equals("==") || operator.equals("!=")) {
                if (leftType.getName().equals(rightType.getName())) {
                    return new Type("boolean", false);
                }
            }

            return null; // Invalid operation
        }

        // Handle variable references
        if (Kind.VAR_REF.check(node)) {
            String varName = node.get("name");

            // Check local variables
            for (Symbol var : table.getLocalVariables("")) {
                if (var.getName().equals(varName)) {
                    return var.getType();
                }
            }

            // Check parameters
            for (String method : table.getMethods()) {
                for (Symbol param : table.getParameters(method)) {
                    if (param.getName().equals(varName)) {
                        return param.getType();
                    }
                }
            }

            // Check fields
            for (Symbol field : table.getFields()) {
                if (field.getName().equals(varName)) {
                    return field.getType();
                }
            }

        }

        return null; // Unknown type
    }

}
