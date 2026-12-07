package logguard;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        DashboardController controller = new DashboardController(stage);
        Scene scene = new Scene(controller.buildView(), 1320, 800);
        Theme.apply(scene);

        int[] sizes = {16, 24, 32, 48, 64, 128, 256};
        stage.getIcons().clear();
        for (int size : sizes) {
            stage.getIcons().add(AppIcon.createPortable(size));
        }

        stage.setTitle("LogGuard - Log Analyzer & Intrusion Detector");
        stage.setMinWidth(1050);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}