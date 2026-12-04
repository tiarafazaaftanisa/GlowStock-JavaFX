package glowstock;

import glowstock.ui.MainView;
import java.io.File;
import java.net.URL;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

// JavaFX GUI: titik masuk aplikasi GlowStock
public class Main extends Application {

    private static final String CSS_RESOURCE = "/glowstock/ui/style.css";
    private static final String CSS_FALLBACK = "src/glowstock/ui/style.css";

    @Override
    public void start(Stage stage) {
        MainView mainView = new MainView(stage);
        Scene scene = new Scene(mainView.getRoot(), 1260, 760);

        String css = cariStylesheet();
        if (css != null) {
            scene.getStylesheets().add(css);
        } else {
            System.err.println("Peringatan: style.css tidak ditemukan, memakai tampilan default.");
        }

        stage.setTitle("GlowStock — Skincare Supplier Restock Manager");
        stage.setScene(scene);
        stage.setMinWidth(1040);
        stage.setMinHeight(640);
        stage.setResizable(true);
        stage.show();
    }

    // Memuat style.css dari classpath; fallback ke path file sumber (javac manual / IDE)
    private String cariStylesheet() {
        URL url = getClass().getResource(CSS_RESOURCE);
        if (url != null) {
            return url.toExternalForm();
        }
        File file = new File(CSS_FALLBACK);
        if (file.exists()) {
            return file.toURI().toString();
        }
        return null;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
