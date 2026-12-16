package com.notely.controller;

import com.notely.model.Folder;
import com.notely.model.Note;
import com.notely.model.Tag;
import com.notely.service.Session;
import com.notely.util.Icons;
import com.notely.util.NoteContentPreview;
import com.notely.util.TimeFormatter;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

public class HomeController {
    private final MainController main;
    private final ScrollPane view;
    private final VBox pageContent;
    private final Label greeting;
    private final Label countSubtitle;
    private final VBox pinnedBox;
    private final VBox recentBox;
    private final FlowPane folderBox;

    public HomeController(MainController main) {
        this.main = main;
        pageContent = new VBox(0);
        pageContent.getStyleClass().add("home-content");
        pageContent.setMaxWidth(900);
        pageContent.setPadding(new Insets(32, 0, 24, 40));

        greeting = new Label();
        greeting.getStyleClass().add("page-title");
        countSubtitle = new Label();
        countSubtitle.getStyleClass().add("home-count-subtitle");
        VBox heading = new VBox(4, greeting, countSubtitle);

        Button createBtn = new Button("+ New note");
        createBtn.getStyleClass().addAll("button", "button-primary", "home-new-note");
        createBtn.setOnAction(event -> createNewNote());
        HBox header = new HBox(20, heading, createBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading, Priority.ALWAYS);
        pageContent.getChildren().add(header);

        Label pinnedHeader = sectionHeader("Pinned Notes");
        pinnedBox = new VBox(4);
        Label recentHeader = sectionHeader("Recently Edited");
        recentBox = new VBox(4);
        Label folderHeader = sectionHeader("Folders");
        folderBox = new FlowPane(12, 12);
        folderBox.getStyleClass().add("folder-grid");

        pageContent.getChildren().addAll(pinnedHeader, pinnedBox, recentHeader, recentBox, folderHeader, folderBox);
        VBox.setMargin(pinnedHeader, new Insets(24, 0, 8, 0));
        VBox.setMargin(recentHeader, new Insets(24, 0, 8, 0));
        VBox.setMargin(folderHeader, new Insets(24, 0, 8, 0));

        StackPane centeredContent = new StackPane(pageContent);
        centeredContent.setAlignment(Pos.TOP_CENTER);
        view = new ScrollPane(centeredContent);
        view.getStyleClass().add("home-scroll");
        view.setFitToWidth(true);
        view.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        view.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
    }

