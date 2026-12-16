package com.notely.dao;

import com.notely.model.Note;
import com.notely.model.Tag;
import com.notely.model.User;
import com.notely.service.Session;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import java.sql.*;
import java.util.UUID;

class UserDataIsolationIntegrationTest {
 private boolean testDb(){try(Connection c=DatabaseConnection.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT DATABASE()")){return r.next()&&"notely_test".equals(r.getString(1));}catch(SQLException e){return false;}}
 private User insertUser(Connection c,String name)throws SQLException{try(PreparedStatement p=c.prepareStatement("INSERT INTO users(username,email,password_hash) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){p.setString(1,name);p.setString(2,name+"@example.invalid");p.setString(3,"test-only");p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();return new User(k.getLong(1),name,name+"@example.invalid","test-only");}}}
 @Test void notesPrivatePagesAndTagsAreIsolatedByUser()throws Exception{assumeTrue(testDb(),"notely_test DB config/connection unavailable");try(Connection c=DatabaseConnection.getConnection()){SchemaMigrator.migrate(c);try(Statement s=c.createStatement()){s.execute("SET FOREIGN_KEY_CHECKS=0");s.execute("TRUNCATE TABLE note_tags");s.execute("TRUNCATE TABLE notes");s.execute("TRUNCATE TABLE folders");s.execute("TRUNCATE TABLE tags");s.execute("TRUNCATE TABLE users");s.execute("SET FOREIGN_KEY_CHECKS=1");}}
  try{User a,b;try(Connection c=DatabaseConnection.getConnection()){String token=UUID.randomUUID().toString().replace("-","").substring(0,10);a=insertUser(c,"alpha_"+token);b=insertUser(c,"bravo_"+token);}NoteDAO notes=new NoteDAO();TagDAO tags=new TagDAO();
   Session.getInstance().login(a);Note privateNote=new Note("A private","only A");privateNote.setPrivate(true);notes.createNote(privateNote);Tag tagA=new Tag("hello");tags.createTag(tagA);tags.addTagToNote(privateNote.getId(),tagA.getId());
   Session.getInstance().login(b);assertTrue(notes.findAll().isEmpty());assertTrue(notes.findById(privateNote.getId()).isEmpty());assertTrue(notes.findPrivate().isEmpty());assertTrue(tags.findAll().isEmpty());Tag tagB=new Tag("hello");tags.createTag(tagB);assertNotEquals(tagA.getId(),tagB.getId());assertThrows(SQLException.class,()->tags.addTagToNote(privateNote.getId(),tagB.getId()));
   Note privateB=new Note("B private","only B");privateB.setPrivate(true);notes.createNote(privateB);assertEquals(1,notes.findPrivate().size());
  }finally{Session.getInstance().logout();try(Connection c=DatabaseConnection.getConnection();Statement s=c.createStatement()){s.execute("SET FOREIGN_KEY_CHECKS=0");s.execute("TRUNCATE TABLE note_tags");s.execute("TRUNCATE TABLE notes");s.execute("TRUNCATE TABLE folders");s.execute("TRUNCATE TABLE tags");s.execute("TRUNCATE TABLE users");s.execute("SET FOREIGN_KEY_CHECKS=1");}}}
}
