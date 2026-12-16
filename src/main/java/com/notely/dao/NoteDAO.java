package com.notely.dao;

import com.notely.model.Note;
import com.notely.service.Session;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NoteDAO {
    private static final String COLUMNS = "id,title,content,is_pinned,folder_id,created_at,updated_at,is_private";

    private long userId() {
        return Session.getInstance().requireUserId();
    }

    public void createNote(Note note) throws SQLException {
        String sql = "INSERT INTO notes(title,content,is_pinned,folder_id,created_at,updated_at,is_private,user_id) VALUES(?,?,?,?,?,?,?,?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, note.getTitle());
            statement.setString(2, note.getContent());
            statement.setBoolean(3, note.isPinned());
            setInt(statement, 4, note.getFolderId());
            statement.setTimestamp(5, Timestamp.valueOf(note.getCreatedAt()));
            statement.setTimestamp(6, Timestamp.valueOf(note.getUpdatedAt()));
            statement.setBoolean(7, note.isPrivate());
            statement.setLong(8, userId());
            verifyFolder(connection, note.getFolderId());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) note.setId(keys.getInt(1));
            }
        }
    }

    public void updateNote(Note note) throws SQLException {
        String sql = "UPDATE notes SET title=?,content=?,is_pinned=?,folder_id=?,is_private=? WHERE id=? AND user_id=?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, note.getTitle());
            statement.setString(2, note.getContent());
            statement.setBoolean(3, note.isPinned());
            setInt(statement, 4, note.getFolderId());
            statement.setBoolean(5, note.isPrivate());
            statement.setInt(6, note.getId());
            statement.setLong(7, userId());
            verifyFolder(connection, note.getFolderId());
            statement.executeUpdate();
        }
    }

    public void deleteNote(int id) throws SQLException {
        execute("DELETE FROM notes WHERE id=? AND user_id=?", statement -> {
            statement.setInt(1, id);
            statement.setLong(2, userId());
        });
    }

    /** Note lookup remains available to open a note from Private Pages. */
    public Optional<Note> findById(int id) throws SQLException {
        return queryOne("SELECT " + COLUMNS + " FROM notes WHERE id=? AND user_id=?", statement -> {
            statement.setInt(1, id);
            statement.setLong(2, userId());
        });
    }

    public List<Note> findAll() throws SQLException { return findAll(false); }

    public List<Note> findAll(boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC", statement -> {
            statement.setLong(1, userId());
            statement.setBoolean(2, includePrivate);
        });
    }

    public List<Note> findByFolder(int folderId) throws SQLException { return findByFolder(folderId, false); }

    public List<Note> findByFolder(int folderId, boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE folder_id=? AND user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC", statement -> {
            statement.setInt(1, folderId);
            statement.setLong(2, userId());
            statement.setBoolean(3, includePrivate);
        });
    }

    public List<Note> searchByTitleOrContent(String keyword) throws SQLException {
        return searchByTitleOrContent(keyword, false);
    }

    public List<Note> searchByTitleOrContent(String keyword, boolean includePrivate) throws SQLException {
        String value = "%" + keyword + "%";
        return query("SELECT " + COLUMNS + " FROM notes WHERE (title LIKE ? OR content LIKE ?) AND user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC", statement -> {
            statement.setString(1, value);
            statement.setString(2, value);
            statement.setLong(3, userId());
            statement.setBoolean(4, includePrivate);
        });
    }

    public List<Note> findPinned() throws SQLException { return findPinned(false); }

    public List<Note> findPinned(boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE is_pinned=TRUE AND user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC", statement -> {
            statement.setLong(1, userId());
            statement.setBoolean(2, includePrivate);
        });
    }

    public List<Note> findRecent(int limit) throws SQLException { return findRecent(limit, false); }

    public List<Note> findRecent(int limit, boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC LIMIT ?", statement -> {
            statement.setLong(1, userId());
            statement.setBoolean(2, includePrivate);
            statement.setInt(3, limit);
        });
    }

    public List<Note> sortByTitle() throws SQLException { return sortByTitle(false); }

    public List<Note> sortByTitle(boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY title ASC", statement -> {
            statement.setLong(1, userId());
            statement.setBoolean(2, includePrivate);
        });
    }

    public List<Note> sortByDate() throws SQLException { return sortByDate(false); }

    public List<Note> sortByDate(boolean includePrivate) throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE user_id=? AND (?=TRUE OR is_private=FALSE) ORDER BY updated_at DESC", statement -> {
            statement.setLong(1, userId());
            statement.setBoolean(2, includePrivate);
        });
    }

    public List<Note> findByTag(int tagId) throws SQLException { return findByTag(tagId, false); }

    public List<Note> findByTag(int tagId, boolean includePrivate) throws SQLException {
        String sql = "SELECT n." + COLUMNS.replace(",", ",n.") + " FROM notes n "
                + "JOIN note_tags nt ON nt.note_id=n.id AND nt.user_id=? "
                + "JOIN tags t ON t.id=nt.tag_id AND t.user_id=? "
                + "WHERE t.id=? AND n.user_id=? AND (?=TRUE OR n.is_private=FALSE) ORDER BY n.updated_at DESC";
        return query(sql, statement -> {
            long id = userId();
            statement.setLong(1, id);
            statement.setLong(2, id);
            statement.setInt(3, tagId);
            statement.setLong(4, id);
            statement.setBoolean(5, includePrivate);
        });
    }

    public List<Note> findPrivate() throws SQLException {
        return query("SELECT " + COLUMNS + " FROM notes WHERE is_private=TRUE AND user_id=? ORDER BY updated_at DESC",
                statement -> statement.setLong(1, userId()));
    }

    private interface Binder { void bind(PreparedStatement statement) throws SQLException; }

    private void execute(String sql, Binder binder) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            statement.executeUpdate();
        }
    }

    private List<Note> query(String sql, Binder binder) throws SQLException {
        List<Note> notes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) notes.add(map(results));
            }
        }
        return notes;
    }

    private Optional<Note> queryOne(String sql, Binder binder) throws SQLException {
        return query(sql, binder).stream().findFirst();
    }

    private Note map(ResultSet result) throws SQLException {
        int folderId = result.getInt("folder_id");
        Integer folder = result.wasNull() ? null : folderId;
        Note note = new Note(result.getInt("id"), result.getString("title"), result.getString("content"),
                result.getBoolean("is_pinned"), folder, result.getTimestamp("created_at").toLocalDateTime(),
                result.getTimestamp("updated_at").toLocalDateTime());
        note.setPrivate(result.getBoolean("is_private"));
        return note;
    }

    private void verifyFolder(Connection connection, Integer folderId) throws SQLException {
        if (folderId == null) return;
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM folders WHERE id=? AND user_id=?")) {
            statement.setInt(1, folderId);
            statement.setLong(2, userId());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Folder does not belong to current user");
            }
        }
    }

    private void setInt(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value == null) statement.setNull(index, Types.INTEGER);
        else statement.setInt(index, value);
    }
}
