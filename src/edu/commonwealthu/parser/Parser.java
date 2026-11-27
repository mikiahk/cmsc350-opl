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
        this.linePosition = 1;
    }

    // -------------------------
    // Parser Navigation
    // -------------------------

    private Token peek() {
        return tokens.get(position);
    }

    private Token advance() {
        if (!isAtEnd()) {
            position++;
        }

        return tokens.get(position - 1);
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private boolean check(TokenType type) {
        return peek().getType() == type;
    }

    private Token match(TokenType type) throws ParseException {
        if (check(type)) {
            return advance();
        }

        throw new ParseException(
                "Unexpected token: " + peek(),
                linePosition
        );
    }

    private boolean matchAny(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }

        return false;
    }

    public String parse() {
        try {
            parseStmtList();
            match(TokenType.EOF);
            return "File Parsed Successfully";
        } catch (ParseException e) {
            return "Parse Error: " + e.getMessage();
        }
    }

    private void parseStmtList() throws ParseException {
        while (!check(TokenType.EOF) &&
                !check(TokenType.RBRACE)) {
            parseStmt();
        }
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
                    throw new ParseException(
                            "Invalid statement: " + peek(),
                            linePosition
                    );
        }
    }

    private void parseDecl() throws ParseException {
        switch (peek().getType()) {
            case MAT -> {
                advance();
                match(TokenType.ID);
                parseMatTail();
            }

            case INT -> {
                advance();
                match(TokenType.ID);
                parseIntTail();
            }

            case FLOAT -> {
                advance();
                match(TokenType.ID);
                parseFloatTail();
            }

            case BOOL -> {
                advance();
                match(TokenType.ID);
                parseBoolTail();
            }

            case CMPLX -> {
                advance();
                match(TokenType.ID);
                parseComplexTail();
            }

            default ->
                    throw new ParseException(
                            "Missing declaration",
                            linePosition
                    );
        }
    }

    private void parseMatTail() throws ParseException {
        if (matchAny(TokenType.ASSIGN)) {
            parseMatInit();
        }
    }

    private void parseIntTail() throws ParseException {
        if (matchAny(TokenType.ASSIGN)) {
            parseIntInit();
        }
    }

    private void parseFloatTail() throws ParseException {
        if (matchAny(TokenType.ASSIGN)) {
            parseFloatInit();
        }
    }

    private void parseBoolTail() throws ParseException {
        if (matchAny(TokenType.ASSIGN)) {
            parseBoolInit();
        }
    }

    private void parseComplexTail() throws ParseException {
        if (matchAny(TokenType.ASSIGN)) {
            parseComplexInit();
        }
    }

    private void parseMatInit() throws ParseException {
        if (check(TokenType.LBRACKET)) {
            parseMatrix();
        } else {
            parseMatFunc();
        }
    }

    private void parseIntInit() throws ParseException {
        if (check(TokenType.INTEGER)) {
            advance();
        } else {
            parseIntFunc();
        }
    }

    private void parseFloatInit() throws ParseException {
        if (matchAny(
                TokenType.INTEGER,
                TokenType.FLOATING_POINT)) {
            return;
        }

        parseFloatFunc();
    }

    private void parseBoolInit() throws ParseException {
        if (!matchAny(TokenType.TRUE, TokenType.FALSE)) {
            throw new ParseException(
                    "Expected boolean value",
                    linePosition
            );
        }
    }

    private void parseComplexInit() throws ParseException {
        match(TokenType.LPAREN);
        match(TokenType.INTEGER);
        match(TokenType.COMMA);
        match(TokenType.INTEGER);
        match(TokenType.RPAREN);
    }

    private void parseAssignment() throws ParseException {
        match(TokenType.ID);
        match(TokenType.ASSIGN);
        parseExpr();
    }

    private void parseExpr() throws ParseException {
        if (matchAny(TokenType.TRUE, TokenType.FALSE)) {
            return;
        }

        parseArithExpr();

        if (isRelOp(peek().getType())) {
            parseRelOp();
            parseArithExpr();
        }
    }

    private void parseBoolExpr() throws ParseException {
        if (matchAny(TokenType.TRUE, TokenType.FALSE)) {
            return;
        }

        parseRelExpr();
    }

    private void parseRelExpr() throws ParseException {
        parseArithExpr();
        parseRelOp();
        parseArithExpr();
    }

    private void parseRelOp() throws ParseException {
        if (!matchAny(
                TokenType.EQUAL_EQUAL,
                TokenType.NOT_EQUAL,
                TokenType.GREATER,
                TokenType.LESS,
                TokenType.GREATER_EQUAL,
                TokenType.LESS_EQUAL)) {

            throw new ParseException(
                    "Expected relational operator",
                    linePosition
            );
        }
    }

    private boolean isRelOp(TokenType type) {
        return switch (type) {
            case EQUAL_EQUAL, NOT_EQUAL, GREATER, LESS,
                 GREATER_EQUAL, LESS_EQUAL -> true;
            default -> false;
        };
    }

    private void parseArithExpr() throws ParseException {
        parseTerm();

        while (matchAny(TokenType.PLUS, TokenType.MINUS)) {
            parseTerm();
        }
    }

    private void parseTerm() throws ParseException {
        parseFactor();

        while (matchAny(
                TokenType.MULTIPLY,
                TokenType.DIVIDE)) {
            parseFactor();
        }
    }

    private void parseFactor() throws ParseException {
        switch (peek().getType()) {
            case ID, INTEGER, FLOATING_POINT ->
                    advance();

            case DET, LEN, SQRT, TRANS, INV, RAND ->
                    parseFuncCall();

            case LPAREN -> {
                advance();
                parseArithExpr();
                match(TokenType.RPAREN);
            }

            case MINUS -> {
                advance();
                parseFactor();
            }

            default ->
                    throw new ParseException(
                            "Invalid factor",
                            linePosition
                    );
        }
    }

    private void parseMatrix() throws ParseException {
        match(TokenType.LBRACKET);
        parseRow();
        parseRowList();
        match(TokenType.RBRACKET);
    }

    private void parseRowList() throws ParseException {
        while (matchAny(TokenType.COMMA)) {
            parseRow();
        }
    }

    private void parseRow() throws ParseException {
        parseElement();

        while (check(TokenType.INTEGER) ||
                check(TokenType.FLOATING_POINT)) {
            parseElement();
        }
    }

    private void parseElement() throws ParseException {
        if (!matchAny(
                TokenType.INTEGER,
                TokenType.FLOATING_POINT)) {

            throw new ParseException(
                    "Expected matrix element",
                    linePosition
            );
        }
    }

    private void parseFuncCall() throws ParseException {
        switch (peek().getType()) {
            case TRANS, INV, RAND ->
                    parseMatFunc();

            case DET, LEN ->
                    parseIntFunc();

            case SQRT ->
                    parseFloatFunc();

            default ->
                    throw new ParseException(
                            "Expected function call",
                            linePosition
                    );
        }
    }

    private void parseMatFunc() throws ParseException {
        switch (peek().getType()) {
            case TRANS, INV -> {
                advance();
                match(TokenType.LPAREN);
                parseMatExpr();
                match(TokenType.RPAREN);
            }

            case RAND -> {
                advance();
                match(TokenType.LPAREN);
                parseIntExpr();
                match(TokenType.COMMA);
                parseIntExpr();
                match(TokenType.RPAREN);
            }

            default ->
                    throw new ParseException(
                            "Invalid matrix function",
                            linePosition
                    );
        }
    }

    private void parseIntFunc() throws ParseException {
        if (!matchAny(TokenType.DET, TokenType.LEN)) {
            throw new ParseException(
                    "Invalid integer function",
                    linePosition
            );
        }

        match(TokenType.LPAREN);
        parseMatExpr();
        match(TokenType.RPAREN);
    }

    private void parseFloatFunc() throws ParseException {
        match(TokenType.SQRT);
        match(TokenType.LPAREN);
        parseFloatExpr();
        match(TokenType.RPAREN);
    }

    private void parseMatExpr() throws ParseException {
        switch (peek().getType()) {
            case ID ->
                    advance();

            case LBRACKET ->
                    parseMatrix();

            case TRANS, INV, RAND ->
                    parseMatFunc();

            default ->
                    throw new ParseException(
                            "Invalid matrix expression",
                            linePosition
                    );
        }
    }

    private void parseIntExpr() throws ParseException {
        switch (peek().getType()) {
            case INTEGER, ID ->
                    advance();

            case DET, LEN ->
                    parseIntFunc();

            default ->
                    throw new ParseException(
                            "Invalid integer expression",
                            linePosition
                    );
        }
    }

    private void parseFloatExpr() throws ParseException {
        switch (peek().getType()) {
            case INTEGER, FLOATING_POINT, ID ->
                    advance();

            case SQRT ->
                    parseFloatFunc();

            default ->
                    throw new ParseException(
                            "Invalid float expression",
                            linePosition
                    );
        }
    }

    private void parseIfStmt() throws ParseException {
        match(TokenType.IF);
        match(TokenType.LPAREN);
        parseBoolExpr();
        match(TokenType.RPAREN);
        parseBlock();
        parseElsePart();
    }

    private void parseElsePart() throws ParseException {
        if (matchAny(TokenType.ELSE)) {
            parseBlock();
        }
    }

    private void parseWhileStmt() throws ParseException {
        match(TokenType.WHILE);
        match(TokenType.LPAREN);
        parseBoolExpr();
        match(TokenType.RPAREN);
        parseBlock();
    }

    private void parseForStmt() throws ParseException {
        match(TokenType.FOR);
        match(TokenType.LPAREN);
        match(TokenType.ID);
        match(TokenType.ASSIGN);
        parseIntExpr();
        match(TokenType.RANGE);
        parseIntExpr();
        match(TokenType.RPAREN);
        parseBlock();
    }

    private void parseBlock() throws ParseException {
        match(TokenType.LBRACE);
        parseStmtList();
        match(TokenType.RBRACE);
    }
}