package com.fittrack.ui;

import com.fittrack.repository.DatabaseManager;
import com.fittrack.repository.SubscriptionRepository;
import com.fittrack.service.SubscriptionService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.sql.SQLException;

/**
 * JavaFX приложение FitTrack — графичен интерфейс за управление на абонаменти.
 * Стартира се с: mvn javafx:run
 */
public class FitTrackApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        DatabaseManager db = new DatabaseManager();
        try {
            db.initSchema();
        } catch (SQLException e) {
            MainView.showError("Грешка при инициализация на базата данни",
                    "Провери дали MySQL сървърът работи на localhost:3306.\n" + e.getMessage());
        }
        SubscriptionService service = new SubscriptionService(new SubscriptionRepository(db));

        MainView view = new MainView(service);
        Scene scene = new Scene(view.getRoot(), 1440, 900);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        primaryStage.setTitle("FitTrack — управление на абонаменти");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(750);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
