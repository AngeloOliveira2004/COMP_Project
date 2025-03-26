package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import java.util.Objects;

/**
 * Checks if expressions used in conditional expressions (if, while) are booleans
 */
public class ConditionalExpr extends AnalysisVisitor {
    private String currentMethod;
    /**
     * Adds visits for Method Declarations, if and while statements
     */
    @Override
    protected void buildVisitor() {
        addVisit(Kind.IF_STMT, this::VisitConditional);
        addVisit(Kind.WHILE_STMT, this::VisitConditional);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    /**
     * Registers method name in the currentMethod class variable (for variable type checking later)
     *
     * @param method Method Declaration Node
     * @param symbolTable Symbol Table
     * @return null
     */
    private Void visitMethodDecl(JmmNode method, SymbolTable symbolTable) {
        currentMethod = method.get("name");
        return null;
    }

    /**
     *
     * Fetches expression from condition node and checks if it is TRUE, FALSE or a logical binary operation
     *
     * @param condition condition Node
     * @param symbolTable SymbolTable
     * @return null
     */
    private Void VisitConditional(JmmNode condition, SymbolTable symbolTable) {
        JmmNode conditionExpr = condition.getChildren().getFirst();
        String kind = conditionExpr.getKind();

        // condition is binary op
        if(conditionExpr.getKind().startsWith("BinaryOp") || conditionExpr.getKind().equals("IntegerLiteral")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    conditionExpr.getLine(),
                    conditionExpr.getColumn(),
                    "Conditional Statement can't be binary operation.",
                    null
            ));
            return null;
        }

        // condition is logical operation or boolean literal
        if(conditionExpr.getKind().startsWith("Logical") || conditionExpr.getKind().equals("BooleanFalse") || conditionExpr.getKind().equals("BooleanTrue")) {
            return null;
        }

        // if condition is a variable name, checks variable type
        if(conditionExpr.getKind().equals("VarRef")){
            String varName = conditionExpr.get("name");
            Type varType = getVariableType(varName, symbolTable);
            if(Objects.equals(varType, new Type("boolean", false))) {
                return null;
            }
            else{
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        conditionExpr.getLine(),
                        conditionExpr.getColumn(),
                        "Variable " + varName + " of type " + varType + " is not boolean and can't be used as conditional expression.",
                        null
                ));
            }
        }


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
