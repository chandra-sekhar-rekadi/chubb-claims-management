package com.chubb.claims.seed;

import com.chubb.claims.domain.*;
import com.chubb.claims.repo.ClaimRepository;
import com.chubb.claims.repo.PolicyRepository;
import com.chubb.claims.repo.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Inserts demo data on first start (only when userdetails is empty). Logins: aisha / Pass@123, ravi / Ravi@123. */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final PolicyRepository policies;
    private final ClaimRepository claims;
    private final PasswordEncoder encoder;

    public DemoDataSeeder(UserRepository users, PolicyRepository policies, ClaimRepository claims, PasswordEncoder encoder) {
        this.users = users;
        this.policies = policies;
        this.claims = claims;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) { return; }

        Long aisha = users.save(new UserAccount("aisha", encoder.encode("Pass@123"), "Aisha Rahman", "aisha@example.com")).getUserId();
        Long ravi = users.save(new UserAccount("ravi", encoder.encode("Ravi@123"), "Ravi Kumar", "ravi@example.com")).getUserId();

        policies.save(new Policy("POL-MTR-100234", aisha, PolicyStatus.ACTIVE, d("2026-03-15"), d("2027-03-14"), "Aisha Rahman", "Motor", "Private Car Comprehensive"));
        policies.save(new Policy("POL-FIR-200871", aisha, PolicyStatus.ACTIVE, d("2026-06-01"), d("2027-05-31"), "Aisha Rahman", "Fire", "Standard Fire & Special Perils"));
        policies.save(new Policy("POL-MAR-300456", aisha, PolicyStatus.ACTIVE, d("2026-01-10"), d("2027-01-09"), "Aisha Rahman", "Marine", "Marine Cargo Open Policy"));
        policies.save(new Policy("POL-HOM-400129", aisha, PolicyStatus.EXPIRED, d("2025-04-01"), d("2026-03-31"), "Aisha Rahman", "Property", "Householder Package"));
        policies.save(new Policy("POL-MTR-100987", ravi, PolicyStatus.ACTIVE, d("2026-08-20"), d("2027-08-19"), "Ravi Kumar", "Motor", "Two Wheeler Package"));
        policies.save(new Policy("POL-FIR-200345", ravi, PolicyStatus.EXPIRED, d("2025-02-01"), d("2026-01-31"), "Ravi Kumar", "Fire", "Standard Fire & Special Perils"));

        claims.save(new Claim("C48213907561", "POL-MTR-100234", d("2026-11-18"), "14:35", NatureOfLoss.ACCIDENT, "Outer Ring Road, Hyderabad", "Rear-ended at traffic signal", "9876543210", bd(45000), t("2026-11-19T10:30:00")));
        claims.save(new Claim("C73015528419", "POL-FIR-200871", d("2026-10-05"), "02:10", NatureOfLoss.FIRE, "Warehouse 4, Guntur Industrial Estate", "Short circuit in godown", "9876543210", bd(850000), t("2026-10-05T08:15:00")));
        claims.save(new Claim("C20987146302", "POL-MAR-300456", d("2026-09-22"), "09:00", NatureOfLoss.SHORTAGE, "Visakhapatnam Port", "Shortage of 12 cartons on delivery", "9876543210", bd(120000), t("2026-09-23T11:05:00")));
        claims.save(new Claim("C91530274865", "POL-FIR-200871", d("2026-11-02"), "18:45", NatureOfLoss.LEAKAGE, "Cold storage unit, Vijayawada", "Refrigerant leakage damaged stock", "9876543210", bd(230000), t("2026-11-03T09:40:00")));
        claims.save(new Claim("C65402318790", "POL-MTR-100234", d("2026-08-12"), "21:20", NatureOfLoss.ACCIDENT, "NH16 near Guntur", "Side collision with a truck", "9876543210", bd(78500), t("2026-08-13T07:55:00")));
        claims.save(new Claim("C30871625940", "POL-MTR-100987", d("2026-10-11"), "07:50", NatureOfLoss.ACCIDENT, "Mangalagiri Road", "Two-wheeler skid on wet road", "9123456780", bd(18000), t("2026-10-11T12:20:00")));
    }

    private static LocalDate d(String s) { return LocalDate.parse(s); }
    private static LocalDateTime t(String s) { return LocalDateTime.parse(s); }
    private static BigDecimal bd(long v) { return BigDecimal.valueOf(v); }
}
