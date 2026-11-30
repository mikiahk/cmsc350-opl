package edu.commonwealthu.scanner;

import java.util.ArrayList;
import java.util.List;

/**
 * Token Scanner
 *
 * @author Mikiah Kline
 */
public class TokenScanner {
    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    private int start = 0; // where current token starts
    private int current = 0; // current position in source
    private int line = 1;
    private int startLine = 1;


    public TokenScanner(String source){
        this.source = source;
    }

    // scans source and adds EOF token at the end
    public List<Token> scanTokens() {
        // Allow the same scanner object to be used more than once.
        tokens.clear();
        errors.clear();
        start = 0;
        current = 0;
        line = 1;
        startLine = 1;

        while (!isAtEnd()) {
            start = current;
            startLine = line;
            scanToken();
        }

        tokens.add(new Token(TokenType.EOF, "", line));

        return new ArrayList<Token>(tokens);
    }

    private void scanToken(){
        // mark start of current token
        start = current;
        startLine = line;
        char c = advance();

        // ignore whitespaces
        if(Character.isWhitespace(c)){
            return;
        }

        // tokenize variables
        if(Character.isLetter(c)){
            identifier();
            return;
        }

        // tokenize numbers including negatives
        if(Character.isDigit(c) || (c == '-' && !isAtEnd() && Character.isDigit(peek()))){
            if(c == '-') advance();
            number();
            return;
        }

        // tokenize symbols
        switch(c){
            case '=', '!', '<', '>' -> operator(c);
            case '(', ')', '[', ']', '{', '}', ',' -> punctuation(c);
            case '+' -> tokens.add(new Token(TokenType.PLUS, "+", startLine));
            case '-' -> tokens.add(new Token(TokenType.MINUS, "-", startLine));
            case '/' -> commentOrDivide();
            case '*' -> tokens.add(new Token(TokenType.MULTIPLY, "*", startLine));
            case '.' -> {
                if(match('.')){
                    tokens.add(new Token(TokenType.RANGE, "..", startLine));
                }else{
                    errorChar(c);
                }
            }
            default -> errorChar(c);
        }
    }

    private void commentOrDivide(){
        if(match('/')){
            // skip single line comment if we read "//"
            while(!isAtEnd() && peek() != '\n') advance();

        }else if(match('*')){
            // multi line comment
            while(!isAtEnd()){ // keep looking if not eof
                if(peek() == '*' && match('*')){ // check for closing
                    if(match('/')) return; // exit comment consume

                } else {
                    advance(); // ignore everything inside comment
                }
            }
            errors.add("Line " + startLine + ": Unterminated block comment");
        }else{
            tokens.add(new Token(TokenType.DIVIDE, "/", startLine));
        }
    }

    private void punctuation(char c){
        switch (c) {
            case '(' -> tokens.add(new Token(TokenType.LPAREN, "(", startLine));
            case ')' -> tokens.add(new Token(TokenType.RPAREN, ")", startLine));
            case '[' -> tokens.add(new Token(TokenType.LBRACKET, "[", startLine));
            case ']' -> tokens.add(new Token(TokenType.RBRACKET, "]", startLine));
            case '{' -> tokens.add(new Token(TokenType.LBRACE, "{", startLine));
            case '}' -> tokens.add(new Token(TokenType.RBRACE, "}", startLine));
            case ',' -> tokens.add(new Token(TokenType.COMMA, ",", startLine));
            default -> throw new IllegalStateException("Unexpected punctuation: " + c);
        }
    }

    private void operator(char c){
        if(match('=')){
            switch (c) {
                case '=' -> tokens.add(new Token(TokenType.EQUAL_EQUAL, "==", startLine));
                case '!' -> tokens.add(new Token(TokenType.NOT_EQUAL, "!=", startLine));
                case '<' -> tokens.add(new Token(TokenType.LESS_EQUAL, "<=", startLine));
                case '>' -> tokens.add(new Token(TokenType.GREATER_EQUAL, ">=", startLine));
                default -> throw new IllegalStateException("Unexpected operator: " + c);
            }
        }else{
            switch (c) {
                case '=' -> tokens.add(new Token(TokenType.ASSIGN, "=", startLine));
                case '<' -> tokens.add(new Token(TokenType.LESS, "<", startLine));
                case '>' -> tokens.add(new Token(TokenType.GREATER, ">", startLine));
                case '!' -> errorChar(c);
                default -> throw new IllegalStateException("Unexpected operator: " + c);
            }
        }
    }

    private boolean match(char c){
        if(isAtEnd() || source.charAt(current) != c) return false;
        current++;
        return true;
    }

    private void identifier(){
        // continue reading letters and numbers until eof
        while(!isAtEnd() && (Character.isLetterOrDigit(peek()) || peek() == '_')){
            advance();
        }
        // get full substring of what we just read
        String text = source.substring(start, current);

        // determine what the text is
        TokenType type = switch (text) {
            case "mat" -> TokenType.MAT;
            case "int" -> TokenType.INT;
            case "float" -> TokenType.FLOAT;
            case "bool" -> TokenType.BOOL;
            case "cmplx" -> TokenType.CMPLX;

            case "true" -> TokenType.TRUE;
            case "false" -> TokenType.FALSE;

            case "det" -> TokenType.DET;
            case "sqrt" -> TokenType.SQRT;
            case "trans" -> TokenType.TRANS;
            case "inv" -> TokenType.INV;
            case "len" -> TokenType.LEN;
            case "rand" -> TokenType.RAND;
            case "if" -> TokenType.IF;
            case "else" -> TokenType.ELSE;
            case "for" -> TokenType.FOR;
            case "while" -> TokenType.WHILE;

            default -> TokenType.ID;
        };

        tokens.add(new Token(type, text, startLine));
    }

    private void number(){
        // Read all before decimal
        readDigits();

        // Read decimal and advance
        if(!isAtEnd() && peek() == '.' && current + 1 < source.length() && Character.isDigit(source.charAt(current + 1))){
            advance(); // Read decimal

            readDigits();

            tokens.add(new Token(TokenType.FLOATING_POINT, source.substring(start, current), startLine));
        }else{
            tokens.add(new Token(TokenType.INTEGER, source.substring(start, current), startLine));
        }


    }

    private void readDigits(){
        while(!isAtEnd() && Character.isDigit(peek())){
            advance();
        }
    }

    private void errorChar(char c){
        errors.add("Line " + startLine + ": Unexpected character: " + c);
    }

    // returns the current char and moves forward
    private char advance() {
        char c = source.charAt(current++);
        if (c == '\n') {
            line++;
        } else if (c == '\r'
                && (current >= source.length() || source.charAt(current) != '\n')) {
            line++;
        }
        return c;
    }

    // returns the current char without advancing
    private char peek(){
        if(isAtEnd()){
            return '\0'; //eof
        }

        return source.charAt(current);
    }

    // determines if end of file
    private boolean isAtEnd(){
        return current >= source.length();
    }

    public List<String> getErrors(){
        return new ArrayList<>(errors);
    }
}
