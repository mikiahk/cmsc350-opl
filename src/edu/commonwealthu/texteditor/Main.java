package edu.commonwealthu.texteditor;

import edu.commonwealthu.parser.Parser;
import edu.commonwealthu.scanner.Token;
import edu.commonwealthu.scanner.TokenScanner;
import edu.commonwealthu.scanner.TokenType;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.MenuBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.scene.control.TextArea;

import java.awt.event.ActionEvent;
import java.text.ParseException;
import java.util.List;

public class Main extends Application {

    private double zoom = 14;

    @Override
    public void start(Stage stage) {

        BorderPane root = new BorderPane();

        TextArea textArea = new TextArea();
        textArea = createTextArea(textArea);
        root.setCenter(textArea);
        TextArea terminal = new TextArea();
        terminal = createTerminal(terminal);
        root.setBottom(terminal);
        FileManager fileManager = new FileManager(textArea, stage);

        stage.setOnCloseRequest(event -> {
            event.consume();      // prevent automatic closing
            fileManager.exit();   // run unsaved-changes logic
        });

        Scene scene = new Scene(root, 900, 600);
        root.setTop(createMenuBar(textArea, terminal, fileManager));
        stage.setTitle("Text Editor - Untitled");
        stage.setScene(scene);
        stage.show();
    }

    // Creates the editable text area
    private TextArea createTextArea(TextArea textArea){
        textArea = new TextArea();
        textArea.setEditable(true);
        return textArea;
    }

    // Creates the terminal output area
    private TextArea createTerminal(TextArea terminal){
        terminal = new TextArea();
        terminal.setEditable(false);
        terminal.setWrapText(true);

        terminal.setStyle(
                "-fx-control-inner-background: #1e1e1e; " +
                "-fx-font-size: 14px;"
        );

        return terminal;
    }

    // Creates the menu bar and adds specified tabs
    private MenuBar createMenuBar(TextArea textArea, TextArea terminal, FileManager fileManager) {
        MenuBar menuBar = new MenuBar();
        menuBar.getMenus().addAll(
                createFileMenu(fileManager),
                createEditMenu(textArea),
                createViewMenu(textArea),
                createRunMenu(textArea, terminal)
        );
        return menuBar;
    }

