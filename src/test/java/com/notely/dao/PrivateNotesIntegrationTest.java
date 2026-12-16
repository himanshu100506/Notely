package com.notely.dao;

import com.notely.model.Folder;
import com.notely.model.Note;
import com.notely.model.Tag;
import com.notely.model.User;
import com.notely.service.AuthService;
import com.notely.service.PasswordHasher;
import com.notely.service.Session;
import org.junit.jupiter.api.Test;

import java.sql.*;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PrivateNotesIntegrationTest {
    private boolean safeTestDatabase() {
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT DATABASE()")) {
            return result.next() && "notely_test".equals(result.getString(1));
        } catch (SQLException ignored) {
            return false;
        }
    }

    @Test
    void privateNotesAreExcludedFromNormalQueriesAndIsolatedFromOtherUsers() throws Exception {
        assumeTrue(safeTestDatabase(), "notely_test DB config/connection unavailable");
        try (Connection connection = DatabaseConnection.getConnection()) {
            SchemaMigrator.migrate(connection);
            clearTestTables(connection);
        }

        Session session = Session.getInstance();
        try {
            String token = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            PasswordHasher hasher = new PasswordHasher();
            User a = insertUser("private_a_" + token, hasher.hash("correct horse battery"));
            User b = insertUser("private_b_" + token, hasher.hash("another correct password"));

            NoteDAO noteDao = new NoteDAO();
            FolderDAO folderDao = new FolderDAO();
            TagDAO tagDao = new TagDAO();
            session.login(a);

            Folder folder = new Folder("private-folder-" + token);
            folderDao.createFolder(folder);
            Tag tag = new Tag("private-tag-" + token);
            tagDao.createTag(tag);

            Note publicNote = new Note("ordinary marker " + token, "visible content marker " + token);
            publicNote.setFolderId(folder.getId());
            publicNote.setPinned(true);
            noteDao.createNote(publicNote);
            tagDao.addTagToNote(publicNote.getId(), tag.getId());

            Note privateNote = new Note("secret marker " + token, "private-only marker " + token);
            privateNote.setFolderId(folder.getId());
            privateNote.setPinned(true);
            privateNote.setPrivate(true);
            noteDao.createNote(privateNote);
            tagDao.addTagToNote(privateNote.getId(), tag.getId());

            assertDoesNotContain(noteDao.findAll(), privateNote.getId());
            assertDoesNotContain(noteDao.findRecent(100), privateNote.getId());
            assertDoesNotContain(noteDao.findPinned(), privateNote.getId());
            assertDoesNotContain(noteDao.searchByTitleOrContent("secret marker " + token), privateNote.getId());
            assertDoesNotContain(noteDao.findByFolder(folder.getId()), privateNote.getId());
            assertDoesNotContain(noteDao.findByTag(tag.getId()), privateNote.getId());
            assertDoesNotContain(noteDao.sortByTitle(), privateNote.getId());
            assertDoesNotContain(noteDao.sortByDate(), privateNote.getId());
            assertTrue(noteDao.findPrivate().stream().anyMatch(note -> note.getId() == privateNote.getId()));
            assertTrue(noteDao.findById(privateNote.getId()).isPresent());
            assertTrue(noteDao.findByTag(tag.getId(), true).stream().anyMatch(note -> note.getId() == privateNote.getId()));

            session.login(b);
            assertTrue(noteDao.findPrivate().isEmpty());
            assertTrue(noteDao.findById(privateNote.getId()).isEmpty());

            AuthService auth = new AuthService(new UserDAO(), hasher);
            long sessionUserBeforeVerify = session.getUserId();
            assertTrue(auth.verifyPassword(a.id(), "correct horse battery"));
            assertFalse(auth.verifyPassword(a.id(), "wrong password"));
            assertFalse(auth.verifyPassword(Long.MAX_VALUE, "correct horse battery"));
            assertEquals(sessionUserBeforeVerify, session.getUserId());
        } finally {
            session.logout();
            try (Connection connection = DatabaseConnection.getConnection()) {
                clearTestTables(connection);
            }
        }
    }

    private User insertUser(String username, String passwordHash) throws SQLException {
        String email = username + "@example.invalid";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO users(username,email,password_hash) VALUES(?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            statement.setString(2, email);
            statement.setString(3, passwordHash);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new User(keys.getLong(1), username, email, passwordHash);
            }
        }
    }

    private void clearTestTables(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET FOREIGN_KEY_CHECKS=0");
            statement.execute("TRUNCATE TABLE note_tags");
            statement.execute("TRUNCATE TABLE notes");
            statement.execute("TRUNCATE TABLE folders");
            statement.execute("TRUNCATE TABLE tags");
            statement.execute("TRUNCATE TABLE users");
            statement.execute("SET FOREIGN_KEY_CHECKS=1");
        }
    }

    private void assertDoesNotContain(List<Note> notes, int id) {
        assertFalse(notes.stream().anyMatch(note -> note.getId() == id), "private note leaked into a normal query");
    }
}
