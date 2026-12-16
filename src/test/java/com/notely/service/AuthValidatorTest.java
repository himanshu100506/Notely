package com.notely.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AuthValidatorTest {
 @Test void acceptsValidInput(){assertNull(AuthValidator.validate("User_01","u@example.com","12345678","12345678"));}
 @Test void rejectsMissingFields(){assertEquals("All fields are required.",AuthValidator.validate(" ","u@example.com","12345678","12345678"));}
 @Test void rejectsUsernameEmailPasswordAndConfirmationErrors(){assertNotNull(AuthValidator.validate("ab","u@example.com","12345678","12345678"));assertNotNull(AuthValidator.validate("user","bad-email","12345678","12345678"));assertNotNull(AuthValidator.validate("user","u@example.com","short","short"));assertNotNull(AuthValidator.validate("user","u@example.com","12345678","87654321"));assertNotNull(AuthValidator.validate("user","u@example.com","x".repeat(129),"x".repeat(129)));}
}
