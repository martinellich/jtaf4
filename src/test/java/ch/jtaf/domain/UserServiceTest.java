package ch.jtaf.domain;

import ch.jtaf.TestcontainersConfiguration;
import ch.jtaf.db.tables.records.SecurityUserRecord;
import ch.jtaf.usecase.UseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class UserServiceTest {

	@SuppressWarnings("unused")
	@MockitoBean
	private JavaMailSender javaMailSender;

	@Autowired
	private UserService userService;

	@Test
	void create_user_and_confirm() {
		assertThatNoException().isThrownBy(() -> {
			SecurityUserRecord user = userService.createUser("Peter", "Muster", "peter.muster@nodomain.xyz", "pass",
					Locale.of("de", "CH"));

			boolean confirmed = userService.confirm(user.getConfirmationId());

			assertThat(confirmed).isTrue();
		});
	}

	@Test
	void confirm_is_single_use() throws UserAlreadyExistException {
		SecurityUserRecord user = userService.createUser("Paula", "Muster", "paula.muster@nodomain.xyz", "pass",
				Locale.of("de", "CH"));
		String confirmationId = user.getConfirmationId();

		assertThat(userService.confirm(confirmationId)).isTrue();
		assertThat(userService.confirm(confirmationId)).isFalse();
	}

	@Test
	void confirm_with_invalid_confirmation_id() {
		boolean confirmed = userService.confirm(UUID.randomUUID().toString());

		assertThat(confirmed).isFalse();
	}

	@Test
	void user_exist() {
		assertThatExceptionOfType(UserAlreadyExistException.class).isThrownBy(
				() -> userService.createUser("Simon", "Martinelli", "simon@martinelli.ch", "pass", Locale.GERMAN));
	}

	@Test
	@UseCase(id = "UC-001", scenario = "A1: E-mail already registered", businessRules = "BR-001")
	void user_exist_with_different_case() {
		assertThatExceptionOfType(UserAlreadyExistException.class).isThrownBy(
				() -> userService.createUser("Simon", "Martinelli", "Simon@Martinelli.ch", "pass", Locale.GERMAN));
	}

	@Test
	@UseCase(id = "UC-001", businessRules = "BR-001")
	void email_is_stored_in_lower_case() throws UserAlreadyExistException {
		SecurityUserRecord user = userService.createUser("Petra", "Muster", "Petra.Muster@Nodomain.xyz", "pass",
				Locale.GERMAN);

		assertThat(user.getEmail()).isEqualTo("petra.muster@nodomain.xyz");
	}

	@Test
	@UseCase(id = "UC-001", scenario = "A3: Confirmation e-mail cannot be sent")
	void user_is_not_created_when_mail_fails() {
		doThrow(new MailSendException("Mail server down")).doNothing()
			.when(javaMailSender)
			.send(any(MimeMessagePreparator.class));

		assertThatExceptionOfType(MailSendException.class).isThrownBy(
				() -> userService.createUser("Pia", "Muster", "pia.muster@nodomain.xyz", "pass", Locale.GERMAN));

		// The first attempt was rolled back, so the same address can register again
		assertThatNoException().isThrownBy(
				() -> userService.createUser("Pia", "Muster", "pia.muster@nodomain.xyz", "pass", Locale.GERMAN));
	}

}
