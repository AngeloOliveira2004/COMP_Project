package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;

public class MainPass extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMainDeclaration);
    }


    //This pass serves one unique purpose. Check if the main is doing something that cannot be done like calling fields
    public Void visitMainDeclaration(JmmNode mainNode , SymbolTable symbolTable) {

        String methodName = mainNode.get("name");

        if(methodName.equals("main")) {
            //We just have to verify if not fields are accessed

            for(JmmNode child: mainNode.getChildren()) {
                if(child.getKind().equals(Kind.VAR_REF.toString())) {

                    if(isVarField(child , symbolTable)) {
                        addReport(
                                Report.newError(
                                        Stage.SEMANTIC,
                                        mainNode.getLine(),
                                        mainNode.getColumn(),
                                        "Main cannot access field methods.",
                                        null)
                        );
                    }


                }else if (child.getKind().equals(Kind.ASSIGN_STMT.toString())) {
                    String assigned = child.get("value");
                    for (Symbol field: symbolTable.getFields()){
                        String fieldName = field.getName();
                        if(fieldName.equals(assigned)) {
                            addReport(
                                    Report.newError(
                                            Stage.SEMANTIC,
                                            mainNode.getLine(),
                                            mainNode.getColumn(),
                                            "Main cannot access field methods.",
                                            null)
                            );
                        }
                    }

                }else{
                    dfsAux(mainNode , child , symbolTable);
                }

            }
        }

        return null;
    }


    private void dfsAux(JmmNode mainNode , JmmNode childNode, SymbolTable symbolTable) {

        for(JmmNode child2: childNode.getChildren()) {
            if(child2.getKind().equals(Kind.VAR_REF.toString())) {
                if(isVarField(child2 , symbolTable)) {
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    mainNode.getLine(),
                                    mainNode.getColumn(),
                                    "Main cannot access field methods.",
                                    null)
                    );
                }
            }else{
                dfsAux(mainNode , child2 , symbolTable);
            }
        }
    }


    boolean isVarField(JmmNode node , SymbolTable symbolTable) {

        var fields = symbolTable.getFields();

        ArrayList<String> fieldNames = new ArrayList<>();

        for(var field: fields) {
            fieldNames.add(field.getName());
        }

        return  fieldNames.contains(node.get("name"));
    }

}
