package database;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.sql.*;
import java.util.ArrayList;

public class DBBrowserController {

    @FXML private Label lblStatus;
    @FXML private ListView<String> tableListView;
    @FXML private TableView<ObservableList<String>> contentTableView;
    @FXML private TextArea txtQuery;
    @FXML private HBox inputContainer;
    @FXML private Button btnDoIt;

    private Connection connection;
    private ArrayList<TextField> dynamicTextFields = new ArrayList<>();
    private String selectedTable;

    private boolean isUpdateMode = false;
    private String originalIdForUpdate = null;

    @FXML
    public void handleConnect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection("jdbc:mysql://localhost:3307/courseregistration", "root", "");
            lblStatus.setText("Connected");
            lblStatus.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");

            DatabaseMetaData dbMetaData = connection.getMetaData();
            ResultSet rs = dbMetaData.getTables(null, null, null, new String[]{"TABLE"});
            ObservableList<String> tables = FXCollections.observableArrayList();
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME"));
            }
            tableListView.setItems(tables);
        } catch (Exception e) {
            lblStatus.setText("Connection Error: " + e.getMessage());
        }
    }

    @FXML
    public void handleDisplayContents() {
        selectedTable = tableListView.getSelectionModel().getSelectedItem();
        if (selectedTable != null) {
            loadData("SELECT * FROM " + selectedTable);
            setupInputs();
            btnDoIt.setVisible(false);
            lblStatus.setText("Showing contents of " + selectedTable);
        }
    }

    private void loadData(String sql) {
        contentTableView.getColumns().clear();
        contentTableView.getItems().clear();
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();

            for (int i = 0; i < colCount; i++) {
                final int j = i;
                TableColumn<ObservableList<String>, String> col = new TableColumn<>(meta.getColumnName(i + 1));
                col.setCellValueFactory(param -> new SimpleStringProperty(param.getValue().get(j)));
                contentTableView.getColumns().add(col);
            }

            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= colCount; i++) {
                    row.add(rs.getString(i));
                }
                data.add(row);
            }
            contentTableView.setItems(data);
        } catch (SQLException e) {
            lblStatus.setText("Error loading data");
        }
    }

    private void setupInputs() {
        inputContainer.getChildren().clear();
        dynamicTextFields.clear();

        if (contentTableView.getColumns().isEmpty()) return;

        for (TableColumn col : contentTableView.getColumns()) {
            TextField tf = new TextField();
            tf.setPromptText(col.getText());
            tf.setPrefWidth(100);
            dynamicTextFields.add(tf);
            inputContainer.getChildren().add(tf);
        }
        inputContainer.getChildren().add(btnDoIt);
    }

    @FXML
    public void handleAddNew() {
        if (selectedTable == null) {
            lblStatus.setText("Please select a table and click Display Contents first.");
            return;
        }

        isUpdateMode = false;
        btnDoIt.setText("Insert");
        btnDoIt.setVisible(true);

        for (TextField tf : dynamicTextFields) tf.clear();
        lblStatus.setText("Enter data fields and click Insert");
    }

    @FXML
    public void handleUpdateSelected() {
        ObservableList<String> selectedRow = contentTableView.getSelectionModel().getSelectedItem();
        if (selectedRow != null) {
            isUpdateMode = true;
            btnDoIt.setText("Update");
            btnDoIt.setVisible(true);

            for (int i = 0; i < selectedRow.size(); i++) {
                if (i < dynamicTextFields.size()) {
                    dynamicTextFields.get(i).setText(selectedRow.get(i));
                }
            }
            originalIdForUpdate = selectedRow.get(0);
            lblStatus.setText("Modify fields and click Update");
        } else {
            lblStatus.setText("Please select a row first!");
        }
    }

    @FXML
    public void handleDeleteSelected() {
        ObservableList<String> selectedRow = contentTableView.getSelectionModel().getSelectedItem();
        if (selectedRow != null) {
            try {
                String pkColName = contentTableView.getColumns().get(0).getText();
                String sql = "DELETE FROM " + selectedTable + " WHERE " + pkColName + " = ?";

                PreparedStatement pstmt = connection.prepareStatement(sql);
                pstmt.setString(1, selectedRow.get(0));
                pstmt.executeUpdate();

                handleDisplayContents();
                lblStatus.setText("Row deleted successfully");
            } catch (SQLException e) {
                lblStatus.setText("Delete failed: " + e.getMessage());
            }
        } else {
            lblStatus.setText("Please select a row to delete!");
        }
    }

    @FXML
    public void handleDoIt() {
        if (isUpdateMode) {
            performUpdate();
        } else {
            performInsert();
        }
    }

    private void performInsert() {
        try {
            StringBuilder questions = new StringBuilder();
            for (int i = 0; i < dynamicTextFields.size(); i++) {
                questions.append("?");
                if (i < dynamicTextFields.size() - 1) questions.append(",");
            }

            String sql = "INSERT INTO " + selectedTable + " VALUES (" + questions + ")";
            PreparedStatement pstmt = connection.prepareStatement(sql);

            for (int i = 0; i < dynamicTextFields.size(); i++) {
                pstmt.setString(i + 1, dynamicTextFields.get(i).getText());
            }

            pstmt.executeUpdate();
            handleDisplayContents();
            lblStatus.setText("New record added!");
        } catch (SQLException e) {
            lblStatus.setText("Insert failed: " + e.getMessage());
        }
    }

    private void performUpdate() {
        try {
            StringBuilder sqlBuilder = new StringBuilder("UPDATE " + selectedTable + " SET ");
            ObservableList<TableColumn<ObservableList<String>, ?>> columns = contentTableView.getColumns();

            for (int i = 0; i < columns.size(); i++) {
                sqlBuilder.append(columns.get(i).getText()).append(" = ?");
                if (i < columns.size() - 1) sqlBuilder.append(", ");
            }

            String pkColName = columns.get(0).getText();
            sqlBuilder.append(" WHERE ").append(pkColName).append(" = ?");

            PreparedStatement pstmt = connection.prepareStatement(sqlBuilder.toString());

            for (int i = 0; i < dynamicTextFields.size(); i++) {
                pstmt.setString(i + 1, dynamicTextFields.get(i).getText());
            }
            pstmt.setString(dynamicTextFields.size() + 1, originalIdForUpdate);

            pstmt.executeUpdate();
            handleDisplayContents();
            lblStatus.setText("Record updated!");
        } catch (SQLException e) {
            lblStatus.setText("Update failed: " + e.getMessage());
        }
    }

    @FXML
    public void handleExecuteQuery() {
        String query = txtQuery.getText().trim();
        if (query.isEmpty()) return;

        if (query.toUpperCase().startsWith("SELECT")) {
            loadData(query);
            lblStatus.setText("Query executed.");
        } else {
            try (Statement stmt = connection.createStatement()) {
                int affected = stmt.executeUpdate(query);
                lblStatus.setText("Query executed. Rows affected: " + affected);
                if (selectedTable != null) handleDisplayContents();
            } catch (SQLException e) {
                lblStatus.setText("Query Error: " + e.getMessage());
            }
        }
    }
}