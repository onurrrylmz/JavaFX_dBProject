package database;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
public void start(Stage primaryStage) throws Exception {
    
    java.net.URL fxmlLocation = getClass().getResource("/database/db_browser.fxml");
    
    if (fxmlLocation == null) {
        throw new RuntimeException("HATA: fxml dosyası bulunamadı! Lütfen src/database klasöründe olduğunu kontrol edin.");
    }
    
    Parent root = FXMLLoader.load(fxmlLocation);
    primaryStage.setTitle("Project 4: Java Database Browser");
    primaryStage.setScene(new Scene(root, 950, 650));
    primaryStage.show();
}

    public static void main(String[] args) {
        launch(args);
    }
}