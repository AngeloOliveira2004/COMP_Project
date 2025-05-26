package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class IfAndWhileAndExpressionPass extends AnalysisVisitor {

    ExpressionPass expressionPass;

    public IfAndWhileAndExpressionPass(ExpressionPass expressionPass){
        this.expressionPass = expressionPass;
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.IF_STMT , this::visitIfStatement);
        addVisit(Kind.WHILE_STMT , this::visitWhileStatement);
        addVisit(Kind.EXPR_STMT , this::visitExpressionStatement);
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

    private Void visitIfStatement(JmmNode node , SymbolTable symbolTable) {

        JmmNode conditionNode = node.getChildren().getFirst();

        if(!conditionNode.hasAttribute("type")){
            this.expressionPass.setNodeType(conditionNode , symbolTable);
        }

        Type conditioType = this.parseTypeString(conditionNode.get("type"));

        if(!conditioType.equals(new Type("boolean" , false))){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Id condition must be a Boolean. Got " + conditioType + " instead.",
                    null)
            );
        }

        node.putObject("type" , conditioType);

        return null;
    }

    private Void visitWhileStatement(JmmNode node , SymbolTable symbolTable) {

        JmmNode conditionNode = node.getChildren().getFirst();

        if(!conditionNode.hasAttribute("type")){
            this.expressionPass.setNodeType(conditionNode , symbolTable);
        }

        Type conditionType = this.parseTypeString(conditionNode.get("type"));

        if(conditionNode.getKind().equals(Kind.LENGTH_ACCESS.toString())){
            JmmNode logicalComparatorNode = null;
            for(JmmNode child : conditionNode.getChildren()){
                if(child.getKind().equals(Kind.LOGICAL_COMPARATOR.toString())){
                    logicalComparatorNode = child;
                }
            }

            if(logicalComparatorNode != null){
                if(!logicalComparatorNode.hasAttribute("type")){
                    this.expressionPass.setNodeType(logicalComparatorNode , symbolTable);
                }
                conditionType = this.parseTypeString(logicalComparatorNode.get("type"));
            }
        }

        if(!conditionType.equals(new Type("boolean" , false))){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            "If condition must be a Boolean. Got " + conditionType + " instead.",
                            null)
            );
        }

        node.putObject("type" , conditionType);


        return null;
    }


    public Void visitExpressionStatement(JmmNode node , SymbolTable symbolTable) {

        JmmNode expressionNode = node.getChild(0);


        if(!expressionNode.getKind().equals("MethodCall") && !expressionNode.getKind().startsWith("Logical") && !expressionNode.getKind().equals("Increment")) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            "Not a statement.",
                            null)
            );

        }

        new ExpressionPass().setNodeType(expressionNode , symbolTable);

        return null;
    }
}
