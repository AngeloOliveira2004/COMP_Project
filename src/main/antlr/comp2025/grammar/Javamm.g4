grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Parser Rules
program
    : importDecl* classDecl EOF
    ;

importDecl
    : 'import' VAR ('.' VAR)* ';'
    ;

classDecl
    : 'class' VAR ('extends' VAR)? '{' varDecl* methodDecl* '}'
    ;

varDecl
    : type VAR ';'
    ;

methodDecl
    : ('public')? type VAR '(' (type VAR (',' type VAR)*)? ')' '{' varDecl* stmt* 'return' expr ';' '}'
    | ('public')? 'static' 'void' 'main' '(' 'String' '[' ']' VAR ')' '{' varDecl* stmt* '}'
    ;

type
    : 'int' '[' ']'
    | 'int' '...'
    | 'boolean'
    | 'int'
    | 'String'
    | 'char'
    | VAR
    ;

stmt
    : '{' stmt* '}'
    | 'if' '(' expr ')' stmt 'else' stmt
    | 'while' '(' expr ')' stmt
    | expr ';'
    | VAR '=' expr ';'
    | VAR '[' expr ']' '=' expr ';'
    ;
expr
    : '(' expr ')' #ParenthesizedExpr
    //| '.' expr #MethodSelection
    | expr '[' expr ']' #ArrayAccess
    | '!' expr #NotExpr
    | expr op=('*' | '/') expr #BinaryOpMultDiv
    | expr op=('+' | '-') expr #BinaryOpAddSub
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=') expr #LogicalComparator
    | expr '&&' expr #LogicalAnd
    | expr '.' 'length' #LengthAccess
    | expr '.' VAR '(' (expr (',' expr)*)? ')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' VAR '(' ')' #NewObject
    | INT #IntegerLiteral
    | 'true' #BooleanTrue
    | 'false' #BooleanFalse
    | VAR #VarRef
    | 'this' #ThisRef
    ;

// Lexer Rules
VAR : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : [0-9]+ ;
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;