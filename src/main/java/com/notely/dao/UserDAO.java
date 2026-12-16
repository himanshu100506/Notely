package com.notely.dao;

import com.notely.model.User;
import java.sql.*;
import java.util.Optional;

public class UserDAO {
 public User registerAndClaim(String username,String email,String passwordHash)throws SQLException {
  try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{
   try(PreparedStatement check=c.prepareStatement("SELECT id FROM users WHERE username=? OR email=? FOR UPDATE")){check.setString(1,username);check.setString(2,email);try(ResultSet r=check.executeQuery()){if(r.next())throw new SQLIntegrityConstraintViolationException("Username or email already taken", "23000",1062);}}
   long id;try(PreparedStatement p=c.prepareStatement("INSERT INTO users(username,email,password_hash) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){p.setString(1,username);p.setString(2,email);p.setString(3,passwordHash);p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){if(!k.next())throw new SQLException("User insert did not return an id");id=k.getLong(1);}}
   try(Statement lock=c.createStatement();ResultSet ignored=lock.executeQuery("SELECT id FROM users ORDER BY id FOR UPDATE")){while(ignored.next()){} }
   boolean first;try(Statement q=c.createStatement();ResultSet r=q.executeQuery("SELECT COUNT(*) FROM users")){r.next();first=r.getLong(1)==1;}
   if(first){
    for(String t:new String[]{"notes","folders","tags","note_tags"}) {
     if(!tableExists(c,t)||!columnExists(c,t,"user_id")) continue;
     boolean hasUpdatedAt=columnExists(c,t,"updated_at");
     String claimSql="UPDATE `"+t+"` SET user_id=?"+(hasUpdatedAt?", updated_at=updated_at":"")+" WHERE user_id IS NULL";
     try(PreparedStatement u=c.prepareStatement(claimSql)){u.setLong(1,id);u.executeUpdate();}
    }
   }
   c.commit();return new User(id,username,email,passwordHash);
  }catch(SQLException|RuntimeException e){try{c.rollback();}catch(SQLException ignored){}if(e instanceof SQLException se&&isDuplicate(se))throw new SQLIntegrityConstraintViolationException("Username or email already taken","23000",1062,se);throw e;}finally{try{c.setAutoCommit(true);}catch(SQLException ignored){}}}
 }
 public Optional<User> findByUsername(String username)throws SQLException{try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,username,email,password_hash FROM users WHERE username=?")){p.setString(1,username);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}}}
 public Optional<User> findById(long id)throws SQLException{try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT id,username,email,password_hash FROM users WHERE id=?")){p.setLong(1,id);try(ResultSet r=p.executeQuery()){return r.next()?Optional.of(map(r)):Optional.empty();}}}
 private User map(ResultSet r)throws SQLException{return new User(r.getLong("id"),r.getString("username"),r.getString("email"),r.getString("password_hash"));}
 private boolean isDuplicate(SQLException e){for(SQLException x=e;x!=null;x=x.getNextException())if(x.getErrorCode()==1062)return true;return false;}
 private boolean tableExists(Connection c,String t)throws SQLException{try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=?")){p.setString(1,t);try(ResultSet r=p.executeQuery()){return r.next();}}}
 private boolean columnExists(Connection c,String t,String n)throws SQLException{try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?")){p.setString(1,t);p.setString(2,n);try(ResultSet r=p.executeQuery()){return r.next();}}}
}
