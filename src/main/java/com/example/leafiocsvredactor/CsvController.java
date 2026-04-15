package com.example.leafiocsvredactor;

import java.nio.file.Files;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;


public class CsvController {
    @FXML
    private Button buttoApply;

    @FXML
    private TextField fileReaderTF;

    @FXML
    protected void onApplyButtonClick() {
        String raw = fileReaderTF.getText();
        String pathStr = raw == null ? "" : raw.trim();

        if (pathStr.isEmpty()) {
            show(Alert.AlertType.WARNING, "enter file path (.csv / .xlsx / .xls).");
            return;
        }

        Path inPath = Path.of(pathStr);
        if (!Files.exists(inPath)) {
            show(Alert.AlertType.ERROR, "not found:\n" + inPath.toAbsolutePath());
            return;
        }

        String lower = pathStr.toLowerCase();
        try {
            Path out;
            if (lower.endsWith(".csv")) {
                // CSV
                out = CsvCleaner.cleanCsvFromPath(pathStr, StandardCharsets.UTF_8);
            } else if (lower.endsWith(".xlsx")) {
                // Большие XLSX
                out = LargeExcelCleaner.cleanLargeExcel(pathStr);
            } else if (lower.endsWith(".xls")) {
                // Старый бинарный XLS
                out = CsvCleaner.cleanExcelFromPath(pathStr,1 );
            } else {
                show(Alert.AlertType.ERROR, "Wrong file format, try .csv / .xlsx / .xls");
                return;
            }

            show(Alert.AlertType.INFORMATION, "Done!\nSaved as:\n" + out.toAbsolutePath());

        } catch (org.apache.poi.EncryptedDocumentException e) {
            show(Alert.AlertType.ERROR, "File may be protected with password.");
        } catch (Exception e) {
            show(Alert.AlertType.ERROR, "Compilation error:\n" + e.getMessage());
            e.printStackTrace();
        }
    }
    @FXML
    protected String onWriting(){
        onApplyButtonClick();
        return "";
    }
    private void show(Alert.AlertType type, String msg) {
        String message = msg;
        Alert a = new Alert(type);
        a.setHeaderText(null);
        a.setTitle("CSV/Excel Cleaner");
        a.setContentText(message);
        a.showAndWait();
    }
}
