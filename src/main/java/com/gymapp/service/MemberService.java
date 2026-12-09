package com.gymapp.service;

import com.gymapp.domain.Member;
import com.gymapp.domain.Role;
import com.gymapp.exception.BusinessException;
import com.gymapp.repository.MemberRepository;
import com.gymapp.rules.LoginPolicy;
import com.gymapp.rules.PasswordValidator;
import com.gymapp.rules.RegistrationValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Requirements #1 (registration), #2 (password) and #3 (login and account lock).
 */
@Service
@Transactional
public class MemberService {

    static final String LOCKED_MESSAGE = "Account locked. Contact the front desk";
    static final String INVALID_CREDENTIALS = "Invalid credentials";

    private final MemberRepository memberRepository;
    private final RegistrationValidator registrationValidator;
    private final PasswordValidator passwordValidator;
    private final LoginPolicy loginPolicy;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public MemberService(MemberRepository memberRepository, RegistrationValidator registrationValidator,
                         PasswordValidator passwordValidator, LoginPolicy loginPolicy,
                         PasswordEncoder passwordEncoder, Clock clock) {
        this.memberRepository = memberRepository;
        this.registrationValidator = registrationValidator;
        this.passwordValidator = passwordValidator;
        this.loginPolicy = loginPolicy;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public Member register(String fullName, Integer age, String email, String password) {
        registrationValidator.validate(fullName, age, email);
        passwordValidator.validate(password);
        String normalizedEmail = normalize(email);
        if (memberRepository.existsByEmail(normalizedEmail)) {
            throw new BusinessException("Email already in use");
        }
        Member member = new Member(fullName.trim(), age, normalizedEmail,
                passwordEncoder.encode(password), Role.MEMBER, LocalDate.now(clock));
        return memberRepository.save(member);
    }

    public Member login(String email, String password) {
        Member member = memberRepository.findByEmail(normalize(email))
                .orElseThrow(() -> new BusinessException(INVALID_CREDENTIALS));
        if (member.isLocked()) {
            throw new BusinessException(LOCKED_MESSAGE);
        }
        if (password != null && passwordEncoder.matches(password, member.getPasswordHash())) {
            member.setFailedAttempts(0);
            memberRepository.save(member);
            return member;
        }
        int failures = member.getFailedAttempts() + 1;
        member.setFailedAttempts(failures);
        if (loginPolicy.shouldLock(failures)) {
            member.setLocked(true);
            memberRepository.save(member);
            throw new BusinessException(LOCKED_MESSAGE);
        }
        memberRepository.save(member);
        throw new BusinessException(loginPolicy.failureMessage(failures));
    }

    public void unlock(Long memberId) {
        Member member = getMember(memberId);
        member.setLocked(false);
        member.setFailedAttempts(0);
        memberRepository.save(member);
    }

    @Transactional(readOnly = true)
    public Member getMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException("Member not found"));
    }

    @Transactional(readOnly = true)
    public List<Member> allMembers() {
        return memberRepository.findAllByOrderByFullNameAsc();
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
