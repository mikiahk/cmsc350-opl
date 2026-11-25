package edu.commonwealthu.parser;
import edu.commonwealthu.scanner.Token;
import edu.commonwealthu.scanner.TokenType;

import java.text.ParseException;
import java.util.List;

public class Parser {

    private final List<Token> tokens;
    private int position;
    private int linePosition;

    private TokenType currToken;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.position = 0;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token advance() {
        return tokens.get(position++);
    }

    private boolean check(TokenType type) {
        return peek().getType() == type;
    }

    private Token match(TokenType type) throws ParseException {
        if (check(type)) {
            return advance();
        }

        throw new ParseException("Unexpected token: " + peek(), linePosition);
    }

    public void parse() {

    }

    private void parseStmtList() {

    }

    private void parseStmt() throws ParseException {
        currToken = peek().getType();

        switch (currToken) {
            case MAT, INT, FLOAT, BOOL, CMPLX ->
                parseDecl();

            case ID ->
                parseAssignment();

            case IF ->
                parseIfStmt();

            case WHILE ->
                parseWhileStmt();

            case FOR ->
                parseForStmt();

            case LBRACE ->
                parseBlock();

            default ->
                throw new ParseException("Invalid statement, line: ", linePosition);
        }
    }

    private void parseDecl() throws ParseException {
        if (currToken == TokenType.INT || currToken == TokenType.BOOL
            || currToken == TokenType.FLOAT || currToken == TokenType.MAT
            || currToken == TokenType.CMPLX) {
        } else {
            throw new ParseException("Missing Declaration, line: ", linePosition);
        }
    }

    private void parseAssignment() throws ParseException {
        if (currToken == TokenType.ID) {
            currToken = advance().getType();
            if (currToken == TokenType.ASSIGN) {
                currToken = advance().getType();
                if (currToken == TokenType.INTEGER) {
                    parseIntTail();
                }
                if (currToken == TokenType.FLOATING_POINT) {
                    parseBoolTail();
                }
                if (currToken == TokenType.FLOATING_POINT) {
                    parseFloatTail();
                }
                if (currToken == TokenType.MAT) {
                    parseMatTail();
                }
                if (currToken == TokenType.CMPLX) {
                    parseComplexTail();
                }
                else {
                    throw new ParseException("Expression Expected, line: ", linePosition);
                }
            }
        } else {
            throw new ParseException("Missing Identifier, line: ", linePosition);
        }
    }

    private void parseIntTail() {

    }

    private void parseBoolTail() {

    }

    private void parseFloatTail() {

    }

    private void parseMatTail() {

    }

    private void parseComplexTail() {

    }

    private void parseIfStmt() {

    }

    private void parseWhileStmt() {

    }

    private void parseForStmt() {

    }

    private void parseBlock() {

    }

}
