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

public class OperationType extends AnalysisVisitor{
    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_OP, this::visitBinaryExpr);
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable symbolTable) {

        var c = binaryExpr.getKind();

        // ensure expression is binary operation
        if(!(binaryExpr.getKind().equals("BinaryOp") || binaryExpr.getKind().startsWith("Logical"))) {
            return null;
        }
        // verify operand number
        SpecsCheck.checkArgument(binaryExpr.getChildren().size() == 2, () -> "Binary expressions should have two operands.");

        // get operation information
        JmmNode leftOperand = binaryExpr.getChildren().get(0);
        JmmNode rightOperand = binaryExpr.getChildren().get(1);
        String operator = binaryExpr.get("op");

        JmmNode current = binaryExpr.getParent(); // Start with the immediate parent

        if (current == null) return null;

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up one level in the AST and reach the method
        }

        if (current == null || !current.hasAttribute("name")) return null;

        var parentMethodName = current.get("name");

        Type leftType = getType(leftOperand, symbolTable,parentMethodName);
        Type rightType = getType(rightOperand, symbolTable,parentMethodName);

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

        var a = leftType.getName();
        var b = rightType.getName();

        boolean isValid = switch (operator) {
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

        binaryExpr.putObject("type", new Type("int", false));

        return null;
    }

    private Type getType(JmmNode node, SymbolTable table, String currentMethod) {
        // Handle integer literals
        if (Kind.INTEGER_LITERAL.check(node)) {
            return new Type("int", false);
        }

        // Handle boolean literals
        if (Kind.BOOLEAN_FALSE.check(node) || Kind.BOOLEAN_TRUE.check(node)) {
            return new Type("boolean", false);
        }

        var var1 = node.getKind();
        var var2 = Kind.BINARY_OP.check(node);

        if (Kind.BINARY_OP.check(node) || node.getKind().startsWith("Logical")) {
            String operator = node.get("op");
            Type leftType = getType(node.getChildren().get(0), table, currentMethod);
            Type rightType = getType(node.getChildren().get(1), table, currentMethod);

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
            for (Symbol var : table.getLocalVariables(currentMethod)) {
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

        if (var1.equals("MethodCall")) {
            //fetch the name of the var
            String varName = node.getChildren().getFirst().get("name");

            var typeVar = getVariableType(varName, table, currentMethod);

            if(typeVar == null) {
                return null;
            }

            var typeVarWithBrackets = '[' + typeVar.getName() + ']';

            // Check imports , if the method being called is from the import then accept as it was an integer
            for(var method : table.getImports()) {
                if(method.equals(typeVarWithBrackets)) {
                    return new Type("int", false);
                }
            }

        }

        return null; // Unknown type
    }

    private static Type getVariableType(String varName, SymbolTable table, String currentMethod) {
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

