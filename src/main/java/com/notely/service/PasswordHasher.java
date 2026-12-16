package com.notely.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordHasher {
 public static final int ITERATIONS=210_000; private static final int SALT_BYTES=16, KEY_BITS=256;
 private final SecureRandom random=new SecureRandom();
 public String hash(String password){byte[] salt=new byte[SALT_BYTES];random.nextBytes(salt);return encode(password.toCharArray(),salt,ITERATIONS);}
 public String hash(char[] password,byte[] salt){return encode(password,salt,ITERATIONS);}
 private String encode(char[] password,byte[] salt,int iterations){PBEKeySpec spec=new PBEKeySpec(password,salt,iterations,KEY_BITS);try{byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();return "pbkdf2-sha256$"+iterations+"$"+Base64.getEncoder().withoutPadding().encodeToString(salt)+"$"+Base64.getEncoder().withoutPadding().encodeToString(key);}catch(Exception e){throw new IllegalStateException("Password hashing unavailable",e);}finally{spec.clearPassword();}}
 public boolean verify(String password,String stored){return verify(password.toCharArray(),stored);}
 public boolean verify(char[] password,String stored){try{String[] p=stored.split("\\$",-1);if(p.length!=4||!p[0].equals("pbkdf2-sha256"))return false;int iterations=Integer.parseInt(p[1]);if(iterations<100_000||iterations>2_000_000)return false;byte[] salt=Base64.getDecoder().decode(p[2]),expected=Base64.getDecoder().decode(p[3]);PBEKeySpec spec=new PBEKeySpec(password,salt,iterations,expected.length*8);try{byte[] actual=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();return MessageDigest.isEqual(actual,expected);}finally{spec.clearPassword();}}catch(Exception e){return false;}}
}
