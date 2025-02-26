grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Parser Rules
program
    : importDecl* classDecl EOF
    ;

importDecl
    : 'import' ID ('.' ID)* ';'
    ;

classDecl
    : 'classID' ID ('extends' ID)? '{' varDecl* methodDecl* '}'
    ;

varDecl
    : type ID ';'
    ;

methodDecl
    : ('public')? type ID '(' (type ID (',' type ID)*)? ')' '{' varDecl* stmt* 'return' expr ';' '}'
    | ('public')? 'static' 'void' 'main' '(' 'String' '[' ']' ID ')' '{' varDecl* stmt* '}'
    ;

type
    : 'int' '[' ']'
    | 'int' '...'
    | 'boolean'
    | 'int'
    | 'String'
    | 'char'
    | ID
    ;

stmt
    : '{' stmt* '}'
    | 'if' '(' expr ')' stmt 'else' stmt
    | 'while' '(' expr ')' stmt
    | expr ';'
    | ID '=' expr ';'
    | ID '[' expr ']' '=' expr ';'
    ;
expr
    : '(' expr ')' #ParenthesizedExpr
    //| '.' expr #MethodSelection
    | expr '[' expr ']' #ArrayAccess
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' ID '(' ')' #NewObject
    | '!' expr #NotExpr
    | expr op=('*' | '/') expr #BinaryOpMultDiv
    | expr op=('+' | '-') expr #BinaryOpAddSub
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=' | '+=' | '/=' | '*=' | '-=') expr #LogicalComparator
    | expr '&&' expr #LogicalAnd
    | expr '||' expr #LogicalOr
    | expr '.' 'length' #LengthAccess
    | expr '.' ID '(' (expr (',' expr)*)? ')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | INT #IntegerLiteral
    | 'true' #BooleanTrue
    | 'false' #BooleanFalse
    | ID #VarRef
    | 'this' #ThisRef
    ;

// Lexer Rules
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : [0-9]+ ;
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;