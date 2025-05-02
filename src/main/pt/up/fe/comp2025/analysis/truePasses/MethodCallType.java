package pt.up.fe.comp2025.analysis.truePasses;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.optimization.OptUtils;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

public class MethodCallType extends AnalysisVisitor {
    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode node, SymbolTable table) {
        var expr = node.getChild(0);

        if(expr.getObject("type", Type.class).getName().equals(table.getClassName())){
            return null;
        }

        // Check if the methodCall caller has the type of the class
        var parentNode = node.getParent();

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) table;

        TypeUtils typeUtils = new TypeUtils(table);

        switch (parentNode.getKind()) {
            case "AssignStmt": {
                // In case of an assign statement the final type we want on the method call is the type of the variable before the "="
                String varName = parentNode.get("value");
                var methodName = typeUtils.getMethodNameByChild(node);
                Type varType = jmmSymbolTable.getVariableAssignedType(varName,methodName);
                node.putObject("type", varType);

                break;
            }
            case "ArrayAssignStmt": {
                String varName = parentNode.get("value");
                var methodName = typeUtils.getMethodNameByChild(node);
                Type varType = jmmSymbolTable.getVariableAssignedType(varName,methodName);
                var newTypeForType = new Type(varType.getName(), false);
                node.putObject("type", newTypeForType);

                break;
            }
            case "ExprStmt": {
                node.putObject("type", new Type("void", false));
                break;
            }
            case "ReturnStmt": {
                // In case of a return statement the final type we want on the method call is the type of the method
                // that is being returned

                var parent = parentNode.getParent();

                while(!parent.getKind().equals(Kind.METHOD_DECL.toString())){
                    parent = parent.getParent();
                }

                var methodName = typeUtils.getMethodNameByChild(node);
                Type varType = table.getReturnType(methodName);

                node.putObject("type", varType);
                break;
            }
            default:
                this.addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                node.getLine(),
                                node.getColumn(),
                                "Method Call cannot be invoked in the context where parent is " + node.getParent().getKind(),
                                null)
                );
                break;
        }

        return null;
    }
}