    private Label sectionHeader(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    public ScrollPane getView() { return view; }

    public void refresh() {
        Task<Void> task = new Task<>() {
            List<Note> pinned;
            List<Note> recent;
            List<Note> allNotes;
            List<Folder> folders;
            Map<Integer, List<Tag>> tagsByNote;

            @Override
            protected Void call() throws SQLException {
                pinned = main.getNoteService().getPinnedNotes();
                recent = main.getNoteService().getRecentNotes(10);
                allNotes = main.getNoteService().getAllNotes();
                folders = main.getFolderService().getAllFolders();
                tagsByNote = new HashMap<>();
                Set<Integer> ids = new LinkedHashSet<>();
                pinned.forEach(note -> ids.add(note.getId()));
                recent.forEach(note -> ids.add(note.getId()));
                for (int noteId : ids) tagsByNote.put(noteId, main.getTagService().getTagsForNote(noteId));
                return null;
            }

            @Override
            protected void succeeded() {
                greeting.setText(timeGreeting());
                countSubtitle.setText(countText(allNotes.size(), folders.size()));

                pinnedBox.getChildren().clear();
                if (pinned.isEmpty()) pinnedBox.getChildren().add(emptyState("No pinned notes yet", Icons.STAR_OUTLINE));
                else for (Note note : pinned) pinnedBox.getChildren().add(buildNoteRow(note, tagsByNote.get(note.getId())));

                recentBox.getChildren().clear();
                if (recent.isEmpty()) recentBox.getChildren().add(emptyState("No recently edited notes yet", Icons.DOCUMENT));
                else for (Note note : recent) recentBox.getChildren().add(buildNoteRow(note, tagsByNote.get(note.getId())));

                Map<Integer, Integer> folderCounts = new HashMap<>();
                for (Note note : allNotes) {
                    if (note.getFolderId() != null) folderCounts.merge(note.getFolderId(), 1, Integer::sum);
                }
                folderBox.getChildren().clear();
                if (folders.isEmpty()) folderBox.getChildren().add(emptyState("No folders yet", Icons.FOLDER));
                else for (Folder folder : folders) folderBox.getChildren().add(buildFolderCard(folder, folderCounts.getOrDefault(folder.getId(), 0)));
            }

            @Override
            protected void failed() { main.showError("Failed to load home data"); }
        };
        Thread worker = new Thread(task, "notely-home-refresh");
        worker.setDaemon(true);
        worker.start();
    }

    private String timeGreeting() {
        int hour = LocalTime.now().getHour();
        String greetingText = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        String username = Session.getInstance().getUsername();
        return greetingText + (username == null || username.isBlank() ? "" : ", " + username);
    }

    private String countText(int noteCount, int folderCount) {
        return noteCount + (noteCount == 1 ? " note" : " notes") + ", "
                + folderCount + (folderCount == 1 ? " folder" : " folders");
    }

    private void createNewNote() {
        Task<Note> task = new Task<>() {
            @Override protected Note call() throws SQLException { return main.getNoteService().createNote("Untitled", ""); }
            @Override protected void succeeded() { main.showNoteEditor(getValue()); }
            @Override protected void failed() { main.showError("Failed to create note"); }
        };
        Thread worker = new Thread(task, "notely-create-note");
        worker.setDaemon(true);
        worker.start();
    }

    private HBox buildNoteRow(Note note, List<Tag> tags) {
        HBox row = new HBox(16);
        row.getStyleClass().add("note-list-item");
        row.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(row, new Insets(0, 0, 0, -40));
        row.setAlignment(Pos.CENTER_LEFT);

        HBox titleLine = new HBox(8);
        titleLine.setAlignment(Pos.CENTER_LEFT);
        String titleText = displayTitle(note);
        Label title = new Label(titleText);
        title.getStyleClass().add("note-list-title");
        if ("Empty note".equals(titleText)) title.getStyleClass().add("note-list-title-empty");
        title.setTextOverrun(OverrunStyle.ELLIPSIS);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        titleLine.getChildren().add(title);
        if (note.isPinned()) titleLine.getChildren().add(icon(Icons.PIN, "note-pinned-icon"));
        if (note.isPrivate()) titleLine.getChildren().add(icon(Icons.LOCK, "note-private-icon"));

        String previewText = isContentTitleFallback(note)
                ? NoteContentPreview.previewAfterFirstNonEmptyLine(note.getContent(), 90)
                : NoteContentPreview.preview(note.getContent(), 90);
        Label preview = new Label(previewText);
        preview.getStyleClass().add("note-row-preview");
        preview.setTextOverrun(OverrunStyle.ELLIPSIS);
        preview.setMaxWidth(420);

        HBox tagPills = new HBox(6);
        tagPills.getStyleClass().add("note-row-tags");
        if (tags != null) {
            for (Tag tag : tags) {
                Label pill = new Label(tag.getName());
                pill.getStyleClass().add("tag-pill");
                tagPills.getChildren().add(pill);
            }
        }
        HBox detailLine = new HBox(10, preview, tagPills);
        detailLine.setAlignment(Pos.CENTER_LEFT);

        VBox text = new VBox(5, titleLine, detailLine);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label date = new Label(TimeFormatter.formatRelative(note.getUpdatedAt()));
        date.getStyleClass().add("note-list-meta");
        row.getChildren().addAll(text, date);
        row.setOnMouseClicked(event -> main.showNoteEditor(note));
        return row;
    }

    private String displayTitle(Note note) {
        String title = note.getTitle();
        if (isContentTitleFallback(note)) {
            String contentTitle = NoteContentPreview.firstNonEmptyLine(note.getContent());
            return contentTitle;
        }
        if (isMissingTitle(title) && NoteContentPreview.extractPlainText(note.getContent()).isBlank()) return "Empty note";
        return title == null || title.isBlank() ? "Untitled" : title;
    }

    private boolean isContentTitleFallback(Note note) {
        return isMissingTitle(note.getTitle()) && !NoteContentPreview.firstNonEmptyLine(note.getContent()).isBlank();
    }

    private boolean isMissingTitle(String title) {
        return title == null || title.isBlank() || "Untitled".equalsIgnoreCase(title.strip());
    }

    private Region icon(String path, String styleClass) {
        Region icon = Icons.icon(path, 14);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    private VBox buildFolderCard(Folder folder, int noteCount) {
        VBox card = new VBox(8);
        card.getStyleClass().add("folder-card");
        card.setPrefWidth(190);
        card.setMinWidth(150);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getChildren().add(Icons.icon(Icons.FOLDER, 18));
        Label name = new Label(folder.getName());
        name.getStyleClass().add("folder-card-name");
        name.setTextOverrun(OverrunStyle.ELLIPSIS);
        header.getChildren().add(name);

        Label count = new Label(noteCount + (noteCount == 1 ? " note" : " notes"));
        count.getStyleClass().add("folder-card-count");
        card.getChildren().addAll(header, count);
        card.setOnMouseClicked(event -> main.showFolderNotes(folder));
        return card;
    }

    private HBox emptyState(String text, String iconPath) {
        HBox state = new HBox(10);
        state.setAlignment(Pos.CENTER_LEFT);
        state.getStyleClass().add("empty-state");
        Label message = new Label(text);
        message.getStyleClass().add("empty-state-label");
        state.getChildren().addAll(Icons.icon(iconPath, 18), message);
        return state;
    }
}
