package ch.jtaf.domain;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Realizes UC-006 (Reset password).
 */
@Service
public class PasswordResetService {

	/** BR-081 */
	static final Duration VALIDITY = Duration.ofMinutes(60);

	/** BR-082 */
	static final Duration WAITING_TIME = Duration.ofMinutes(2);

	private static final int TOKEN_BYTES = 32;

	private final SecurityUserDAO securityUserDAO;

	private final PasswordEncoder passwordEncoder;

	private final AccountEmail accountEmail;

	private final SecureRandom secureRandom = new SecureRandom();

	public PasswordResetService(SecurityUserDAO securityUserDAO, PasswordEncoder passwordEncoder,
			AccountEmail accountEmail) {
		this.securityUserDAO = securityUserDAO;
		this.passwordEncoder = passwordEncoder;
		this.accountEmail = accountEmail;
	}

	/**
	 * Sends a reset link if there is an account with this e-mail. The caller gets no
	 * information about whether the account exists (BR-080).
	 */
	@Transactional
	public void requestReset(String email, Locale locale) {
		var now = OffsetDateTime.now();

		securityUserDAO.findByEmail(email).ifPresent(user -> {
			var expiresAt = user.getPasswordResetExpiresAt();
			if (expiresAt != null && expiresAt.minus(VALIDITY).plus(WAITING_TIME).isAfter(now)) {
				return;
			}

			var token = createToken();
			user.setPasswordResetHash(hash(token));
			user.setPasswordResetExpiresAt(now.plus(VALIDITY));
			user.store();

			accountEmail.sendPasswordReset(user.getEmail(), token, locale);
		});
	}

	public boolean isValid(String token) {
		return securityUserDAO.findByValidPasswordResetHash(hash(token), OffsetDateTime.now()).isPresent();
	}

	/**
	 * Sets the new password and uses up the token.
	 * @return false if the token is not valid (any more)
	 */
	@Transactional
	public boolean resetPassword(String token, String newPassword) {
		var user = securityUserDAO.findByValidPasswordResetHash(hash(token), OffsetDateTime.now());

		user.ifPresent(it -> {
			it.setSecret(passwordEncoder.encode(newPassword));
			it.setPasswordResetHash(null);
			it.setPasswordResetExpiresAt(null);
			// BR-083: only the owner of the mailbox can have the token
			it.setConfirmed(true);
			it.setConfirmationId(null);
			it.store();
		});

		return user.isPresent();
	}

	private String createToken() {
		var bytes = new byte[TOKEN_BYTES];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static String hash(String token) {
		try {
			var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
