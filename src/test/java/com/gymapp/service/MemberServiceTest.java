
package com.gymapp.service;

import com.gymapp.rules.RegistrationValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import com.gymapp.domain.Member;
import com.gymapp.domain.Role;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.PasswordValidator;
import com.gymapp.rules.LoginPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.LocalDate;

import static org.mockito.Mockito.*;
import com.gymapp.service.MemberService;
import org.mockito.ArgumentCaptor;
import java.util.Optional;
import com.gymapp.exception.BusinessException;
class MemberServiceTest {

    private final RegistrationValidator validator =
            new RegistrationValidator();

    @Test
    void validRegistrationDataShouldPass() {

        assertDoesNotThrow(() ->
                validator.validate(
                        "Ahmad Ali",
                        25,
                        "ahmad@test.com"
                )
        );
    }
    
@Test
void invalidNameShouldThrowException() {

    Exception exception = assertThrows(
            RuntimeException.class,
            () -> validator.validate("Al", 25, "ahmad@test.com")
    );

    assertEquals(
            "Name must be 3–50 characters",
            exception.getMessage()
    );
}

@Test
void invalidAgeShouldThrowException() {

    Exception exception = assertThrows(
            RuntimeException.class,
            () -> validator.validate("Ahmad Ali", 15, "ahmad@test.com")
    );

    assertEquals(
            "Age must be between 16 and 70",
            exception.getMessage()
    );
}

@Test
void invalidEmailShouldThrowException() {

    Exception exception = assertThrows(
            RuntimeException.class,
            () -> validator.validate("Ahmad Ali", 25, "ahmad@test")
    );

    assertEquals(
            "Please enter a valid email",
            exception.getMessage()
    );
}

@Test
void minimumAgeShouldBeAccepted() {
    assertDoesNotThrow(() ->
            validator.validate("Ahmad Ali", 16, "age16@test.com")
    );
}

@Test
void maximumAgeShouldBeAccepted() {
    assertDoesNotThrow(() ->
            validator.validate("Ahmad Ali", 70, "age70@test.com")
    );
}

@Test
void ageBelowMinimumShouldBeRejected() {
    assertThrows(RuntimeException.class, () ->
            validator.validate("Ahmad Ali", 15, "age15@test.com")
    );
}

@Test
void ageAboveMaximumShouldBeRejected() {
    assertThrows(RuntimeException.class, () ->
            validator.validate("Ahmad Ali", 71, "age71@test.com")
    );
}


@Test
void minimumNameLengthShouldBeAccepted() {
    assertDoesNotThrow(() ->
            validator.validate("Ali", 25, "name3@test.com")
    );
}

@Test
void nameBelowMinimumLengthShouldBeRejected() {
    assertThrows(RuntimeException.class, () ->
            validator.validate("Al", 25, "name2@test.com")
    );
}

@Test
void maximumNameLengthShouldBeAccepted() {
    String name = "A".repeat(50);

    assertDoesNotThrow(() ->
            validator.validate(name, 25, "name50@test.com")
    );
}

@Test
void nameAboveMaximumLengthShouldBeRejected() {
    String name = "A".repeat(51);

    assertThrows(RuntimeException.class, () ->
            validator.validate(name, 25, "name51@test.com")
    );
}
@Test
void registerShouldSaveMemberSuccessfully() {

    MemberRepository repository = mock(MemberRepository.class);

    RegistrationValidator registrationValidator =
            new RegistrationValidator();

    PasswordValidator passwordValidator =
            new PasswordValidator();

    LoginPolicy loginPolicy = mock(LoginPolicy.class);

    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Clock clock = Clock.systemUTC();

    when(repository.existsByEmail("ahmad@gmail.com"))
            .thenReturn(false);

    when(passwordEncoder.encode("Strong@123"))
            .thenReturn("hashed-password");

    MemberService service = new MemberService(
            repository,
            registrationValidator,
            passwordValidator,
            loginPolicy,
            passwordEncoder,
            clock
    );

    service.register(
            " Ahmad Ali ",
            25,
            "  Ahmad@GMAIL.COM  ",
            "Strong@123"
    );

    ArgumentCaptor<Member> captor =
            ArgumentCaptor.forClass(Member.class);

    verify(repository).save(captor.capture());

    Member savedMember = captor.getValue();

    assertEquals("Ahmad Ali", savedMember.getFullName());
    assertEquals("ahmad@gmail.com", savedMember.getEmail());
    assertEquals("hashed-password", savedMember.getPasswordHash());
    assertEquals(Role.MEMBER, savedMember.getRole());
    assertEquals(LocalDate.now(clock), savedMember.getMemberSince());
}

@Test
void registerShouldRejectDuplicateEmail() {

    MemberRepository repository = mock(MemberRepository.class);

    RegistrationValidator registrationValidator =
            new RegistrationValidator();

    PasswordValidator passwordValidator =
            new PasswordValidator();

    LoginPolicy loginPolicy = mock(LoginPolicy.class);

    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Clock clock = Clock.systemUTC();

    when(repository.existsByEmail("ahmad@gmail.com"))
            .thenReturn(true);

    MemberService service = new MemberService(
            repository,
            registrationValidator,
            passwordValidator,
            loginPolicy,
            passwordEncoder,
            clock
    );

    assertThrows(RuntimeException.class, () ->
            service.register(
                    "Ahmad Ali",
                    25,
                    "ahmad@gmail.com",
                    "Strong@123"
            )
    );

    verify(repository, never()).save(any(Member.class));

    verify(passwordEncoder, never()).encode(anyString());
}
@Test
void loginShouldRejectUnknownEmail() {
    MemberRepository repository = mock(MemberRepository.class);

    when(repository.findByEmail("unknown@test.com"))
            .thenReturn(Optional.empty());

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            mock(LoginPolicy.class),
            mock(PasswordEncoder.class),
            Clock.systemUTC()
    );

