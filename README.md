# PulseFit Gym: Membership and Class Booking System

SE430 Software Testing project. A Spring Boot web application with a database and a web UI implementing 20 BDD requirements. The test code is left for the team to write; JUnit 5, Mockito and JaCoCo are already set up.

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Java 17+ (tested to compile on Java 21) |
| Build | Maven |
| Web | Spring Boot 3.5, Spring MVC, Thymeleaf, Bootstrap 5 |
| Database | H2 (default, no setup) or MySQL (profile `mysql`) via Spring Data JPA |
| Tests (ready to use) | JUnit 5 (Jupiter + Params), Mockito, Spring MockMvc |
| Coverage | JaCoCo (Maven) or the IntelliJ / Eclipse coverage runner |

## Run it

```bash
mvn spring-boot:run
```

Open http://localhost:8080. Demo data is created on first start.

| Account | Email | Password |
| --- | --- | --- |
| Admin / front desk | admin@gym.com | Admin@123 |
| Member, 26 months (10% loyalty) | omar@gym.com | Member@123 |
| Member, 14 months, expires in 10 days | sara@gym.com | Member@123 |
| New members | lina@gym.com, rami@gym.com | Member@123 |

To start again with fresh demo data, stop the app and delete the `data` folder.

### Using MySQL instead of H2

1. Start MySQL and check the username and password in `src/main/resources/application-mysql.properties`.
2. Run `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`. The `gymdb` database and tables are created automatically.

## Writing and running your tests

Everything you need is already in `pom.xml`: JUnit 5 (including `@ParameterizedTest`), Mockito, AssertJ, Spring MockMvc and the JaCoCo coverage plugin. Put your test classes under `src/test/java/com/gymapp/...`, using the same package as the class you test.

* Class names must end in `Test` (for example `CancellationPolicyTest`) or Maven will not run them.
* Rule classes in `com.gymapp.rules` are plain Java: create them with `new` and test them directly. These are the best targets for the EP, BVA, statement and branch coverage tables.
* Services need their repositories mocked with Mockito (`@ExtendWith(MockitoExtension.class)` and `@Mock`).
* Integration tests can use `@SpringBootTest` and `@AutoConfigureMockMvc`. They use the in-memory database set in `src/test/resources/application.properties`.

Run the tests and the coverage report:

```bash
mvn test
```

* Test results: `target/surefire-reports`
* Coverage report: open `target/site/jacoco/index.html` (statement/line and branch coverage per class and method)
* In IntelliJ: right-click `src/test/java` → **More Run/Debug → Run 'All Tests' with Coverage**

Example to start from:

```java
package com.gymapp.rules;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CancellationPolicyTest {

    private final CancellationPolicy policy = new CancellationPolicy();

    @ParameterizedTest(name = "{0}: {1} minutes before start -> {2} JOD")
    @CsvSource({"BVA16-3, 119, 5.00", "BVA16-4, 120, 2.00"})
    void fee(String id, long minutes, String expected) {
        assertEquals(new BigDecimal(expected), policy.fee(minutes));
    }
}
```

## Project structure

```
src/main/java/com/gymapp
├── rules/        Plain Java business rules, one class per rule (no Spring). Main target of white-box tests.
├── service/      Spring services: load and save data, call the rules
├── domain/       JPA entities and enums
├── repository/   Spring Data repositories
├── web/          Controllers, session handling, form parsing
├── config/       Beans, login interceptor, demo data seeder
└── exception/    BusinessException (message shown to the user)
src/main/resources/templates   Thymeleaf pages
src/test/java/com/gymapp        Your tests go here (empty)
src/test/resources               Test database settings (in-memory H2)
```

## Requirement map

