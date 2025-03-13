package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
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

    public static Type convertType(JmmNode typeNode) {

        // TODO: When you support new types, this must be updated
        var name = typeNode.get("name");
        var isArray = false;

        return new Type(name, isArray);
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public Type getExprType(JmmNode expr) {

        // TODO: Update when there are new types
        return new Type("int", false);
    }

    public static Type getTypeVarRef(JmmNode expr, SymbolTable table){
        String methodName = TypeUtils.getMethodName(expr);

        for(var variable : table.getLocalVariables(methodName)){
            if(variable.getName().equals(expr.get("name"))){
                return variable.getType();
            }
        }

        for(var variable : table.getParameters(methodName)){
            if(variable.getName().equals(expr.get("name"))){
                return variable.getType();
            }
        }

        for(var variable : table.getFields()){
            if(variable.getName().equals(expr.get("name"))){
                return variable.getType();
            }
        }

        return null;
    }

    public static Type getTypeVarRef(String methodName, String varName , SymbolTable table){

        for(var variable : table.getLocalVariables(methodName)){
            if(variable.getName().equals(varName)){
                return variable.getType();
            }
        }

        for(var variable : table.getParameters(methodName)){
            if(variable.getName().equals(varName)){
                return variable.getType();
            }
        }

        for(var variable : table.getFields()){
            if(variable.getName().equals(varName)){
                return variable.getType();
            }
        }

        return null;
    }


    public static String getMethodName(JmmNode node){
        while(true){
            if(node.getKind().equals("MethodDecl")){
                return node.get("name");
            }
            node = node.getParent();
        }

    }


}