    assertThrows(BusinessException.class,
            () -> service.login("unknown@test.com", "Strong@123"));
}
@Test
void loginShouldRejectLockedAccount() {

    Member member = new Member(
            "Ahmad Ali",
            25,
            "ahmad@test.com",
            "hashed-password",
            Role.MEMBER,
            LocalDate.now()
    );

    member.setLocked(true);

    MemberRepository repository = mock(MemberRepository.class);

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            mock(LoginPolicy.class),
            mock(PasswordEncoder.class),
            Clock.systemUTC()
    );

    BusinessException exception = assertThrows(
            BusinessException.class,
            () -> service.login("ahmad@test.com", "Strong@123")
    );

    assertEquals(
            "Account locked. Contact the front desk",
            exception.getMessage()
    );
}
@Test
void loginShouldSucceedWithCorrectPassword() {

    Member member = new Member(
            "Ahmad Ali",
            25,
            "ahmad@test.com",
            "hashed-password",
            Role.MEMBER,
            LocalDate.now()
    );

    member.setFailedAttempts(3);

    MemberRepository repository = mock(MemberRepository.class);
    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    when(passwordEncoder.matches("Strong@123", "hashed-password"))
            .thenReturn(true);

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            mock(LoginPolicy.class),
            passwordEncoder,
            Clock.systemUTC()
    );

    Member result = service.login("ahmad@test.com", "Strong@123");

    assertSame(member, result);
    assertEquals(0, result.getFailedAttempts());

    verify(repository).save(member);
}
@Test
void loginShouldRejectWrongPassword() {

    MemberRepository repository = mock(MemberRepository.class);
    LoginPolicy loginPolicy = mock(LoginPolicy.class);
    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Member member = new Member(
            "Ahmad Ali",
            25,
            "ahmad@test.com",
            "hashed-password",
            Role.MEMBER,
            LocalDate.now()
    );

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    when(passwordEncoder.matches("Wrong123", "hashed-password"))
            .thenReturn(false);

    when(loginPolicy.shouldLock(1)).thenReturn(false);
    when(loginPolicy.failureMessage(1))
            .thenReturn("Invalid credentials, 4 attempts left");

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            loginPolicy,
            passwordEncoder,
            Clock.systemUTC()
    );

    assertThrows(BusinessException.class,
            () -> service.login("ahmad@test.com", "Wrong123"));

    assertEquals(1, member.getFailedAttempts());
    verify(repository).save(member);
}
@Test
void loginShouldNotLockAccountBeforeFifthFailedAttempt() {

    MemberRepository repository = mock(MemberRepository.class);
    LoginPolicy loginPolicy = new LoginPolicy();
    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Member member = new Member(
            "Ahmad Ali", 25, "ahmad@test.com",
            "hashed-password", Role.MEMBER, LocalDate.now()
    );

    member.setFailedAttempts(3);

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    when(passwordEncoder.matches("Wrong123", "hashed-password"))
            .thenReturn(false);

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            loginPolicy,
            passwordEncoder,
            Clock.systemUTC()
    );

    BusinessException exception = assertThrows(BusinessException.class,
            () -> service.login("ahmad@test.com", "Wrong123"));

    assertEquals("Invalid credentials, 1 attempt left", exception.getMessage());
    assertEquals(4, member.getFailedAttempts());
    assertFalse(member.isLocked());
    verify(repository).save(member);
}

