grammar Watson;

document : ((premise | conclusion) | END_LINE)+;
premise : WORD COLON element TO element;
conclusion : WORD COLON element FROM element;
element : (word | filler)+;
filler  : OPEN_PAREN WORD+ CLOSE_PAREN;
word : WORD replacement?;
replacement : OPEN_CURL WORD+ CLOSE_CURL;

WORD        : [a-zA-Z]+;
OPEN_PAREN  : '(';
CLOSE_PAREN : ')';
TO          : '->';
FROM        : '<-';
COLON       : ':';
END_LINE    : '\n';
OPEN_CURL   : '{';
CLOSE_CURL  : '}';
WS          : [ \t\r\n] -> skip;