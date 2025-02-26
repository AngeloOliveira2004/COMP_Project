grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
RETURN : 'return' ;

INTEGER : [0-9] ;
ID : [a-zA-Z]+ ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (impDecl)* classDecl EOF
    ;

impDecl
    : 'import' ID ('.' ID)* ';'
    ;

classDecl
    : CLASS name=ID ('extends' ID)?
        '{'
        (varDecl)*
        (methodDecl)*
        '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : 'int' '['']'
    | 'int' '...'
    | 'boolean'
    | 'int'
    | ID
    ;

methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        '(' param ')'
        '{' varDecl* stmt* '}'
    ;

param
    : type name=ID
    ;

stmt
    : expr '=' expr ';' #AssignStmt //
    | RETURN expr ';' #ReturnStmt
    | '{' ( stmt )* '}' #BracketStmt
    | 'if' '(' expr ')' stmt 'else' stmt #IfStmt
    | 'while' '(' expr ')' stmt #WhileStmt
    | expr ';' #EndLine
    | ID '=' expr ';' #AssignStmt
    | ID '[' expr ']' '=' expr ';' #AssignArray
    ;

expr
    : expr op=  ('&&' | '<' | '+' | '-' | '*' | '/' )  expr #BinaryExpr //
    | expr '[' expr ']' #exprBrackets
    | expr '.' 'length' #Length
    | expr '.' ID '(' ( expr ( ',' expr )* )? ')' #Label1
    | 'new' 'int' '[' expr ']' #Label2
    | 'new' ID '(' ')' #Label3
    | '!' expr #Label4
    | '(' expr ')' #Label5
    | '[' ( expr ( ',' expr )* )? ']' #Label6
    | INT #Label7
    | 'true' #Label8
    | 'false' #Label9
    | ID #Label10
    | value=INTEGER #IntegerLiteral //
    | name=ID #VarRefExpr //
    ;

