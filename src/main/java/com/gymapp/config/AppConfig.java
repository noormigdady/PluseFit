package com.gymapp.config;

import com.gymapp.rules.BookingRules;
import com.gymapp.rules.CancellationPolicy;
import com.gymapp.rules.CheckInPolicy;
import com.gymapp.rules.ClassRules;
import com.gymapp.rules.FreezeRules;
import com.gymapp.rules.GuestPassRules;
import com.gymapp.rules.LoginPolicy;
import com.gymapp.rules.MembershipRules;
import com.gymapp.rules.NoShowPolicy;
import com.gymapp.rules.PasswordValidator;
import com.gymapp.rules.PaymentValidator;
import com.gymapp.rules.PricingRules;
import com.gymapp.rules.RegistrationValidator;
import com.gymapp.rules.ReportRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;

/**
 * The rule classes are plain Java (no Spring annotations) so they can be unit tested
 * with "new". They are registered as beans here.
 */
@Configuration
public class AppConfig {

    /** All "now" and "today" values come from this clock, so tests can fix the time. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public RegistrationValidator registrationValidator() {
        return new RegistrationValidator();
    }

    @Bean
    public PasswordValidator passwordValidator() {
        return new PasswordValidator();
    }

    @Bean
    public LoginPolicy loginPolicy() {
        return new LoginPolicy();
    }

    @Bean
    public MembershipRules membershipRules() {
        return new MembershipRules();
    }

    @Bean
    public PaymentValidator paymentValidator() {
        return new PaymentValidator();
    }

    @Bean
    public PricingRules pricingRules() {
        return new PricingRules();
    }

    @Bean
    public FreezeRules freezeRules() {
        return new FreezeRules();
    }

    @Bean
    public GuestPassRules guestPassRules() {
        return new GuestPassRules();
    }

    @Bean
    public ClassRules classRules() {
        return new ClassRules();
    }

    @Bean
    public BookingRules bookingRules() {
        return new BookingRules();
    }

    @Bean
    public CancellationPolicy cancellationPolicy() {
        return new CancellationPolicy();
    }

    @Bean
    public NoShowPolicy noShowPolicy() {
        return new NoShowPolicy();
    }

    @Bean
    public CheckInPolicy checkInPolicy() {
        return new CheckInPolicy();
    }

    @Bean
    public ReportRules reportRules() {
        return new ReportRules();
    }
}
