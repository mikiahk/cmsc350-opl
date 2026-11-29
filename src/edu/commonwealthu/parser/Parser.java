package edu.commonwealthu.parser;

import edu.commonwealthu.scanner.Token;
import edu.commonwealthu.scanner.TokenType;

import java.text.ParseException;
import java.util.List;

public class Parser {

    private final List<Token> tokens;
    private int position;
    private ParseTreeNode parseTree;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.position = 0;
        this.parseTree = null;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token advance() {
        Token token = peek();

        if (!isAtEnd()) {
            position++;
        }

        return token;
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
                peek().getLine()
        );
    }

    private void addToken(ParseTreeNode parent, TokenType type)
            throws ParseException {

        Token token = match(type);
        parent.addChild(new ParseTreeNode(token.toString()));
    }

    private boolean matchAny(ParseTreeNode parent, TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                Token token = advance();
                parent.addChild(new ParseTreeNode(token.toString()));
                return true;
            }
        }

        return false;
    }

    private ParseTreeNode emptyNode() {
        return new ParseTreeNode("ε");
    }

    public String parse() {
        try {
            if (tokens == null || tokens.isEmpty()) {
                throw new ParseException("Empty token list", 1);
            }

            position = 0;
            parseTree = null;

            for (int i = 0; i < tokens.size() - 1; i++) {
                if (tokens.get(i).getType() == TokenType.EOF) {
                    throw new ParseException(
                            "Unexpected EOF",
                            tokens.get(i).getLine()
                    );
                }
            }

            if (tokens.get(tokens.size() - 1).getType() != TokenType.EOF) {
                throw new ParseException(
                        "Missing EOF token",
                        tokens.get(tokens.size() - 1).getLine()
                );
            }

            ParseTreeNode root = new ParseTreeNode("P");

            root.addChild(parseStmtList());
            addToken(root, TokenType.EOF);

            parseTree = root;

            return "File Parsed Successfully";

        } catch (ParseException e) {
            return "Parse Error on line " + e.getErrorOffset()
                    + ": " + e.getMessage();
        }
    }

    public ParseTreeNode getParseTree() {
        return parseTree;
    }

    public String getParseTreeString() {
        if (parseTree == null) {
            return "No parse tree available";
        }

        return parseTree.toString();
    }

    private ParseTreeNode parseStmtList() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("STMT_LIST");

        if (check(TokenType.EOF) || check(TokenType.RBRACE)) {
            node.addChild(emptyNode());
        } else {
            node.addChild(parseStmt());
            node.addChild(parseStmtList());
        }

        return node;
    }

    private ParseTreeNode parseStmt() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("STMT");

        switch (peek().getType()) {
            case MAT:
            case INT:
            case FLOAT:
            case BOOL:
            case CMPLX:
                node.addChild(parseDecl());
                break;

            case ID:
                node.addChild(parseAssignment());
                break;

            case IF:
                node.addChild(parseIfStmt());
                break;

            case WHILE:
                node.addChild(parseWhileStmt());
                break;

            case FOR:
                node.addChild(parseForStmt());
                break;

            case LBRACE:
                node.addChild(parseBlock());
                break;

            default:
                throw new ParseException(
                        "Invalid statement: " + peek(),
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseDecl() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("DECL");

        switch (peek().getType()) {
            case MAT:
                addToken(node, TokenType.MAT);
                addToken(node, TokenType.ID);
                node.addChild(parseMatTail());
                break;

            case INT:
                addToken(node, TokenType.INT);
                addToken(node, TokenType.ID);
                node.addChild(parseIntTail());
                break;

            case FLOAT:
                addToken(node, TokenType.FLOAT);
                addToken(node, TokenType.ID);
                node.addChild(parseFloatTail());
                break;

            case BOOL:
                addToken(node, TokenType.BOOL);
                addToken(node, TokenType.ID);
                node.addChild(parseBoolTail());
                break;

            case CMPLX:
                addToken(node, TokenType.CMPLX);
                addToken(node, TokenType.ID);
                node.addChild(parseComplexTail());
                break;

            default:
                throw new ParseException(
                        "Missing declaration",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseMatTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MAT_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseMatInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseIntTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseIntInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseFloatTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FLOAT_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseFloatInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseBoolTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BOOL_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseBoolInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseComplexTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("COMPLEX_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseComplexInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseMatInit() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MAT_INIT");

        if (check(TokenType.LBRACKET)) {
            node.addChild(parseMatrix());
        } else {
            node.addChild(parseMatFunc());
        }

        return node;
    }

    private ParseTreeNode parseIntInit() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_INIT");

        if (check(TokenType.INTEGER)) {
            addToken(node, TokenType.INTEGER);
        } else {
            node.addChild(parseIntFunc());
        }

        return node;
    }

    private ParseTreeNode parseFloatInit() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FLOAT_INIT");

        if (matchAny(
                node,
                TokenType.INTEGER,
                TokenType.FLOATING_POINT)) {
            return node;
        }

        node.addChild(parseFloatFunc());

        return node;
    }

    private ParseTreeNode parseBoolInit() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BOOL_INIT");

        if (!matchAny(node, TokenType.TRUE, TokenType.FALSE)) {
            throw new ParseException(
                    "Expected boolean value",
                    peek().getLine()
            );
        }

        return node;
    }

    private ParseTreeNode parseComplexInit() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("CMPLX_INIT");

        addToken(node, TokenType.LPAREN);
        addToken(node, TokenType.INTEGER);
        addToken(node, TokenType.COMMA);
        addToken(node, TokenType.INTEGER);
        addToken(node, TokenType.RPAREN);

        return node;
    }

    private ParseTreeNode parseAssignment() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ASSIGNMENT");

        addToken(node, TokenType.ID);
        addToken(node, TokenType.ASSIGN);
        node.addChild(parseExpr());

        return node;
    }

    private ParseTreeNode parseExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("EXPR");

        if (matchAny(node, TokenType.TRUE, TokenType.FALSE)) {
            return node;
        }

        node.addChild(parseArithExpr());
        node.addChild(parseExprTail());

        return node;
    }

    private ParseTreeNode parseExprTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("EXPR_TAIL");

        if (isRelOp(peek().getType())) {
            node.addChild(parseRelOp());
            node.addChild(parseArithExpr());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseBoolExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BOOL_EXPR");

        if (matchAny(node, TokenType.TRUE, TokenType.FALSE)) {
            return node;
        }

        node.addChild(parseRelExpr());

        return node;
    }

    private ParseTreeNode parseRelExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("REL_EXPR");

        node.addChild(parseArithExpr());
        node.addChild(parseRelOp());
        node.addChild(parseArithExpr());

        return node;
    }

    private ParseTreeNode parseRelOp() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("REL_OP");

        if (!matchAny(
                node,
                TokenType.EQUAL_EQUAL,
                TokenType.NOT_EQUAL,
                TokenType.GREATER,
                TokenType.LESS,
                TokenType.GREATER_EQUAL,
                TokenType.LESS_EQUAL)) {

            throw new ParseException(
                    "Expected relational operator",
                    peek().getLine()
            );
        }

        return node;
    }

    private boolean isRelOp(TokenType type) {
        if (type == TokenType.EQUAL_EQUAL ||
                type == TokenType.NOT_EQUAL ||
                type == TokenType.GREATER ||
                type == TokenType.LESS ||
                type == TokenType.GREATER_EQUAL ||
                type == TokenType.LESS_EQUAL) {
            return true;
        }

        return false;
    }

    private ParseTreeNode parseArithExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ARITH_EXPR");

        node.addChild(parseTerm());
        node.addChild(parseArithTail());

        return node;
    }

    private ParseTreeNode parseArithTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ARITH_TAIL");

        if (matchAny(node, TokenType.PLUS, TokenType.MINUS)) {
            node.addChild(parseTerm());
            node.addChild(parseArithTail());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseTerm() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("TERM");

        node.addChild(parseFactor());
        node.addChild(parseTermTail());

        return node;
    }

    private ParseTreeNode parseTermTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("TERM_TAIL");

        if (matchAny(node, TokenType.MULTIPLY, TokenType.DIVIDE)) {
            node.addChild(parseFactor());
            node.addChild(parseTermTail());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseFactor() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FACTOR");

        switch (peek().getType()) {
            case ID:
                addToken(node, TokenType.ID);
                break;

            case INTEGER:
                addToken(node, TokenType.INTEGER);
                break;

            case FLOATING_POINT:
                addToken(node, TokenType.FLOATING_POINT);
                break;

            case DET:
            case LEN:
            case SQRT:
            case TRANS:
            case INV:
            case RAND:
                node.addChild(parseFuncCall());
                break;

            case LPAREN:
                addToken(node, TokenType.LPAREN);
                node.addChild(parseArithExpr());
                addToken(node, TokenType.RPAREN);
                break;

            case MINUS:
                addToken(node, TokenType.MINUS);
                node.addChild(parseFactor());
                break;

            default:
                throw new ParseException(
                        "Invalid factor",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseMatrix() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MATRIX");

        addToken(node, TokenType.LBRACKET);
        node.addChild(parseRow());
        node.addChild(parseRowList());
        addToken(node, TokenType.RBRACKET);

        return node;
    }

    private ParseTreeNode parseRowList() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ROW_LIST");

        if (check(TokenType.COMMA)) {
            addToken(node, TokenType.COMMA);
            node.addChild(parseRow());
            node.addChild(parseRowList());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseRow() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ROW");

        node.addChild(parseElement());
        node.addChild(parseRowTail());

        return node;
    }

    private ParseTreeNode parseRowTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ROW_TAIL");

        if (check(TokenType.INTEGER) ||
                check(TokenType.FLOATING_POINT)) {
            node.addChild(parseElement());
            node.addChild(parseRowTail());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseElement() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ELEMENT");

        if (!matchAny(
                node,
                TokenType.INTEGER,
                TokenType.FLOATING_POINT)) {

            throw new ParseException(
                    "Expected matrix element",
                    peek().getLine()
            );
        }

        return node;
    }

    private ParseTreeNode parseFuncCall() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FUNC_CALL");

        switch (peek().getType()) {
            case TRANS:
            case INV:
            case RAND:
                node.addChild(parseMatFunc());
                break;

            case DET:
            case LEN:
                node.addChild(parseIntFunc());
                break;

            case SQRT:
                node.addChild(parseFloatFunc());
                break;

            default:
                throw new ParseException(
                        "Expected function call",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseMatFunc() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MAT_FUNC");

        switch (peek().getType()) {
            case TRANS:
                addToken(node, TokenType.TRANS);
                addToken(node, TokenType.LPAREN);
                node.addChild(parseMatExpr());
                addToken(node, TokenType.RPAREN);
                break;

            case INV:
                addToken(node, TokenType.INV);
                addToken(node, TokenType.LPAREN);
                node.addChild(parseMatExpr());
                addToken(node, TokenType.RPAREN);
                break;

            case RAND:
                addToken(node, TokenType.RAND);
                addToken(node, TokenType.LPAREN);
                node.addChild(parseIntExpr());
                addToken(node, TokenType.COMMA);
                node.addChild(parseIntExpr());
                addToken(node, TokenType.RPAREN);
                break;

            default:
                throw new ParseException(
                        "Invalid matrix function",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseIntFunc() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_FUNC");

        if (!matchAny(node, TokenType.DET, TokenType.LEN)) {
            throw new ParseException(
                    "Invalid integer function",
                    peek().getLine()
            );
        }

        addToken(node, TokenType.LPAREN);
        node.addChild(parseMatExpr());
        addToken(node, TokenType.RPAREN);

        return node;
    }

    private ParseTreeNode parseFloatFunc() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FLOAT_FUNC");

        addToken(node, TokenType.SQRT);
        addToken(node, TokenType.LPAREN);
        node.addChild(parseFloatExpr());
        addToken(node, TokenType.RPAREN);

        return node;
    }

    private ParseTreeNode parseMatExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MAT_EXPR");

        switch (peek().getType()) {
            case ID:
                addToken(node, TokenType.ID);
                break;

            case LBRACKET:
                node.addChild(parseMatrix());
                break;

            case TRANS:
            case INV:
            case RAND:
                node.addChild(parseMatFunc());
                break;

            default:
                throw new ParseException(
                        "Invalid matrix expression",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseIntExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_EXPR");

        switch (peek().getType()) {
            case INTEGER:
                addToken(node, TokenType.INTEGER);
                break;

            case ID:
                addToken(node, TokenType.ID);
                break;

            case DET:
            case LEN:
                node.addChild(parseIntFunc());
                break;

            default:
                throw new ParseException(
                        "Invalid integer expression",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseFloatExpr() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FLOAT_EXPR");

        switch (peek().getType()) {
            case INTEGER:
                addToken(node, TokenType.INTEGER);
                break;

            case FLOATING_POINT:
                addToken(node, TokenType.FLOATING_POINT);
                break;

            case ID:
                addToken(node, TokenType.ID);
                break;

            case SQRT:
                node.addChild(parseFloatFunc());
                break;

            default:
                throw new ParseException(
                        "Invalid float expression",
                        peek().getLine()
                );
        }

        return node;
    }

    private ParseTreeNode parseIfStmt() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("IF_STMT");

        addToken(node, TokenType.IF);
        addToken(node, TokenType.LPAREN);
        node.addChild(parseBoolExpr());
        addToken(node, TokenType.RPAREN);
        node.addChild(parseBlock());
        node.addChild(parseElsePart());

        return node;
    }

    private ParseTreeNode parseElsePart() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("ELSE_PART");

        if (check(TokenType.ELSE)) {
            addToken(node, TokenType.ELSE);
            node.addChild(parseBlock());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseWhileStmt() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("WHILE_STMT");

        addToken(node, TokenType.WHILE);
        addToken(node, TokenType.LPAREN);
        node.addChild(parseBoolExpr());
        addToken(node, TokenType.RPAREN);
        node.addChild(parseBlock());

        return node;
    }

    private ParseTreeNode parseForStmt() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FOR_STMT");

        addToken(node, TokenType.FOR);
        addToken(node, TokenType.LPAREN);
        addToken(node, TokenType.ID);
        addToken(node, TokenType.ASSIGN);
        node.addChild(parseIntExpr());
        addToken(node, TokenType.RANGE);
        node.addChild(parseIntExpr());
        addToken(node, TokenType.RPAREN);
        node.addChild(parseBlock());

        return node;
    }

    private ParseTreeNode parseBlock() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BLOCK");

        addToken(node, TokenType.LBRACE);
        node.addChild(parseStmtList());
        addToken(node, TokenType.RBRACE);

        return node;
    }
}