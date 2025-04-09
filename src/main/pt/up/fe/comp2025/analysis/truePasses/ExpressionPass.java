package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.Optional;




public class ExpressionPass  extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.PARENTHESIZED_EXPR, this::visitParenthesizedExpression );
        addVisit(Kind.ARRAY_ACCESS , this::visitArrayAccess);
        addVisit(Kind.NEW_ARRAY , this::visitNewArray);
        addVisit(Kind.NEW_OBJECT , this::visitNewObject);
        addVisit(Kind.NOT_EXPR , this::visitNotExpression);
        addVisit(Kind.METHOD_CALL  , this::visitMethodCall);
        addVisit(Kind.BINARY_OP , this::visitBinaryOp);
        addVisit(Kind.LOGICAL_COMPARATOR , this::visitLogicalComparator);
        addVisit(Kind.LOGICAL_AND , this::visitLogicalAnd);
        addVisit(Kind.LOGICAL_OR , this::visitLogicalOr);
        addVisit(Kind.LENGTH_ACCESS , this::visitLengthAccess);
        addVisit(Kind.FUNCTION_CALL , this::visitFunctionCall);
        addVisit(Kind.ARRAY_INIT , this::visitArrayInit);
        addVisit(Kind.INCREMENT, this::visitIncrement);
        addVisit(Kind.VAR_REF , this::visitVarRef);
        addVisit(Kind.THIS_REF , this::visitThisRef);
    }

    public JmmNode getParentMethodNode(JmmNode node) {
        while (node.getParent() != null) {
            node = node.getParent();

            String nodeType = node.getKind();

            if(nodeType.equals("MethodDecl")){
                return node;
            }
        }

        return null;
    }



    private Void visitBinaryOp(JmmNode jmmNode, SymbolTable symbolTable) {
        JmmNode leftNode = jmmNode.getChild(0);
        JmmNode rightNode = jmmNode.getChild(1);
        String operator = jmmNode.get("op");

        // Process left operand
        if(leftNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(leftNode, symbolTable);
        } else if(leftNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(leftNode, symbolTable);
        } else {
            // Handle literal or identifier directly
            setNodeType(leftNode, symbolTable);
        }

        // Process right operand
        if(rightNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(rightNode, symbolTable);
        } else if(rightNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(rightNode, symbolTable);
        } else {
            // Handle literal or identifier directly
            setNodeType(rightNode, symbolTable);
        }

        // Get types from the nodes after they've been processed
        String leftType = leftNode.get("type");
        String rightType = rightNode.get("type");

        // Type checking logic
        switch (operator) {
            case "+", "-", "*", "/" -> {
                // For arithmetic operators, both operands must be integers
                if (leftType.equals("int") && rightType.equals("int")) {
                    jmmNode.put("type", "int");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for arithmetic operation: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "int"); // Default to int for error recovery
                }
            }
            default -> {
                // Unknown operator
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                jmmNode.getLine(),
                                jmmNode.getColumn(),
                                "Unknown operator: " + operator,
                                null)
                );
                jmmNode.put("type", "error");
            }
        }

        return null;
    }

    private Void visitParenthesizedExpression(JmmNode jmmNode, SymbolTable symbolTable) {
        // A parenthesized expression should have exactly one child
        if (jmmNode.getNumChildren() != 1) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            jmmNode.getLine(),
                            jmmNode.getColumn(),
                            "Parenthesized expression should have exactly one child",
                            null)
            );
            jmmNode.put("type", "error");
            return null;
        }

        JmmNode childNode = jmmNode.getChild(0);

        // Process the child node
        if(childNode.getKind().equals(Kind.PARENTHESIZED_EXPR.toString())) {
            this.visitParenthesizedExpression(childNode, symbolTable);
        } else if(childNode.getKind().equals(Kind.BINARY_OP.toString())) {
            this.visitBinaryOp(childNode, symbolTable);
        } else {
            // Handle literal or identifier directly
            setNodeType(childNode, symbolTable);
        }

        // Copy the type from child to parent
        jmmNode.put("type", childNode.get("type"));

        return null;
    }

    // Helper method to set the type for direct nodes (literals, identifiers)
    private void setNodeType(JmmNode node, SymbolTable symbolTable) {
        String currentMethod = this.getParentMethodNode(node).get("name");

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        switch (node.getKind()) {
            case "IntegerLiteral":
                node.put("type", "int");
                break;
            case "BooleanFalse":
            case "BooleanTrue":
                node.put("type", "boolean");
                break;
            case "VarRef":
                // For variables, look up their type in the symbol table
                String varName = node.get("name");

                Type variableType = jmmSymbolTable.getVariableAssignedType(varName , currentMethod);
                //public Type getVariableAssignedType(String variableName , String ScopeName){

                if(variableType.getName().equals("error")) {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Undefined variable: " + varName,
                                    null)
                    );

                    node.put("type", "error");
                    return;
                }else{
                    node.put("type", variableType.getName());
                }

                break;
            case "ThisRef":
                node.put("type", symbolTable.getClassName());
                break;
            case "METHOD_CALL":
                //TODO check if the method is an import. If so accept and add import type to the node Posteriorly it will have to be substituted with the actual type
                // Get the method return type from the symbol table
                String methodName = node.get("name");
                if (symbolTable.getMethods().contains(methodName)) {
                    node.put("type", symbolTable.getReturnType(methodName).getName());
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Undefined method: " + methodName,
                                    null)
                    );
                    node.put("type", "error");
                }
                break;
            case "ArrayAccess":
                //TODO
                break;
            default:
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "Unknown expression type: " + node.getKind(),
                                null)
                );
                node.put("type", "error");
                break;
        }
    }

    private Void visitArrayAccess(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitNewArray(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitNewObject(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitNotExpression(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitMethodCall(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitLogicalComparator(JmmNode jmmNode, SymbolTable symbolTable) {

        /* Logical Operand Logic
* case "<", ">", "<=", ">=", "==", "!=" -> {
                // For comparison operators
                if (leftType.equals("int") && rightType.equals("int")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for comparison: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }
            case "&&", "||" -> {
                // For logical operators, both operands must be booleans
                if (leftType.equals("boolean") && rightType.equals("boolean")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for logical operation: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }

*
* */

        return null;
    }


    private Void visitLogicalAnd(JmmNode jmmNode, SymbolTable symbolTable) {
        /* Logical Operand Logic
* case "<", ">", "<=", ">=", "==", "!=" -> {
                // For comparison operators
                if (leftType.equals("int") && rightType.equals("int")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for comparison: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }
            case "&&", "||" -> {
                // For logical operators, both operands must be booleans
                if (leftType.equals("boolean") && rightType.equals("boolean")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for logical operation: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }

*
* */

        return null;
    }

    private Void visitLogicalOr(JmmNode jmmNode, SymbolTable symbolTable) {
        /* Logical Operand Logic
* case "<", ">", "<=", ">=", "==", "!=" -> {
                // For comparison operators
                if (leftType.equals("int") && rightType.equals("int")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for comparison: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }
            case "&&", "||" -> {
                // For logical operators, both operands must be booleans
                if (leftType.equals("boolean") && rightType.equals("boolean")) {
                    jmmNode.put("type", "boolean");
                } else {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    jmmNode.getLine(),
                                    jmmNode.getColumn(),
                                    "Incompatible types for logical operation: " + leftType + " " + operator + " " + rightType,
                                    null)
                    );
                    jmmNode.put("type", "boolean"); // Default to boolean for error recovery
                }
            }

*
* */

        return null;
    }

    private Void visitLengthAccess(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }


    private Void visitFunctionCall(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }
    private Void visitArrayInit(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitIncrement(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitVarRef(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }

    private Void visitThisRef(JmmNode jmmNode, SymbolTable symbolTable) {
        return null;
    }


}
