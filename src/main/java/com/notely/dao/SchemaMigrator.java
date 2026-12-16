package com.notely.dao;

import java.sql.*;
import java.util.*;

/** Applies each MySQL DDL step independently; MySQL commits DDL implicitly. */
public final class SchemaMigrator {
 private SchemaMigrator() {}
 public static void migrate(Connection c)throws SQLException {
  try(Statement s=c.createStatement()){s.executeUpdate("CREATE TABLE IF NOT EXISTS users (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(30) NOT NULL COLLATE utf8mb4_unicode_ci, email VARCHAR(254) NOT NULL COLLATE utf8mb4_unicode_ci, password_hash VARCHAR(255) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE KEY uq_users_username(username), UNIQUE KEY uq_users_email(email)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");}
  for(String table:List.of("notes","folders","tags","note_tags")){
   if(!tableExists(c,table)){System.err.println("[SchemaMigrator] Skipping missing table "+table);continue;}
   if(!column(c,table,"user_id")) execute(c,"ALTER TABLE `"+table+"` ADD COLUMN user_id BIGINT NULL");
   else if(!bigintColumn(c,table,"user_id")) execute(c,"ALTER TABLE `"+table+"` MODIFY COLUMN user_id BIGINT NULL");
   String ix="idx_"+table+"_user_id";if(!hasIndexColumns(c,table,List.of("user_id"),false))execute(c,"CREATE INDEX `"+ix+"` ON `"+table+"`(user_id)");
   String fk="fk_"+table+"_user";if(!constraint(c,table,fk))execute(c,"ALTER TABLE `"+table+"` ADD CONSTRAINT `"+fk+"` FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE");
  }
  if(tableExists(c,"notes")&&!column(c,"notes","is_private"))execute(c,"ALTER TABLE notes ADD COLUMN is_private TINYINT(1) NOT NULL DEFAULT 0");
  for(String t:List.of("folders","tags")){if(!tableExists(c,t)){System.err.println("[SchemaMigrator] Skipping unique index migration for missing table "+t);continue;}dropGlobalNameUniqueIndexes(c,t);if(!hasIndexColumns(c,t,List.of("user_id","name"),true))execute(c,"CREATE UNIQUE INDEX `uq_"+t+"_user_name` ON `"+t+"`(user_id,name)");}
 }
 private static void execute(Connection c,String sql)throws SQLException{try(Statement s=c.createStatement()){s.executeUpdate(sql);}}
 private static boolean tableExists(Connection c,String t)throws SQLException{return exists(c,"SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=?",t,null);}
 private static boolean column(Connection c,String t,String n)throws SQLException{return exists(c,"SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?",t,n);}
 private static boolean constraint(Connection c,String t,String n)throws SQLException{return exists(c,"SELECT 1 FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME=? AND CONSTRAINT_NAME=?",t,n);}
 private static boolean bigintColumn(Connection c,String table,String name)throws SQLException{return exists(c,"SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=? AND DATA_TYPE='bigint'",table,name);}
 private static boolean userForeignKeyExists(Connection c,String table)throws SQLException{try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME='user_id' AND REFERENCED_TABLE_NAME='users' AND REFERENCED_COLUMN_NAME='id'")){p.setString(1,table);try(ResultSet r=p.executeQuery()){return r.next();}}}
 private static boolean exists(Connection c,String q,String a,String b)throws SQLException{try(PreparedStatement p=c.prepareStatement(q)){p.setString(1,a);if(b!=null)p.setString(2,b);try(ResultSet r=p.executeQuery()){return r.next();}}}
 private static boolean hasIndexColumns(Connection c,String table,List<String> expected,boolean unique)throws SQLException{Map<String,List<String>> cols=new HashMap<>();Map<String,Boolean> uniq=new HashMap<>();try(PreparedStatement p=c.prepareStatement("SELECT INDEX_NAME,NON_UNIQUE,COLUMN_NAME FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? ORDER BY INDEX_NAME,SEQ_IN_INDEX")){p.setString(1,table);try(ResultSet r=p.executeQuery()){while(r.next()){String n=r.getString(1);cols.computeIfAbsent(n,k->new ArrayList<>()).add(r.getString(3).toLowerCase(Locale.ROOT));uniq.put(n,r.getInt(2)==0);}}}return cols.entrySet().stream().anyMatch(e->e.getValue().equals(expected)&&uniq.get(e.getKey())==unique);}
 private static void dropGlobalNameUniqueIndexes(Connection c,String table)throws SQLException{Map<String,List<String>> cols=new LinkedHashMap<>();Set<String> unique=new HashSet<>();try(PreparedStatement p=c.prepareStatement("SELECT INDEX_NAME,NON_UNIQUE,COLUMN_NAME FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? ORDER BY INDEX_NAME,SEQ_IN_INDEX")){p.setString(1,table);try(ResultSet r=p.executeQuery()){while(r.next()){String name=r.getString(1);cols.computeIfAbsent(name,k->new ArrayList<>()).add(r.getString(3).toLowerCase(Locale.ROOT));if(r.getInt(2)==0)unique.add(name);}}}for(var e:cols.entrySet())if(unique.contains(e.getKey())&&e.getValue().equals(List.of("name"))&&!e.getKey().equalsIgnoreCase("PRIMARY"))execute(c,"ALTER TABLE `"+table+"` DROP INDEX `"+e.getKey().replace("`","``")+"`");}
}