@Test
void loginShouldLockAccountAfterFifthFailedAttempt() {

    MemberRepository repository = mock(MemberRepository.class);
    LoginPolicy loginPolicy = new LoginPolicy();
    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Member member = new Member(
            "Ahmad Ali", 25, "ahmad@test.com",
            "hashed-password", Role.MEMBER, LocalDate.now()
    );

    member.setFailedAttempts(4);

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    when(passwordEncoder.matches("Wrong123", "hashed-password"))
            .thenReturn(false);

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            loginPolicy,
            passwordEncoder,
            Clock.systemUTC()
    );

    BusinessException exception = assertThrows(BusinessException.class,
            () -> service.login("ahmad@test.com", "Wrong123"));

    assertEquals("Account locked. Contact the front desk", exception.getMessage());
    assertEquals(5, member.getFailedAttempts());
    assertTrue(member.isLocked());
    verify(repository).save(member);
}
@Test
void loginShouldHandleNullEmail() {
    MemberRepository repository = mock(MemberRepository.class);

    when(repository.findByEmail(""))
            .thenReturn(Optional.empty());

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            mock(LoginPolicy.class),
            mock(PasswordEncoder.class),
            Clock.systemUTC()
    );

    assertThrows(BusinessException.class,
            () -> service.login(null, "Strong@123"));

    verify(repository).findByEmail("");
}

@Test
void loginShouldRejectNullPassword() {
    MemberRepository repository = mock(MemberRepository.class);
    LoginPolicy loginPolicy = mock(LoginPolicy.class);
    PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    Member member = new Member(
            "Ahmad Ali",
            25,
            "ahmad@test.com",
            "hashed-password",
            Role.MEMBER,
            LocalDate.now()
    );

    when(repository.findByEmail("ahmad@test.com"))
            .thenReturn(Optional.of(member));

    when(loginPolicy.shouldLock(1)).thenReturn(false);
    when(loginPolicy.failureMessage(1))
            .thenReturn("Invalid credentials");

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            loginPolicy,
            passwordEncoder,
            Clock.systemUTC()
    );

    assertThrows(BusinessException.class,
            () -> service.login("ahmad@test.com", null));

    assertEquals(1, member.getFailedAttempts());
    verify(passwordEncoder, never()).matches(anyString(), anyString());
    verify(repository).save(member);
}

@Test
void unlockShouldResetFailedAttempts() {
    MemberRepository repository = mock(MemberRepository.class);

    Member member = new Member(
            "Ahmad Ali", 25, "ahmad@test.com",
            "hashed-password", Role.MEMBER, LocalDate.now()
    );
    member.setLocked(true);
    member.setFailedAttempts(5);

    when(repository.findById(1L)).thenReturn(Optional.of(member));

    MemberService service = new MemberService(
            repository,
            new RegistrationValidator(),
            new PasswordValidator(),
            new LoginPolicy(),
            mock(PasswordEncoder.class),
            Clock.systemUTC()
    );

    service.unlock(1L);

    assertFalse(member.isLocked());
    assertEquals(0, member.getFailedAttempts());
    verify(repository).save(member);
}
}
