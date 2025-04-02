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
 * Semantic analysis visitor responsible for type checking assignments.
 * Ensures type compatibility between variables and assigned expressions.
 */
public class Assignment extends AnalysisVisitor {
    /** Tracks the current method being analyzed for proper variable scope resolution */
    private String currentMethodName;

    /**
     * Registers node visitors for assignment statements and method declarations.
     */
    @Override
    protected void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::validateAssignment);
        addVisit(Kind.METHOD_DECL, this::trackCurrentMethod);
    }

    /**
     * Updates the current method context as we traverse the AST.
     *
     * @param methodNode The method declaration node
     * @param symbolTable The program's symbol table
     * @return null (void equivalent in visitor pattern)
     */
    private Void trackCurrentMethod(JmmNode methodNode, SymbolTable symbolTable) {
        currentMethodName = methodNode.get("name");
        return null;
    }

    /**
     * Validates type compatibility in assignment operations.
     * Performs the following checks:
     * 1. Variable-to-variable assignment compatibility
     * 2. Type compatibility between target variable and assigned expression
     * 3. Special handling for object assignments and inheritance relationships
     *
     * @param assignNode The assignment statement node
     * @param symbolTable The program's symbol table
     * @return null (void equivalent in visitor pattern)
     */
    private Void validateAssignment(JmmNode assignNode, SymbolTable symbolTable) {
        // Get the target variable information
        String targetVarName = assignNode.get("value");
        Type targetVarType = lookupVariableType(targetVarName, symbolTable);
        assignNode.putObject("type", targetVarType);

        // Get the expression being assigned
        JmmNode expressionNode = assignNode.getChildren().getFirst();

        /*If we are instantiating with keyword this we have to check two things:
            - either a variable has a type which extends the class (varType == SuperClass.getName()
            - variable type equals the class name
            -otherwise raise error
        */
        if(expressionNode.getKind().equals("ThisRef")) {
            validateThisAssignment(assignNode , symbolTable);
        }

        // Special handling for variable-to-variable assignments
        if (expressionNode.getKind().equals("VarRef")) {
            return validateVariableAssignment(assignNode, symbolTable, expressionNode.get("name"));
        } 

        // Get expression type for type checking
        Type expressionType = getExpressionType(expressionNode, symbolTable);

        // Skip if either type couldn't be resolved
        if (targetVarType == null || expressionType == null) {
            return null;
        }

        // Special handling for object assignments
        if (expressionType.getName().equals("NewObject")) {
            return validateObjectAssignment(assignNode, symbolTable);
        } else {
            // For primitive and other types, check direct type equality
            if (!targetVarType.equals(expressionType)) {
                reportTypeError(
                        assignNode,
                        targetVarName,
                        targetVarType,
                        expressionType
                );
            }
        }

        return null;
    }

    /**
     * Determines the type of an expression based on its AST node kind.
     * This method is preserved from the original code as requested.
     *
     * @param expr The expression node
     * @param table The symbol table for variable lookups
     * @return The resolved type of the expression, or null if unresolvable
     */
    private Type getExpressionType(JmmNode expr, SymbolTable table) {
        // In this we need to get the type of the variable , so we can return it and also verify objects
        // Probably better to add a more robust check on visit Assignment function
        // Also need to add the check for the array type , this is commented for now
        if(expr.getKind().equals("NewObject")) {
            return new Type("NewObject", false);
        }

        if (expr.getKind().equals("IntegerLiteral")) {
            return new Type("int", false);
        }
        if (expr.getKind().equals(Kind.VAR_REF.name())) {
            String varName = expr.get("name");
            return lookupVariableType(varName, table);
        }
        if (expr.getKind().equals(Kind.BINARY_OP.name())) {
            String operator = expr.get("op");
            if (operator.equals("*") || operator.equals("/") || operator.equals("+") || operator.equals("-")) {
                return new Type("int", false);
            }
        }
        if (expr.getKind().equals("BooleanFalse") || expr.getKind().equals("BooleanTrue")) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals(Kind.STRING_LITERAL.name())) {
            return new Type("String", false);
        }
        if (expr.getKind().equals(Kind.CHAR_LITERAL.name())) {
            return new Type("char", false);
        }
        if (expr.getKind().startsWith("Logical")) {
            return new Type("boolean", false);
        }
        if (expr.getKind().equals("ArrayInit")) {
            return validateArrayInitialization(expr, table);
        }

        return null;
    }

    /**
     * Validates that all elements in an array initialization have consistent types.
     *
     * @param arrayNode The array initialization node
     * @param symbolTable The symbol table
     * @return The array type if valid, null otherwise
     */
    private Type validateArrayInitialization(JmmNode arrayNode, SymbolTable symbolTable) {
        List<JmmNode> elements = arrayNode.getChildren();

        // Get expected element type from the first element
        Type expectedType = getExpressionType(elements.get(0), symbolTable);

        // Verify all elements have matching types
        for (JmmNode element : elements) {
            Type currentType = getExpressionType(element, symbolTable);
            if (!currentType.equals(expectedType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        arrayNode.getLine(),
                        arrayNode.getColumn(),
                        "Array initialization error: Inconsistent element types.",
                        null
                ));
                return null;
            }
        }

        arrayNode.putObject("type", expectedType);
        // Create array type based on the element type
        return new Type(expectedType.getName(), true);
    }

    /**
     * Looks up a variable's type in the current scope.
     * Searches method parameters, local variables, and class fields in order.
     *
     * @param varName The variable name to look up
     * @param symbolTable The symbol table
     * @return The variable's type, or null if not found
     */
    private Type lookupVariableType(String varName, SymbolTable symbolTable) {
        // Check method parameters first
        for (Symbol param : symbolTable.getParameters(currentMethodName)) {
            if (param.getName().equals(varName)) {
                return param.getType();
            }
        }

        // Then check local variables
        for (Symbol localVar : symbolTable.getLocalVariables(currentMethodName)) {
            if (localVar.getName().equals(varName)) {
                return localVar.getType();
            }
        }

        // Finally check class fields
        for (Symbol field : symbolTable.getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }

        // Variable not found in any scope
        return null;
    }

    /**
     * Validates assignment of object instances, handling class inheritance.
     *
     * @param assignNode The assignment node
     * @param symbolTable The symbol table
     * @return null (void equivalent in visitor pattern)
     */
    private Void validateObjectAssignment(JmmNode assignNode, SymbolTable symbolTable) {
        String targetVarName = assignNode.get("value");
        Type targetVarType = lookupVariableType(targetVarName, symbolTable);
        assignNode.putObject("type", targetVarType);

        // Find containing method by traversing up the AST
        String methodName = findContainingMethodName(assignNode);
        if (methodName == null) {
            reportInitializationError(assignNode, targetVarName);
            return null;
        }

        // Get source object type information
        JmmNode objectCreationNode = assignNode.getChildren().getFirst();
        Type sourceObjectType = new Type(objectCreationNode.get("name"), false);

        // Instead of lookupVariableClassName, use the target variable's type directly
        String targetClassName = targetVarType.getName();
        String sourceClassName = sourceObjectType.getName();

        // Check for null type
        if (targetClassName == null) {
            reportNullTypeError(assignNode, targetVarName);
            return null;
        }

        // Check type compatibility
        if (Objects.equals(targetClassName, sourceObjectType.getName())) {
            return null; // Types match exactly
        }

        // Check superclass compatibility
        String superClassName = symbolTable.getSuper();
        if (superClassName != null && superClassName.equals(targetClassName) || areBothImportedTypes(targetClassName , sourceClassName , symbolTable)) {
            return null; // Compatible through inheritance
        }

        // Report type error if incompatible
        reportTypeError(
                assignNode,
                targetVarName,
                targetVarType,
                sourceObjectType
        );

        return null;
    }

    /**
     * Validates assignment between two variables, considering type compatibility.
     *
     * @param assignNode The assignment node
     * @param symbolTable The symbol table
     * @param sourceVarName The source variable name
     * @return null (void equivalent in visitor pattern)
     */
    private Void validateVariableAssignment(JmmNode assignNode, SymbolTable symbolTable, String sourceVarName) {
        String targetVarName = assignNode.get("value");
        String methodName = assignNode.getParent().get("name");
        Type targetVarType = lookupVariableType(targetVarName, symbolTable);
        assignNode.putObject("type", targetVarType);

        // Get class types for both variables
        String targetClassName = lookupVariableClassName(symbolTable, targetVarName, methodName);
        String sourceClassName = lookupVariableClassName(symbolTable, sourceVarName, methodName);

        // Type equality check
        if (Objects.equals(targetClassName, sourceClassName)) {
            return null; // Types match exactly
        }

        // Check superclass compatibility
        String superClassName = symbolTable.getSuper();
        if (superClassName != null && superClassName.equals(sourceClassName)) {
            return null; // Compatible through inheritance
        }

        // Check extended class compatibility or imported types
        if (isSubtypeRelationship(sourceClassName, targetClassName, symbolTable) ||
                areBothImportedTypes(sourceClassName, targetClassName, symbolTable)) {
            return null; // Compatible through inheritance or imports
        }

        // Report type error if incompatible
        reportTypeError(
                assignNode,
                targetVarName,
                targetVarType,
                new Type(sourceClassName, false)
        );

        return null;
    }

    private Void validateThisAssignment(JmmNode assignNode, SymbolTable symbolTable) {
        String targetVarName = assignNode.get("value");
        String methodName = assignNode.getParent().get("name");
        String targetClassName = lookupVariableClassName(symbolTable, targetVarName, methodName);
        String sourceClassName = symbolTable.getClassName();
        String superClassName = symbolTable.getSuper();

        // if target class is equal to the class name
        if(sourceClassName.equals(targetClassName)) {
            return null;
        }

        // if sorceClassName is superclass it is correct
        if(superClassName.equals(sourceClassName)) {
            return null;
        }

        // if source class extends targetClass
        if(isSubtypeRelationship(sourceClassName, targetClassName, symbolTable)) {
            return null;
        }

        addReport(Report.newError(
                Stage.SEMANTIC,
                assignNode.getLine(),
                assignNode.getColumn(),
                "Type mismatch: Variable '" + targetVarName + "' of type '" + targetClassName +
                        "' cannot be assigned a value of type '" + sourceClassName + "'.",
                null
        ));

        return null;
    }

    /**
     * Finds the name of the method containing a given node.
     *
     * @param node The node to find the containing method for
     * @return The method name, or null if not found
     */
    private String findContainingMethodName(JmmNode node) {
        JmmNode current = node.getParent(); // Start with immediate parent

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up the AST
        }

        return current != null ? current.get("name") : null;
    }

    /**
     * Looks up the class name for a variable's type.
     *
     * @param symbolTable The symbol table
     * @param varName The variable name
     * @param methodName The method name for scope
     * @return The class name of the variable's type, or null if not found
     */
    private String lookupVariableClassName(SymbolTable symbolTable, String varName, String methodName) {
        List<Symbol> localVars = symbolTable.getLocalVariables(methodName);

        for (Symbol var : localVars) {
            if (var.getName().equals(varName)) {
                return var.getType().getName();
            }
        }

        return null;
    }

    /**
     * Checks if a class extends another class.
     *
     * @param derivedClass Potential subclass name
     * @param baseClass Potential superclass name
     * @param symbolTable The symbol table
     * @return true if inheritance relationship exists, false otherwise
     */
    private boolean isSubtypeRelationship(String derivedClass, String baseClass, SymbolTable symbolTable) {
        return symbolTable.getSuper().equals(baseClass) &&
                symbolTable.getClassName().equals(derivedClass);
    }

    /**
     * Checks if both types are imported, which might allow assignments through external relationships.
     *
     * @param type1 First type name
     * @param type2 Second type name
     * @param symbolTable The symbol table
     * @return true if both types are imported, false otherwise
     */
    private boolean areBothImportedTypes(String type1, String type2, SymbolTable symbolTable) {
        List<String> imports = symbolTable.getImports();
        return imports.contains("[" + type1 + "]") && imports.contains("[" + type2 + "]");
    }


    /**
     * Checks if the class whose name is passed as an argument is an import
     *
     * @param className the name of the class
     * @param symbolTable the symbol table
     *
     * */
    private boolean isImport(String className , SymbolTable symbolTable) {

        List<String> imports = symbolTable.getImports();
        return imports.contains("[" + className + "]");
    }

    /**
     * Reports a type mismatch error.
     *
     * @param node The node with the error
     * @param varName The variable name
     * @param varType The variable type
     * @param exprType The expression type
     */
    private void reportTypeError(JmmNode node, String varName, Type varType, Type exprType) {
        addReport(Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                "Type mismatch: Variable '" + varName + "' of type '" + varType +
                        "' cannot be assigned a value of type '" + exprType + "'.",
                null
        ));
    }

    /**
     * Reports an error for uninitialized variables.
     *
     * @param node The node with the error
     * @param varName The variable name
     */
    private void reportInitializationError(JmmNode node, String varName) {
        addReport(Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                "Variable was not initialized: " + varName,
                null
        ));
    }

    /**
     * Reports an error for null variable types.
     *
     * @param node The node with the error
     * @param varName The variable name
     */
    private void reportNullTypeError(JmmNode node, String varName) {
        addReport(Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                "Null type detected for variable: " + varName,
                null
        ));
    }
}