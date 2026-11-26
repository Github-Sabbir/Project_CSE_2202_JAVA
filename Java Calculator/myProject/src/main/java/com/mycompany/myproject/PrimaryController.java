package com.mycompany.myproject;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;

public class PrimaryController {

    @FXML private VBox rootPane;
    @FXML private Label expressionLabel;
    @FXML private Label displayLabel;
    @FXML private Button copyButton;
    @FXML private GridPane keypadGrid;

    private String currentInput = "0";
    private String previousInput = "";
    private String operator = null;
    private boolean shouldResetScreen = false;
    private boolean isError = false;

    private final Map<String, Button> keyButtonMap = new HashMap<>();

    @FXML
    public void initialize() {
        for (Node node : keypadGrid.getChildren()) {
            if (node instanceof Button) {
                Button btn = (Button) node;
                keyButtonMap.put(btn.getText(), btn);
                setupHoverEffect(btn);
            }
        }
        setupCopyHover();

        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                attachKeyFilter(newScene);
            }
        });
    }

    private void setupHoverEffect(Button btn) {
        String text = btn.getText();
        String baseBg, hoverBg, textColor;
        if ("=".equals(text)) {
            baseBg = "#10b981";
            hoverBg = "#059669";
            textColor = "#ffffff";
        } else if ("÷×−+".contains(text)) {
            baseBg = "#f59e0b";
            hoverBg = "#d97706";
            textColor = "#ffffff";
        } else if ("AC".equals(text) || "DEL".equals(text) || "%".equals(text)) {
            baseBg = "#3f3f46";
            hoverBg = "#52525b";
            textColor = "#f4f4f5";
        } else {
            baseBg = "#27272a";
            hoverBg = "#3f3f46";
            textColor = "#ffffff";
        }

        String defaultStyle = String.format(
                "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 20px; -fx-font-weight: bold; -fx-background-radius: 16; -fx-cursor: hand;",
                baseBg, textColor
        );
        String hoverStyle = String.format(
                "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 20px; -fx-font-weight: bold; -fx-background-radius: 16; -fx-cursor: hand;",
                hoverBg, textColor
        );

        btn.setStyle(defaultStyle);
        btn.setOnMouseEntered(e -> btn.setStyle(hoverStyle));
        btn.setOnMouseExited(e -> btn.setStyle(defaultStyle));
    }

    private void setupCopyHover() {
        String base = "-fx-background-color: #27272a; -fx-text-fill: #d4d4d8; -fx-font-size: 11px; -fx-background-radius: 8; -fx-padding: 3 8 3 8; -fx-cursor: hand;";
        String hover = "-fx-background-color: #3f3f46; -fx-text-fill: #ffffff; -fx-font-size: 11px; -fx-background-radius: 8; -fx-padding: 3 8 3 8; -fx-cursor: hand;";
        copyButton.setStyle(base);
        copyButton.setOnMouseEntered(e -> copyButton.setStyle(hover));
        copyButton.setOnMouseExited(e -> copyButton.setStyle(base));
    }

    private void attachKeyFilter(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            KeyCode code = event.getCode();
            String text = event.getText();
            String mappedKey = null;

            if (code.isDigitKey() && !event.isShiftDown()) {
                mappedKey = text;
            } else if (code == KeyCode.PERIOD || code == KeyCode.DECIMAL) {
                mappedKey = ".";
            } else if ("+".equals(text) || code == KeyCode.ADD) {
                mappedKey = "+";
            } else if ("-".equals(text) || code == KeyCode.SUBTRACT) {
                mappedKey = "−";
            } else if ("*".equals(text) || code == KeyCode.MULTIPLY) {
                mappedKey = "×";
            } else if ("/".equals(text) || code == KeyCode.DIVIDE) {
                mappedKey = "÷";
            } else if ("%".equals(text)) {
                mappedKey = "%";
            } else if (code == KeyCode.ENTER || "=".equals(text)) {
                mappedKey = "=";
            } else if (code == KeyCode.BACK_SPACE) {
                mappedKey = "DEL";
            } else if (code == KeyCode.ESCAPE) {
                mappedKey = "AC";
            }

            if (mappedKey != null) {
                event.consume();
                Button btn = keyButtonMap.get(mappedKey);
                if (btn != null) {
                    btn.fire();
                }
            }
        });
    }

    @FXML
    private void handleButtonAction(ActionEvent event) {
        if (!(event.getSource() instanceof Button)) return;
        Button btn = (Button) event.getSource();
        handleInput(btn.getText());
    }

    @FXML
    private void handleCopy() {
        ClipboardContent content = new ClipboardContent();
        content.putString(displayLabel.getText().replace(",", ""));
        Clipboard.getSystemClipboard().setContent(content);

        copyButton.setText("Copied!");
        new Thread(() -> {
            try {
                Thread.sleep(1200);
                Platform.runLater(() -> copyButton.setText("Copy"));
            } catch (InterruptedException ignored) {}
        }).start();
    }

    private void handleInput(String input) {
        if (isError && !"AC".equals(input)) {
            clearAll();
        }

        switch (input) {
            case "AC":
                clearAll();
                break;
            case "DEL":
                deleteLast();
                break;
            case "+/-":
                toggleSign();
                break;
            case "%":
                applyPercentage();
                break;
            case ".":
                appendDecimal();
                break;
            case "+":
            case "−":
            case "×":
            case "÷":
                chooseOperator(input);
                break;
            case "=":
                evaluate();
                break;
            default:
                appendNumber(input);
                break;
        }
    }

    private void appendNumber(String digit) {
        if (shouldResetScreen) {
            currentInput = digit;
            shouldResetScreen = false;
        } else if ("0".equals(currentInput)) {
            currentInput = digit;
        } else if (currentInput.replace("-", "").replace(".", "").length() < 15) {
            currentInput += digit;
        }
        updateDisplay();
    }

    private void appendDecimal() {
        if (shouldResetScreen) {
            currentInput = "0.";
            shouldResetScreen = false;
        } else if (!currentInput.contains(".")) {
            currentInput += ".";
        }
        updateDisplay();
    }

    private void deleteLast() {
        if (shouldResetScreen) return;
        if (currentInput.length() > 1) {
            currentInput = currentInput.substring(0, currentInput.length() - 1);
            if ("-".equals(currentInput)) currentInput = "0";
        } else {
            currentInput = "0";
        }
        updateDisplay();
    }

    private void toggleSign() {
        if ("0".equals(currentInput)) return;
        currentInput = currentInput.startsWith("-")
                ? currentInput.substring(1)
                : "-" + currentInput;
        updateDisplay();
    }

    private void applyPercentage() {
        try {
            BigDecimal val = new BigDecimal(currentInput);
            BigDecimal result = val.divide(BigDecimal.valueOf(100), MathContext.DECIMAL64);
            currentInput = result.stripTrailingZeros().toPlainString();
            updateDisplay();
        } catch (NumberFormatException ignored) {}
    }

    private void chooseOperator(String op) {
        if (operator != null && !shouldResetScreen) {
            evaluate();
            if (isError) return;
        }
        previousInput = currentInput;
        operator = op;
        shouldResetScreen = true;
        expressionLabel.setText(formatNumber(previousInput) + " " + operator);
    }

    private void evaluate() {
        if (operator == null || shouldResetScreen) return;

        try {
            BigDecimal a = new BigDecimal(previousInput);
            BigDecimal b = new BigDecimal(currentInput);
            BigDecimal result;

            switch (operator) {
                case "+":
                    result = a.add(b, MathContext.DECIMAL64);
                    break;
                case "−":
                    result = a.subtract(b, MathContext.DECIMAL64);
                    break;
                case "×":
                    result = a.multiply(b, MathContext.DECIMAL64);
                    break;
                case "÷":
                    if (b.compareTo(BigDecimal.ZERO) == 0) {
                        triggerError("Cannot divide by 0");
                        return;
                    }
                    result = a.divide(b, 10, RoundingMode.HALF_UP);
                    break;
                default:
                    return;
            }

            expressionLabel.setText(formatNumber(previousInput) + " " + operator + " " + formatNumber(currentInput) + " =");
            currentInput = result.stripTrailingZeros().toPlainString();
            operator = null;
            shouldResetScreen = true;
            updateDisplay();
        } catch (Exception e) {
            triggerError("Error");
        }
    }

    private void triggerError(String message) {
        isError = true;
        currentInput = "0";
        previousInput = "";
        operator = null;
        displayLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 26px; -fx-font-weight: bold;");
        displayLabel.setText(message);
    }

    private void clearAll() {
        currentInput = "0";
        previousInput = "";
        operator = null;
        shouldResetScreen = false;
        isError = false;
        expressionLabel.setText("");
        updateDisplay();
    }

    private void updateDisplay() {
        String formatted = formatNumber(currentInput);
        int fontSize = formatted.length() > 14 ? 24 : (formatted.length() > 10 ? 30 : 40);
        displayLabel.setStyle(String.format(
                "-fx-text-fill: #ffffff; -fx-font-size: %dpx; -fx-font-weight: bold;",
                fontSize
        ));
        displayLabel.setText(formatted);
    }

    private String formatNumber(String raw) {
        if (raw == null || raw.isEmpty()) return "0";
        try {
            boolean endsWithDot = raw.endsWith(".");
            String[] parts = raw.split("\\.");
            BigDecimal integerPart = new BigDecimal(parts[0]);
            DecimalFormat formatter = new DecimalFormat("#,##0");
            String formattedInt = formatter.format(integerPart);

            if (endsWithDot) {
                return formattedInt + ".";
            } else if (parts.length > 1) {
                return formattedInt + "." + parts[1];
            }
            return formattedInt;
        } catch (NumberFormatException e) {
            return raw;
        }
    }
}
