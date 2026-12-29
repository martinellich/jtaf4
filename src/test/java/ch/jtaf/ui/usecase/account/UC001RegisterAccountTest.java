package ch.jtaf.ui.usecase.account;

import ch.jtaf.ui.AbstractViewTest;
import ch.jtaf.ui.RegisterView;
import ch.jtaf.usecase.UseCase;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/**
 * UC-001: Register account.
 * <p>
 * See {@code docs/use_cases/uc-001-register-account.md}.
 */
class UC001RegisterAccountTest extends AbstractViewTest {

	@Autowired
	private JavaMailSender mailSender;

	@Test
	void register() {
		setupVaadin();

		navigate(RegisterView.class);

		test(find(TextField.class).withCaption("First Name").single()).setValue("John");
		test(find(TextField.class).withCaption("Last Name").single()).setValue("Doe");
		test(find(EmailField.class).withCaption("Email").single()).setValue("john@doe.dev");
		test(find(PasswordField.class).withCaption("Password").single()).setValue("pass");
		test(find(PasswordField.class).withCaption("Confirm Password").single()).setValue("pass");
		test(find(Button.class).withText("Register").single()).click();

		Notification notification = find(Notification.class).single();
		assertThat(test(notification).getText())
			.isEqualTo("Thanks for registering. An email was sent to your address. Please check your inbox.");
	}

	@Test
	void register_with_missing_fields_is_blocked() {
		setupVaadin();

		navigate(RegisterView.class);

		test(find(Button.class).withText("Register").single()).click();

		assertThat(find(Notification.class).all()).isEmpty();
		assertThat(find(TextField.class).withCaption("First Name").single().isInvalid()).isTrue();
	}

	@Test
	void register_with_invalid_email_is_blocked() {
		setupVaadin();

		navigate(RegisterView.class);

		test(find(TextField.class).withCaption("First Name").single()).setValue("John");
		test(find(TextField.class).withCaption("Last Name").single()).setValue("Doe");
		test(find(EmailField.class).withCaption("Email").single()).setValue("not-an-email");
		test(find(PasswordField.class).withCaption("Password").single()).setValue("pass");
		test(find(PasswordField.class).withCaption("Confirm Password").single()).setValue("pass");
		test(find(Button.class).withText("Register").single()).click();

		assertThat(find(Notification.class).all()).isEmpty();
		assertThat(find(EmailField.class).withCaption("Email").single().isInvalid()).isTrue();
	}

	@Test
	@UseCase(id = "UC-001", scenario = "A3: Confirmation e-mail cannot be sent")
	void register_shows_message_when_mail_fails() {
		doThrow(new MailSendException("Mail server down")).when(mailSender).send(any(MimeMessagePreparator.class));
		setupVaadin();

		navigate(RegisterView.class);

		test(find(TextField.class).withCaption("First Name").single()).setValue("Jim");
		test(find(TextField.class).withCaption("Last Name").single()).setValue("Doe");
		test(find(EmailField.class).withCaption("Email").single()).setValue("jim@doe.dev");
		test(find(PasswordField.class).withCaption("Password").single()).setValue("pass");
		test(find(PasswordField.class).withCaption("Confirm Password").single()).setValue("pass");
		test(find(Button.class).withText("Register").single()).click();

		assertThat(test(find(Notification.class).single()).getText()).isEqualTo(
				"The confirmation email could not be sent. Your account was not created. Please try again later.");
		assertThat(find(EmailField.class).withCaption("Email").single().getValue()).isEqualTo("jim@doe.dev");
	}

	@Test
	@UseCase(id = "UC-001", scenario = "A2: Required field missing or invalid", businessRules = "BR-078")
	void register_with_different_passwords_is_blocked() {
		setupVaadin();

		navigate(RegisterView.class);

		test(find(TextField.class).withCaption("First Name").single()).setValue("Jane");
		test(find(TextField.class).withCaption("Last Name").single()).setValue("Roe");
		test(find(EmailField.class).withCaption("Email").single()).setValue("jane@roe.dev");
		test(find(PasswordField.class).withCaption("Password").single()).setValue("pass");
		test(find(PasswordField.class).withCaption("Confirm Password").single()).setValue("other");
		test(find(Button.class).withText("Register").single()).click();

		assertThat(find(Notification.class).all()).isEmpty();
		PasswordField confirmation = find(PasswordField.class).withCaption("Confirm Password").single();
		assertThat(confirmation.isInvalid()).isTrue();
		assertThat(confirmation.getErrorMessage()).isEqualTo("The passwords do not match");
	}

	@Test
	@UseCase(id = "UC-001", scenario = "A2: Required field missing or invalid", businessRules = "BR-078")
	void correcting_the_first_password_clears_the_error() {
		setupVaadin();

		navigate(RegisterView.class);

		PasswordField password = find(PasswordField.class).withCaption("Password").single();
		PasswordField confirmation = find(PasswordField.class).withCaption("Confirm Password").single();
		test(password).setValue("pas");
		assertThat(confirmation.isInvalid()).isFalse();
		test(confirmation).setValue("pass");
		assertThat(confirmation.isInvalid()).isTrue();

		test(password).setValue("pass");

		assertThat(confirmation.isInvalid()).isFalse();
	}

}
