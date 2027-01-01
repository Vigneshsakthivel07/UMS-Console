package com.university.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashesPasswordsAndVerifiesOnlyTheMatchingPassword() {
        String password = "correct horse battery staple";
        String hash = PasswordUtil.hash(password);

        assertNotEquals(password, hash);
        assertTrue(PasswordUtil.isBcryptHash(hash));
        assertFalse(PasswordUtil.isBcryptHash("legacy-password"));
        assertTrue(PasswordUtil.verify(password, hash));
        assertFalse(PasswordUtil.verify("incorrect", hash));
    }

    @Test
    void rejectsBlankPasswords() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> PasswordUtil.hash(" "));
    }
}
