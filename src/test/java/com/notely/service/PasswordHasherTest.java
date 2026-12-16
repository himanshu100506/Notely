package com.notely.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PasswordHasherTest {
 @Test void verifiesMatchingPasswordAndRejectsWrongPassword(){PasswordHasher h=new PasswordHasher();String encoded=h.hash("correct horse");assertTrue(encoded.startsWith("pbkdf2-sha256$210000$"));assertTrue(h.verify("correct horse",encoded));assertFalse(h.verify("wrong password",encoded));}
 @Test void generatedSaltsDiffer(){PasswordHasher h=new PasswordHasher();assertNotEquals(h.hash("same password"),h.hash("same password"));}
}
