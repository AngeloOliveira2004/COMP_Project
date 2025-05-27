package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";
    private final String COMMA = ",";


    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private final OllirExprGeneratorVisitor exprVisitor;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table, ollirTypes);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(IMPORT_DECL, this::visitImport);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(BLOCK_STMT, this::visitBlockStmt);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(VAR_DECL, this::visitVarDecl);

        setDefaultVisit(this::defaultVisit);
    }

    private String visitVarDecl(JmmNode jmmNode, Void unused) {
        StringBuilder code = new StringBuilder();

        var typeCode = ollirTypes.toOllirType(jmmNode.getChild(0));
        var id = jmmNode.get("name");

        code.append(".field public ").append(id).append(typeCode).append(END_STMT);

        return code.toString();
    }

    private String visitExprStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        var exprCode = exprVisitor.visit(node.getChild(0));
        code.append(exprCode.getComputation());
        code.append(exprCode.getCode()).append(exprCode.getCode().isEmpty() ? "" : END_STMT);

        return code.toString();
    }

    private String visitBlockStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        for (var child : node.getChildren()) {
            var childCode = visit(child);
            code.append(childCode);
        }

        return code.toString();
    }

    private String visitImport(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        String importName = node.get("name");

        code.append("import ")
                .append(parseImport(importName))
                .append(";")
                .append(NL);
        return code.toString();
    }


    private String visitAssignStmt(JmmNode node, Void unused) {

        var rhs = exprVisitor.visit(node.getChild(0));

        StringBuilder code = new StringBuilder();

        // code to compute the children
        code.append(rhs.getComputation());

        // code to compute self
        // statement has type of lhs
        var left = node.get("value");

        var leftUpdated = left;

        if(leftUpdated.startsWith("$")) leftUpdated = "\"" + leftUpdated + "\"";

        // see if variable is local/param or a field , if field must append something along the lines off : putfield(this, i.i32, 1.i32).V;

        var varTypeOllir = ollirTypes.toOllirType(types.getExprType(node));

        if(!types.isLocalOrParam(left, types.getMethodNameByChild(node))){
            code.append("putfield(this, ")
                    .append(leftUpdated)
                    .append(varTypeOllir)
                    .append(", ")
                    .append(rhs.getCode())
                    .append(").V").append(END_STMT);
        }else{
            code.append(leftUpdated)
                    .append(varTypeOllir)
                    .append(SPACE)
                    .append(ASSIGN)
                    .append(varTypeOllir)
                    .append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);
        }

        return code.toString();
    }

    private String visitArrayAssignStmt(JmmNode node, Void unused) {

        var index = exprVisitor.visit(node.getChild(0));

        var rhs = exprVisitor.visit(node.getChild(1));

        var variableName = node.get("value");

        OllirExprResult nodeVisit = null;

        StringBuilder code = new StringBuilder();

        // code to compute the name of the variable since it is not a expr , we need to visit it differently

        boolean alternative = false;

        String nextTemp = "";

        if(!types.isLocalOrParam(variableName, types.getMethodNameByChild(node))){
            alternative = true;
            List<String> hierarchy = new ArrayList<>();
            hierarchy.add("VarRef");
            hierarchy.add("Expr");
            var newNode = new JmmNodeImpl(hierarchy);

            Type newNodeType = null;

            for(Symbol target : table.getFields()){
                if(target.getName().equals(variableName)){
                    newNodeType = target.getType();
                }

            }

            newNode.put("name", variableName);
            newNode.putObject("type", newNodeType);
            newNode.setParent(node);

            nodeVisit = exprVisitor.visit(newNode);

            code.append(nodeVisit.getComputation());

        }


        // Add index computation
        code.append(index.getComputation());

        // Add rhs computation
        code.append(rhs.getComputation());

        // code to compute self
        // statement has type of lhs
        var left = node.get("value");

        // see if variable is local/param or a field , if field must append something along the lines off : putfield(this, i.i32, 1.i32).V;

        var varTypeOllir = ollirTypes.toOllirType(types.getExprType(node));

        code.append(alternative ? nodeVisit.getCode() : left)
                .append("[")
                .append(index.getCode())
                .append("]")
                .append(varTypeOllir)
                .append(SPACE)
                .append(ASSIGN)
                .append(varTypeOllir)
                .append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return code.toString();

    }


    private String visitReturn(JmmNode node, Void unused) {
        Type retType = node.getObject("type", Type.class);

        StringBuilder code = new StringBuilder();

        var returnVal = exprVisitor.visit(node.getChild(0));

        code.append(returnVal.getComputation())
            .append("ret")
            .append(ollirTypes.toOllirType(retType))
            .append(SPACE)
            .append(returnVal.getCode()).append(END_STMT);

        return code.toString();
    }


    private String visitParam(JmmNode node, Void unused) {

        var typeCode = ollirTypes.toOllirType(node.getChild(0));
        var id = node.get("name");

        String code = id + typeCode;

        return code;
    }

    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = node.getBoolean("isPublic", false);

        boolean isStatic = node.getBoolean("isStatic", false);

        boolean isVararg = false;

        var params = table.getParameters(node.get("name"));

        if (!params.isEmpty()) {
            isVararg = params.getLast().getType().get("vararg").equals("true");
        }
