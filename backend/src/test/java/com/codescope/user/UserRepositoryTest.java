package com.codescope.user;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    UserRepository users;

    @Test
    void savesAndFindsUser() {
        users.saveAndFlush(new User("Test@Example.com", "not-a-real-hash", "Test"));

        User found = users.findByEmail("test@example.com").orElseThrow();

        assertNotNull(found.getId());
        assertEquals(Role.DEVELOPER, found.getRole());
    }

    @Test
    void rejectsDuplicateEmail() {
        users.saveAndFlush(new User("dup@example.com", "hash", "One"));

        assertThrows(DataIntegrityViolationException.class,
                () -> users.saveAndFlush(new User("DUP@example.com", "hash", "Two")));
    }
}
