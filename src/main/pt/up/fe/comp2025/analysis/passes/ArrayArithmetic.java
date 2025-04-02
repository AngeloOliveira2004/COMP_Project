package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

/**
 * Checks if an array is used in arithmetic operations.
 */
public class ArrayArithmetic extends AnalysisVisitor {
    private String currentMethod;
    /**
     * Adds visits for Method Declarations, (integer) Binary Operations and Expressions (to check for Logical Binary Operations)
     */
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.BINARY_OP, this::visitBinaryOp);
    }

    /**
     *
     * Registers method name in the currentMethod class variable (for variable type checking later)
     *
     * @param method Method Declaration Node
     * @param symbolTable Symbol Table
     * @return null
     */
    private Void visitMethodDecl(JmmNode method, SymbolTable symbolTable) {
        currentMethod = method.get("name");
        return null;
    }

    /**
     *
     * Checks binary operation operands to ensure none of them is an array
     *
     * @param binaryOp binary operation (or expression) node
     * @param table Symbol Table
     * @return null
     */
    private Void visitBinaryOp(JmmNode binaryOp, SymbolTable table) {
        // discards Expression nodes that aren't integer binary operations or logical binary operations
        if(!(binaryOp.getKind().equals(Kind.BINARY_OP) || binaryOp.getKind().startsWith("Logical"))) {
            return null;
        }

        // get operands and operator
        JmmNode leftOperand = binaryOp.getChildren().get(0);
        JmmNode rightOperand = binaryOp.getChildren().get(1);
        String operator = binaryOp.get("op");

        // checks if operands are array initializations
        boolean leftIsArray = leftOperand.getKind().equals(Kind.ARRAY_INIT.getNodeName());
        boolean rightIsArray = rightOperand.getKind().equals(Kind.ARRAY_INIT.getNodeName());

        // if not checks if variable is array
        if (!leftIsArray && leftOperand.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varName = leftOperand.get("value");
            Type leftType = getVariableType(varName, table);
            if (leftType != null) leftIsArray = leftType.isArray();
        }

        if (!rightIsArray && rightOperand.getKind().equals(Kind.VAR_REF.getNodeName())) {
            String varName = rightOperand.get("value");
            Type rightType = getVariableType(varName, table);
            if (rightType != null) rightIsArray = rightType.isArray();
        }

        if (leftIsArray || rightIsArray) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    binaryOp.getLine(),
                    binaryOp.getColumn(),
                    "Invalid operation: Arrays cannot be used in operations with '" + operator + "'.",
                    null
            ));
        }

        binaryOp.putObject("type", new Type("int", false));

        return null;

    }

    /**
     *
     * Checks the type of variable given its name using the symbol table and the current method name obtained in visitMethodDecl
     *
     * @param varName variable name
     * @param table Symbol Table
     * @return variable type
     */
    private Type getVariableType(String varName, SymbolTable table) {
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
