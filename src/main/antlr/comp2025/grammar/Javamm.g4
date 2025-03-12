grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Parser Rules
program
    : importDecl* classDecl EOF
    ;

importDecl
    : 'import' name+=ID ('.' name+=ID)* ';' #ImportStmt
    ;

classDecl
    : 'class' name=ID ('extends' nameSuper=ID)? '{' varDecl* methodDecl* '}' #ClassStmt
    ;

stmt
    : '{' stmt* '}'
    | 'if' '(' expr ')' stmt 'else' stmt
    | 'while' '(' expr ')' stmt
    | expr ';'
    | varDecl
    | value=ID '=' expr ';'
    | value=ID '[' expr ']' '=' expr ';'
    ;

varDecl
    : type name=ID ('=' expr)? ';'
    ;

param
    : type name=ID
    ;

paramList
    : param (',' param)*
    ;


methodDecl
    : ('public')? type name=ID '(' paramList* ')' '{' varDecl* stmt* returnStmt '}'
    | ('public')? type name=ID '(' paramList* ')' '{' varDecl* stmt* '}'
    | ('public')? 'static' type 'main' '(' 'String' '[' ']' name=ID ')' '{' varDecl* stmt* '}'
    ;

returnStmt
    : 'return' expr ';'
    ;

type locals[boolean array=false]
    : value='int' '[' ']' {$array=true;} #IntArray
    | value='int' '...' #Vararg
    | value='boolean' #Boolean
    | value='int' #Integer
    | value='String' #String
    | value='char' #Char
    | value='void' #Void
    | value=ID #Id
    ;

expr
    : '(' expr ')' #ParenthesizedExpr
    | expr '[' expr ']' #ArrayAccess
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' name=ID '(' ')' #NewObject
    | name='!' expr #NotExpr
    | expr op=('*' | '/') expr #BinaryOpMultDiv
    | expr op=('+' | '-') expr #BinaryOpAddSub
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=' | '+=' | '/=' | '*=' | '-=') expr #BinaryOpLogicalComparator
    | expr op='&&' expr #BinaryOpLogicalAnd
    | expr op='||' expr #BinaryOpLogicalOr
    | expr '.' 'length' #LengthAccess
    | name=ID '(' (expr (',' expr)*)? ')' #FunctionCall
    | expr '.' value=ID '(' (expr (',' expr)*)? ')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | name=INT #IntegerLiteral
    | name=ID op=('--' | '++') #Increment
    | name='true' #BooleanLiteral
    | name='false' #BooleanLiteral
    | name=ID #VarRef
    | name='this' #ThisRef
    ;

// Lexer Rules
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : '-'? ( [0-9] | [1-9][0-9]*);
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]*'\n' -> skip ;