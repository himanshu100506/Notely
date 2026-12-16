package com.notely.service;

import com.notely.dao.UserDAO;
import com.notely.model.User;
import java.sql.*;
import java.util.Optional;

public class AuthService {
 private final UserDAO users;private final PasswordHasher hasher;
 public AuthService(){this(new UserDAO(),new PasswordHasher());}public AuthService(UserDAO users,PasswordHasher hasher){this.users=users;this.hasher=hasher;}
 public User register(String username,String email,String password,String confirmation)throws SQLException{String problem=AuthValidator.validate(username,email,password,confirmation);if(problem!=null)throw new IllegalArgumentException(problem);String name=username.trim().toLowerCase(java.util.Locale.ROOT),mail=email.trim().toLowerCase(java.util.Locale.ROOT);String hash=hasher.hash(password);try{User u=users.registerAndClaim(name,mail,hash);Session.getInstance().login(u);return u;}catch(SQLIntegrityConstraintViolationException e){throw new IllegalArgumentException("Username or email already taken.");}}
 public Optional<User> login(String username,String password)throws SQLException{String name=username==null?"":username.trim().toLowerCase(java.util.Locale.ROOT);String input=password==null?"":password;Optional<User> found=users.findByUsername(name);boolean valid=found.map(u->hasher.verify(input,u.passwordHash())).orElseGet(()->hasher.verify(input,"pbkdf2-sha256$210000$MDEyMzQ1Njc4OWFiY2RlZg$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"));if(!valid)return Optional.empty();User user=found.orElseThrow();Session.getInstance().login(user);return Optional.of(user);}

 public boolean verifyPassword(long userId,String password)throws SQLException{
  if(userId<=0||password==null)return false;
  Optional<User> found=users.findById(userId);
  return found.map(user->hasher.verify(password,user.passwordHash())).orElse(false);
 }
}
