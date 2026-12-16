package com.notely.controller;

import com.notely.model.Folder;
import com.notely.model.Note;
import com.notely.model.Tag;
import com.notely.service.FolderService;
import com.notely.service.NoteService;
import com.notely.service.TagService;
import com.notely.util.Icons;
import com.notely.service.Session;
import javafx.stage.Window;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.event.ActionEvent;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.time.Instant;

import java.sql.SQLException;
import java.util.List;

public class MainController {

    private final NoteService noteService = new NoteService();
    private final FolderService folderService = new FolderService();
    private final TagService tagService = new TagService();

    private BorderPane root;
    private StackPane contentArea;
    private VBox folderList;
    private VBox tagList;
    private VBox navBox;

    private HomeController homeController;
    private AllPagesController allPagesController;
    private NoteEditorController noteEditorController;
    private SettingsController settingsController;

    private String activeNav = "home";
    private Integer activeFolderId;
    private int privateUnlockFailures;
    private Instant privateUnlockBlockedUntil;
    private javafx.animation.PauseTransition privateLockTimer;

    public BorderPane getRoot() { return root; }
    public NoteService getNoteService() { return noteService; }
    public FolderService getFolderService() { return folderService; }
    public TagService getTagService() { return tagService; }

    public void initialize() {
        root = new BorderPane();
        root.getStyleClass().add("root-pane");

        contentArea = new StackPane();
        contentArea.getStyleClass().add("content-area");
        contentArea.setFocusTraversable(true);
        root.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) Platform.runLater(contentArea::requestFocus);
        });

        VBox sidebar = buildSidebar();
        root.setLeft(sidebar);
        root.setCenter(contentArea);

        homeController = new HomeController(this);
        allPagesController = new AllPagesController(this);
        settingsController = new SettingsController(this);

        showHome();
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setSpacing(0);

        Label brand = new Label("Notely");
        brand.getStyleClass().add("sidebar-brand");

        TextField searchField = new TextField();
        searchField.setPromptText("Search...");
        searchField.getStyleClass().add("sidebar-search-input");
        searchField.setFocusTraversable(true);
        Region searchIcon = Icons.icon(Icons.SEARCH, 18);
        searchIcon.getStyleClass().add("sidebar-search-icon");
        HBox searchContainer = new HBox(8, searchIcon, searchField);
        searchContainer.setAlignment(Pos.CENTER_LEFT);
        searchContainer.getStyleClass().add("sidebar-search-container");
        searchField.focusedProperty().addListener((observable, wasFocused, focused) -> {
            searchContainer.getStyleClass().remove("sidebar-search-focused");
            if (focused) searchContainer.getStyleClass().add("sidebar-search-focused");
        });
        HBox searchBox = new HBox(searchContainer);
        searchBox.setPadding(new Insets(0, 12, 8, 12));
        HBox.setHgrow(searchContainer, Priority.ALWAYS);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        searchField.setOnAction(e -> {
            String query = searchField.getText().trim();
            if (!query.isEmpty()) {
                showSearchResults(query);
            }
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.trim().isEmpty()) {
                // If cleared, go back to current view
            }
        });

        navBox = new VBox(2);
        navBox.setPadding(new Insets(8, 0, 0, 0));
        navBox.getChildren().addAll(
                createNavItem("Home", Icons.HOME, "home"),
                createNavItem("All Pages", Icons.DOCUMENT, "allpages"),
                createNavItem("Favorites", Icons.STAR, "favorites"),
                createNavItem("Private Pages", Icons.LOCK, "private")
        );

        Label foldersHeader = new Label("FOLDERS");
        foldersHeader.getStyleClass().add("sidebar-section-header");
        foldersHeader.setAccessibleText("Folders");

        HBox foldersHeaderRow = new HBox();
        foldersHeaderRow.setAlignment(Pos.CENTER_LEFT);
        foldersHeaderRow.getChildren().add(foldersHeader);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button addFolderBtn = new Button();
        addFolderBtn.setGraphic(Icons.icon(Icons.PLUS, 12));
        addFolderBtn.setTooltip(new Tooltip("New folder"));
        addFolderBtn.setAccessibleText("New folder");
        addFolderBtn.getStyleClass().addAll("button-ghost", "sidebar-add-button");
        addFolderBtn.setOnAction(e -> promptCreateFolder());
        foldersHeaderRow.getChildren().addAll(spacer, addFolderBtn);
        foldersHeaderRow.setPadding(new Insets(16, 12, 4, 16));

        folderList = new VBox(0);

        Label tagsHeader = new Label("TAGS");
        tagsHeader.getStyleClass().add("sidebar-section-header");
        tagsHeader.setAccessibleText("Tags");

        HBox tagsHeaderRow = new HBox();
        tagsHeaderRow.setAlignment(Pos.CENTER_LEFT);
        tagsHeaderRow.getChildren().add(tagsHeader);
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);
        Button addTagBtn = new Button();
        addTagBtn.setGraphic(Icons.icon(Icons.PLUS, 12));
        addTagBtn.setTooltip(new Tooltip("New tag"));
        addTagBtn.setAccessibleText("New tag");
        addTagBtn.getStyleClass().addAll("button-ghost", "sidebar-add-button");
        addTagBtn.setOnAction(e -> promptCreateTag());
        tagsHeaderRow.getChildren().addAll(spacer2, addTagBtn);
        tagsHeaderRow.setPadding(new Insets(16, 12, 4, 16));

        tagList = new VBox(0);

        HBox settingsItem = createNavItem("Settings", Icons.SETTINGS, "settings");
        HBox userChip = buildUserChip();
        VBox sidebarBottom = new VBox(6, settingsItem, userChip);
        sidebarBottom.getStyleClass().add("sidebar-bottom");

        ScrollPane scrollContent = new ScrollPane();
        VBox scrollInner = new VBox();
        scrollInner.getChildren().addAll(
                navBox,
                foldersHeaderRow, folderList,
                tagsHeaderRow, tagList
        );
        scrollContent.setContent(scrollInner);
        scrollContent.setFitToWidth(true);
        scrollContent.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollContent.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollContent.getStyleClass().add("sidebar-scroll");
        VBox.setVgrow(scrollContent, Priority.ALWAYS);

        sidebar.getChildren().addAll(brand, searchBox, scrollContent, sidebarBottom);

        refreshSidebar();
        return sidebar;
    }

    private HBox buildUserChip() {
        String username = Session.getInstance().getUsername() == null ? "User" : Session.getInstance().getUsername();
        Label avatar = new Label(username.substring(0, 1).toUpperCase(java.util.Locale.ROOT));
        avatar.getStyleClass().add("user-avatar");
        Label name = new Label(username);
        name.getStyleClass().add("user-chip-name");
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Button logoutButton = new Button();
        logoutButton.getStyleClass().add("user-chip-logout");
        logoutButton.setGraphic(Icons.icon(Icons.LOGOUT, 16));
        logoutButton.setTooltip(new Tooltip("Log out"));
        logoutButton.setAccessibleText("Log out");
        logoutButton.setOnAction(event -> logout());
        HBox chip = new HBox(10, avatar, name, logoutButton);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("sidebar-user-chip");
        return chip;
    }

    private HBox createNavItem(String text, String iconPath, String navId) {
        HBox item = new HBox(10);
        item.getStyleClass().add("nav-item");
        item.setAlignment(Pos.CENTER_LEFT);

        Region icon = Icons.icon(iconPath, 18);
        Label label = new Label(text);

        item.getChildren().addAll(icon, label);
        item.setOnMouseClicked(e -> navigateTo(navId));

        return item;
    }

    private void setActiveNavStyle(String navId) {
        activeNav = navId;
        for (Node child : navBox.getChildren()) {
            if (child instanceof HBox hbox) {
                hbox.getStyleClass().remove("nav-item-active");
            }
        }
        String[] navIds = {"home", "allpages", "favorites", "private"};
        for (int i = 0; i < navIds.length && i < navBox.getChildren().size(); i++) {
            if (navIds[i].equals(navId)) {
                navBox.getChildren().get(i).getStyleClass().add("nav-item-active");
            }
        }
    }

    public void navigateTo(String navId) {
        if ("private".equals(navId)) {
            showPrivateNotes();
            return;
        }
        activeFolderId = null;
        setActiveNavStyle(navId);
        switch (navId) {
            case "home" -> showHome();
            case "allpages" -> showAllPages();
            case "favorites" -> showFavorites();
            case "settings" -> showSettings();
        }
    }

    public void showHome() {
        activeFolderId = null;
        setActiveNavStyle("home");
        contentArea.getChildren().setAll(homeController.getView());
        homeController.refresh();
    }

    public void showAllPages() {
        activeFolderId = null;
        setActiveNavStyle("allpages");
        contentArea.getChildren().setAll(allPagesController.getView());
        allPagesController.refresh();
    }

    private void showPrivateNotes() {
        runAfterPrivateUnlock(() -> {
            activeFolderId = null;
            setActiveNavStyle("private");
            contentArea.getChildren().setAll(allPagesController.getView());
            allPagesController.showPrivateNotes();
        });
    }

    public void runAfterPrivateUnlock(Runnable unlockedAction) {
        if (Session.getInstance().isPrivateUnlocked()) {
            unlockedAction.run();
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Unlock Private Pages");
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
        DialogPane pane = dialog.getDialogPane();
        pane.getStyleClass().add("private-unlock-dialog");
        ButtonType unlockType = new ButtonType("Unlock", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().addAll(unlockType, cancelType);

        PasswordFieldControl password = new PasswordFieldControl("Account password");
        password.getStyleClass().add("private-unlock-password");
        Label error = new Label("Incorrect password.");
        error.getStyleClass().add("private-unlock-error");
        error.setVisible(false);
        error.setManaged(false);
        Label cooldownText = new Label();
        cooldownText.getStyleClass().add("private-unlock-countdown");
        Label dialogTitle = new Label("Unlock Private Pages");
        dialogTitle.getStyleClass().add("private-unlock-title");
        VBox content = new VBox(12, dialogTitle, new Label("Enter your account password to view private notes."), password, error, cooldownText);
        content.getStyleClass().add("private-unlock-content");
        pane.setContent(content);
        Button unlockButton = (Button) pane.lookupButton(unlockType);
        Button cancelButton = (Button) pane.lookupButton(cancelType);
        unlockButton.getStyleClass().addAll("button-primary", "private-unlock-submit");
        cancelButton.getStyleClass().add("button-ghost");

        boolean[] verifying = {false};
        Runnable refreshCooldown = () -> {
            Instant now = Instant.now();
            if (privateUnlockBlockedUntil != null && now.isBefore(privateUnlockBlockedUntil)) {
                long seconds = Math.max(1, (java.time.Duration.between(now, privateUnlockBlockedUntil).toMillis() + 999) / 1000);
                cooldownText.setText("Try again in " + seconds + " seconds.");
                unlockButton.setText("Unlock (" + seconds + "s)");
                unlockButton.setDisable(true);
            } else {
                if (privateUnlockBlockedUntil != null) {
                    privateUnlockBlockedUntil = null;
                    privateUnlockFailures = 0;
                }
                cooldownText.setText("");
                unlockButton.setText("Unlock");
                unlockButton.setDisable(verifying[0]);
            }
        };
        Timeline cooldownTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> refreshCooldown.run()));
        cooldownTimer.setCycleCount(Timeline.INDEFINITE);

        Runnable attemptUnlock = () -> {
            refreshCooldown.run();
            if (unlockButton.isDisabled() || verifying[0]) return;
            error.setVisible(false);
            error.setManaged(false);
            verifying[0] = true;
            refreshCooldown.run();
            password.setInputsDisabled(true);
            long userId = Session.getInstance().requireUserId();
            String enteredPassword = password.getText();
            Task<Boolean> task = new Task<>() {
                @Override protected Boolean call() throws Exception {
                    return new com.notely.service.AuthService().verifyPassword(userId, enteredPassword);
                }
            };
            task.setOnSucceeded(event -> {
                verifying[0] = false;
                password.setInputsDisabled(false);
                if (task.getValue()) {
                    privateUnlockFailures = 0;
                    privateUnlockBlockedUntil = null;
                    Session.getInstance().unlockPrivatePages();
                    schedulePrivateLock();
                    cooldownTimer.stop();
                    dialog.close();
                    unlockedAction.run();
                } else {
                    error.setVisible(true);
                    error.setManaged(true);
                    privateUnlockFailures++;
                    if (privateUnlockFailures >= 5) privateUnlockBlockedUntil = Instant.now().plusSeconds(30);
                    refreshCooldown.run();
                    password.clear();
                    password.requestFocus();
                }
            });
            task.setOnFailed(event -> {
                verifying[0] = false;
                password.setInputsDisabled(false);
                error.setText("Unable to verify password. Try again.");
                error.setVisible(true);
                error.setManaged(true);
                refreshCooldown.run();
            });
            Thread worker = new Thread(task, "notely-private-unlock");
            worker.setDaemon(true);
            worker.start();
        };

        unlockButton.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            attemptUnlock.run();
        });
        password.setOnAction(attemptUnlock);
        pane.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) dialog.close();
        });
        dialog.setOnShown(event -> {
            SettingsController.installSceneStylesheets(pane.getScene(), SettingsController.readSavedThemePreference());
            refreshCooldown.run();
            cooldownTimer.play();
            password.requestFocus();
        });
        dialog.setOnHidden(event -> cooldownTimer.stop());
        dialog.showAndWait();
    }

    public void showToast(String message) {
        Label toast = new Label(message);
        toast.getStyleClass().add("private-toast");
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 24, 0));
        contentArea.getChildren().add(toast);
        javafx.animation.PauseTransition delay = new javafx.animation.PauseTransition(Duration.seconds(2.5));
        delay.setOnFinished(event -> contentArea.getChildren().remove(toast));
        delay.play();
    }

    private void logout() {
        Window window = root.getScene() == null ? null : root.getScene().getWindow();
        if (privateLockTimer != null) privateLockTimer.stop();
        Session.getInstance().logout();
        if (window instanceof javafx.stage.Stage stage) new LoginView(stage).show();
    }

    private void schedulePrivateLock() {
        if (privateLockTimer != null) privateLockTimer.stop();
        privateLockTimer = new javafx.animation.PauseTransition(Duration.minutes(10));
        privateLockTimer.setOnFinished(event -> {
            if (Session.getInstance().isPrivateUnlocked()) return;
            if ("private".equals(activeNav) || (noteEditorController != null && noteEditorController.isPrivateNote())) {
                showHome();
            }
        });
        privateLockTimer.play();
    }

    private void showFavorites() {
        activeFolderId = null;
        setActiveNavStyle("favorites");
        contentArea.getChildren().setAll(allPagesController.getView());
        allPagesController.showPinned();
    }

    private void showSettings() {
        contentArea.getChildren().setAll(settingsController.getView());
    }

    public void showNoteEditor(Note note) {
        noteEditorController = new NoteEditorController(this, note);
        contentArea.getChildren().setAll(noteEditorController.getView());
    }

    public void showFolderNotes(Folder folder) {
        activeFolderId = folder.getId();
        setActiveNavStyle("");
        contentArea.getChildren().setAll(allPagesController.getView());
        allPagesController.showFolderNotes(folder);
    }

    private void showSearchResults(String query) {
        contentArea.getChildren().setAll(allPagesController.getView());
        allPagesController.showSearchResults(query);
    }

    public void refreshSidebar() {
        Task<Void> task = new Task<>() {
            List<Folder> folders;
            List<Tag> tags;
            @Override
            protected Void call() throws SQLException {
                folders = folderService.getAllFolders();
                tags = tagService.getAllTags();
                return null;
            }
            @Override
            protected void succeeded() {
                folderList.getChildren().clear();
                for (Folder f : folders) {
                    HBox row = new HBox(8);
                    row.getStyleClass().add("nav-item");
                    if (activeFolderId != null && activeFolderId == f.getId()) row.getStyleClass().add("nav-item-active");
                    row.setAlignment(Pos.CENTER_LEFT);
                    Region icon = Icons.icon(Icons.FOLDER, 18);
                    Label label = new Label(f.getName());
                    label.getStyleClass().add("sidebar-folder-label");
                    row.getChildren().addAll(icon, label);
                    row.setOnMouseClicked(e -> showFolderNotes(f));

                    ContextMenu ctx = new ContextMenu();
                    MenuItem rename = new MenuItem("Rename");
                    rename.setOnAction(e -> promptRenameFolder(f));
                    MenuItem delete = new MenuItem("Delete");
                    delete.setOnAction(e -> confirmDeleteFolder(f));
                    ctx.getItems().addAll(rename, delete);
                    row.setOnContextMenuRequested(e ->
                            ctx.show(row, e.getScreenX(), e.getScreenY()));

                    folderList.getChildren().add(row);
                }

                tagList.getChildren().clear();
                FlowPane tagFlow = new FlowPane(6, 6);
                tagFlow.setPadding(new Insets(4, 12, 4, 16));
                for (Tag t : tags) {
                    Label pill = new Label(t.getName());
                    pill.getStyleClass().add("tag-pill");
                    tagFlow.getChildren().add(pill);
                }
                tagList.getChildren().add(tagFlow);
            }
        };
        new Thread(task).start();
    }

    private void promptCreateFolder() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New Folder");
        dialog.setHeaderText(null);
        dialog.setContentText("Folder name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                Task<Void> task = new Task<>() {
                    @Override protected Void call() throws SQLException {
                        folderService.createFolder(name);
                        return null;
                    }
                    @Override protected void succeeded() { refreshSidebar(); }
                    @Override protected void failed() { showError("Failed to create folder"); }
                };
                new Thread(task).start();
            }
        });
    }

    private void promptRenameFolder(Folder folder) {
        TextInputDialog dialog = new TextInputDialog(folder.getName());
        dialog.setTitle("Rename Folder");
        dialog.setHeaderText(null);
        dialog.setContentText("New name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                Task<Void> task = new Task<>() {
                    @Override protected Void call() throws SQLException {
                        folderService.renameFolder(folder.getId(), name);
                        return null;
                    }
                    @Override protected void succeeded() { refreshSidebar(); }
                    @Override protected void failed() { showError("Failed to rename folder"); }
                };
                new Thread(task).start();
            }
        });
    }

    private void confirmDeleteFolder(Folder folder) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete folder \"" + folder.getName() + "\"? Notes will be unfoldered, not deleted.",
                ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        alert.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                Task<Void> task = new Task<>() {
                    @Override protected Void call() throws SQLException {
                        folderService.deleteFolder(folder.getId());
                        return null;
                    }
                    @Override protected void succeeded() {
                        refreshSidebar();
                        showHome();
                    }
                    @Override protected void failed() { showError("Failed to delete folder"); }
                };
                new Thread(task).start();
            }
        });
    }

    private void promptCreateTag() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New Tag");
        dialog.setHeaderText(null);
        dialog.setContentText("Tag name:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                Task<Void> task = new Task<>() {
                    @Override protected Void call() throws SQLException {
                        tagService.createTag(name);
                        return null;
                    }
                    @Override protected void succeeded() { refreshSidebar(); }
                    @Override protected void failed() { showError("Failed to create tag"); }
                };
                new Thread(task).start();
            }
        });
    }

    public void showError(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
            alert.setHeaderText(null);
            alert.showAndWait();
        });
    }

    public StackPane getContentArea() { return contentArea; }

    public void applyStartupTheme() {
        SettingsController.installSceneStylesheets(root.getScene(), settingsController.getCurrentTheme());
    }

    public void applyTheme(String themeCssPath) {
        root.getScene().getStylesheets().removeIf(s -> s.contains("theme"));
        if (themeCssPath != null) {
            String url = getClass().getResource(themeCssPath).toExternalForm();
            root.getScene().getStylesheets().add(url);
        }
    }
}
