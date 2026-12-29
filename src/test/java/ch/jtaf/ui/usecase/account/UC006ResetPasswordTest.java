package ch.jtaf.ui.usecase.account;

import ch.jtaf.domain.PasswordResetService;
import ch.jtaf.domain.UserAlreadyExistException;
import ch.jtaf.domain.UserService;
import ch.jtaf.ui.AbstractViewTest;
import ch.jtaf.ui.ForgotPasswordView;
import ch.jtaf.ui.LoginView;
import ch.jtaf.usecase.UseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.AbstractLogin;
import com.vaadin.flow.component.login.LoginOverlay;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.router.QueryParameters;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Pattern;

import static ch.jtaf.db.tables.SecurityUser.SECURITY_USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * UC-006: Reset password.
 * <p>
 * See {@code docs/use_cases/uc-006-reset-password.md}.
 */
class UC006ResetPasswordTest extends AbstractViewTest {

	private static final String OLD_PASSWORD = "old-password";

	private static final String NEW_PASSWORD = "new-password";

	private static final String SENT_MESSAGE = "If there is an account with this email address, we have sent you a link. Please check your inbox. The link is valid for 60 minutes.";

	@Autowired
	private JavaMailSender mailSender;

	@Autowired
	private UserService userService;

	@Autowired
	private PasswordResetService passwordResetService;

	@Autowired
	private UserDetailsService userDetailsService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private DSLContext dslContext;

	private String email;

	@BeforeEach
	void createUser() throws UserAlreadyExistException {
		email = "uc006." + UUID.randomUUID() + "@nodomain.xyz";
		var user = userService.createUser("Rosa", "Reset", email, OLD_PASSWORD, Locale.ENGLISH);
		userService.confirm(user.getConfirmationId());
		clearInvocations(mailSender);
	}

	@Test
	@UseCase(id = "UC-003", scenario = "A4: Password forgotten")
	void login_leads_to_forgot_password() {
		setupVaadin();
		navigate(LoginView.class);

		var overlay = find(LoginOverlay.class).single();
		assertThat(overlay.isForgotPasswordButtonVisible()).isTrue();
		ComponentUtil.fireEvent(overlay, new AbstractLogin.ForgotPasswordEvent(overlay, true));

		assertThat(find(EmailField.class).withCaption("Email").all()).hasSize(1);
	}

