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
    : expr op=('&&' | '<' | '+' | '-' | '*' | '/') expr
    | expr '[' expr ']'
    | expr '.' 'length'
    | expr '.' ID '(' (expr (',' expr)*)? ')'
    | 'new' 'int' '[' expr ']'
    | 'new' ID '(' ')'
    | '!' expr
    | '(' expr ')'
    | '[' (expr (',' expr)*)? ']'
    | INT
    | 'true'
    | 'false'
    | ID
    | 'this'
    ;

// Lexer Rules
ID : [a-zA-Z][a-zA-Z0-9_]* ;
INT : [0-9]+ ;
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;