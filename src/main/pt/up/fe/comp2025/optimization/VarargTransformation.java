package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ast.PostorderJmmVisitor;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;


public class VarargTransformation extends PreorderJmmVisitor<SymbolTable,Void> {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::transformVarArgsIntoArray);
        setDefaultValue(() -> null);
    }

    private Void transformVarArgsIntoArray(JmmNode methodCall, SymbolTable table) {

        // Check if the method is varargs
        var methodName = methodCall.get("value");

        var parametersMethod = table.getParameters(methodName);

        if(parametersMethod == null){
            return null;
        }

        // Get the last paramater of the method
        if(parametersMethod.isEmpty()){
            return null;
        }

        var lastParameter = parametersMethod.getLast();

        // If the last parameter is not vararg, don't need to do anything
        if(!lastParameter.getType().get("vararg").equals("true")) {
            return null;
        }

        // View the size of the parameters
        var numParameters = parametersMethod.size();

        //Get the arguments of the method call
        var parametersCaller = methodCall.getChildren().subList(numParameters, methodCall.getNumChildren());

        // If the argument is already an array initializer , don't need to do anything else
        if(parametersCaller.size() == 1 && parametersCaller.getFirst().getKind().equals(Kind.ARRAY_INIT.toString())) {
            System.out.println(parametersCaller.getFirst().getHierarchy());
            return null;
        }

        List<String> hierarchy = new ArrayList<>();

        // Create the hierarchy of the new node to be an array Initializer
        hierarchy.add("ArrayInit");
        hierarchy.add("Expr");

        // Create a new array initializer node
        var newNode = new JmmNodeImpl(hierarchy);

        // Then we must remove all the nodes insides the parameters caller and add them as children of the array Init

        for(var parameter : parametersCaller) {
            //Remove from the old one
            methodCall.removeChild(parameter);

            // Add the parameter to the new node
            newNode.add(parameter);
        }

        newNode.putObject("type", new Type("int", true));

        // Add the new node to the method call
        methodCall.add(newNode);

        return null;
    }

}
