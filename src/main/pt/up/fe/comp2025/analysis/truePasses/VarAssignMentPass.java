package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

public class VarAssignMentPass extends AnalysisVisitor {

    ExpressionPass expressionPass;

    public VarAssignMentPass(ExpressionPass expressionPass){
        this.expressionPass = expressionPass;
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT , this::visitAssignStatement);
        addVisit(Kind.ARRAY_ASSIGN_STMT , this::visitArrayAssignStamente);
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

    public Void visitAssignStatement(JmmNode node , SymbolTable symbolTable){

        if(node.getChildren().size() != 1){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            "Variable assignment should have only 1 child",
                            null)
            );
        }

        JmmNode child = node.getChildren().getFirst();

        if(!child.hasAttribute("type")){
            this.expressionPass.setNodeType(child, symbolTable);
        }

        JmmSymbolTable table = (JmmSymbolTable) symbolTable;

        String varName = node.get("value");
        JmmNode scopeNode = this.getParentMethodNode(node);

        Type variableAssignedType = table.getVariableAssignedType(varName , scopeNode.get("name"));

        if(variableAssignedType.getName().equals("error")){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Variable not in scope",
                    null)
            );
        }

        Type childType = this.parseTypeString(child.get("type"));

        // Add an extra check for assignment of both imported classes
        boolean isImportedA = symbolTable.getImports().stream().anyMatch(imp -> imp.endsWith(variableAssignedType.getName() + ']'));
        boolean isImportedB = symbolTable.getImports().stream().anyMatch(imp -> imp.endsWith(childType.getName() + ']'));

        // Check if the the assigned is super class and the assignee is the is the child class

        boolean isSuperA = symbolTable.getSuper().equals(variableAssignedType.getName());
        boolean isChildB = symbolTable.getClassName().equals(childType.getName());


        if((variableAssignedType.equals(childType)) || (isImportedA && isImportedB) || (isSuperA && isChildB)){
            node.putObject("type", childType);
        }else{
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Cannot assign type " + variableAssignedType + " to " + childType,
                    null)
            );
        }

        return null;
    }

    public Void visitArrayAssignStamente(JmmNode node , SymbolTable symbolTable){
        JmmNode offsetNode = node.getChildren().getFirst();
        JmmNode assignmentNode = node.getChildren().getLast();

        if(!offsetNode.hasAttribute("type")){
            this.expressionPass.setNodeType(offsetNode, symbolTable);
        }

        if(!assignmentNode.hasAttribute("type")){
            this.expressionPass.setNodeType(assignmentNode, symbolTable);
        }

        JmmSymbolTable table = (JmmSymbolTable) symbolTable;

        String varName = node.get("value");
        JmmNode scopeNode = this.getParentMethodNode(node);

        Type variableAssignedType = table.getVariableAssignedType(varName , scopeNode.get("name"));

        Type childType = this.parseTypeString(assignmentNode.get("type"));
        Type offsetType = this.parseTypeString(offsetNode.get("type"));

        if(!offsetType.equals(new Type("int" , false))){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Array access must be done with integer." + offsetType + " found"  ,
                    null)
            );
            return null;
        }

        if(variableAssignedType.getName().equals(childType.getName()) && !childType.isArray()){
            node.putObject("type" , childType);
        }else{
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Cannot assign type " + childType + " to " + variableAssignedType  ,
                    null)
            );
            return null;
        }


        return null;
    }

}
