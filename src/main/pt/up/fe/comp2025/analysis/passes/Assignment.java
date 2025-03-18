package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.List;
import java.util.Objects;

/**
 * Semantic analysis visitor that verifies assignment operations for type compatibility.
 * This visitor checks that variables are assigned values of compatible types and reports errors when type mismatches occur.
 */
public class Assignment extends AnalysisVisitor {
    private String currentMethodName;

    /**
     * Registers the node visitors for assignment statements and method declarations.
     */
    @Override
    protected void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignment);
        addVisit(Kind.METHOD_DECL, this::visitMethodDeclaration);
    }

    /**
     * Tracks the current method being analyzed for proper variable scope resolution.
     *
     * @param methodNode The method declaration node
     * @param symbolTable The program's symbol table
     * @return null as this visitor performs side effects only
     */
    private Void visitMethodDeclaration(JmmNode methodNode, SymbolTable symbolTable) {
        currentMethodName = methodNode.get("name");
        return null;
    }

    /**
     * Analyzes assignment statements to verify type compatibility.
     * Performs the following checks:
     * 1. Verifies that the target variable and assigned expression have compatible types
     * 2. Handles special cases for object assignments (subtype relationships)
     * 3. Reports type mismatch errors when incompatible types are detected
     *
     * @param assignmentNode The assignment statement node
     * @param symbolTable The program's symbol table
     * @return null as this visitor performs side effects only
     */
    private Void visitAssignment(JmmNode assignmentNode, SymbolTable symbolTable) {
        // Get the variable name being assigned to
        String targetVariableName = assignmentNode.get("value");
        Type targetVariableType = resolveVariableType(targetVariableName, symbolTable);

        // Get the expression node being assigned
        JmmNode expressionNode = assignmentNode.getChildren().getFirst();

        // Handle variable-to-variable assignments specifically
        if (expressionNode.getKind().equals("VarRef")) {
            return validateVariableToVariableAssignment(assignmentNode, symbolTable, expressionNode.get("name"));
        }

        // Resolve type of the expression being assigned
        Type expressionType = resolveExpressionType(expressionNode, symbolTable);

        // Skip further checking if either type couldn't be resolved
        if (targetVariableType == null || expressionType == null) {
            return null;
        }

        // Handle object creation expressions specially
        if (expressionType.getName().equals("NewObject")) {
            return validateObjectAssignment(assignmentNode, symbolTable);
        } else {
            // For primitive types, check direct type equality
            if (!targetVariableType.equals(expressionType)) {
                reportTypeMismatchError(
                        assignmentNode,
                        targetVariableName,
                        targetVariableType,
                        expressionType
                );
            }
        }

        return null;
    }

    /**
     * Determines the type of expression based on its kind.
     * Handles various expression types including literals, variables, operations, and array initializations.
     *
     * @param expressionNode The expression node to analyze
     * @param symbolTable The program's symbol table
     * @return The resolved type of the expression, or null if it couldn't be determined
     */
    private Type resolveExpressionType(JmmNode expressionNode, SymbolTable symbolTable) {
        String nodeKind = expressionNode.getKind();

        // Handle object creation expressions
        if (nodeKind.equals("NewObject")) {
            return new Type("NewObject", false);
        }

        // Handle integer literals
        if (nodeKind.equals("IntegerLiteral")) {
            return new Type("int", false);
        }

        // Handle variable references
        if (nodeKind.equals(Kind.VAR_REF.name())) {
            String variableName = expressionNode.get("name");
            return resolveVariableType(variableName, symbolTable);
        }

        // Handle binary operations (arithmetic)
        if (nodeKind.equals(Kind.BINARY_OP.name())) {
            String operator = expressionNode.get("op");
            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                return new Type("int", false);
            }
        }

        // Handle boolean literals
        if (nodeKind.equals("BooleanFalse") || nodeKind.equals("BooleanTrue")) {
            return new Type("boolean", false);
        }

        // Handle string literals
        if (nodeKind.equals(Kind.STRING_LITERAL.name())) {
            return new Type("String", false);
        }

        // Handle character literals
        if (nodeKind.equals(Kind.CHAR_LITERAL.name())) {
            return new Type("char", false);
        }

        // Handle logical operations
        if (nodeKind.startsWith("Logical")) {
            return new Type("boolean", false);
        }

        // Handle array initializations
        if (nodeKind.equals("ArrayInit")) {
            return validateArrayInitialization(expressionNode, symbolTable);
        }

        // Type couldn't be determined
        return null;
    }

    /**
     * Validates an array initialization expression for type consistency among elements.
     * Ensures all elements in the array have the same type.
     *
     * @param arrayNode The array initialization node
     * @param symbolTable The program's symbol table
     * @return The array type if valid, or null if there's a type inconsistency
     */
    private Type validateArrayInitialization(JmmNode arrayNode, SymbolTable symbolTable) {
        List<JmmNode> elements = arrayNode.getChildren();

        // Get the type of the first element as the expected type
        Type expectedElementType = resolveExpressionType(elements.get(0), symbolTable);

        // Check that all elements have the same type
        for (JmmNode element : elements) {
            Type elementType = resolveExpressionType(element, symbolTable);
            if (!elementType.equals(expectedElementType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        arrayNode.getLine(),
                        arrayNode.getColumn(),
                        "Invalid array initialization: Elements have inconsistent types.",
                        null
                ));
                return null;
            }
        }

        // Create an array type of the element type
        return new Type(expectedElementType.getName(), true);
    }

    /**
     * Resolves the type of a variable from the symbol table.
     * Checks method parameters, local variables, and class fields in that order.
     *
     * @param variableName The name of the variable to look up
     * @param symbolTable The program's symbol table
     * @return The variable's type, or null if the variable is not found
     */
    private Type resolveVariableType(String variableName, SymbolTable symbolTable) {
        // Check method parameters
        for (Symbol param : symbolTable.getParameters(currentMethodName)) {
            if (param.getName().equals(variableName)) {
                return param.getType();
            }
        }

        // Check local variables
        for (Symbol localVar : symbolTable.getLocalVariables(currentMethodName)) {
            if (localVar.getName().equals(variableName)) {
                return localVar.getType();
            }
        }

        // Check class fields
        for (Symbol field : symbolTable.getFields()) {
            if (field.getName().equals(variableName)) {
                return field.getType();
            }
        }

        // Variable not found
        return null;
    }

    /**
     * Validates the assignment of an object expression to a variable.
     * Handles subtyping relationships between classes.
     *
     * @param assignmentNode The assignment node
     * @param symbolTable The program's symbol table
     * @return null as this visitor performs side effects only
     */
    private Void validateObjectAssignment(JmmNode assignmentNode, SymbolTable symbolTable) {
        String targetVarName = assignmentNode.get("value");
        Type targetVarType = resolveVariableType(targetVarName, symbolTable);

        String methodName = assignmentNode.getParent().get("name");
        JmmNode expressionNode = assignmentNode.getChildren().getFirst();

        // Get class name from the object creation expression
        Type sourceObjectType = new Type(expressionNode.get("name"), false);
        String targetTypeClassName = resolveVariableTypeClassName(symbolTable, targetVarName, methodName);

        if (targetTypeClassName == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignmentNode.getLine(),
                    assignmentNode.getColumn(),
                    "Null type for target variable: " + targetVarName,
                    null
            ));
            return null;
        }

        // Check if types are the same
        if (Objects.equals(targetTypeClassName, sourceObjectType.getName())) {
            return null;
        }

        // Check if assigning a subclass instance to a superclass variable
        String superClassName = symbolTable.getSuper();
        if (superClassName != null && superClassName.equals(targetTypeClassName)) {
            return null;
        }

        // Check if one class extends the other or if both are imports
        String sourceClassName = sourceObjectType.getName();
        if (isSubtypeRelationship(sourceClassName, targetTypeClassName, symbolTable) ||
                areBothImportedTypes(sourceClassName, targetTypeClassName, symbolTable)) {
            return null;
        }

        // Types are incompatible - report error
        reportTypeMismatchError(
                assignmentNode,
                targetVarName,
                targetVarType,
                sourceObjectType
        );

        return null;
    }

    /**
     * Validates an assignment between two variables.
     * Checks type compatibility considering inheritance relationships.
     *
     * @param assignmentNode The assignment node
     * @param symbolTable The program's symbol table
     * @param sourceVarName The name of the source variable
     * @return null as this visitor performs side effects only
     */
    private Void validateVariableToVariableAssignment(JmmNode assignmentNode, SymbolTable symbolTable, String sourceVarName) {
        String targetVarName = assignmentNode.get("value");
        String methodName = assignmentNode.getParent().get("name");
        Type targetVarType = resolveVariableType(targetVarName, symbolTable);

        // Get the class types for both variables
        String targetTypeClassName = resolveVariableTypeClassName(symbolTable, targetVarName, methodName);
        String sourceTypeClassName = resolveVariableTypeClassName(symbolTable, sourceVarName, methodName);

        // Check if types are the same
        if (Objects.equals(targetTypeClassName, sourceTypeClassName)) {
            return null;
        }

        // Check if source is a subclass of target
        String superClassName = symbolTable.getSuper();
        if (superClassName != null && superClassName.equals(sourceTypeClassName)) {
            return null;
        }

        // Check inheritance or import relationships
        if (isSubtypeRelationship(sourceTypeClassName, targetTypeClassName, symbolTable) ||
                areBothImportedTypes(sourceTypeClassName, targetTypeClassName, symbolTable)) {
            return null;
        }

        // Types are incompatible - report error
        reportTypeMismatchError(
                assignmentNode,
                targetVarName,
                targetVarType,
                new Type(sourceTypeClassName, false)
        );

        return null;
    }

    /**
     * Resolves the class name of a variable's type.
     *
     * @param symbolTable The program's symbol table
     * @param variableName The name of the variable
     * @param methodName The method containing the variable
     * @return The class name of the variable's type, or null if not found
     */
    private String resolveVariableTypeClassName(SymbolTable symbolTable, String variableName, String methodName) {
        List<Symbol> localVars = symbolTable.getLocalVariables(methodName);

        for (Symbol var : localVars) {
            if (var.getName().equals(variableName)) {
                return var.getType().getName();
            }
        }

        // Variable not found in local scope
        return null;
    }

    /**
     * Checks if a class extends another class.
     *
     * @param derivedClassName The potential subclass name
     * @param baseClassName The potential superclass name
     * @param symbolTable The program's symbol table
     * @return true if inheritance relationship exists, false otherwise
     */
    private boolean isSubtypeRelationship(String derivedClassName, String baseClassName, SymbolTable symbolTable) {
        return symbolTable.getSuper().equals(baseClassName) &&
                symbolTable.getClassName().equals(derivedClassName);
    }

    /**
     * Checks if both types are imported, which might allow assignments due to external type relationships.
     *
     * @param type1 First type name
     * @param type2 Second type name
     * @param symbolTable The program's symbol table
     * @return true if both types are imported, false otherwise
     */
    private boolean areBothImportedTypes(String type1, String type2, SymbolTable symbolTable) {
        List<String> imports = symbolTable.getImports();
        return imports.contains("[" + type1 + "]") && imports.contains("[" + type2 + "]");
    }

    /**
     * Reports a type mismatch error for an assignment.
     *
     * @param assignmentNode The assignment node with the error
     * @param targetVarName The name of the variable being assigned to
     * @param targetVarType The type of the variable being assigned to
     * @param sourceExprType The type of the expression being assigned
     */
    private void reportTypeMismatchError(
            JmmNode assignmentNode,
            String targetVarName,
            Type targetVarType,
            Type sourceExprType) {

        addReport(Report.newError(
                Stage.SEMANTIC,
                assignmentNode.getLine(),
                assignmentNode.getColumn(),
                "Type mismatch: Variable '" + targetVarName + "' of type '" +
                        targetVarType + "' cannot be assigned a value of type '" + sourceExprType + "'.",
                null
        ));
    }
}