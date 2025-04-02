package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ast.Kind;

import java.util.function.BiFunction;

public class FowardPropagation extends PreorderJmmVisitor<SymbolTable , Void> {

    @Override
    protected void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);

    }

    /*
    *     : '(' expr ')' #ParenthesizedExpr
    | expr '[' expr ']' #ArrayAccess
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' name=ID '(' ')' #NewObject
    | name='!' expr #NotExpr
    | expr '.' value=ID '(' (expr (',' expr)*)? ')' #MethodCall
    | expr op=('*' | '/') expr #BinaryOp
    | expr op=('+' | '-') expr #BinaryOp
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=' | '+=' | '/=' | '*=' | '-=') expr #LogicalComparator
    | expr op='&&' expr #LogicalAnd
    | expr op='||' expr #LogicalOr
    | expr '.' 'length' #LengthAccess
    | name=ID '(' (expr (',' expr)*)? ')' #FunctionCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    *
    *
    *
    * returnStmt
    : 'return' expr ';'
    ;

    *
    * stmt
    : '{' stmt* '}' #BlockStmt
    | 'if' '(' expr ')' stmt 'else' stmt #IfStmt
    | 'while' '(' expr ')' stmt #WhileStmt
    | expr ';' #ExprStmt
    | value=ID '=' expr ';' #AssignStmt
    | value=ID '[' expr ']' '=' expr ';' #ArrayAssignStmt
    ;
    * */

    private Void visitMethodDecl(JmmNode jmmNode, SymbolTable symbolTable) {

        return null;
    }

    @Override
    public Void visit(JmmNode jmmNode) {
        return super.visit(jmmNode);
    }

    @Override
    public void addVisit(Object kind, BiFunction<JmmNode, SymbolTable, Void> method) {
        super.addVisit(kind, method);
    }
}