	@Test
	@UseCase(id = "UC-006", businessRules = { "BR-081", "BR-084" })
	void reset_password() throws Exception {
		setupVaadin();
		requestInView(email.toUpperCase(Locale.ROOT));
		assertThat(find(Paragraph.class).withText(SENT_MESSAGE).all()).hasSize(1);
		String token = tokenFromEmail();

		openLink(token);
		enterPasswords(NEW_PASSWORD, NEW_PASSWORD);

		assertThat(test(find(Notification.class).single()).getText())
			.isEqualTo("Your password has been changed. You can now log in.");
		assertThat(find(LoginOverlay.class).single().isOpened()).isTrue();
		assertThat(isPassword(NEW_PASSWORD)).isTrue();
		assertThat(isPassword(OLD_PASSWORD)).isFalse();
		assertThat(passwordResetService.resetPassword(token, "other")).isFalse();
		assertThat(isPassword(NEW_PASSWORD)).isTrue();
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A1: E-mail address missing or invalid")
	void invalid_email() {
		setupVaadin();

		requestInView("not-an-email");

		assertThat(find(EmailField.class).withCaption("Email").single().isInvalid()).isTrue();
		assertThat(find(Button.class).withText("Send link").single().isEnabled()).isTrue();
		verify(mailSender, never()).send(any(MimeMessagePreparator.class));
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A2: No account with this e-mail address", businessRules = "BR-080")
	void unknown_email_gets_the_same_answer() {
		setupVaadin();

		requestInView("unknown.uc006@nodomain.xyz");

		assertThat(find(Paragraph.class).withText(SENT_MESSAGE).all()).hasSize(1);
		verify(mailSender, never()).send(any(MimeMessagePreparator.class));
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A3: Reset link requested again too soon", businessRules = "BR-082")
	void second_request_within_two_minutes_sends_no_email() throws Exception {
		passwordResetService.requestReset(email, Locale.ENGLISH);
		passwordResetService.requestReset(email, Locale.ENGLISH);

		assertThat(passwordResetService.isValid(tokenFromEmail())).isTrue();
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A5: Link not valid", businessRules = { "BR-081", "BR-082" })
	void new_link_replaces_the_previous_one() throws Exception {
		passwordResetService.requestReset(email, Locale.ENGLISH);
		String first = tokenFromEmail();
		setExpiry(OffsetDateTime.now().plusMinutes(57));
		clearInvocations(mailSender);

		passwordResetService.requestReset(email, Locale.ENGLISH);

		assertThat(passwordResetService.isValid(tokenFromEmail())).isTrue();
		assertThat(passwordResetService.isValid(first)).isFalse();
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A4: E-mail cannot be sent")
	void mail_server_down() {
		doThrow(new MailSendException("Mail server down")).when(mailSender).send(any(MimeMessagePreparator.class));
		setupVaadin();

		requestInView(email);

		assertThat(test(find(Notification.class).single()).getText())
			.isEqualTo("The email could not be sent. Please try again later.");
		// The visitor can try again without waiting
		doNothing().when(mailSender).send(any(MimeMessagePreparator.class));
		test(find(Button.class).withText("Send link").single()).click();
		assertThat(find(Paragraph.class).withText(SENT_MESSAGE).all()).hasSize(1);
		verify(mailSender, times(2)).send(any(MimeMessagePreparator.class));
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A5: Link not valid", businessRules = "BR-081")
	void unknown_or_missing_token() {
		setupVaadin();

		openLink("abc");
		assertInvalidLink();

		UI.getCurrent().navigate("reset-password");
		assertInvalidLink();
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A5: Link not valid", businessRules = "BR-081")
	void link_expires_while_the_form_is_open() throws Exception {
		passwordResetService.requestReset(email, Locale.ENGLISH);
		setupVaadin();
		openLink(tokenFromEmail());
		setExpiry(OffsetDateTime.now().minusSeconds(1));

		enterPasswords(NEW_PASSWORD, NEW_PASSWORD);

		assertInvalidLink();
		assertThat(isPassword(OLD_PASSWORD)).isTrue();
	}

	@Test
	@UseCase(id = "UC-006", scenario = "A6: New password missing or entries differ", businessRules = "BR-084")
	void different_or_missing_passwords() throws Exception {
		passwordResetService.requestReset(email, Locale.ENGLISH);
		setupVaadin();
		openLink(tokenFromEmail());

		enterPasswords(NEW_PASSWORD, "other");
		var confirmation = find(PasswordField.class).withCaption("Confirm Password").single();
		assertThat(confirmation.getErrorMessage()).isEqualTo("The passwords do not match");

		enterPasswords("", "");
		assertThat(find(PasswordField.class).withCaption("New Password").single().isInvalid()).isTrue();
		assertThat(isPassword(OLD_PASSWORD)).isTrue();
	}

	@Test
	@UseCase(id = "UC-006", businessRules = "BR-083")
	void reset_confirms_the_account() throws Exception {
		email = "uc006." + UUID.randomUUID() + "@nodomain.xyz";
		userService.createUser("Rosa", "Reset", email, OLD_PASSWORD, Locale.ENGLISH);
		clearInvocations(mailSender);
		assertThat(userDetailsService.loadUserByUsername(email).isEnabled()).isFalse();

		passwordResetService.requestReset(email, Locale.ENGLISH);
		assertThat(passwordResetService.resetPassword(tokenFromEmail(), NEW_PASSWORD)).isTrue();

		assertThat(userDetailsService.loadUserByUsername(email).isEnabled()).isTrue();
	}

	private void requestInView(String value) {
		navigate(ForgotPasswordView.class);
		test(find(EmailField.class).withCaption("Email").single()).setValue(value);
		test(find(Button.class).withText("Send link").single()).click();
	}

	private void openLink(String token) {
		UI.getCurrent().navigate("reset-password", QueryParameters.simple(Map.of("token", token)));
	}

	private void enterPasswords(String password, String confirmation) {
		test(find(PasswordField.class).withCaption("New Password").single()).setValue(password);
		test(find(PasswordField.class).withCaption("Confirm Password").single()).setValue(confirmation);
		test(find(Button.class).withText("Save password").single()).click();
	}

	private void assertInvalidLink() {
		assertThat(find(Paragraph.class).withText("This link is not valid any more.").all()).hasSize(1);
		assertThat(find(PasswordField.class).all()).isEmpty();
	}

	private boolean isPassword(String password) {
		return passwordEncoder.matches(password, userDetailsService.loadUserByUsername(email).getPassword());
	}

	private void setExpiry(OffsetDateTime expiresAt) {
		dslContext.update(SECURITY_USER)
			.set(SECURITY_USER.PASSWORD_RESET_EXPIRES_AT, expiresAt)
			.where(SECURITY_USER.EMAIL.eq(email))
			.execute();
	}

	/** Expects that exactly one e-mail was sent. */
	private String tokenFromEmail() throws Exception {
		var preparator = ArgumentCaptor.forClass(MimeMessagePreparator.class);
		verify(mailSender).send(preparator.capture());
		var message = new MimeMessage(Session.getInstance(new Properties()));
		preparator.getValue().prepare(message);
		var content = new ByteArrayOutputStream();
		message.writeTo(content);

		var matcher = Pattern.compile("/reset-password\\?token=([\\w-]{43})")
			.matcher(content.toString(StandardCharsets.UTF_8));
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}

}
