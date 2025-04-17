package pt.up.fe.comp2025.analysis.truePasses;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

//This pass will check for duplicate variable names and if the class is static and has methods that should not exist
//Main should have a return type
public class MethodDeclarationPass extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL , this::visitMethodDeclaration);
    }

    public Void visitMethodDeclaration(JmmNode node , SymbolTable symbolTable) {

        // Check if the method is static
        if (node.get("isStatic").equals("true")) {
            // Check if the method is main

            if (!node.get("name").equals("main")) {
                // Check if the method has a return type
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "Only the main method can be static",
                                null)
                );

                return null;

            }

            // Check if the method has a return type
            if (!symbolTable.getReturnType("main").getName().equals("void")) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "The main method must have a return type of void",
                                null)
                );

                return null;
            }

            // Check if the main parameter is a String array
            JmmNode parameter = node.getChildren().get(1).getChild(0);

            if(!parameter.get("value").equals("String") || !parameter.get("array").equals("true")) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "The main method must have a parameter of type String[]",
                                null)
                );

                return null;
            }

            // Check if the main method tries to access a field


        }else{

            var methodType = symbolTable.getReturnType(node.get("name"));

            // Check if the method is of type int/int[]/boolean/Class object/Import/Extends
            boolean isInt = methodType.getName().equals("int");
            boolean isBoolean = methodType.getName().equals("boolean");
            boolean isClass = methodType.getName().equals(symbolTable.getClassName());
            boolean isImport = symbolTable.getImports().stream().anyMatch(imp -> imp.endsWith(methodType.getName() + ']'));
            boolean isExtends = methodType.getName().equals(symbolTable.getSuper());

            if (!isInt && !isBoolean && !isClass && !isImport && !isExtends) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "The method " + node.get("name") + " can't return type " + methodType.getName(),
                                null)
                );

                return null;
            }

            // Check if the method is void
            if (methodType.getName().equals("void")) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "The method " + node.get("name") + " cannot be of type void",
                                null)
                );

                return null;
            }







        }

        return null;
    }


}
