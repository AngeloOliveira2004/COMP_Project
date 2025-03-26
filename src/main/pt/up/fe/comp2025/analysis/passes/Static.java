package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

/**
 * Checks if static methods don't use "this" and if "this" assignments are being performed correctly
 */
public class Static extends AnalysisVisitor {
    private String currentMethod;
    private Boolean isStatic;
    /**
     * Adds visits for Method Declarations, this references and assign statements
     */
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.THIS_REF, this::visitThisRef);
        addVisit(Kind.ASSIGN_STMT, this::visitAssignThis);
    }

    /**
     * Checks if variable assignments with this are being used correctly
     *
     * @param assign assign this statement node
     * @param symbolTable symbol table
     * @return null
     */
    private Void visitAssignThis(JmmNode assign, SymbolTable symbolTable) {
        String assigneeName = assign.get("value"); //get assigned var name
        Type assigneeType = getVariableType(assigneeName, symbolTable); //get assigned var type

        JmmNode assignedExprNode = assign.getChildren().getFirst(); // get node of what is assigned to var
        //ignore if it isn't a "this" reference
        if(!assignedExprNode.getKind().equals(Kind.THIS_REF.name())){
            return null;
        }
        // checks if this is dealing with the class or superclass name, if not add report of incorrect "this" use
        if (symbolTable.getClassName().equals(assigneeType) || symbolTable.getSuper().equals(assigneeType)) {
            return null;
        }
        else{
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assign.getLine(),
                    assign.getColumn(),
                    " 'this' can't be used as object because " + assigneeName + " isn't an instance of " + symbolTable.getClassName() +  "or of an extended class. \n",
                    null
            ));
        }

        return null;
    }

    /**
     *
     * Everytime there is a this reference, check if method isn't static, if it is, add report
     *
     * @param thisRef this reference node
     * @param symbolTable symbol table
     * @return null
     */
    private Void visitThisRef(JmmNode thisRef, SymbolTable symbolTable) {
        if (isStatic) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    thisRef.getLine(),
                    thisRef.getColumn(),
                    " 'this' expression cannot be used in a static method\n",
                    null
            ));
        }
        return null;
    }

    /**
     * Gets information for class paramenters (current method and is static)
     * @param methodDecl method declaration node
     * @param symbolTable symbol table
     * @return null
     */
    private Void visitMethodDecl(JmmNode methodDecl, SymbolTable symbolTable) {
        currentMethod = methodDecl.get("name");
        isStatic = methodDecl.getKind().equals("StaticMethodDecl");
        return null;
    }

    /**
     *
     * Checks the type of variable given its name using the symbol table and the current method name obtained in visitMethodDecl
     *
     * @param varName variable name
     * @param table Symbol Table
     * @return variable type
     */
    private Type getVariableType(String varName, SymbolTable table) {
        // Check method parameters
        for (Symbol param : table.getParameters(currentMethod)) {
            if (param.getName().equals(varName)) {
                return param.getType();
            }
        }

        // Check local variables
        for (Symbol varDecl : table.getLocalVariables(currentMethod)) {
            if (varDecl.getName().equals(varName)) {
                return varDecl.getType();
            }
        }

        // Check class fields
        for (Symbol field : table.getFields()) {
            if (field.getName().equals(varName)) {
                return field.getType();
            }
        }

        return null;
    }

}
