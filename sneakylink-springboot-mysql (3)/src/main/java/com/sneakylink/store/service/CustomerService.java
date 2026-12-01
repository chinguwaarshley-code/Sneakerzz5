package com.sneakylink.store.service;

import com.sneakylink.store.model.CustomerLoginRequest;
import com.sneakylink.store.model.CustomerProfile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CustomerService {

    private final JdbcTemplate jdbc;

    public CustomerService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public CustomerProfile loginOrRegister(CustomerLoginRequest req) {
        String firstName = normalizeOrDefault(req.firstName(), "Guest");
        String lastName = normalizeOrDefault(req.lastName(), "Shopper");
        String idNumber = normalizeOrDefault(
            req.idNumber(),
            "GUEST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT)
        );
        String email = normalizeOrDefault(
            req.email(),
            idNumber.toLowerCase(Locale.ROOT) + "@sneakylink.local"
        );
        String phone = normalizeOrDefault(req.phoneNumber(), "N/A");
        String sex = normalizeSex(req.sex());
        LocalDate dob = req.dateOfBirth() != null ? req.dateOfBirth() : LocalDate.of(1998, 1, 15);
        String location = normalizeOrDefault(req.location(), "City Centre");
        String addressLine = normalizeOrDefault(req.addressLine(), "Main Street");
        String city = normalizeOrDefault(req.city(), "Bulawayo");
        String country = normalizeOrDefault(req.country(), "Zimbabwe");
        String code = "CUST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);

        String upsertSql = """
            INSERT INTO customers (
                customer_code, first_name, last_name, id_number, email, phone_number,
                sex, date_of_birth, location, address_line, city, country, last_login_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE
                first_name = VALUES(first_name),
                last_name = VALUES(last_name),
                email = VALUES(email),
                phone_number = COALESCE(VALUES(phone_number), phone_number),
                sex = VALUES(sex),
                date_of_birth = VALUES(date_of_birth),
                location = VALUES(location),
                address_line = VALUES(address_line),
                city = VALUES(city),
                country = VALUES(country),
                last_login_at = CURRENT_TIMESTAMP
            """;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(upsertSql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, code);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, idNumber);
            ps.setString(5, email);
            ps.setString(6, phone);
            ps.setString(7, sex);
            ps.setDate(8, Date.valueOf(dob));
            ps.setString(9, location);
            ps.setString(10, addressLine);
            ps.setString(11, city);
            ps.setString(12, country);
            return ps;
        }, keyHolder);

        Integer customerId = fetchCustomerIdByIdNumber(idNumber);
        ensureActiveCartExists(customerId);
        return getById(customerId);
    }

    public CustomerProfile getById(Integer customerId) {
        String sql = """
            SELECT id, customer_code, first_name, last_name, id_number, email, phone_number,
                   sex, date_of_birth,
                   TIMESTAMPDIFF(YEAR, date_of_birth, CURDATE()) AS age,
                   location, address_line, city, country
            FROM customers
            WHERE id = ?
            """;
        List<CustomerProfile> list = jdbc.query(sql, (rs, rowNum) -> new CustomerProfile(
            rs.getInt("id"),
            rs.getString("customer_code"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("id_number"),
            rs.getString("email"),
            rs.getString("phone_number"),
            rs.getString("sex"),
            rs.getDate("date_of_birth").toLocalDate(),
            rs.getInt("age"),
            rs.getString("location"),
            rs.getString("address_line"),
            rs.getString("city"),
            rs.getString("country")
        ), customerId);

        if (list.isEmpty()) {
            throw new IllegalArgumentException("Customer not found with id: " + customerId);
        }
        return list.get(0);
    }

    public void ensureActiveCartExists(Integer customerId) {
        jdbc.update("""
            INSERT INTO shopping_carts (customer_id, status)
            VALUES (?, 'active')
            ON DUPLICATE KEY UPDATE
                status = 'active',
                updated_at = CURRENT_TIMESTAMP
            """, customerId);
    }

    private Integer fetchCustomerIdByIdNumber(String idNumber) {
        return jdbc.queryForObject("SELECT id FROM customers WHERE id_number = ?", Integer.class, idNumber);
    }

    private String normalizeOrDefault(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }

    private String normalizeSex(String val) {
        if (val == null || val.isBlank()) return "Prefer not to say";
        return switch (val.trim().toLowerCase(Locale.ROOT)) {
            case "male", "m" -> "Male";
            case "female", "f" -> "Female";
            case "other" -> "Other";
            default -> "Prefer not to say";
        };
    }
}