;
        if (isPublic) {
            code.append("public ");
        }

        if (isStatic) {
            code.append("static ");
        }

        if (isVararg) {
            code.append("varargs ");
        }

        // name
        var name = node.get("name");

        if(name.equals("varargs")){
            code.append("\"varargs\"");
        }else{
            code.append(name);
        }

        // params
        code.append("(");

        for(int i = 0; i < node.getChildren(PARAM).size(); i++) {
            var paramCode = visit(node.getChildren(PARAM).get(i));
            code.append(paramCode);
            if(i < node.getChildren(PARAM).size() - 1) code.append(COMMA).append(SPACE);
        }

        code.append(")");

        // type
        var retType = ollirTypes.toOllirType(table.getReturnType(name));
        code.append(retType);
        code.append(L_BRACKET);

        // rest of its children stmts
        for(var stmt : node.getChildren(STMT)) {
            var stmtCode = visit(stmt);
            code.append(stmtCode);
        }

        // code to visit return statement

        if(node.getChild(0).get("value").equals("void")){
            code.append("ret").append(ollirTypes.toOllirType(node.getChild(0))).append(END_STMT);

        }else{
            var codeReturn = visit(node.getChild(node.getChildren().size()-1));
            code.append(codeReturn);
        }

        code.append(R_BRACKET);
        code.append(NL);

        return code.toString();
    }

    private String visitIfStmt(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        OllirExprResult condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());

        // Goto label for then and endif blocks
        int currentLabel = ollirTypes.nextLabelIf();
        String thenLabel = "then" + currentLabel;
        String endIfLabel = "endif" + currentLabel;

        // Append code for the first child (the condition)
        code.append("if (")
                .append(condition.getCode())
                .append(") goto ")
                .append(thenLabel)
                .append(";\n");

        // ELSE: node.getChild(2)
        String elseCode = visit(node.getChild(2));
        code.append(elseCode);

        // GOTO endif
        code.append("goto ").append(endIfLabel).append(";\n");

        // THEN: node.getChild(1)
        code.append(thenLabel).append(":\n");
        String thenCode = visit(node.getChild(1));
        code.append(thenCode);

        // ENDIF
        code.append(endIfLabel).append(":\n");


        return code.toString();
    }

    private String visitWhileStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        OllirExprResult condition = exprVisitor.visit(node.getChild(0));

        // Goto label for the while block
        int currentLabel = ollirTypes.nextLabelWhile();
        String whileLabel = "while" + currentLabel;
        String endIfLabel = "endif" + currentLabel;

        // WHILE: node.getChild(1)
        code.append(whileLabel).append(":\n");
        String whileCode = visit(node.getChild(1));

        code.append(condition.getComputation());

        // Append code for the first child (the condition)
        code.append("if (")
                .append("!.bool ")
                .append(condition.getCode())
                .append(") goto ")
                .append(endIfLabel)
                .append(";\n");

        code.append(whileCode);

        // GOTO endwhile
        code.append("goto ").append(whileLabel).append(";\n");

        // ENDIF
        code.append(endIfLabel).append(":\n");

        return code.toString();
    }

    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        if(!table.getSuper().isEmpty()){
            code.append(SPACE)
                .append("extends")
                .append(SPACE)
                .append(table.getSuper());
        }
        
        code.append(L_BRACKET);
        code.append(NL);
        code.append(NL);

        for(var fieldDecl : node.getChildren(VAR_DECL)){
            code.append(visit(fieldDecl));
        }

        code.append(NL);

        code.append(buildConstructor());
        code.append(NL);

        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }

    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }

    public static String parseImport(String input) {
        input = input.replace("[", "").replace("]", "").replace(" ", "");
        String[] parts = input.split(",");
        return String.join(".", parts);
    }

}
