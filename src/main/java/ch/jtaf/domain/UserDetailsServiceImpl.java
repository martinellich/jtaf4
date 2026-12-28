package ch.jtaf.domain;

import org.jooq.DSLContext;
import org.springframework.context.annotation.Primary;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import static ch.jtaf.db.tables.SecurityGroup.SECURITY_GROUP;
import static ch.jtaf.db.tables.SecurityUser.SECURITY_USER;
import static ch.jtaf.db.tables.UserGroup.USER_GROUP;

/**
 * Realizes UC-003 (Sign in), Step 4: loads the user from {@code SECURITY_USER}.
 * Unconfirmed users are returned as disabled (A2, BR-005). The e-mail is matched
 * regardless of upper and lower case (BR-001).
 */
// @formatter:off
@Service
@Primary
public class UserDetailsServiceImpl implements UserDetailsService {

    private final DSLContext dslContext;

    public UserDetailsServiceImpl(DSLContext dslContext) {
        this.dslContext = dslContext;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var securityUserRecord = dslContext
            .selectFrom(SECURITY_USER)
            .where(SECURITY_USER.EMAIL.equalIgnoreCase(username))
            // Older accounts may differ only in upper and lower case: prefer the exact match
            .orderBy(SECURITY_USER.EMAIL.eq(username).desc(), SECURITY_USER.ID)
            .limit(1)
            .fetchOne();

        if (securityUserRecord != null) {
            var groups = dslContext
                .select(USER_GROUP.securityGroup().NAME)
                .from(USER_GROUP)
                .where(USER_GROUP.USER_ID.eq(securityUserRecord.getId()))
                .fetch();

            return new User(securityUserRecord.getEmail(), securityUserRecord.getSecret(),
                    Boolean.TRUE.equals(securityUserRecord.getConfirmed()), true, true, true,
                    groups.stream()
                        .map(group -> new SimpleGrantedAuthority("ROLE_" + group.getValue(SECURITY_GROUP.NAME)))
                        .toList());
        }
        else {
            throw new UsernameNotFoundException(username);
        }
    }

}