| # | Requirement | Rule class | Service method |
| --- | --- | --- | --- |
| 1 | Member registration | `RegistrationValidator.validate` | `MemberService.register` |
| 2 | Password rules | `PasswordValidator.validate` | `MemberService.register` |
| 3 | Login and account lock | `LoginPolicy` | `MemberService.login` |
| 4 | Buy a membership plan | `MembershipRules.validateStartDate` | `MembershipService.purchase` |
| 5 | Card payment | `PaymentValidator.validate` | `MembershipService.pay` |
| 6 | Loyalty discount | `PricingRules.loyaltyDiscountPercent` | `MembershipService.renew` |
| 7 | Renewal window | `MembershipRules.checkRenewal` | `MembershipService.renew` |
| 8 | Freeze membership | `FreezeRules.validate` | `MembershipService.freeze` |
| 9 | Freeze limit per year | `FreezeRules.canFreeze` | `MembershipService.freeze` |
| 10 | Guest passes | `GuestPassRules.validate` | `GuestPassService.issue` |
| 11 | Create a class | `ClassRules.validateDetails` | `ClassService.createClass` |
| 12 | Class time and trainer schedule | `ClassRules.validateTime`, `overlaps` | `ClassService.createClass` |
| 13 | Booking window | `BookingRules.checkWindow` | `BookingService.book` |
| 14 | Booking limits, full classes | `BookingRules.checkMemberLimit`, `hasSpace` | `BookingService.book` |
| 15 | Waitlist | `BookingRules.waitlistPosition` | `BookingService.joinWaitlist`, `cancel` |
| 16 | Late-cancellation fee | `CancellationPolicy.fee` | `BookingService.cancel` |
| 17 | No-show blocking | `NoShowPolicy` | `BookingService.processNoShows` |
| 18 | Class check-in | `CheckInPolicy.validate` | `BookingService.checkIn` |
| 19 | Personal training package | `PricingRules.ptPackagePrice` | `PersonalTrainingService.buy` |
| 20 | Attendance report | `ReportRules` | `ReportService.attendance` |

## Demo script (one step per requirement)

1. **Register** (#1, #2): Register page. Try age 15, then a password without a digit, then valid data.
2. **Lock** (#3): Log in as rami@gym.com with a wrong password 5 times. Unlock him from the Admin page.
3. **Buy and pay** (#4, #5): Log in as your new account → Membership → Buy. On the payment page, try card expiry last month, then a valid card.
4. **Loyalty renewal** (#6, #7): Log in as sara@gym.com (14 months, expires in 10 days) → Renew → 5% off. Omar is told renewal is not open yet.
5. **Freeze** (#8, #9): Do this last, because a frozen member cannot book. As Omar, freeze for 5 days (rejected), then 14 days (accepted; expiry moves). Freezing again is rejected while frozen.
6. **Guests** (#10): Guest passes: a guest aged 15 is rejected; a third guest in a month is rejected.
7. **Classes** (#11, #12): As admin, schedule a class with capacity 0, then one ending after 22:00, then one that overlaps a trainer's class.
8. **Booking and waitlist** (#13–#15): As Omar → Classes. Tomorrow's Spin (capacity 3) is full → Join waitlist. Log in as Lina and cancel her Spin booking; Omar is promoted and gets a notification.
9. **Cancellation fee** (#16): Cancel a class starting in under 2 hours (5 JOD) or within 24 hours (2 JOD).
10. **No-shows** (#17): As admin, click "Process no-shows". Sara gets her 3rd no-show and is blocked for 14 days.
11. **Check-in** (#18): As Omar, check in to "Demo Stretch" (starts 15 minutes after the app starts).
12. **Personal training** (#19): Get a price for 9 and 10 sessions (both 135 JOD), then buy.
13. **Report** (#20): Admin → Attendance report for the last 7 days; try a 32-day range.

## Push to GitHub

```bash
git init
git add .
git commit -m "Gym booking system"
git branch -M main
git remote add origin https://github.com/<your-team>/gym-booking-system.git
git push -u origin main
```

Then add your teammates under **Settings → Collaborators** on GitHub.
