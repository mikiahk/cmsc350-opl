package edu.commonwealthu.Analyzer;

/**
 * @author Blake Dotterer
 */

import edu.commonwealthu.scanner.TokenType;

/**
 * One entry in the symbol table.
 */
public class Symbol
{
    final String name;
    final TokenType type;                 // MAT, INT, FLOAT, BOOL, CMPLX...
    final SymbolTable.Scope scope;        // scope it was declared in
    final String kind = "variable";       // classification (MatrixLang has no user functions.)
    final boolean initializedAtDecl;      // declared w/ an initializer
    public final int rows;                // matrices only, -1 = unknown / not matrix
    public final int cols;                // self-explanatory i hope.
    int declSeq;                          // order of declaration (used for use-before-declare checks)

    Symbol(String name, TokenType type, SymbolTable.Scope scope,
           boolean initializedAtDecl, int[] dims)
    {
        this.name = name;
        this.type = type;
        this.scope = scope;
        this.initializedAtDecl = initializedAtDecl;
        this.rows = (dims == null) ? -1 : dims[0];
        this.cols = (dims == null) ? -1 : dims[1];
    }

    boolean isMatrix() { return type == TokenType.MAT; }

    public boolean sizeKnown() { return isMatrix() && rows >= 0 && cols >= 0; }

    int totalSize() { return rows * cols; }

    String typeName()
    {
        return type.name().toLowerCase();
    }

    String attributes()
    {
        return switch (type)
        {
            case MAT -> sizeKnown()
                    ? "array-size=" + totalSize() + " (" + rows + "x" + cols + ")"
                    : "array-size=unknown";
            case CMPLX -> "complex (re, im)";
            case INT -> "integer scalar";
            case FLOAT -> "floating-point scalar";
            case BOOL -> "boolean scalar";
            default -> "";
        };
    }
}
