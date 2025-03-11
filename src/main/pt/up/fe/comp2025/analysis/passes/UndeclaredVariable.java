package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.List;
import java.util.Optional;

/**
 * Checks if the type of the expression in a return statement is compatible with the method return type.
 *
 * @author JBispo
 */
public class UndeclaredVariable extends AnalysisVisitor {

    private String currentMethod;
    private Type currentType;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_REF_EXPR, this::visitVarRefExpr);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        currentType = table.getReturnType(currentMethod);
        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        // Check if exists a parameter or variable declaration with the same name as the variable reference
        var varRefName = varRefExpr.get("name");

        Optional<Type> varType;

        // Var is a parameter, return
        if (table.getParameters(currentMethod).stream()
                .anyMatch(param -> param.getName().equals(varRefName))) {
            //if match check type
            Type paramType = null;
            for (Symbol param : table.getParameters(currentMethod)) {
                if (param.getName().equals(varRefName)) {
                    paramType = param.getType();
                }
                if(param.getType().equals(currentType)) {
                    return null;
                }
                else{
                    //create error report
                    var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,paramType,varRefName);
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            varRefExpr.getLine(),
                            varRefExpr.getColumn(),
                            message,
                            null)
                    );

                }
            }
        }

        // Var is a declared variable, return
        if (table.getLocalVariables(currentMethod).stream()
                .anyMatch(varDecl -> varDecl.getName().equals(varRefName))) {
            // if match check type
            Type varDeclType = null;
            for (Symbol varDecl : table.getLocalVariables(currentMethod)) {
                if (varDecl.getName().equals(varRefName)) {
                    varDeclType = varDecl.getType();
                }
                if(varDecl.getType().equals(currentType)) {
                    return null;
                }
                else{
                    //create error report
                    var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,varDeclType,varRefName);
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            varRefExpr.getLine(),
                            varRefExpr.getColumn(),
                            message,
                            null)
                    );
                }
            }
        }

        // Var is in class field, return
        if (table.getFields().stream().anyMatch(field -> field.getName().equals(varRefName))) {
            Type fieldType = null;
            for (Symbol field : table.getFields()) {
                if (field.getName().equals(varRefName)) {
                    fieldType = field.getType();
                }
                if(field.getType().equals(currentType)) {
                    return null;
                }
                else{
                    //create error report
                    var message = String.format("Type mismatch: expected '%s' but found '%s' for variable '%s'.", currentType,fieldType,varRefName);
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            varRefExpr.getLine(),
                            varRefExpr.getColumn(),
                            message,
                            null)
                    );
                }
            }
        }

        // Var is imported, return
        if (table.getImports().stream()
                .map(importName -> importName.substring(importName.lastIndexOf('.') + 1))
                .anyMatch(importedClass -> importedClass.equals(varRefName))) {
            return null;
        }


        // Create error report
        var message = String.format("Variable '%s' does not exist.", varRefName);
        addReport(Report.newError(
                Stage.SEMANTIC,
                varRefExpr.getLine(),
                varRefExpr.getColumn(),
                message,
                null)
        );

        return null;
    }


}
