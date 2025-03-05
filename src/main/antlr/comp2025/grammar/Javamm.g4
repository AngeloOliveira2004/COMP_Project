grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Parser Rules
program
    : importDecl* classDecl EOF
    ;

importDecl
    : 'import' value+=ID ('.' value+=ID)* ';' #ImportStmt
    ;

classDecl
    : 'class' className=ID ('extends' extendedClassName=ID)? '{' varDecl* methodDecl* '}' #ClassStmt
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
    : type varName=ID ('=' expr)? ';'
    ;

arg
    : type argName=ID (',' arg)*
    ;

methodDecl
    : ('public')? type methodName=ID '(' arg* ')' '{' varDecl* stmt* returnStmt '}'
    | ('public')? 'void' methodName=ID '(' arg* ')' '{' varDecl* stmt* '}'
    | ('public')? 'static' 'void' 'main' '(' 'String' '[' ']' argName=ID ')' '{' varDecl* stmt* '}'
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
    | value=ID #Id
    ;

expr
    : '(' expr ')' #ParenthesizedExpr
    | expr '[' expr ']' #ArrayAccess
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' className=ID '(' ')' #NewObject
    | value='!' expr #NotExpr
    | expr op=('*' | '/') expr #BinaryOpMultDiv
    | expr op=('+' | '-') expr #BinaryOpAddSub
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=' | '+=' | '/=' | '*=' | '-=') expr #LogicalComparator
    | expr op='&&' expr #LogicalAnd
    | expr op='||' expr #LogicalOr
    | expr '.' 'length' #LengthAccess
    | value=ID '(' (expr (',' expr)*)? ')' #FunctionCall
    | expr '.' value=ID '(' (expr (',' expr)*)? ')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | value=INT #IntegerLiteral
    | value=ID op=('--' | '++') #Increment
    | value='true' #BooleanTrue
    | value='false' #BooleanFalse
    | value=ID #VarRef
    | value='this' #ThisRef
    ;

// Lexer Rules
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : '-'? ( [0-9] | [1-9][0-9]*);
WS : [ \t\r\n\f]+ -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;