package edu.commonwealthu.Analyzer;

/**
 * @author Blake Dotterer
 */


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Static semantic analysis. Runs after the parser has finished
 * Detects: undeclared identifiers, uninitialized identifiers, re-declarations,
 * scope violations & compile-time array index errors.
 */
public class SemanticAnalyzer
{
    private final SymbolTable table;
    private final List<String> errors = new ArrayList<>();
    private final Set<Symbol> initialized = new HashSet<>();

    public SemanticAnalyzer(SymbolTable table)
    {
        this.table = table;
    }

    public List<String> analyze()
    {
        for (SymbolTable.Event e : table.events())
        {
            switch (e.type)
            {
                case DECL ->
                {
                    if (e.duplicate)
                    {
                        Symbol first = e.scope.symbols.get(e.name);
                        errors.add("Re-declaration: '" + e.name + "' is already declared as "
                                + first.typeName() + " in this scope ("
                                + e.scope.label() + "), cannot redeclare as " + e.symbol.typeName());
                    }
                    if (e.symbol.initializedAtDecl)
                    {
                        initialized.add(e.symbol);
                    }
                }
                case ASSIGN ->
                {
                    Symbol s = resolve(e);
                    if (s != null) initialized.add(s);
                }
                case USE ->
                {
                    Symbol s = resolve(e);
                    if (s != null) checkInitialized(s);
                }
                case ERROR -> errors.add(e.message);
            }
        }
        return errors;
    }

    public String report()
    {
        StringBuilder sb = new StringBuilder("SEMANTIC ANALYSIS\n");
        if (errors.isEmpty())
        {
            sb.append("No semantic errors found.\n");
        }
        else
        {
            for (String err : errors) sb.append("Semantic Error: ").append(err).append('\n');
            sb.append(errors.size()).append(" semantic error(s) found.\n");
        }
        return sb.toString();
    }

    // Finds visible declaration for an event, or reports undeclared / scope violation.
    private Symbol resolve(SymbolTable.Event e)
    {
        for (SymbolTable.Scope s = e.scope; s != null; s = s.parent)
        {
            Symbol sym = s.symbols.get(e.name);
            if (sym != null && sym.declSeq < e.seq) return sym;
        }

        // No visible. Does name exist in a scope that isnt an enclosing one?
        for (Symbol c : table.symbolsNamed(e.name))
        {
            if (!isEnclosing(c.scope, e.scope))
            {
                errors.add("Scope violation: '" + e.name + "' is declared in "
                        + c.scope.label() + " and cannot be accessed from "
                        + e.scope.label());
                return null;
            }
        }
        errors.add("Undeclared identifier: '" + e.name + "' is used in "
                + e.scope.label() + " before being declared");
        return null;
    }

    private boolean isEnclosing(SymbolTable.Scope candidate, SymbolTable.Scope from)
    {
        for (SymbolTable.Scope s = from; s != null; s = s.parent)
        {
            if (s == candidate) return true;
        }
        return false;
    }

    private void checkInitialized(Symbol s)
    {
        if (!initialized.contains(s))
        {
            errors.add("Uninitialized identifier: '" + s.name
                    + "' is used before it has been given a value");
        }
    }
}
