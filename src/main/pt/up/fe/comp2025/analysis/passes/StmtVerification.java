package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.JavammParser;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import static pt.up.fe.comp2025.ast.TypeUtils.getTypeVarRef;

public class StmtVerification extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
                addVisit(Kind.IF_ELSE, this::visitIfElse);
                addVisit(Kind.WHILE, this::visitWhile);
                addVisit(Kind.VARIABLE_ASSIGN, this::visitVariableAssign);
                addVisit(Kind.ARRAY_ASSIGN, this::visitArrayAssign);
    }

    private Void visitIfElse(JmmNode node,SymbolTable table){
        var boolChild = node.getChild(0);
        visit(boolChild,table);

        var typeChild = getTypeVarRef(boolChild,table);

        if (typeChild == null || !typeChild.getName().equals("boolean")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "If condition must be of type boolean, but found '" +
                            (typeChild == null ? "unknown type" : typeChild.getName()) + "' instead.",
                    null
            ));
            return null;
        }

        return null;
    }

    private Void visitWhile(JmmNode node,SymbolTable table){
        var boolChild = node.getChild(0);

        var typeChild = getTypeVarRef(boolChild,table);

        System.out.println(typeChild.getName());

        if (!typeChild.getName().equals("boolean")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "While condition must be of type boolean, but found '" +
                            (typeChild.getName().equals("unknown") ? "unknown type" : typeChild.getName()) + "' instead.",
                    null
            ));
            return null;
        }

        return null;
    }

    private Void visitVariableAssign(JmmNode node, SymbolTable table) {
        var varName = node.get("value");
        var methodName = TypeUtils.getMethodName(node);


        Type varType = getTypeVarRef(methodName, varName, table);

        if (varType == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Variable '" + varName + "' is not declared before assignment.",
                    null
            ));
            return null;
        }


        var exprNode = node.getChild(0);

        var typeExpr = exprNode.get("type");
        var isArray = exprNode.get("isArray").equals("true");

        // Check for type compatibility
        if (!varType.equals(new Type(typeExpr,isArray))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Type mismatch: Cannot assign value of type '" + typeExpr +
                            "' to variable '" + varName + "' of type '" + varType.getName() + "'.",
                    null
            ));
            return null;
        }

        return null;
    }

    private Void visitArrayAssign(JmmNode node, SymbolTable table){
        var varName = node.get("value");
        var methodName = TypeUtils.getMethodName(node);


        Type varType = getTypeVarRef(methodName, varName, table);

        if (varType == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Variable '" + varName + "' is not declared before assignment.",
                    null
            ));
            return null;
        }

        var indexChild = node.getChild(0);
        var assignChild = node.getChild(1);

        var exprTypeIndex = indexChild.get("type");
        var exprTypeAssign = assignChild.get("type");

        var isArrayIndex = indexChild.get("isArray").equals("true");
        var isArrayAssign = assignChild.get("isArray").equals("true");

        // Check for type compatibility for indexation
        if (!exprTypeIndex.equals("int") || !isArrayIndex) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Type mismatch: Cannot index array with type '" + exprTypeIndex + "'.",
                    null
            ));
            return null;
        }



        // Check for type compatibility
        if (!varType.equals(exprTypeAssign) || isArrayAssign) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    node.getLine(),
                    node.getColumn(),
                    "Type mismatch: Cannot assign value of type '" + exprTypeAssign +
                            "' to variable '" + varName + "' of type '" + varType.getName() + "'.",
                    null
            ));
            return null;
        }

        return null;
    }
}

