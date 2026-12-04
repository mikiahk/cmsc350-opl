package edu.commonwealthu.parser;
import edu.commonwealthu.Analyzer.SemanticAnalyzer;
import edu.commonwealthu.Analyzer.Symbol;
import edu.commonwealthu.Analyzer.SymbolTable;
import edu.commonwealthu.scanner.Token;
import edu.commonwealthu.scanner.TokenType;

import java.text.ParseException;
import java.util.List;

public class Parser {

    private final List<Token> tokens;
    private int position;
    private int linePosition;

    private TokenType currToken;

    private final SymbolTable symbols = new SymbolTable();
    private int[] lastDims;   // dimensions of the most recently parsed matrix initializer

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

    private Token advance()
    {
        if (!isAtEnd())
        {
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

    private Token match(TokenType type) throws ParseException
    {
        if (check(type))
        {
            return advance();
        }

        throw new ParseException(
                "Unexpected token: " + peek(),
                linePosition
        );
    }

    private boolean matchAny(TokenType... types)
    {
        for (TokenType type : types)
        {
            if (check(type))
            {
                advance();
                return true;
            }
        }

        return false;
    }

    public String parse()
    {
        try
        {
            parseStmtList();
            match(TokenType.EOF);

            // Parse succeeded: show ST, then run semantic analysis
            SemanticAnalyzer analyzer = new SemanticAnalyzer(symbols);
            analyzer.analyze();
            return "File Parsed Successfully\n\n" + symbols.print() + "\n" + analyzer.report();
        }
        catch (ParseException e)
        {
            return "Parse Error: " + e.getMessage();
        }
    }

    private void parseStmtList() throws ParseException
    {
        while (!check(TokenType.EOF) && !check(TokenType.RBRACE))
        {
            parseStmt();
        }
    }

    private void parseStmt() throws ParseException
    {
        currToken = peek().getType();

        switch (currToken)
        {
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
                    throw new ParseException("Invalid statement: " + peek(), linePosition);
        }
    }

    private void parseDecl() throws ParseException
    {
        switch (peek().getType())
        {
            case MAT ->
            {
                advance();
                Token id = match(TokenType.ID);
                boolean init = parseMatTail();
                symbols.declare(id.getSource(), TokenType.MAT, init, lastDims);
            }

            case INT ->
            {
                advance();
                Token id = match(TokenType.ID);
                boolean init = parseIntTail();
                symbols.declare(id.getSource(), TokenType.INT, init, null);
            }

            case FLOAT ->
            {
                advance();
                Token id = match(TokenType.ID);
                boolean init = parseFloatTail();
                symbols.declare(id.getSource(), TokenType.FLOAT, init, null);
            }

            case BOOL ->
            {
                advance();
                Token id = match(TokenType.ID);
                boolean init = parseBoolTail();
                symbols.declare(id.getSource(), TokenType.BOOL, init, null);
            }

            case CMPLX ->
            {
                advance();
                Token id = match(TokenType.ID);
                boolean init = parseComplexTail();
                symbols.declare(id.getSource(), TokenType.CMPLX, init, null);
            }

            default ->
                    throw new ParseException("Missing declaration", linePosition);
        }
    }

    private boolean parseMatTail() throws ParseException
    {
        lastDims = null;
        if (matchAny(TokenType.ASSIGN))
        {
            parseMatInit();
            return true;
        }
        return false;
    }

    private boolean parseIntTail() throws ParseException
    {
        if (matchAny(TokenType.ASSIGN))
        {
            parseIntInit();
            return true;
        }
        return false;
    }

    private boolean parseFloatTail() throws ParseException
    {
        if (matchAny(TokenType.ASSIGN))
        {
            parseFloatInit();
            return true;
        }
        return false;
    }

    private boolean parseBoolTail() throws ParseException
    {
        if (matchAny(TokenType.ASSIGN))
        {
            parseBoolInit();
            return true;
        }
        return false;
    }

    private boolean parseComplexTail() throws ParseException
    {
        if (matchAny(TokenType.ASSIGN))
        {
            parseComplexInit();
            return true;
        }
        return false;
    }

    private void parseMatInit() throws ParseException
    {
        if (check(TokenType.LBRACKET))
        {
            lastDims = parseMatrix();
        }
        else
        {
            lastDims = parseMatFunc();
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
        if (matchAny(TokenType.INTEGER, TokenType.FLOATING_POINT)) {
            return;
        }
        parseFloatFunc();
    }

    private void parseBoolInit() throws ParseException
    {
        if (!matchAny(TokenType.TRUE, TokenType.FALSE))
        {
            throw new ParseException("Expected boolean value", linePosition);
        }
    }

    private void parseComplexInit() throws ParseException
    {
        match(TokenType.LPAREN);
        match(TokenType.INTEGER);
        match(TokenType.COMMA);
        match(TokenType.INTEGER);
        match(TokenType.RPAREN);
    }

    private void parseAssignment() throws ParseException
    {
        Token id = match(TokenType.ID);
        match(TokenType.ASSIGN);
        parseExpr();
        symbols.assign(id.getSource());   // right side is evaluated before the assignment
    }

    private void parseExpr() throws ParseException
    {
        if (matchAny(TokenType.TRUE, TokenType.FALSE))
        {
            return;
        }

        parseArithExpr();

        if (isRelOp(peek().getType()))
        {
            parseRelOp();
            parseArithExpr();
        }
    }

    private void parseBoolExpr() throws ParseException
    {
        if (matchAny(TokenType.TRUE, TokenType.FALSE))
        {
            return;
        }

        parseRelExpr();
    }

    private void parseRelExpr() throws ParseException
    {
        parseArithExpr();
        parseRelOp();
        parseArithExpr();
    }

    private void parseRelOp() throws ParseException
    {
        if (!matchAny(
                TokenType.EQUAL_EQUAL,
                TokenType.NOT_EQUAL,
                TokenType.GREATER,
                TokenType.LESS,
                TokenType.GREATER_EQUAL,
                TokenType.LESS_EQUAL)) {

            throw new ParseException("Expected relational operator", linePosition);
        }
    }

    private boolean isRelOp(TokenType type)
    {
        return switch (type)
        {
            case EQUAL_EQUAL, NOT_EQUAL, GREATER, LESS,
                 GREATER_EQUAL, LESS_EQUAL -> true;
            default -> false;
        };
    }

    private void parseArithExpr() throws ParseException
    {
        parseTerm();

        while (matchAny(TokenType.PLUS, TokenType.MINUS))
        {
            parseTerm();
        }
    }

    private void parseTerm() throws ParseException
    {
        parseFactor();

        while (matchAny(
                TokenType.MULTIPLY,
                TokenType.DIVIDE)) {
            parseFactor();
        }
    }

    private void parseFactor() throws ParseException
    {
        switch (peek().getType())
        {
            case INTEGER, FLOATING_POINT ->
                    advance();

            case ID ->
                    symbols.use(advance().getSource());

            case DET, LEN, SQRT, TRANS, INV, RAND ->
                    parseFuncCall();

            case LPAREN ->
            {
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

    private int[] parseMatrix() throws ParseException
    {
        match(TokenType.LBRACKET);
        int rows = 1;
        int cols = parseRow();
        boolean ragged = false;
        while (matchAny(TokenType.COMMA)) {
            rows++;
            if (parseRow() != cols) ragged = true;
        }
        match(TokenType.RBRACKET);
        if (ragged) {
            symbols.error("Matrix literal has rows of different lengths");
        }
        return new int[]{rows, cols};
    }

    // returns number of elements in the row
    private int parseRow() throws ParseException {
        parseElement();
        int count = 1;

        while (check(TokenType.INTEGER) ||
                check(TokenType.FLOATING_POINT)) {
            parseElement();
            count++;
        }
        return count;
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

    private int[] parseMatFunc() throws ParseException {
        switch (peek().getType()) {
            case TRANS, INV -> {
                boolean trans = advance().getType() == TokenType.TRANS;
                match(TokenType.LPAREN);
                int[] d = parseMatExpr();
                match(TokenType.RPAREN);
                return (trans && d != null) ? new int[]{d[1], d[0]} : d;
            }

            case RAND -> {
                advance();
                match(TokenType.LPAREN);
                Integer r = parseIntExpr();
                match(TokenType.COMMA);
                Integer c = parseIntExpr();
                match(TokenType.RPAREN);
                return (r != null && c != null) ? new int[]{r, c} : null;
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

    private int[] parseMatExpr() throws ParseException {
        switch (peek().getType()) {
            case ID -> {
                String name = advance().getSource();
                symbols.use(name);
                Symbol sym = symbols.lookup(name);
                return (sym != null && sym.sizeKnown())
                        ? new int[]{sym.rows, sym.cols} : null;
            }

            case LBRACKET -> {
                return parseMatrix();
            }

            case TRANS, INV, RAND -> {
                return parseMatFunc();
            }

            default ->
                    throw new ParseException(
                            "Invalid matrix expression",
                            linePosition
                    );
        }
    }

    // returns the value when it is an integer literal, otherwise null
    private Integer parseIntExpr() throws ParseException {
        switch (peek().getType()) {
            case INTEGER -> {
                return Integer.parseInt(advance().getSource());
            }

            case ID -> {
                symbols.use(advance().getSource());
                return null;
            }

            case DET, LEN -> {
                parseIntFunc();
                return null;
            }

            default ->
                    throw new ParseException(
                            "Invalid integer expression",
                            linePosition
                    );
        }
    }

    private void parseFloatExpr() throws ParseException {
        switch (peek().getType()) {
            case INTEGER, FLOATING_POINT ->
                    advance();

            case ID ->
                    symbols.use(advance().getSource());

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
        Token loopVar = match(TokenType.ID);
        match(TokenType.ASSIGN);
        parseIntExpr();
        match(TokenType.RANGE);
        parseIntExpr();
        match(TokenType.RPAREN);
        symbols.assign(loopVar.getSource());   // loop variable must already be declared
        parseBlock();
    }

    private void parseBlock() throws ParseException {
        match(TokenType.LBRACE);
        symbols.enterScope();
        parseStmtList();
        symbols.exitScope();
        match(TokenType.RBRACE);
    }
}