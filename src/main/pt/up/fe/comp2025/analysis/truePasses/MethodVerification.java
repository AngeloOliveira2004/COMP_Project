package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.List;

public class MethodVerification extends AnalysisVisitor {

    ExpressionPass expressionPass;

    public MethodVerification(ExpressionPass expressionPass){
        this.expressionPass = expressionPass;
    }

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    public Type parseTypeString(String s) {
        s = s.replace("Type [", "").replace("]", "").trim();

        String[] parts = s.split(",");
        String name = "";
        boolean isArray = false;

        for (String part : parts) {
            String[] keyValue = part.trim().split("=");
            if (keyValue.length == 2) {
                String key = keyValue[0].trim();
                String value = keyValue[1].trim();

                if (key.equals("name")) {
                    name = value;
                } else if (key.equals("isArray")) {
                    isArray = Boolean.parseBoolean(value);
                }
            }
        }
        return new Type(name, isArray);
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

    //Inside this method call we want to do the following:
    //1. Check if the method being called has the type of arguments that match the method declaration (DONE)
    //2. If the method being called accepts Varargs, it can accept both a variable number of args of the same type as an array or directly an array
    //3. In case the method does not exist, verify if the class extends an imported class , if not report error , else assume the method exists in super class (DONE)
    //4. If class is being imported assume the method exists in the imported class and the method exists with the return type and args being what it has on the call (DONE)
    private Void visitMethodCall(JmmNode node, SymbolTable table){
        //Get the method being called
        String methodName = node.get("value");

        //Each method can either be called by this.etc or by a variable
        //This is specified in the first node of the children nodes
        JmmNode identifierNode = node.getChildren().getFirst();

        if(!identifierNode.hasAttribute("type")){
            this.expressionPass.visit(identifierNode, table);
        }

        if(identifierNode.getKind().equals(Kind.VAR_REF.toString())
                && !this.parseTypeString(identifierNode.get("type")).getName().equals(table.getClassName())){
            this.verifyImportAndSuperclass(identifierNode, node, table);
            return null;
        }

        //otherwise the method belongs to this class.
        //We'll have to check each individual argument -> match the type and number of arguments
        //The node type will be the return type o the function

        //Get the parent method name , useful to get information about local parameters when trying to access the function later
        // We need to assure that our parent method is not a return , if it is we must ascend another level in the AST to reach our method
        JmmNode current = node.getParent(); // Start with the immediate parent

        while (current != null && !current.getKind().equals("MethodDecl")) {
            current = current.getParent(); // Move up one level in the AST and reach the method
        }

        if(verifyMethodExistence(methodName, table) == 1){

             //Method exists in current class
             var parametersMethod = table.getParameters(methodName);

             //Get the arguments of the method call
             var parametersCaller = node.getChildren().subList(1, node.getNumChildren());

             if(parametersMethod == null){
                 addReport(Report.newError(
                         Stage.SEMANTIC,
                         node.getLine(),
                         node.getColumn(),
                         "Method " + methodName + " does not exist.",
                         null
                 ));
                 return null;
             }

             var parametersMethodSize = parametersMethod.size();

             // Verify if the arguments before the last one are not varargs
             for(int i = 0; i < parametersMethodSize - 1; i++){
                    if(parametersMethod.get(i).getType().get("vararg").equals("true")){
                        addReport(Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "Method " + methodName + " has no varargs.",
                                null
                        ));
                        return null;
                    }

             }

             // Check if the last argument is vararg
             boolean isLastVararg = parametersMethod.getLast().getType().get("vararg").equals("true");

             if(isLastVararg){

                 // Check the size of the vararg arguments
                 int varargSize = parametersCaller.size() - (parametersMethodSize - 1);

                 // Get all the arguments that were called with
                 List<JmmNode> varargArguments = parametersCaller.subList(parametersMethodSize - 1, parametersCaller.size());

                 // Case where we get an array initializer
                 if(varargArguments.size() == 1){
                     //verify if the argument is an array init or a single integer
                     JmmNode varArgParam = parametersCaller.getLast();

                     if(!varArgParam.hasAttribute("type")){
                         this.expressionPass.setNodeType(varArgParam , table);
                     }

                     Type varArgParamType = parseTypeString(varArgParam.get("type"));

                     if(!(varArgParamType.equals(new Type("int" , false)) || varArgParamType.equals(new Type("int" , true)))){
                         addReport(Report.newError(
                             Stage.SEMANTIC,
                             varArgParam.getLine(),
                             varArgParam.getColumn(),
                             "Var arg argument must be an integer or an array but " + varArgParamType +  " was provided.",
                             null
                         ));
                         return null;
                     }

                 }else{ // Separated arguments
                     Type parameterMethod = parametersMethod.get(parametersMethodSize - 1).getType(); // Get the type of the last paramenter

                     for (JmmNode parameterCaller : varargArguments) { // Iterate through the vararg arguments

                         if (!parameterCaller.hasAttribute("type")) {
                            this.expressionPass.setNodeType(parameterCaller, table);
                         }

                         String parameterCallerType = parseTypeString(parameterCaller.get("type")).getName();

                         if (!parameterMethod.getName().equals(parameterCallerType)) {
                             addReport(Report.newError(
                                     Stage.SEMANTIC,
                                     parameterCaller.getLine(),
                                     parameterCaller.getColumn(),
                                     "Method " + methodName + " expects argument of type " + parameterMethod + ", but " + parameterCallerType + " was provided.",
                                     null
                             ));
                         }
                     }

                     int normalMethodsSize = parametersCaller.size() - varargSize;

                     for(int i = 0 ; i < normalMethodsSize ; i++){

                         parameterMethod = parametersMethod.get(i).getType();

                         JmmNode parameterCaller = parametersCaller.get(i);

                         if (!parameterCaller.hasAttribute("type")) {
                             this.expressionPass.setNodeType(parameterCaller, table);
                         }

                         Type parameterCallerType = parseTypeString(parameterCaller.get("type"));

                         if(!(parameterMethod.equals(parameterCallerType))){
                             addReport(Report.newError(
                                     Stage.SEMANTIC,
                                     parameterCaller.getLine(),
                                     parameterCaller.getColumn(),
                                     "Method " + methodName + " expects argument of type " + parameterMethod + ", but " + parameterCallerType + " was provided.",
                                     null
                             ));
                         }
                     }

                     return null;
                 }


                 if(parametersMethodSize - 1 != parametersCaller.size() - varargSize ){
                     addReport(Report.newError(
                             Stage.SEMANTIC,
                             node.getLine(),
                             node.getColumn(),
                             "Method " + methodName + " has " + parametersMethodSize + " arguments, but " + (parametersCaller.size() - varargSize + 1) + " were provided.",
                             null
                     ));
                     return null;
                 }

                 return null;
             }

             //Check if the number of arguments is the same
             if(parametersMethodSize != parametersCaller.size()){
                 addReport(Report.newError(
                         Stage.SEMANTIC,
                         node.getLine(),
                         node.getColumn(),
                         "Method " + methodName + " has " + parametersMethodSize + " arguments, but " + parametersCaller.size() + " were provided.",
                         null
                 ));
                 return null;
             }

             //Check if the arguments have the same type
             for(int i = 0; i < parametersCaller.size(); i++){ //Step 1, done here

                   JmmNode parameterCaller = parametersCaller.get(i);

                   if(!parameterCaller.hasAttribute("type")){
                       this.expressionPass.setNodeType(parameterCaller , table);
                   }

                   Type parameterMethod = parametersMethod.get(i).getType();

                   Type parameterCallerType = parseTypeString(parameterCaller.get("type"));

                   if(!parameterMethod.equals(parameterCallerType)){
                       addReport(Report.newError(
                               Stage.SEMANTIC,
                               parameterCaller.getLine(),
                               parameterCaller.getColumn(),
                               "Method " + methodName + " expects argument of type " + parameterMethod + ", but " + parameterCallerType + " was provided.",
                               null
                       ));
                   }

                   //TODO I think that we are forgetting of setting the node type

                     node.putObject("type", parameterMethod);
             }
        }else{

            if(table.getSuper().isEmpty()){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Method " + methodName + " does not exist in the current class.",
                        null
                ));
                return null;
            }else{
                if(!identifierNode.hasAttribute("type")){
                    this.expressionPass.setNodeType(identifierNode, table);
                }

                Type type = this.parseTypeString(identifierNode.get("type"));

                node.putObject("type", type);
                //TODO I think that we are forgetting of setting the node type
            }
        }

        return null;
    }

    private int verifyMethodExistence(String methodName, SymbolTable table) {

        List<String> methods = table.getMethods();

        if(methods.contains(methodName)){
            return 1;
        }

        return 0;
    }

    private void verifyImportAndSuperclass(JmmNode node , JmmNode parentNode , SymbolTable table) {
        String superClass = table.getSuper();
        Type identifierType = parseTypeString(node.get("type"));

        //There is another check that needs to be done
        /**
         * Method Calls may be done directly with the object. Therefore, we have to check if the name of the
         * node making that call is an import object or variable
         *
         * We can do this by getting the caller of the parent node and , if it is not a variable or field, checking
         * if it is an import
         * */
        String caller = parentNode.get("caller");
        String scopeName = this.getParentMethodNode(parentNode).get("name");

        JmmSymbolTable symbolTable = (JmmSymbolTable) table;

        Type callerType = symbolTable.getVariableAssignedType(caller , scopeName);

        if(callerType.getName().equals("error")){
            boolean isMethodImported = table.getImports().stream().anyMatch(imp -> imp.endsWith(caller + ']'));

            if(isMethodImported){
                parentNode.putObject("type" , identifierType);
                return;
            }else{
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Method " + parentNode.get("value") + " does not exist in the current class.",
                        null
                ));
                return;
            }

        }

        if(superClass.equals(identifierType.getName())){
            parentNode.putObject("type", identifierType);
            return;
        }


        boolean isImported = table.getImports().stream().anyMatch(imp -> imp.endsWith(identifierType.getName() + ']'));

        if(isImported){
            parentNode.putObject("type", identifierType);
            return;
        }

        if(table.getClassName().equals(identifierType.getName())){
            boolean doesSuperClassExist = !table.getSuper().isEmpty();
            boolean doesMethodExist = table.getMethods().contains(parentNode.get("value"));

            if(!doesMethodExist && !doesSuperClassExist){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Method " + parentNode.get("value") + " does not exist in the current class.",
                        null
                ));
                return;
            }
            parentNode.putObject("type", identifierType);
            return;
        }

        addReport(
                Report.newError(
                        Stage.SEMANTIC,
                        node.getLine(),
                        node.getColumn(),
                        "Method " + identifierType.getName() + " does not exist in the current class or imported classes.",
                        null
                )
        );

    }

    private void varArgMethodVerification(List<JmmNode> node, SymbolTable table) {

        // Check the first element: must be either "ArrayInit" or "IntegerLiteral"
        JmmNode firstNode = node.getFirst();
        if (!firstNode.getKind().equals("ArrayInit") && !firstNode.getKind().equals("IntegerLiteral")) {
            addReport(Report.newError(
                    Stage.SEMANTIC, firstNode.getLine(), firstNode.getColumn(),
                    "The first VarArg argument must be either an ArrayInit or an IntegerLiteral.",
                    null
            ));
        }

        // Check all subsequent elements: must be "IntegerLiteral"
        for (int i = 1; i < node.size(); i++) {
            JmmNode current = node.get(i);
            if (!current.getKind().equals("IntegerLiteral")) {
                addReport(Report.newError(
                        Stage.SEMANTIC, current.getLine(), current.getColumn(),
                        "All VarArg arguments after the first must be of type IntegerLiteral.",
                        null
                ));
            }
        }
    }


}
