package ch.jtaf.domain;

import ch.jtaf.TestcontainersConfiguration;
import ch.jtaf.usecase.UseCase;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

/**
 * UC-001: Register account, Step 7, and UC-006: Reset password, Step 4.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AccountEmailTest {

	private static final String LINK = "http://localhost:8484/confirm?cf=abc-123";

	@MockitoBean
	private JavaMailSender mailSender;

	@Autowired
	private AccountEmail accountEmail;

	@Test
	@UseCase(id = "UC-001", businessRules = "BR-079")
	void german() throws Exception {
		MimeMessage message = send(Locale.of("de", "CH"));

		assertThat(message.getSubject()).isEqualTo("JTAF: Bitte bestätigen Sie Ihre E-Mail-Adresse");
		assertThat(content(message, "text/plain")).contains("Willkommen bei JTAF", LINK);
		assertThat(content(message, "text/html")).contains("<html lang=\"de\">", "Willkommen bei JTAF",
				"E-Mail-Adresse bestätigen</a>", "href=\"" + LINK + "\"");
	}

	@Test
	@UseCase(id = "UC-001", businessRules = "BR-079")
	void english() throws Exception {
		MimeMessage message = send(Locale.ENGLISH);

		assertThat(message.getSubject()).isEqualTo("JTAF: Please confirm your email address");
		assertThat(content(message, "text/plain")).contains("Welcome to JTAF", LINK);
		assertThat(content(message, "text/html")).contains("<html lang=\"en\">", "Welcome to JTAF",
				"Confirm email address</a>", "href=\"" + LINK + "\"");
	}

	@Test
	@UseCase(id = "UC-001")
	void addresses_logo_and_placeholders() throws Exception {
		MimeMessage message = send(Locale.GERMAN);

		assertThat(message.getFrom()[0]).hasToString("JTAF <no-reply@jtaf.ch>");
		assertThat(message.getRecipients(Message.RecipientType.TO)[0]).hasToString("peter@nodomain.xyz");
		assertThat(content(message, "text/html")).contains("src=\"cid:logo\"").doesNotContain("{{", "!de");
		assertThat(parts(message)).anySatisfy(part -> {
			assertThat(part.isMimeType("image/png")).isTrue();
			assertThat(part.getHeader("Content-ID")).containsExactly("<logo>");
		});
	}

	@Test
	@UseCase(id = "UC-006", businessRules = "BR-084")
	void password_reset() throws Exception {
		accountEmail.sendPasswordReset("peter@nodomain.xyz", "abc-123", Locale.GERMAN);
		MimeMessage message = sentMessage();

		String link = "http://localhost:8484/reset-password?token=abc-123";
		assertThat(message.getSubject()).isEqualTo("JTAF: Neues Passwort setzen");
		assertThat(content(message, "text/plain")).contains("Passwort vergessen?", link);
		assertThat(content(message, "text/html")).contains("Neues Passwort setzen</a>", "href=\"" + link + "\"")
			.doesNotContain("{{", "!de");
	}

	private MimeMessage send(Locale locale) throws Exception {
		accountEmail.sendConfirmation("peter@nodomain.xyz", "abc-123", locale);
		return sentMessage();
	}

	private MimeMessage sentMessage() throws Exception {
		var preparator = ArgumentCaptor.forClass(MimeMessagePreparator.class);
		verify(mailSender).send(preparator.capture());
		var message = new MimeMessage(Session.getInstance(new Properties()));
		preparator.getValue().prepare(message);
		message.saveChanges();
		return message;
	}

	private static String content(Part message, String mimeType) throws Exception {
		for (Part part : parts(message)) {
			if (part.isMimeType(mimeType)) {
				return (String) part.getContent();
			}
		}
		throw new AssertionError("No part of type " + mimeType);
	}

	private static List<Part> parts(Part part) throws Exception {
		if (!(part.getContent() instanceof Multipart multipart)) {
			return List.of(part);
		}
		var parts = new ArrayList<Part>();
		for (int i = 0; i < multipart.getCount(); i++) {
			BodyPart bodyPart = multipart.getBodyPart(i);
			parts.addAll(parts(bodyPart));
		}
		return List.copyOf(parts);
	}

}
