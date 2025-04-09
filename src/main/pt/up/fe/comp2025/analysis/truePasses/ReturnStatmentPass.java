package pt.up.fe.comp2025.analysis.truePasses;


import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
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

    @Override
    public void buildVisitor() {
        addVisit(Kind.RETURN_STMT, this::visitReturnStatement);
    }

    public Void visitReturnStatement(JmmNode node , SymbolTable symbolTable) {

        String returnValue = node.getChildren().getFirst().getKind();

        JmmNode scopeNode = this.getParentMethodNode(node);

        String nodeName = scopeNode.get("name");

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        Type functionReturnType = jmmSymbolTable.getFunctionReturnType(nodeName);

        switch (returnValue) {
            case "IntegerLiteral":

                if (functionReturnType.getName().equals("int") && !functionReturnType.isArray()){
                    return null;
                }else{
                    addReport(
                        Report.newError(
                            Stage.SEMANTIC,
                            node.getLine(),
                            node.getColumn(),
                            "Mismatch between return type and variable type",
                            null)
                    );
                }

                break;

            case "BooleanTrue":
            case "BooleanFalse" :

                if (functionReturnType.getName().equals("boolean") && !functionReturnType.isArray()){
                    return null;
                }else{
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Mismatch between return type and variable type",
                                    null)
                    );
                }

                break;

            case "ArrayInit":

                if (functionReturnType.getName().equals("int") && functionReturnType.isArray()){
                    return null;
                }else{
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Mismatch between return type and variable type",
                                    null)
                    );
                }

                break;

            case "VarRef":

                JmmNode currNode = node.getChildren().getFirst();

                String variableName = currNode.get("name");

                if(this.checkDeclaredVariableType(variableName , nodeName , symbolTable)){
                    return null;
                }else{
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    node.getLine(),
                                    node.getColumn(),
                                    "Mismatch between return type and variable type",
                                    null)
                    );
                }

                break;
            default:

            break;
        }

        return null;
    }

    public boolean checkDeclaredVariableType(String variableName ,  String scopeName , SymbolTable symbolTable) {

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) symbolTable;

        Type functionReturnType = jmmSymbolTable.getFunctionReturnType(scopeName);

        Type variableAssignedType = jmmSymbolTable.getVariableAssignedType(variableName , scopeName);

        return functionReturnType.equals(variableAssignedType);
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

}
