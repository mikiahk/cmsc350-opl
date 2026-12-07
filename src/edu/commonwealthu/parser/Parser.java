package edu.commonwealthu.parser;

import edu.commonwealthu.analyzer.SemanticAnalyzer;
import edu.commonwealthu.analyzer.Symbol;
import edu.commonwealthu.analyzer.SymbolTable;
import edu.commonwealthu.scanner.Token;
import edu.commonwealthu.scanner.TokenType;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

public class Parser {

    private final List<Token> tokens;
    private int position;
    private ParseTreeNode parseTree;

    private SymbolTable symbols = new SymbolTable();
    private SemanticAnalyzer analyzer;
    private List<String> semanticErrors = new ArrayList<>();
    private int[] lastDims;   // dimensions of the most recently parsed matrix initializer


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

    private ParseException error(String expected) {
        return new ParseException("Expected " + expected + " but found " + peek(), peek().getLine());
    }

    private Token match(TokenType type) throws ParseException {
        if (check(type)) {
            return advance();
        }

        throw error(type.name());
    }

    private void addToken(ParseTreeNode parent, TokenType type) throws ParseException {
        Token token = match(type);
        parent.addChild(new ParseTreeNode(token.toString()));
    }

    private Token addUse(ParseTreeNode parent) throws ParseException {
        Token id = peek();
        addToken(parent, TokenType.ID);
        symbols.use(id.getSource(), id.getLine());
        return id;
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

            symbols = new SymbolTable();
            analyzer = null;
            semanticErrors = new ArrayList<>();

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
            analyzer = new SemanticAnalyzer(symbols);
            semanticErrors = analyzer.analyze();

            return "File Parsed Successfully";

        } catch (ParseException e) {
            return "Parse Error on line " + e.getErrorOffset()
                    + ": " + e.getMessage();
        }
    }

    public ParseTreeNode getParseTree() {
        return parseTree;
    }

    public List<String> getSemanticErrors(){
        return semanticErrors;
    }

    public String getSymbolTableString(){
        return symbols.print();
    }

    public String getSemanticReport(){
        if (analyzer == null){
            return "SEMANTIC ANALYSIS\n Skipped: the file did not parse. \n";
        }
        return analyzer.report();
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
                throw error("a statement (declaration, assignment, if, while, for, or block)");
        }

        return node;
    }

    private ParseTreeNode parseDecl() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("DECL");
        int declStart = position;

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

        ParseTreeNode tail = node.getChildren().get(node.getChildren().size() - 1);
        boolean initialized = !tail.getChildren().get(0).getValue().equals("ε");
        TokenType type = tokens.get(declStart).getType();
        Token id = tokens.get(declStart + 1);

        symbols.declare(id.getSource(), type, initialized, type == TokenType.MAT && initialized ? lastDims : null, id.getLine());
        return node;
    }

    private ParseTreeNode parseMatTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("MAT_DECL_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseMatInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseIntTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_DECL_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseIntInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseFloatTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("FLOAT_DECL_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseFloatInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseBoolTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BOOL_DECL_TAIL");

        if (check(TokenType.ASSIGN)) {
            addToken(node, TokenType.ASSIGN);
            node.addChild(parseBoolInit());
        } else {
            node.addChild(emptyNode());
        }

        return node;
    }

    private ParseTreeNode parseComplexTail() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("CMPLX_DECL_TAIL");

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

        lastDims = null;

        if (check(TokenType.LBRACKET)) {
            int start = position;
            node.addChild(parseMatrix());
            lastDims = measureMatrix(start, position);
        } else {
            node.addChild(parseMatFunc());
        }

        return node;
    }

    private int[] measureMatrix(int from, int to){
        List<Integer> rowLengths = new ArrayList<>();
        int count = 0;

        for (int i = from + 1; i < to - 1; i++) { // skip brackets
            if(tokens.get(i).getType() == TokenType.COMMA) {
                rowLengths.add(count);
                count = 0;
            }else{
                count++;
            }
        }
        rowLengths.add(count);

        for (int i = 1; i < rowLengths.size(); i++) {
            if(!rowLengths.get(i).equals(rowLengths.get(0))){
                symbols.error("Matrix rows must all have the same number of columns (row 1 has " + rowLengths.get(0) + ", row " + (i + 1) + " has " + rowLengths.get(i) + " )", tokens.get(from).getLine());
                return null;
            }
        }

        return new int[]{rowLengths.size(), rowLengths.get(0)};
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
            throw error("true or false");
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

        Token id = peek();
        addToken(node, TokenType.ID);
        addToken(node, TokenType.ASSIGN);
        node.addChild(parseExpr());

        symbols.assign(id.getSource(), id.getLine());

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

            throw error("a comparison operator (==, !=, <, >, <=, >=)");
        }

        return node;
    }

    private boolean isRelOp(TokenType type) {
        return type == TokenType.EQUAL_EQUAL ||
                type == TokenType.NOT_EQUAL ||
                type == TokenType.GREATER ||
                type == TokenType.LESS ||
                type == TokenType.GREATER_EQUAL ||
                type == TokenType.LESS_EQUAL;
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
                addUse(node);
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
                throw error("an identifier, number, function call, or '('");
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

            throw error("a number in the matrix");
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
                throw error("a matrix literal '[...]' or a trans/inv/rand call");
        }

        return node;
    }

    private ParseTreeNode parseIntFunc() throws ParseException {
        ParseTreeNode node = new ParseTreeNode("INT_FUNC");

        if (!matchAny(node, TokenType.DET, TokenType.LEN)) {
            throw error("an integer literal or a det/len call");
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
                addUse(node);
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
                throw error("a matrix variable, matrix literal, or matrix function");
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
                addUse(node);
                break;

            case DET:
            case LEN:
                node.addChild(parseIntFunc());
                break;

            default:
                throw error("an integer, identifier, or det/len call");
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
                addUse(node);
                break;

            case SQRT:
                node.addChild(parseFloatFunc());
                break;

            default:
                throw error("a number, identifier, or sqrt call");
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
        Token loopVar = peek();
        addToken(node, TokenType.ID);
        addToken(node, TokenType.ASSIGN);
        node.addChild(parseIntExpr());
        addToken(node, TokenType.RANGE);
        node.addChild(parseIntExpr());
        addToken(node, TokenType.RPAREN);

        // reuse variable or implicitly declare in scope
        boolean implicit = symbols.lookup(loopVar.getSource()) == null;
        if(!implicit){
            symbols.assign(loopVar.getSource(), loopVar.getLine());
        }
        node.addChild(parseBlock(implicit ? loopVar : null));

        return node;
    }

    private ParseTreeNode parseBlock() throws ParseException {
        return parseBlock(null);
    }

    private ParseTreeNode parseBlock(Token implicitLoopVar) throws ParseException {
        ParseTreeNode node = new ParseTreeNode("BLOCK");

        addToken(node, TokenType.LBRACE);
        symbols.enterScope();
        if (implicitLoopVar != null)
            symbols.declareLoopVar(implicitLoopVar.getSource(), implicitLoopVar.getLine());
        node.addChild(parseStmtList());
        addToken(node, TokenType.RBRACE);
        symbols.exitScope();

        return node;
    }
}