package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import static pt.up.fe.comp2025.ast.TypeUtils.getTypeVarRef;

/*
* In this class we must visit all EXPRESSION.
* */

public class ExprVerification extends AnalysisVisitor{

    @Override
    protected void buildVisitor() {
        addVisit(Kind.INTEGER_LITERAL, this::visitIntegerLiteral);
        addVisit(Kind.BOOLEAN_LITERAL, this::visitBooleanLiteral);
        addVisit(Kind.VAR_REF, this::visitVarRef);
        addVisit(Kind.THIS_REF, this::visitThisRef);
        addVisit(Kind.PARENTHESIZED_EXPR, this::visitParenExpr);
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.NEW_ARRAY, this::visitNewArray);
        addVisit(Kind.NEW_OBJECT, this::visitNewObject);
        addVisit(Kind.NOT_EXPR, this::visitNotExpr);
        addVisit(Kind.VISIT_BINARY_OP, this::visitBinaryOp);
        addVisit(Kind.LOGICAL_COMPARATOR, this::visitLogicalComparator);
        addVisit(Kind.LENGTH_ACCESS, this::visitLengthAccess);
        addVisit(Kind.FUNCTIONAL_CALL, this::visitFunctionalCall);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
        addVisit(Kind.ARRAY_INIT, this::visitArrayInit);
        addVisit(Kind.INCREMENT, this::visitIncrement);
    }

    private Void visitIntegerLiteral(JmmNode node, SymbolTable table) {
        node.put("type", "int");
        node.put("isArray", "false");
        node.put("isVararg", "false");
        return null;
    }

    private Void visitBooleanLiteral(JmmNode node, SymbolTable table) {
        node.put("type", "boolean");
        node.put("isArray", "false");
        node.put("isVararg", "false");
        return null;
    }

    private Void visitVarRef(JmmNode node, SymbolTable table) {
        String varName = node.get("name");
        Type varType = getTypeVarRef(node,table);

        if (varType == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Variable '" + varName + "' does not exist.",
                    null
            ));

            return null;
        }


        node.put("type", varType.getName());
        node.put("isArray", "false");
        node.put("isVararg", "false");
        return null;
    }

    private Void visitThisRef(JmmNode node, SymbolTable table){
        node.put("type", table.getClassName());
        node.put("isArray", "false");
        node.put("isVararg", "false");
        return null;
    }

    private Void visitParenExpr(JmmNode node, SymbolTable table){
        //We must check if the expression inside the parenthesis is not empty
        if (node.getChildren().isEmpty()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Parenthesized expression is empty.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }
        var child = node.getChild(0);

        var typeExpr = getExprType(child,table);

        node.put("type", typeExpr.getName());
        node.put("isArray", typeExpr.isArray() ? "true" : "false");
        node.put("isVararg", "false");
        return null;
    }

    private Type getExprType(JmmNode node, SymbolTable table){
        visit(node, table);

        if (!node.hasAttribute("type")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Could not determine expression type for: " + node.getKind(),
                    null
            ));
            return new Type("unknown", false);
        }

            return new Type(node.get("type"), node.get("isArray").equals("true"));
   }

   private Void visitArrayAccess(JmmNode node, SymbolTable table){

       if (node.getChildren().size() < 2) {
           addReport(Report.newError(
                   Stage.SEMANTIC,
                   node.getLine(),
                   node.getColumn(),
                   "Invalid array access: Expected an array reference and an index.",
                   null
           ));
           node.put("type", "unknown");
           node.put("isArray", "false");
           node.put("isVararg", "false");
           return null;
       }

       var arrayNode = node.getChild(0);
       var indexNode = node.getChild(1);

       // Ensure the first child is a valid array reference
       Type arrayType = getExprType(arrayNode, table);
       Type indexType = getExprType(indexNode, table);

       if (arrayType == null || !arrayType.isArray()) {
           addReport(Report.newError(
                   Stage.SEMANTIC,
                   node.getLine(),
                   node.getColumn(),
                   "Array access not being done over an array variable.",
                   null
           ));
           node.put("type", "unknown");
           node.put("isArray", "false");
           node.put("isVararg", "false");
           return null;
       }

       if (!indexType.getName().equals("int")) {
           addReport(Report.newError(
                   Stage.SEMANTIC,
                   node.getLine(),
                   node.getColumn(),
                   "Invalid array index: Index must be an integer, found '" + indexType.getName() + "'.",
                   null
           ));
           node.put("type", "unknown");
           node.put("isArray", "false");
           node.put("isVararg", "false");
           return null;
       }

       node.put("type", arrayType.getName()); // Keep the base type
       node.put("isArray", "true");
       node.put("isVararg", "false");

       return null;
   }

   private Void visitNewArray(JmmNode node, SymbolTable table){
         var indexNode = node.getChild(0);

       // First we need to ensure the index expression evaluates to an integer
       Type indexType = getExprType(indexNode, table);

       if (!indexType.getName().equals("int")) {
           addReport(Report.newError(
                   Stage.SEMANTIC,
                   node.getLine(),
                   node.getColumn(),
                   "Invalid array declaration: Expected an integer size expression, instead got " + indexType.getName() + "'.",
                   null
           ));
           node.put("type", "unknown");
           node.put("isArray", "false");
           node.put("isVararg", "false");
           return null;
       }

       // Perhaps we can change this to more types, if we change the 'int' on grammar to type , need to consult
       node.put("type", "int"); // Keep the base type
       node.put("isArray", "true");
       node.put("isVararg", "false");

       return null;
   }

    private Void visitNewObject(JmmNode node, SymbolTable table) {
        // Verify if the object has a name , so it can't be something like 'new ();'
        // This is already done in the grammar since an ID can't be empty

        String className = node.get("name"); // Extract class name

        // Verify if the class is defined in the program or imported
        // In any of these cases, it can be called and is a valid object
        // Verify if this part is needed or we can remove it
        boolean classExists = table.getClassName().equals(className) || table.getImports().contains(className);

        if (!classExists) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Cannot instantiate undefined class: '" + className + "'.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }

        // ✅ Store the object type (class name)
        node.put("type", className); // Class instances are of their own type
        node.put("isArray", "false"); // Objects are never arrays
        node.put("isVararg", "false");

        return null;
    }

    private Void visitNotExpr(JmmNode node, SymbolTable table){

        var child = node.getChild(0);

        Type childType = getExprType(node,table);

        //Possibly in this we can verify if the expression is something that evaluates to a boolean

        if (!childType.getName().equals("boolean") || childType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid '!' operation: Expected a boolean expression, but found '" + childType.getName() + "'.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }

        node.put("type", "boolean");
        node.put("isArray", "false"); // '!' does not produce an array
        node.put("isVararg", "false");

        return null;
    }

    private Void visitBinaryOp(JmmNode node, SymbolTable table) {
        // Ensure there are exactly two children (left operand and right operand)
        if (node.getChildren().size() != 2) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid binary operation: Expected two operands.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }

        var leftNode = node.getChild(0);
        var rightNode = node.getChild(1);
        String operator = node.get("op");

        // Get the types of both operands
        Type leftType = getExprType(leftNode, table);
        Type rightType = getExprType(rightNode, table);

        // Only 'int' types are allowed for arithmetic operations
        // Array can't be used in arithmetic operations
        if (!leftType.getName().equals("int") || !rightType.getName().equals("int") ||
                leftType.isArray() || rightType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid binary operation '" + operator + "': Operands must be integers.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }


        node.put("type", "int");
        node.put("isArray", "false");
        node.put("isVararg", "false");

        return null;
    }

    private Void visitLogicalComparator(JmmNode node,SymbolTable table){

        // Probably is best to ensure the node has exactly two children (left operand and right operand)
        if (node.getChildren().size() != 2) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid logical comparison: Expected two operands.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");

            return null;
        }

        var leftNode = node.getChild(0);
        var rightNode = node.getChild(1);
        String operator = node.get("op");

        Type leftType = getExprType(leftNode, table);
        Type rightType = getExprType(rightNode, table);

        if (leftType.getName().equals("unknown") || rightType.getName().equals("unknown")) {
            var message = String.format("'%s' does not allow null elements.", node);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");

            return null;
        }

        boolean isValid = switch (operator) {
            case "-=", "*=", "/=", "<", ">", "<=", ">=", "==", "!=" -> leftType.getName().equals("int") && rightType.getName().equals("int");
            case "&&", "||" -> leftType.getName().equals("boolean") && rightType.getName().equals("boolean");
            default -> false;
        };

        if (!isValid) {
            var message = String.format("Type mismatch: Operator '%s' cannot be applied to types '%s' and '%s'.",
                    operator, leftType, rightType);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    message,
                    null)
            );
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");

            return null;
        }

        node.put("type", leftType.getName());
        node.put("isArray", "false");
        node.put("isVararg", "false");
        return null;

    }

    private Void visitLengthAccess(JmmNode node, SymbolTable table) {
        var child = node.getChild(0);

        Type childType = getExprType(child, table);

        if (!childType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid length access: Expected an array, but found '" + childType.getName() + "'.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }

        node.put("type", "int");
        node.put("isArray", "false");
        node.put("isVararg", "false");

        return null;
    }

    // TODO
    private Void visitFunctionalCall(JmmNode node, SymbolTable table){
        return null;
    }

    // TODO
    private Void visitMethodCall(JmmNode node, SymbolTable table){
        return null;
    }

    // TODO
    private Void visitArrayInit(JmmNode node, SymbolTable table){
        // We must check if the array is not empty
        if (node.getChildren().isEmpty()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Array initialization is empty.",
                    null
            ));
            node.put("type", "unknown");
            node.put("isArray", "false");
            node.put("isVararg", "false");
            return null;
        }

        // We must check if all the elements in the array are of the same type
        var firstChild = node.getChild(0);
        Type firstType = getExprType(firstChild, table);

        for (int i = 1; i < node.getChildren().size(); i++) {
            var childI = node.getChild(i);
            var childIType = getExprType(childI, table);

            if (childIType.getName().equals("unknown") || !childIType.getName().equals(firstType.getName()) || childIType.isArray()) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        childI.getLine(),
                        childI.getColumn(),
                        "Invalid array initialization: All elements must be of the same type. Expected '" + firstType.getName() + "' but found '" + childIType.getName() + "'.",
                        null
                ));
                node.put("type", "unknown");
                node.put("array", "false");
                node.put("isVararg", "false");
                return null;
            }
        }

        node.put("type", firstType.getName());
        node.put("isArray", "true");
        node.put("isVararg", "false");

        return null;
    }

    // TODO
    private Void visitIncrement(JmmNode node, SymbolTable table){
        var varName = node.get("name");
        var operator = node.get("op");

        var varType = getTypeVarRef(node, table);

        assert varType != null;
        if (varType.getName().equals("unknown")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid increment operation: Variable '" + varName + "' is not declared.",
                    null
            ));
            node.put("type", "unknown");
            node.put("array", "false");
            return null;
        }

        if (!varType.getName().equals("int") || varType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Invalid increment operation '" + operator + "': Variable '" + varName + "' must be an integer.",
                    null
            ));
            node.put("type", "unknown");
            node.put("array", "false");
            node.put("isVararg", "false");
            return null;
        }

        node.put("type", "int");
        node.put("array", "false");
        node.put("isVararg", "false");

        return null;
    }
}
