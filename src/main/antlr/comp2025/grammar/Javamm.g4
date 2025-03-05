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
    : 'class' ID ('extends' ID)? '{' varDecl* methodDecl* '}'
    ;

// Allow varDecl as a statement
stmt
    : '{' stmt* '}'
    | 'if' '(' expr ')' stmt 'else' stmt
    | 'while' '(' expr ')' stmt
    | expr ';'
    | varDecl  // Include variable declaration as a statement
    | ID '=' expr ';'
    | ID '[' expr ']' '=' expr ';'
    | 'return' expr? ';'  // Allow return with optional expression for void methods
    ;

varDecl
    : type ID ('=' expr)? ';'  // Optional assignment on declaration
    ;

methodDecl
    : ('public')? type ID '(' (type ID (',' type ID)*)? ')' '{' varDecl* stmt* 'return' expr ';' '}'  // Methods with return value
    | ('public')? 'void' ID '(' (type ID (',' type ID)*)? ')' '{' varDecl* stmt* '}'  // Void methods without return value
    | ('public')? 'static' 'void' 'main' '(' 'String' '[' ']' ID ')' '{' varDecl* stmt* '}'  // Main method
    ;

type
    : 'int' '[' ']'
    | 'int' '...'
    | 'boolean'
    | 'int'
    | 'String'
    | 'char'
    | 'void'  // Added void as a valid type (though it's only used in method return types)
    | ID
    ;

expr
    : '(' expr ')' #ParenthesizedExpr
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
    | ID '(' (expr (',' expr)*)? ')' #FunctionCall  // function call
    | expr '.' ID '(' (expr (',' expr)*)? ')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | INT #IntegerLiteral
    | 'true' #BooleanTrue
    | 'false' #BooleanFalse
    |  ID #VarRef
    | 'this' #ThisRef
    ;

// Lexer Rules
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : '-'? ( [0-9] | [1-9][0-9]*);
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;