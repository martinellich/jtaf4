package ch.jtaf.domain;

import ch.jtaf.TestcontainersConfiguration;
import ch.jtaf.usecase.UseCase;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static ch.jtaf.db.tables.SecurityUser.SECURITY_USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Service-level tests for UC-003 (Sign in), Step 4 and BR-005.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class UserDetailsServiceImplTest {

	@SuppressWarnings("unused")
	@MockitoBean
	private JavaMailSender javaMailSender;

	@Autowired
	private UserDetailsServiceImpl userDetailsService;

	@Autowired
	private DSLContext dslContext;

	@Autowired
	private UserService userService;

	@Test
	@UseCase(id = "UC-003")
	void load_user_by_username() {
		UserDetails userDetails = userDetailsService.loadUserByUsername("simon@martinelli.ch");

		assertThat(userDetails.getUsername()).isEqualTo("simon@martinelli.ch");
		assertThat(userDetails.isEnabled()).isTrue();
	}

	@Test
	@UseCase(id = "UC-003", scenario = "A2: Account not confirmed", businessRules = "BR-005")
	void unconfirmed_user_is_disabled() throws UserAlreadyExistException {
		userService.createUser("Ursula", "Unbestaetigt", "ursula.unbestaetigt@nodomain.xyz", "pass",
				java.util.Locale.GERMAN);

		UserDetails userDetails = userDetailsService.loadUserByUsername("ursula.unbestaetigt@nodomain.xyz");

		assertThat(userDetails.isEnabled()).isFalse();
	}

	@Test
	@UseCase(id = "UC-003", businessRules = "BR-001")
	void load_user_ignores_case() {
		UserDetails userDetails = userDetailsService.loadUserByUsername("Simon@Martinelli.ch");

		assertThat(userDetails.getUsername()).isEqualTo("simon@martinelli.ch");
	}

	@Test
	@UseCase(id = "UC-003", businessRules = "BR-001")
	void older_accounts_that_differ_in_case_keep_their_own_login() {
		for (String email : List.of("old.account@nodomain.xyz", "Old.Account@nodomain.xyz")) {
			dslContext.insertInto(SECURITY_USER)
				.set(SECURITY_USER.FIRST_NAME, "Old")
				.set(SECURITY_USER.LAST_NAME, "Account")
				.set(SECURITY_USER.EMAIL, email)
				.set(SECURITY_USER.SECRET, "secret")
				.execute();
		}

		assertThat(userDetailsService.loadUserByUsername("old.account@nodomain.xyz").getUsername())
			.isEqualTo("old.account@nodomain.xyz");
		assertThat(userDetailsService.loadUserByUsername("Old.Account@nodomain.xyz").getUsername())
			.isEqualTo("Old.Account@nodomain.xyz");
	}

	@Test
	@UseCase(id = "UC-003", scenario = "A1: Invalid credentials")
	void load_unknown_user() {
		assertThatExceptionOfType(UsernameNotFoundException.class)
			.isThrownBy(() -> userDetailsService.loadUserByUsername("jane@doe.com"));
	}

}
