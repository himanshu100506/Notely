package com.notely.controller;

import com.notely.service.AuthService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginView {
    private final Stage stage;
    private final AuthService auth = new AuthService();
    private final Label error = new Label();
    private final TextField username = new TextField();
    private final PasswordFieldControl password = new PasswordFieldControl("Enter your password");
    private final Button login = new Button("Sign in");

    public LoginView(Stage stage) { this.stage = stage; }

    public void show() {
        StackPane root = new StackPane();
        root.getStyleClass().add("auth-root");

        StackPane card = new StackPane();
        card.getStyleClass().add("auth-card");
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setPrefWidth(400);
        Region cardSurface = new Region();
        cardSurface.getStyleClass().add("auth-card-surface");
        cardSurface.setMouseTransparent(true);
        VBox content = new VBox(14);
        content.getStyleClass().add("auth-card-content");
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(32));
        card.getChildren().addAll(cardSurface, content);

        Label title = new Label("Notely");
        title.getStyleClass().add("auth-title");
        Label subtitle = new Label("Your personal knowledge base");
        subtitle.getStyleClass().add("auth-subtitle");
        VBox heading = new VBox(4, title, subtitle);
        heading.getStyleClass().add("auth-heading");

        username.getStyleClass().add("auth-input");
        username.setPromptText("Your username");
        Label usernameLabel = fieldLabel("Username");
        Label passwordLabel = fieldLabel("Password");
        error.getStyleClass().add("auth-error");
        setError("");

        login.getStyleClass().addAll("button", "button-primary", "auth-submit");
        login.setMaxWidth(Double.MAX_VALUE);
        Hyperlink signup = new Hyperlink("Create an account");
        signup.getStyleClass().add("auth-link");
        signup.setOnAction(event -> new SignUpView(stage).show());

        Runnable submit = this::submit;
        login.setOnAction(event -> submit.run());
        username.setOnAction(event -> submit.run());
        password.setOnAction(submit);

        content.getChildren().addAll(heading, usernameLabel, username, passwordLabel, password, error, login, signup);
        root.getChildren().add(card);
        stage.setTitle("Notely - Sign in");
        stage.setMinWidth(420);
        stage.setMinHeight(520);
        Scene scene = new Scene(root, 520, 580);
        SettingsController.installSceneStylesheets(scene, SettingsController.readSavedThemePreference());
        stage.setScene(scene);
        stage.show();
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("auth-field-label");
        return label;
    }

    private void submit() {
        if (login.isDisabled()) return;
        setError("");
        login.setDisable(true);
        password.setInputsDisabled(true);
        username.setDisable(true);
        login.setText("Signing in...");
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() throws Exception {
                return auth.login(username.getText(), password.getText()).isPresent();
            }
            @Override protected void succeeded() {
                if (getValue()) openMain();
                else finishWithError("Invalid username or password.");
            }
            @Override protected void failed() { finishWithError("Unable to log in. Please try again."); }
        };
        Thread worker = new Thread(task, "notely-login");
        worker.setDaemon(true);
        worker.start();
    }

    private void finishWithError(String message) {
        login.setDisable(false);
        username.setDisable(false);
        password.setInputsDisabled(false);
        login.setText("Sign in");
        setError(message);
    }

    private void setError(String message) {
        error.setText(message);
        boolean visible = message != null && !message.isBlank();
        error.setVisible(visible);
        error.setManaged(visible);
    }

    private void openMain() {
        MainController controller = new MainController();
        controller.initialize();
        Scene scene = new Scene(controller.getRoot(), 1000, 650);
        scene.getStylesheets().add(getClass().getResource("/com/notely/css/style.css").toExternalForm());
        stage.setTitle("Notely - Personal Knowledge Base");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        controller.applyStartupTheme();
    }
}
