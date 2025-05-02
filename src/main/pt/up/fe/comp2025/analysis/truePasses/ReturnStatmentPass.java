package pt.up.fe.comp2025.analysis.truePasses;


import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisPass;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.function.BiFunction;

/**
* The only thing that we have to check in the return statement is if the type of the expression being returned
* is the same as it was declared in the function
* */
public class ReturnStatmentPass extends AnalysisVisitor {

    ExpressionPass expressionPass;

    public ReturnStatmentPass(ExpressionPass expressionPass){
        this.expressionPass = expressionPass;
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.RETURN_STMT, this::visitReturnStatement);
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

    public Void visitReturnStatement(JmmNode node , SymbolTable symbolTable) {

        JmmNode returnNode = node.getChildren().getFirst();
        JmmNode scopeNode = this.getParentMethodNode(node);

        String nodeName = scopeNode.get("name");

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        if(!returnNode.hasAttribute("type")){
            this.expressionPass.setNodeType(returnNode , symbolTable);
        }

        Type returnType = parseTypeString(returnNode.get("type"));
        Type actualReturnType = jmmSymbolTable.getFunctionReturnType(nodeName);

        if(!returnType.equals(actualReturnType)){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Incorrect return type. Expected " + actualReturnType + " but got " + returnType + ".",
                    null)
            );
        }

        node.putObject("type", returnType);

        return null;
    }
}
