package edu.commonwealthu.analyzer;

/**
 * @author Blake Dotterer
 */

import edu.commonwealthu.scanner.TokenType;

/**
 * One entry in the symbol table.
 */
public class Symbol {
    final String name;
    public final TokenType type;                 // MAT, INT, FLOAT, BOOL, CMPLX...
    final SymbolTable.Scope scope;        // scope it was declared in
    final String kind = "variable";       // classification (MatrixLang has no user functions.)
    final boolean loopVar;                // implicitly declared by a for loop header
    final boolean initializedAtDecl;      // declared w/ an initializer
    public final int rows;                // matrices only, -1 = unknown / not matrix
    public final int cols;                // self-explanatory i hope.
    int declSeq;                          // order of declaration (used for use-before-declare checks)

    Symbol(String name, TokenType type, SymbolTable.Scope scope, boolean initializedAtDecl, int[] dims, boolean loopVar) {
        this.name = name;
        this.type = type;
        this.scope = scope;
        this.initializedAtDecl = initializedAtDecl;
        this.loopVar = loopVar;
        this.rows = (dims == null) ? -1 : dims[0];
        this.cols = (dims == null) ? -1 : dims[1];
    }

    boolean isMatrix() { return type == TokenType.MAT; }

    public boolean sizeKnown() { return isMatrix() && rows >= 0 && cols >= 0; }

    int totalSize() { return rows * cols; }

    public String typeName() {
        return type.name().toLowerCase();
    }

    String attributes() {
        StringBuilder sb = new StringBuilder(kind);
        if(loopVar) sb.append(", loop variable");
        switch (type) {
            case MAT -> sb.append(", ").append(sizeKnown() ? "array-size=" + totalSize() + " (" + rows + "x" + cols + ")" : "array-size=unknown");
            case CMPLX -> sb.append(", complex (re, im)");
            default -> {}
        };
        return sb.toString();
    }
}
