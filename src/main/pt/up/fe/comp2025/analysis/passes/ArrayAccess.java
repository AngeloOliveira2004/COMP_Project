package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.HashMap;
import java.util.Objects;

/**
 * Checks if:
 * - array access is done over an array (or vararg)
 * - if access index is integer or variable of type integer
 */
public class ArrayAccess extends AnalysisVisitor {
    /**
     * Adds visits for Method Declarations, Array/VarArg Accesses (a[x]) and Array Assign Statements (a[x] = y)
     */
    private String currentMethod;
    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.ARRAY_ASSIGN_STMT, this::visitArrayAccess);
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
     * Performs necessary checks for array (or vararg) access integrity
     * - element being accessed is an array
     * - index inside the parenthesis is an integer literal or translates into an "int"
     * - index inside the parenthesis isn't an array or vararg
     *
     * @param arrayAccess array access (a[x]) node
     * @param symbolTable Symbol Table
     * @return null
     */
    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable symbolTable) {
        JmmNode arrayNode;
        JmmNode indexNode;
        String varName;
        String kind;

        if(arrayAccess.getKind().equals("ArrayAccess")) {
            arrayNode = arrayAccess.getChildren().get(0);  // array
            indexNode = arrayAccess.getChildren().get(1);  // index expression
            varName = arrayNode.get("name"); // variable name that corresponds to array declaration
            kind = arrayNode.getKind(); // gets Kind for array Node

            // Adds report if Kind isn't a var ref (literals can't be accessed) or if, given that the object is non-null, the isArray boolean returns false
            if(!kind.equals("VarRef") || !Objects.requireNonNull(getVariableType(varName, symbolTable)).isArray()){
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            arrayAccess.getLine(),
                            arrayAccess.getColumn(),
                            "Array access not being done over array variable.",
                            null
                    ));
                    return null;

            }
        }
        else{
            indexNode = arrayAccess.getChildren().get(0); // gets index Node
            varName = arrayAccess.get("value"); // array variable name

            // Adds report if, given that the object is non-null, the isArray boolean returns false
            if(!Objects.requireNonNull(getVariableType(varName, symbolTable)).isArray()) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        arrayAccess.getLine(),
                        arrayAccess.getColumn(),
                        "Array access not being done over array variable.",
                        null
                ));
                return null;
            }

        }

        // gets variable type for variable that is being accessed
        var variableType = getVariableType(varName, symbolTable);

        // Handling of access in case of VarArgs
        try {
            String varargValue = variableType.get("vararg"); // Attempt to get value , only should exist to variables of type vararg , could not exist in case not a vararg
            if ("true".equals(varargValue)) {
                Type indexType = getExpressionType(indexNode, symbolTable);
                if(indexType.getName().equals("int") && !indexType.isArray()) {
                    return null;
                }

            }
        } catch (Exception ignored) {}

        // gets index type if literal
        Type indexType = getExpressionType(indexNode, symbolTable);
        // if null, means it isn't a literal, check symbol table
        if(indexType == null) {
            indexType = getVariableType(indexNode.get("name"), symbolTable);
        }

        // if index is null, not an int or an array, add report (incorrect indexing)
        if (indexType == null || !indexType.getName().equals("int") || indexType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Invalid array index: Index must be an integer, found '" + indexType + "'.",
                    null
            ));
        }

        return null;
    }

    /**
     * Determines the type of expression based on its AST node kind.
     * This method is preserved from the original code as requested.
     *
     * @param expr The expression node
     * @param table The symbol table for variable lookups
     * @return The resolved type of the expression, or null if unresolvable
     */
    private Type getExpressionType(JmmNode expr, SymbolTable table) {
        if (expr.getKind().equals(Kind.INTEGER_LITERAL.name()) || expr.getKind().equals("IntegerLiteral")) {
            expr.putObject("type", new Type("int", false));
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.name())) {
            String varName = expr.get("name");
            var varType = getVariableType(varName, table);
            expr.putObject("type", varType);
            return varType;
        }
        if (expr.getKind().equals(Kind.BINARY_OP.name())) {
            String operator = expr.get("op");
            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                expr.putObject("type", new Type("int", false));
                return new Type("int", false);
            }
        }
        if (expr.getKind().equals(Kind.BOOLEAN_TRUE.name()) || expr.getKind().equals(Kind.BOOLEAN_FALSE.name())) {
            expr.putObject("type", new Type("boolean", false));
            return new Type("boolean", false);
        }
        if (expr.getKind().equals(Kind.STRING_LITERAL.name())) {
            expr.putObject("type", new Type("String", false));
            return new Type("String", false);
        }
        if (expr.getKind().equals(Kind.CHAR_LITERAL.name())) {
            expr.putObject("type", new Type("char", false));
            return new Type("char", false);
        }
        if (expr.getKind().startsWith("Logical")) {
            expr.putObject("type", new Type("boolean", false));
            return new Type("boolean", false);
        }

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
