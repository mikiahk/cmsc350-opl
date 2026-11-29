package edu.commonwealthu.parser;

import java.util.ArrayList;
import java.util.List;

public class ParseTreeNode {

    private String value;
    private List<ParseTreeNode> children;

    public ParseTreeNode(String value) {
        this.value = value;
        this.children = new ArrayList<ParseTreeNode>();
    }

    public String getValue() {
        return value;
    }

    public List<ParseTreeNode> getChildren() {
        return children;
    }

    public void addChild(ParseTreeNode child) {
        children.add(child);
    }

    public String toString() {
        StringBuilder result = new StringBuilder();
        buildString(result, 0);
        return result.toString();
    }

    private void buildString(StringBuilder result, int level) {
        for (int i = 0; i < level; i++) {
            result.append("  ");
        }

        result.append(value);
        result.append("\n");

        for (int i = 0; i < children.size(); i++) {
            children.get(i).buildString(result, level + 1);
        }
    }
}