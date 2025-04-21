package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static Type newIntType() {
        return new Type("int", false);
    }

    public static Type newBooleanType() {
        return new Type("boolean", false);
    }

    public boolean isLocalOrParam(String variableName, String methodName) {
        for(var symbol : table.getLocalVariables(methodName)) {
            if (symbol.getName().equals(variableName)) {
                return true;
            }
        }

        for(var symbol : table.getParameters(methodName)) {
            if (symbol.getName().equals(variableName)) {
                return true;
            }
        }

        return false;
    }

    public boolean isField(String variableName) {
        for(var symbol : table.getFields()) {
            if (symbol.getName().equals(variableName)) {
                return true;
            }
        }

        return false;
    }

    public static Type convertType(JmmNode typeNode) {

        // TODO: When you support new types, this must be updated
        var name = typeNode.get("value");
        var isArray = typeNode.get("array").equals("true");

        return new Type(name, isArray);
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public Type getExprType(JmmNode expr) {

        return expr.getObject("type", Type.class);
    }


}
