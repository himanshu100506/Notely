package com.notely.controller;

import com.notely.service.AuthService;
import com.notely.service.AuthValidator;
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

public class SignUpView {
    private final Stage stage;
    private final AuthService auth = new AuthService();
    private final TextField username = new TextField();
    private final TextField email = new TextField();
    private final PasswordFieldControl password = new PasswordFieldControl("Create a password");
    private final PasswordFieldControl confirmation = new PasswordFieldControl("Confirm your password");
    private final Label error = new Label();
    private final Label passwordHint = new Label("Use at least 8 characters");
    private final Button create = new Button("Create account");

    public SignUpView(Stage stage) { this.stage = stage; }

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
        VBox content = new VBox(12);
        content.getStyleClass().add("auth-card-content");
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(32));
        card.getChildren().addAll(cardSurface, content);

        Label title = new Label("Create your account");
        title.getStyleClass().add("auth-title");
        Label subtitle = new Label("Your personal knowledge base");
        subtitle.getStyleClass().add("auth-subtitle");
        VBox heading = new VBox(4, title, subtitle);
        username.getStyleClass().add("auth-input");
        email.getStyleClass().add("auth-input");
        username.setPromptText("Choose a username");
        email.setPromptText("you@example.com");
        passwordHint.getStyleClass().add("password-hint");
        error.getStyleClass().add("auth-error");
        setError("");

        create.getStyleClass().addAll("button", "button-primary", "auth-submit");
        create.setMaxWidth(Double.MAX_VALUE);
        Hyperlink back = new Hyperlink("Already have an account? Sign in");
        back.getStyleClass().add("auth-link");
        back.setOnAction(event -> new LoginView(stage).show());

        password.textProperty().addListener((obs, oldValue, value) -> {
            boolean valid = value != null && value.length() >= 8;
            passwordHint.setText(valid ? "Password meets the minimum length" : "Use at least 8 characters");
            passwordHint.getStyleClass().remove("password-hint-valid");
            if (valid) passwordHint.getStyleClass().add("password-hint-valid");
        });
        Runnable submit = this::submit;
        create.setOnAction(event -> submit.run());
        username.setOnAction(event -> submit.run());
        email.setOnAction(event -> submit.run());
        password.setOnAction(submit);
        confirmation.setOnAction(submit);

        content.getChildren().addAll(heading, fieldLabel("Username"), username, fieldLabel("Email"), email,
                fieldLabel("Password"), password, passwordHint, fieldLabel("Confirm password"), confirmation, error, create, back);
        root.getChildren().add(card);
        stage.setTitle("Notely - Create account");
        stage.setMinWidth(420);
        stage.setMinHeight(680);
        Scene scene = new Scene(root, 520, 740);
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
        if (create.isDisabled()) return;
        String problem = AuthValidator.validate(username.getText(), email.getText(), password.getText(), confirmation.getText());
        if (problem != null) { setError(problem); return; }
        setError("");
        create.setDisable(true);
        username.setDisable(true); email.setDisable(true); password.setInputsDisabled(true); confirmation.setInputsDisabled(true);
        create.setText("Creating account...");
        Task<Void> task = new Task<>() {
            @Override protected Void call() throws Exception {
                auth.register(username.getText(), email.getText(), password.getText(), confirmation.getText());
                return null;
            }
            @Override protected void succeeded() { openMain(); }
            @Override protected void failed() {
                username.setDisable(false); email.setDisable(false); password.setInputsDisabled(false); confirmation.setInputsDisabled(false);
                create.setDisable(false); create.setText("Create account");
                Throwable failure = getException();
                setError(failure instanceof IllegalArgumentException ? failure.getMessage() : "Unable to create account. Please try again.");
            }
        };
        Thread worker = new Thread(task, "notely-signup");
        worker.setDaemon(true);
        worker.start();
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
