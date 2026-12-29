package ch.jtaf.domain;

import ch.jtaf.db.tables.SecurityUser;
import ch.jtaf.db.tables.records.SecurityUserRecord;
import ch.martinelli.oss.jooqspring.JooqDAO;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

import static ch.jtaf.db.tables.SecurityUser.SECURITY_USER;

// @formatter:off
@Repository
public class SecurityUserDAO extends JooqDAO<SecurityUser, SecurityUserRecord, Long> {

    public SecurityUserDAO(DSLContext dslContext) {
        super(dslContext, SECURITY_USER);
    }

    /**
     * Finds the user regardless of upper and lower case (UC-001 BR-001).
     */
    public Optional<SecurityUserRecord> findByEmail(String email) {
        return dslContext
            .selectFrom(SECURITY_USER)
            .where(SECURITY_USER.EMAIL.equalIgnoreCase(email))
            // Older accounts may differ only in upper and lower case: prefer the exact match
            .orderBy(SECURITY_USER.EMAIL.eq(email).desc(), SECURITY_USER.ID)
            .limit(1)
            .fetchOptional();
    }

    public Optional<SecurityUserRecord> findByValidPasswordResetHash(String hash, OffsetDateTime now) {
        return dslContext
            .selectFrom(SECURITY_USER)
            .where(SECURITY_USER.PASSWORD_RESET_HASH.eq(hash))
            .and(SECURITY_USER.PASSWORD_RESET_EXPIRES_AT.gt(now))
            .fetchOptional();
    }

}