    // Creates the file menu item
    private Menu createFileMenu(FileManager fm){
        Menu fileMenu = new Menu("File");

        MenuItem newItem = new MenuItem("New");
        MenuItem openItem = new MenuItem("Open");
        MenuItem saveItem = new MenuItem("Save");
        MenuItem saveAsItem = new MenuItem("Save As");
        MenuItem exitItem = new MenuItem("Exit");

        newItem.setAccelerator(new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN));
        openItem.setAccelerator(new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN));
        saveItem.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN));
        saveAsItem.setAccelerator(new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.ALT_DOWN));
        exitItem.setAccelerator(new KeyCodeCombination(KeyCode.W, KeyCombination.CONTROL_DOWN));

        newItem.setOnAction(e -> fm.newFile());
        openItem.setOnAction(e -> fm.openFile());
        saveItem.setOnAction(e -> fm.saveFile());
        saveAsItem.setOnAction(e -> fm.saveAs());
        exitItem.setOnAction(e -> fm.exit());

        fileMenu.getItems().addAll(newItem, openItem, saveItem, saveAsItem, exitItem);
        return fileMenu;
    }

    // Creates the edit menu item
    private Menu createEditMenu(TextArea textArea){
        Menu editMenu = new Menu("Edit");

        MenuItem undoItem = new MenuItem("Undo");
        MenuItem redoItem = new MenuItem("Redo");
        MenuItem cutItem = new MenuItem("Cut");
        MenuItem copyItem = new MenuItem("Copy");
        MenuItem pasteItem = new MenuItem("Paste");

        undoItem.setAccelerator(new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN));
        redoItem.setAccelerator(new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN));
        cutItem.setAccelerator(new KeyCodeCombination(KeyCode.X, KeyCombination.CONTROL_DOWN));
        copyItem.setAccelerator(new KeyCodeCombination(KeyCode.C, KeyCombination.CONTROL_DOWN));
        pasteItem.setAccelerator(new KeyCodeCombination(KeyCode.V, KeyCombination.CONTROL_DOWN));

        undoItem.setOnAction(actionEvent -> textArea.undo());
        redoItem.setOnAction(actionEvent -> textArea.redo());
        cutItem.setOnAction(actionEvent -> textArea.cut());
        copyItem.setOnAction(actionEvent -> textArea.copy());
        pasteItem.setOnAction(actionEvent -> textArea.paste());

        editMenu.getItems().addAll(undoItem, redoItem, cutItem, copyItem, pasteItem);

        return editMenu;
    }

    // Creates the view menu item
    private Menu createViewMenu(TextArea textArea){
        Menu viewMenu = new Menu("View");

        MenuItem zoomInItem = new MenuItem("Zoom In");
        MenuItem zoomOutItem = new MenuItem("Zoom Out");
        MenuItem resetZoomItem = new MenuItem("Reset Zoom");

        zoomInItem.setAccelerator(new KeyCodeCombination(KeyCode.EQUALS, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN));
        zoomOutItem.setAccelerator(new KeyCodeCombination(KeyCode.MINUS, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN));

        zoomInItem.setOnAction(ActionEvent -> zoomIn(textArea));
        zoomOutItem.setOnAction(ActionEvent -> zoomOut(textArea));
        resetZoomItem.setOnAction(ActionEvent -> resetZoom(textArea));

        viewMenu.getItems().addAll(zoomInItem, zoomOutItem, resetZoomItem);

        return viewMenu;
    }

    // Creates the run menu item
    private Menu createRunMenu(TextArea textArea, TextArea terminal) {
        Menu runMenu = new Menu("Run");

        MenuItem compileItem = new MenuItem("Compile");
        MenuItem parseItem = new MenuItem("Parse");
        MenuItem parseTreeItem = new MenuItem("Parse Tree");
        MenuItem semanticItem = new MenuItem("Semantic Analysis");

        compileItem.setAccelerator(new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN));

        parseItem.setAccelerator(new KeyCodeCombination(KeyCode.P, KeyCombination.CONTROL_DOWN));

        compileItem.setOnAction(e -> compile(textArea, terminal));

        parseItem.setOnAction(e -> {parse(textArea, terminal);});

        parseTreeItem.setOnAction(e -> showParseTree(textArea, terminal));

        semanticItem.setOnAction(e -> analyze(textArea, terminal));

        runMenu.getItems().addAll(
                compileItem,
                parseItem,
                parseTreeItem,
                semanticItem
        );

        return runMenu;
    }

    // Tokenize and send to terminal
    private void compile(TextArea textArea, TextArea terminal) {
        List<Token> tokens = new TokenScanner(textArea.getText()).scanTokens();
        String tape = "[";  // start tape
        for(Token t : tokens){
            if(t.getType() != TokenType.EOF)
                tape += t;
        }
        terminal.setText(tape.substring(0, tape.length()-1) + "]"); // remove trailing space and end tape
    }

    private void parse(TextArea textArea, TextArea terminal) {
        TokenScanner scanner = new TokenScanner(textArea.getText());
        List<Token> tokens = scanner.scanTokens();

        // Check scanner for errors before giving it to the parser
        if(!scanner.getErrors().isEmpty()){
            terminal.setText("Lexical Error(s):\n" + String.join("\n", scanner.getErrors()));
            return;
        }

        Parser parser = new Parser(tokens);
        String result = parser.parse();
        terminal.setText(result);
    }

    private void showParseTree(TextArea textArea, TextArea terminal) {
        TokenScanner scanner = new TokenScanner(textArea.getText());
        List<Token> tokens = scanner.scanTokens();

        // Check scanner for errors before giving it to the parser
        if(!scanner.getErrors().isEmpty()){
            terminal.setText("Lexical Error(s):\n" + String.join("\n", scanner.getErrors()));
            return;
        }

        Parser parser = new Parser(tokens);
        String result = parser.parse();

        if (parser.getParseTree() == null) {
            terminal.setText(result);
            return;
        }

        terminal.setText(result);

        TextArea treeArea = new TextArea();
        treeArea.setEditable(false);
        treeArea.setText(parser.getParseTreeString());

        Stage treeStage = new Stage();
        BorderPane treeRoot = new BorderPane();

        treeRoot.setCenter(treeArea);

        Scene treeScene = new Scene(treeRoot, 600, 700);

        treeStage.setTitle("Parse Tree");
        treeStage.setScene(treeScene);
        treeStage.show();
    }

    private void analyze(TextArea textArea, TextArea terminal){
        TokenScanner scanner = new TokenScanner(textArea.getText());
        List<Token> tokens = scanner.scanTokens();

        if(!scanner.getErrors().isEmpty()){
            terminal.setText("Lexical Error(s):\n" + String.join("\n", scanner.getErrors()));
            return;
        }

        Parser parser = new Parser(tokens);
        String result = parser.parse();

        if(parser.getParseTree() == null){
            terminal.setText(result);
            return;
        }

        terminal.setText(result + "\n\n" + parser.getSymbolTableString() + "\n" + parser.getSemanticReport());
    }

    // Zooms the text area in
    private void zoomIn(TextArea textArea){
        if(zoom < 100){
            zoom += 2;
        }else return;
        textArea.setStyle("-fx-font-size: " + zoom + "px;");
    }

    // Zooms the text area out
    private void zoomOut(TextArea textArea){
        if(zoom > 2){
            zoom -= 2;
        }else return;
        textArea.setStyle("-fx-font-size: " + zoom + "px;");
    }

    // Resets the zoom to specified default
    private void resetZoom(TextArea textArea){
        zoom = 14;
        textArea.setStyle("-fx-font-size: " + zoom + "px;");
    }

    public static void main(String[] args) {
        launch(args);
    }
}