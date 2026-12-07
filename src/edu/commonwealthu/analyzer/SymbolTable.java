package edu.commonwealthu.analyzer;

/**
 * @author Blake Dotterer
 */

import edu.commonwealthu.scanner.TokenType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Symbol table built by parser.
 *
 * Besides the symbols themselves, parser logs an ordered list of events
 * (declarations, assignments, uses, array accesses). The SemanticAnalyzer
 * replays those events after parsing finishes to find semantic errors.
 */
public class SymbolTable {

    public static class Scope {
        final int id;
        final int level;          // 0 = global
        final Scope parent;
        final Map<String, Symbol> symbols = new LinkedHashMap<>();

        Scope(int id, int level, Scope parent) {
            this.id = id;
            this.level = level;
            this.parent = parent;
        }

        String label() {
            return level == 0 ? "global" : "local (block " + id + ", level " + level + ")";
        }

        String scopeName(){
            return (level == 0 ? "global" : "local") + " (level " + level + ")";
        }
    }

    enum EventType { DECL, ASSIGN, USE, ERROR }

    static class Event {
        EventType type;
        int seq;
        Scope scope;
        String name;
        Symbol symbol;            // DECL
        boolean duplicate;        // DECL: name already in this same scope
        String message;           // ERROR
        int line;
    }

    private final List<Scope> scopes = new ArrayList<>();
    private final List<Symbol> symbols = new ArrayList<>();   // declaration order
    private final List<Event> events = new ArrayList<>();
    private Scope current;

    public SymbolTable() {
        current = new Scope(0, 0, null);
        scopes.add(current);
    }

    public void enterScope() {
        current = new Scope(scopes.size(), current.level + 1, current);
        scopes.add(current);
    }

    public void exitScope() {
        if (current.parent != null) current = current.parent;
    }

    public void declare(String name, TokenType type, boolean initialized, int[] dims, int line){
        declare(name, type, initialized, dims, line, false);
    }

    public void declareLoopVar(String name, int line){
        declare(name, TokenType.INT, true, null, line, true);
    }

    public void declare(String name, TokenType type, boolean initialized, int[] dims, int line, boolean loopVar) {
        Symbol s = new Symbol(name, type, current, initialized, dims, loopVar);
        Event e = newEvent(EventType.DECL, name, line);
        e.symbol = s;
        e.duplicate = current.symbols.containsKey(name);
        s.declSeq = e.seq;
        if (!e.duplicate) {
            current.symbols.put(name, s);
            symbols.add(s);
        }
    }

    public void use(String name, int line) {
        newEvent(EventType.USE, name, line);
    }

    public void assign(String name, int line) {
        newEvent(EventType.ASSIGN, name, line);
    }

    public void error(String message, int line) {
        Event e = newEvent(EventType.ERROR, null, line);
        e.message = message;
    }

    /** Lookup during parsing (everything declared so far that is visible from here). */
    public Symbol lookup(String name) {
        for (Scope s = current; s != null; s = s.parent)
        {
            Symbol sym = s.symbols.get(name);
            if (sym != null) return sym;
        }
        return null;
    }

    private Event newEvent(EventType t, String name, int line) {
        Event e = new Event();
        e.type = t;
        e.name = name;
        e.scope = current;
        e.seq = events.size();
        e.line = line;
        events.add(e);
        return e;
    }

    List<Event> events() { return events; }

    List<Symbol> symbolsNamed(String name) {
        List<Symbol> out = new ArrayList<>();
        for (Symbol s : symbols) if (s.name.equals(name)) out.add(s);
        return out;
    }

    public String print() {
        String[] head = {"Name", "Type", "Scope", "Block", "Attributes"};
        List<String[]> rows = new ArrayList<>();

        for (Symbol s : symbols) {
            rows.add(new String[]
                    {s.name, s.typeName(), s.scope.scopeName(), String.valueOf(s.scope.id), s.attributes()});
        }

        int[] w = new int[head.length];
        for (int i = 0; i < head.length; i++) w[i] = head[i].length();

        for (String[] r : rows)
            for (int i = 0; i < r.length; i++) w[i] = Math.max(w[i], r[i].length());

        StringBuilder sb = new StringBuilder("SYMBOL TABLE\n");
        appendRow(sb, head, w);
        StringBuilder sep = new StringBuilder();

        for (int i = 0; i < w.length; i++) {
            sep.append("-".repeat(w[i]));
            if (i < w.length - 1) sep.append("-+-");
        }

        sb.append(sep).append('\n');
        for (String[] r : rows) appendRow(sb, r, w);
        if (rows.isEmpty()) sb.append("(empty)\n");
        return sb.toString();
    }

    private void appendRow(StringBuilder sb, String[] cells, int[] w) {
        for (int i = 0; i < cells.length; i++) {
            sb.append(String.format("%-" + w[i] + "s", cells[i]));
            if (i < cells.length - 1) sb.append(" | ");
        }

        sb.append('\n');
    }
}
