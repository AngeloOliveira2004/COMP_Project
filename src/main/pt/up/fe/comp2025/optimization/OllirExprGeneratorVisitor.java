package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.List;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
    public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = ollirTypes;
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF, this::visitVarRef);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_FALSE, this::visitBoolean);
        addVisit(BOOLEAN_TRUE, this::visitBoolean);
        addVisit(THIS_REF , this::visitThisRef);
        addVisit(ARRAY_ACCESS , this::visitArrayAccess);
        addVisit(NEW_ARRAY , this::visitNewArray);
        addVisit(NOT_EXPR , this::visitNotExpression);
        addVisit(LENGTH_ACCESS , this::visitLengthAccess); // Perguntar ao professor porque não está a dar
        addVisit(ARRAY_INIT , this::visitArrayInit);
        addVisit(PARENTHESIZED_EXPR, this::visitParenthesizedExpression);
        addVisit(NEW_OBJECT , this::visitNewObject);
        addVisit(METHOD_CALL, this::visitMethodCall); // Não está correto, quando faço assign deveria criar um temp

        // Already done by default
        addVisit(LOGICAL_COMPARATOR , this::visitBinExpr);
        addVisit(LOGICAL_AND , this::visitLogicalAndOr);
        addVisit(LOGICAL_OR , this::visitLogicalAndOr);
        addVisit(BINARY_OP, this::visitBinExpr);
        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        var methodExpr = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();
        StringBuilder callArgs = new StringBuilder();
        computation.append(methodExpr.getComputation());

        // Get the call args and their respective computation and code
        for (int i = 1; i < node.getNumChildren(); i++) {
            var arg = node.getChild(i);
            OllirExprResult argResult = visit(arg);
            computation.append(argResult.getComputation());
            callArgs.append(", ").append(argResult.getCode());
        }

        System.out.println(node.toString());
        var methodName = node.get("value");
        var methodType = ollirTypes.toOllirType(types.getExprType(node));

        // If type is "super" or "imported", means it is not being stored, so is void, aka, ".V"
        boolean isMethodTypeSuper = methodType.equals(".super");
        boolean isMethodTypeImport = methodType.equals(".imported");

        if(isMethodTypeImport || isMethodTypeSuper){
            methodType = ".V";
        }

        String code = "";

        if(!node.getParent().getKind().equals("ExprStmt")){
            String nextTemp = ollirTypes.nextTemp();
            code = nextTemp + methodType;
            computation.append(code)
                    .append(SPACE)
                    .append(ASSIGN)
                    .append(methodType)
                    .append(SPACE);
        }

        boolean isObjectStatic;

        // Add logic here to see if the object calling it is static context or not
        // To verify this we must first see if the callers is an direct import , in case import A; , the object calling is A.foo() for example

        isObjectStatic = table.getImports().stream().anyMatch(imp -> imp.endsWith(node.getChild(0).get("name") + ']'));

        // This extra code is used in case we have an object with className , and I call the unique method of that class that has static in the name which is the main
        /*
        if(table.getClassName().equals(node.getChild(0).get("name"))){
            JmmNode classDecl = node.getParent();

            while(true){
                if(!classDecl.getParent().getKind().equals("ClassDecl")){
                    classDecl = node.getParent();
                }else{
                    break;
                }
            }

            for(var method : classDecl.getChildren() ){
                if(method.getKind().equals("MethodDecl") && method.get("name").equals(methodName)){
                    isObjectStatic |= method.get("isStatic").equals("true");
                    break;
                }
            }
        }
         */

        // If the method is static, we need to call it with the class name , example : IO
        // If the method is not static, we need to call it with the object name, example io.IO
        if(isObjectStatic){
            computation.append("invokestatic(").append(node.getChild(0).get("name"));
        }else{
            computation.append("invokevirtual(").append(methodExpr.getCode());
        }

        computation.append(", \"")
                .append(methodName)
                .append("\"")
                .append(callArgs)
                .append(")")
                .append(methodType)
                .append(END_STMT);


        return new OllirExprResult(code, computation.toString());
    }



    private OllirExprResult visitNewObject(JmmNode node, Void unused) {
        // Example
        // tmp0.C :=.C new(C).C;
        // invokespecial(tmp0.C, "<init>").V;
        // c.C :=.C tmp0.C;

        String className = node.get("name");

        String ollirClassType = ollirTypes.toOllirType(new Type(className, false));
        String code = ollirTypes.nextTemp() + ollirClassType;

        StringBuilder computation = new StringBuilder();

        computation.append(code)
                .append(SPACE)
                .append(ASSIGN)
                .append(ollirClassType)
                .append(SPACE)
                .append("new")
                .append('(')
                .append(className)
                .append(')')
                .append(ollirClassType)
                .append(END_STMT);

        computation.append("invokespecial(")
                .append(code)
                .append(", \"<init>\").V")
                .append(END_STMT);

        return new OllirExprResult(code, computation.toString());
    }

    private OllirExprResult visitParenthesizedExpression(JmmNode node, Void unused) {
        var expr = visit(node.getChild(0));

        return new OllirExprResult(expr.getCode(), expr.getComputation());
    }

    public OllirExprResult visitArrayInit(JmmNode node, Void unused) {
        List<JmmNode> exprChildrenList = node.getChildren();
        int size = exprChildrenList.size();

        String tmpArray = ollirTypes.nextTemp();
        var nextTempType = ollirTypes.toOllirType(types.getExprType(node));
        StringBuilder code = new StringBuilder();

        // Generate array size with the size of the exprChildrenList size
        code.append(tmpArray)
                .append(nextTempType)
                .append(SPACE)
                .append(ASSIGN)
                .append(nextTempType)
                .append(SPACE)
                .append("new(array, ").append(size).append(".i32)").append(nextTempType).append(END_STMT);

        for (int i = 0; i < size; i++) {
            OllirExprResult exprResult = visit(exprChildrenList.get(i));
            var exprType = ollirTypes.toOllirType(types.getExprType(exprChildrenList.get(i)));

            code.append(exprResult.getComputation());

            code.append(tmpArray)
                    .append('[')
                    .append(i)
                    .append(exprType)
                    .append(']')
                    .append(exprType)
                    .append(SPACE)
                    .append(ASSIGN)
                    .append(exprType)
                    .append(SPACE)
                    .append(exprResult.getCode())
                    .append(END_STMT);
        }

        return new OllirExprResult(tmpArray + nextTempType, code.toString());
    }


    private OllirExprResult visitLengthAccess(JmmNode node, Void unused) {
        var exprFirst = visit(node.getChild(0));

        var lengthPart = node.get("name");

        StringBuilder computation = new StringBuilder();

        computation.append(exprFirst.getComputation());

        var nextTempAvailable = ollirTypes.nextTemp();
        var nextTempType = ollirTypes.toOllirType(types.getExprType(node));

        // Example :
        // tmp0.i32 :=.i32 arraylength(i.array.i32).i32;
        // j.i32 :=.i32 tmp0.i32;

        computation.append(nextTempAvailable)
                .append(nextTempType)
                .append(SPACE)
                .append(ASSIGN)
                .append(nextTempType)
                .append(SPACE)
                .append("arraylength(")
                .append(exprFirst.getCode())
                .append(')')
                .append(nextTempType)
                .append(END_STMT);

        return new OllirExprResult(nextTempAvailable + nextTempType, computation.toString());

    }

    private OllirExprResult visitNotExpression(JmmNode node, Void unused) {
        var expr = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();

        computation.append(expr.getComputation());

        var nextTempAvailable = ollirTypes.nextTemp();
        var nextTempType = ollirTypes.toOllirType(types.getExprType(node));

        // Example :
        // tmp0.bool :=.bool !.bool 1.bool;
        // i.bool :=.bool tmp0.bool;

        computation.append(nextTempAvailable)
                .append(nextTempType)
                .append(SPACE)
                .append(ASSIGN)
                .append(nextTempType)
                .append(SPACE)
                .append("!")
                .append(nextTempType)
                .append(SPACE)
                .append(expr.getCode())
                .append(END_STMT);

        return new OllirExprResult(nextTempAvailable + nextTempType,computation.toString());
    }

    private OllirExprResult visitNewArray(JmmNode node, Void unused) {
        var size = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();

        computation.append(size.getComputation());
        var nextTempAvailable = ollirTypes.nextTemp();
        var nextTempType = ollirTypes.toOllirType(types.getExprType(node));

        // Example :
        // tmp0.array.i32 :=.array.i32 new(array, 10.i32).array.i32;
        // arr.array.i32 :=.array.i32 tmp0.array.i32;

        computation.append(nextTempAvailable)
                .append(nextTempType)
                .append(SPACE)
                .append(ASSIGN)
                .append(nextTempType)
                .append(SPACE)
                .append("new")
                .append('(')
                .append("array")
                .append(", ")
                .append(size.getCode())
                .append(')')
                .append(nextTempType)
                .append(END_STMT);

        return new OllirExprResult(nextTempAvailable + nextTempType,computation.toString());
    }

    private OllirExprResult visitArrayAccess(JmmNode node, Void unused) {

        // Example: tmp0.i32 :=.i32 d.array.i32[2.i32].i32;
        var id = visit(node.getChild(0)); // d.array.i32
        var index = visit(node.getChild(1)); // 2.i32

        StringBuilder computation = new StringBuilder();

        computation.append(id.getComputation());
        computation.append(index.getComputation());

        var nextTempAvailable = ollirTypes.nextTemp();
        var nextTempType = ollirTypes.toOllirType(types.getExprType(node));

        computation.append(nextTempAvailable)
                .append(nextTempType)
                .append(SPACE)
                .append(ASSIGN)
                .append(nextTempType)
                .append(SPACE)
                .append(id.getCode())
                .append('[')
                .append(index.getCode())
                .append(']')
                .append(nextTempType)
                .append(END_STMT);

        return new OllirExprResult(nextTempAvailable + nextTempType,computation.toString());

    }

    private OllirExprResult visitThisRef(JmmNode node, Void unused) {
        var className = new Type(table.getClassName(), false);
        String ollirClassType = ollirTypes.toOllirType(className);
        String code = node.get("name") + ollirClassType;
        return  new OllirExprResult(code);
    }


    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("name") + ollirIntType;
        return new OllirExprResult(code);
    }

    private OllirExprResult visitBoolean(JmmNode node, Void unused) {
        var booleanType = TypeUtils.newBooleanType();
        String ollirBooleanType = ollirTypes.toOllirType(booleanType);
        String code = node.get("name").equals("true") ? "1" : "0";
        code += ollirBooleanType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        if (node.getParent().getKind().equals(ASSIGN_STMT.toString())){
            StringBuilder temp = new StringBuilder();
            Type type = types.getExprType(node);
            temp.append(lhs.getCode()).append(SPACE).append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                    .append(rhs.getCode());

            return new OllirExprResult(temp.toString(), computation.toString());
        }

        // code to compute self
        Type resType = node.getObject("type",Type.class);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = types.getExprType(node);
        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        // See if is a local variable , a field or a static method

        var correctedName = node.get("name");

        if(correctedName.startsWith("$")) correctedName = "\"" + correctedName + "\"";

        var methodDecl = types.getMethodNameByChild(node);

        var isLocalOrParam = types.isLocalOrParam(node.get("name"), methodDecl);

        String code = "";

        // For a case where the variable I am calling is a static method , like directly an import
        // Example : import A; A.foo()

        JmmSymbolTable jmmSymbolTable = (JmmSymbolTable) this.table;

        if(node.getParent().getKind().equals("MethodCall") && jmmSymbolTable.getVariableAssignedType(node.get("name"), methodDecl).getName().equals("error")
            && node.getParent().getChild(0).getIndexOfSelf() == node.getIndexOfSelf()){
            return new OllirExprResult(correctedName);
        }

        if(isLocalOrParam){
            Type type = types.getExprType(node);
            String ollirType = ollirTypes.toOllirType(type);

            return new OllirExprResult(correctedName + ollirType);

        }else{

            var nextTempAvailable = ollirTypes.nextTemp();

            var nextTempType = ollirTypes.toOllirType(types.getExprType(node));

            StringBuilder computation = new StringBuilder();

            computation.append(nextTempAvailable)
                    .append(nextTempType)
                    .append(SPACE)
                    .append(ASSIGN)
                    .append(nextTempType)
                    .append(SPACE)
                    .append("getfield(this, ")
                    .append(correctedName)
                    .append(nextTempType)
                    .append(")")
                    .append(nextTempType)
                    .append(END_STMT);

            return new OllirExprResult(nextTempAvailable + nextTempType, computation.toString());

        }

    }

    private OllirExprResult visitLogicalAndOr(JmmNode node, Void unused) {
        boolean isAnd = node.getKind().equals(Kind.LOGICAL_AND.toString());

        var lhs = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();
        computation.append(lhs.getComputation());

        // Unique label/temporary indices
        int currentLabel = isAnd ? ollirTypes.nextAndTemp() : ollirTypes.nextOrTemp();
        int currentLabelIf = ollirTypes.nextLabelIf();

        String thenLabel = "then" + currentLabelIf;
        String endIfLabel = "endif" + currentLabelIf;

        String resultLabel = (isAnd ? "andTmp" : "orTmp") + currentLabel;

        // if (lhs) goto thenLabel;
        computation.append("if (")
                .append(lhs.getCode())
                .append(") goto ")
                .append(thenLabel)
                .append(";\n");

        if (isAnd) {
            // for AND: default to false
            computation.append(resultLabel)
                    .append(".bool :=.bool 0.bool;\n");
        } else {
            // for OR: default to rhs
            var rhs = visit(node.getChild(1));
            computation.append(rhs.getComputation());
            computation.append(resultLabel)
                    .append(".bool :=.bool ")
                    .append(rhs.getCode())
                    .append(";\n");
        }

        // jump to endif
        computation.append("goto ")
                .append(endIfLabel)
                .append(";\n");

        // thenLabel block
        computation.append(thenLabel).append(":\n");

        if (isAnd) {
            var rhs = visit(node.getChild(1));
            computation.append(rhs.getComputation());
            computation.append(resultLabel)
                    .append(".bool :=.bool ")
                    .append(rhs.getCode())
                    .append(";\n");
        } else {
            computation.append(resultLabel)
                    .append(".bool :=.bool 1.bool;\n");
        }

        computation.append(endIfLabel).append(":\n");

        return new OllirExprResult(resultLabel + ".bool", computation);
    }

    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }

}
