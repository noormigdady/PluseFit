package com.gymapp.config;

import com.gymapp.domain.Booking;
import com.gymapp.domain.BookingStatus;
import com.gymapp.domain.GymClass;
import com.gymapp.domain.Member;
import com.gymapp.domain.Membership;
import com.gymapp.domain.PlanType;
import com.gymapp.domain.Role;
import com.gymapp.domain.Trainer;
import com.gymapp.repository.BookingRepository;
import com.gymapp.repository.GymClassRepository;
import com.gymapp.repository.MemberRepository;
import com.gymapp.repository.MembershipRepository;
import com.gymapp.repository.TrainerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/**
 * Fills an empty database with demo data so every requirement can be shown in the demo.
 * Logins: admin@gym.com / Admin@123, omar@gym.com / Member@123 (and sara, lina, rami).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final String MEMBER_PASSWORD = "Member@123";

    private final MemberRepository memberRepository;
    private final MembershipRepository membershipRepository;
    private final TrainerRepository trainerRepository;
    private final GymClassRepository gymClassRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DataSeeder(MemberRepository memberRepository, MembershipRepository membershipRepository,
                      TrainerRepository trainerRepository, GymClassRepository gymClassRepository,
                      BookingRepository bookingRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.memberRepository = memberRepository;
        this.membershipRepository = membershipRepository;
        this.trainerRepository = trainerRepository;
        this.gymClassRepository = gymClassRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (memberRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);

        memberRepository.save(new Member("Gym Admin", 35, "admin@gym.com",
                passwordEncoder.encode("Admin@123"), Role.ADMIN, today));

        // Omar: member for 26 months (10% loyalty discount), active quarterly plan.
        Member omar = member("Omar Haddad", 22, "omar@gym.com", today.minusMonths(26));
        paidMembership(omar, PlanType.QUARTERLY, today.minusDays(20));
        // Sara: member for 14 months (5% discount), monthly plan expiring in 10 days (renewal demo).
        Member sara = member("Sara Khalil", 28, "sara@gym.com", today.minusMonths(14));
        paidMembership(sara, PlanType.MONTHLY, today.plusDays(10).minusMonths(1));
        Member lina = member("Lina Saleh", 19, "lina@gym.com", today.minusDays(5));
        paidMembership(lina, PlanType.MONTHLY, today.minusDays(5));
        Member rami = member("Rami Nasser", 31, "rami@gym.com", today.minusDays(2));
        paidMembership(rami, PlanType.MONTHLY, today.minusDays(2));

        Trainer hana = trainerRepository.save(new Trainer("Hana"));
        Trainer khaled = trainerRepository.save(new Trainer("Khaled"));
        Trainer rania = trainerRepository.save(new Trainer("Rania"));

        // Timetable from 3 days ago to 6 days ahead.
        for (int day = -3; day <= 6; day++) {
            LocalDate date = today.plusDays(day);
            GymClass yoga = gymClassRepository.save(
                    new GymClass("Morning Yoga", hana, date.atTime(LocalTime.of(7, 0)), 60, 20));
            GymClass spin = gymClassRepository.save(
                    new GymClass("Spin", khaled, date.atTime(LocalTime.of(18, 0)), 45, 3));
            GymClass hiit = gymClassRepository.save(
                    new GymClass("HIIT", rania, date.atTime(LocalTime.of(19, 30)), 60, 15));

            if (day < 0) {
                // Past classes for the attendance report and no-show demo.
                booking(omar, yoga, BookingStatus.ATTENDED, now.minusDays(5));
                booking(lina, yoga, BookingStatus.ATTENDED, now.minusDays(5));
                if (day >= -2) {
                    booking(sara, spin, BookingStatus.NO_SHOW, now.minusDays(5));
                }
                if (day == -1) {
                    // Will become Sara's 3rd no-show when the admin runs "Process no-shows".
                    booking(sara, hiit, BookingStatus.CONFIRMED, now.minusDays(5));
                }
            }
            if (day == 1) {
                // Tomorrow's Spin is full (capacity 3): Omar can join the waitlist.
                booking(sara, spin, BookingStatus.CONFIRMED, now.minusDays(1));
                booking(lina, spin, BookingStatus.CONFIRMED, now.minusDays(1));
                booking(rami, spin, BookingStatus.CONFIRMED, now.minusDays(1));
            }
        }

        // A class starting in 15 minutes so Omar can check in during the demo.
        GymClass demo = gymClassRepository.save(
                new GymClass("Demo Stretch", rania, now.plusMinutes(15), 30, 10));
        booking(omar, demo, BookingStatus.CONFIRMED, now.minusDays(1));
    }

    private Member member(String name, int age, String email, LocalDate since) {
        return memberRepository.save(new Member(name, age, email,
                passwordEncoder.encode(MEMBER_PASSWORD), Role.MEMBER, since));
    }

    private void paidMembership(Member member, PlanType plan, LocalDate start) {
        Membership membership = new Membership(member, plan, start, start.plusMonths(plan.getMonths()),
                plan.getPrice());
        membership.setPaid(true);
        membershipRepository.save(membership);
    }

    private void booking(Member member, GymClass gymClass, BookingStatus status, LocalDateTime createdAt) {
        bookingRepository.save(new Booking(member, gymClass, status, createdAt));
    }
}
