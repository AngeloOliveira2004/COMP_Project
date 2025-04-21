grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

// Lexer Rules
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;
INT : [0-9] | [1-9][0-9]*;
LINE_COMMENT : '//' ~[\r\n]* '\r'? '\n' -> skip ;
COMMENT : '/*' .*? '*/' -> skip ;
WS : [ \t\r\n\f]+ -> skip ;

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
    : '{' stmt* '}' #BlockStmt
    | 'if' '(' expr ')' stmt 'else' stmt #IfStmt
    | 'while' '(' expr ')' stmt #WhileStmt
    | expr ';' #ExprStmt
    | value=ID '=' expr ';' #AssignStmt
    | value=ID '[' expr ']' '=' expr ';' #ArrayAssignStmt
    ;

varDecl
    : type name=ID ';'
    ;

param
    : type name=ID
    ;


methodDecl locals[boolean isStatic=false, boolean isPublic=false]
    : ('public' {$isPublic=true;})? type name=ID '(' (param ( ',' param)*)? ')' '{' varDecl* stmt* returnStmt '}'
    | ('public' {$isPublic=true;})? 'static' type name=ID '(' param ')' '{' varDecl* stmt* '}' {$isStatic=true;}
    ;

returnStmt
    : 'return' expr ';'
    ;

type locals[boolean array=false , boolean vararg=false]
    : value='int' '[' ']' {$array=true;} #IntArray
    | value='int' '...' {$vararg=true;$array=true;} #Vararg
    | value='boolean' #Boolean
    | value='int' #Integer
    | value='String' '[' ']' {$array=true;} #StringArray
    | value='String' #String
    | value='void' #Void
    | value=ID #Id
    ;

expr locals [String caller = ""]
    : '(' expr ')' #ParenthesizedExpr
    | expr '[' expr ']' #ArrayAccess
    | 'new' 'int' '[' expr ']' #NewArray
    | 'new' name=ID '(' ')' #NewObject
    | name='!' expr #NotExpr
    | e=expr '.' value=ID '(' (expr (',' expr)*)? ')' {$caller = $e.text != null ? $e.text  : "";} #MethodCall
    | expr op=('*' | '/') expr #BinaryOp
    | expr op=('+' | '-') expr #BinaryOp
    | expr op=('<' | '>' | '==' | '!=' | '>=' |'<=' | '+=' | '/=' | '*=' | '-=') expr #LogicalComparator
    | expr op='&&' expr #LogicalAnd
    | expr op='||' expr #LogicalOr
    | '[' (expr (',' expr)*)? ']' #ArrayInit
    | name=INT #IntegerLiteral
    | name=ID op=('--' | '++') #Increment
    | name='true' #BooleanTrue
    | name='false' #BooleanFalse
    | name=ID #VarRef
    | name='this' #ThisRef
    | e=expr '.' name=ID {$caller = $e.text != null ? ($e.text + "." + $name.text) : "";} #LengthAccess
    ;