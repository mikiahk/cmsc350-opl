package edu.commonwealthu.scanner;

/**
 * Token class for array
 *
 * @author Mikiah Kline
 */
public class Token {
    private final TokenType type;
    private final String source;
    private final int line;

    public Token(TokenType type, String tape){
        this.type = type;
        this.source = tape;
        this.line = 1;
    }

    public Token(TokenType type, String source, int line) {
        if (type == null) {
            throw new IllegalArgumentException("Token type cannot be null");
        }
        if (line < 1) {
            throw new IllegalArgumentException("Token line must be 1 or greater");
        }
        this.type = type;
        if (source == null) {
            source = "";
        }
        this.source = source;
        this.line = line;
    }

    public TokenType getType(){return type;}

    public String getSource(){return source;}

    public int getLine() {
        return line;
    }

    @Override
    public String toString() {
        if (source.isEmpty()) {
            return type.name();
        }
        return type.name() + " '" + source + "'";
    }
}
