package ch.jtaf.domain;

import ch.jtaf.db.tables.records.SecurityUserRecord;
import org.jooq.DSLContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static ch.jtaf.db.tables.SecurityGroup.SECURITY_GROUP;
import static ch.jtaf.db.tables.SecurityUser.SECURITY_USER;
import static ch.jtaf.db.tables.UserGroup.USER_GROUP;

@Service
public class UserService {

	private final DSLContext dslContext;

	private final PasswordEncoder passwordEncoder;

	private final ConfirmationEmail confirmationEmail;

	public UserService(DSLContext dslContext, PasswordEncoder passwordEncoder, ConfirmationEmail confirmationEmail) {
		this.dslContext = dslContext;
		this.passwordEncoder = passwordEncoder;
		this.confirmationEmail = confirmationEmail;
	}

	// @formatter:off
    @Transactional(rollbackFor = UserAlreadyExistException.class)
    public SecurityUserRecord createUser(String firstName, String lastName, String email, String password,
            Locale locale) throws UserAlreadyExistException {

        var count = dslContext
            .selectCount()
            .from(SECURITY_USER)
            .where(SECURITY_USER.EMAIL.equalIgnoreCase(email))
            .fetchOneInto(Integer.class);
        if (count != null && count > 0) {
            throw new UserAlreadyExistException();
        }
        var user = dslContext.newRecord(SECURITY_USER);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email.toLowerCase(Locale.ROOT));
        user.setSecret(passwordEncoder.encode(password));
        user.setConfirmationId(UUID.randomUUID().toString());
        user.setConfirmed(false);
        user.store();

        var group = dslContext.selectFrom(SECURITY_GROUP).where(SECURITY_GROUP.NAME.eq("USER")).fetchOne();

        if (group != null) {
            var userGroup = dslContext.newRecord(USER_GROUP);
            userGroup.setUserId(user.getId());
            userGroup.setGroupId(group.getId());
            userGroup.store();

            confirmationEmail.send(user.getEmail(), user.getConfirmationId(), locale);

            return user;
        }
        else {
            throw new IllegalStateException("USER role does not exist!");
        }
    }
    // @formatter:on

	// @formatter:off
    @Transactional
    public boolean confirm(String confirmationId) {
        var securityUser = dslContext
            .selectFrom(SECURITY_USER)
            .where(SECURITY_USER.CONFIRMATION_ID.eq(confirmationId))
            .fetchOne();

        if (securityUser != null) {
            securityUser.setConfirmed(true);
            securityUser.setConfirmationId(null);
            securityUser.store();

            return true;
        }
        else {
            return false;
        }
    }
    // @formatter:on

}
