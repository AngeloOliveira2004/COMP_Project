package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF, this::visitVarRef);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_FALSE, this::visitBoolean);
        addVisit(BOOLEAN_TRUE, this::visitBoolean);
        addVisit(Kind.THIS_REF , this::visitThisRef);
        addVisit(Kind.ARRAY_ACCESS , this::visitArrayAccess);

        /*
        addVisit(Kind.NEW_ARRAY , this::visitNewArray);
        addVisit(Kind.NEW_OBJECT , this::visitNewObject);
        addVisit(Kind.NOT_EXPR , this::visitNotExpression);
        addVisit(Kind.LENGTH_ACCESS , this::visitLengthAccess);
        addVisit(Kind.ARRAY_INIT , this::visitArrayInit);
        addVisit(Kind.PARENTHESIZED_EXPR, this::visitParenthesizedExpression );
         */


        // Already done by default
        addVisit(Kind.LOGICAL_COMPARATOR , this::visitBinExpr);
        addVisit(Kind.LOGICAL_AND , this::visitBinExpr);
        addVisit(Kind.LOGICAL_OR , this::visitBinExpr);
        addVisit(BINARY_OP, this::visitBinExpr);
        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitArrayAccess(JmmNode node, Void unused) {

        // tmp0.i32 :=.i32 d.array.i32[2.i32].i32;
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
        String ollirIntType = ollirTypes.toOllirType(booleanType);
        String code = node.get("name").equals("true") ? "1" : "0" + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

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

        var id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = id + ollirType;

        return new OllirExprResult(code);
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
