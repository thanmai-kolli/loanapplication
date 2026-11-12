package com.loanapp.service;

import com.loanapp.exception.DuplicateEmailException;
import com.loanapp.exception.StaleUserException;
import com.loanapp.model.Address;
import com.loanapp.model.User;
import com.loanapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test: no Spring, no database. Mockito gives the validator a fake repository whose
 * answers we choose, so each rule is tested on its own in milliseconds.
 */
@ExtendWith(MockitoExtension.class)
class UserValidatorTest {

    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserValidator validator;

    @Test
    void aNewEmailPasses() {
        when(repository.existsByEmail("asha@mail.com")).thenReturn(false);

        assertThatCode(() -> validator.validateNew("asha@mail.com")).doesNotThrowAnyException();
    }

    @Test
    void anEmailIsComparedInLowerCase() {
        when(repository.existsByEmail("asha@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> validator.validateNew("  Asha@Mail.COM "))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void anUpdateWithAnOldVersionIsRefusedBeforeTouchingTheDatabase() {
        User user = savedUser(7L, 2L);

        assertThatThrownBy(() -> validator.validateUpdate(user, 1L, "asha@mail.com"))
                .isInstanceOf(StaleUserException.class)
                .hasMessageContaining("you sent version 1 but the current version is 2");
        verifyNoInteractions(repository);
    }

    @Test
    void anUpdateCannotTakeAnotherUsersEmail() {
        User user = savedUser(7L, 0L);
        when(repository.existsByEmailAndIdNot("ravi@mail.com", 7L)).thenReturn(true);

        assertThatThrownBy(() -> validator.validateUpdate(user, 0L, "ravi@mail.com"))
                .isInstanceOf(DuplicateEmailException.class);
    }

    // id and version are normally set by Hibernate; the test sets them directly.
    private static User savedUser(long id, long version) {
        User user = new User("Asha Rao", "asha@mail.com", "9876543210", new BigDecimal("50000"),
                new Address("12 MG Road", "Bengaluru", "Karnataka", "560001"));
        ReflectionTestUtils.setField(user, "id", id);
        ReflectionTestUtils.setField(user, "version", version);
        return user;
    }
}
