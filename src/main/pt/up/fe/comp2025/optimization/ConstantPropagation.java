package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PostorderJmmVisitor;

import java.util.function.BiFunction;

public class ConstantPropagation extends PostorderJmmVisitor<SymbolTable , Void> {

    @Override
    protected void buildVisitor() {

//        IMPORT_DECL,
//                PROGRAM,
//                CLASS_DECL,
//                VAR_DECL,
//                TYPE,
//                METHOD_DECL,
//                PARAM_LIST,
//                PARAM,
//                STMT,
//                ASSIGN_STMT,
//                IF_STMT,
//                WHILE_STMT,
//                RETURN_STMT,
//                EXPR_STMT,
//                BINARY_OP,
//                INTEGER_LITERAL,
//                BOOLEAN_TRUE,
//                BOOLEAN_FALSE,
//                THIS_REF,
//                VARARG,
//                STRING_LITERAL,
//                CHAR_LITERAL,
//                METHOD_CALL,
//                ARRAY_INIT,
//                ARRAY_ACCESS,
//                ARRAY_ASSIGN_STMT;
//
//        addVisit(Kind.RETURN_STMT, this::visit_Return_Stmt);
//        addVisit(Kind.VAR_REF, this::visit_Var_Rer);
//        addVisit(Kind.ArrayAccess, this::visit_ArrayAccess);
//        addVisit(Kind.NewArray, this::visit_NewArray);
//        addVisit(Kind.NewObject, this::visit_NewObject);
//        addVisit(Kind.NotExpr, this::visit_NotExpr);
//        addVisit(Kind.METHOD_CALL, this::visit_MethodCall);
//        addVisit(Kind.BinaryOp, this::visit_BinaryOp);
//        addVisit(Kind.LogicalComparator, this::visit_LogicalComparator);
//        addVisit(Kind.LogicalAnd, this::visit_LogicalAnd);
//        addVisit(Kind.LogicalOr, this::visit_LogicalOr);
//        addVisit(Kind.LengthAccess, this::visit_LengthAccess);
//        addVisit(Kind.FunctionCall, this::visit_FunctionCall);
//        addVisit(Kind.ArrayInit, this::visit_ArrayInit);
//        addVisit(Kind.ExprStmt, this::visit_ExprStmt);
//        addVisit(Kind.AssignStmt, this::visit_AssignStmt);
//        addVisit(Kind.ArrayAssignStmt, this::visit_ArrayAssignStmt);
//    }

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
