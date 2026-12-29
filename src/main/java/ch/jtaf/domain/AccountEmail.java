package ch.jtaf.domain;

import com.vaadin.flow.i18n.I18NProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

/**
 * The e-mails for UC-001 (Register account), Step 7, and UC-006 (Reset password), Step 4:
 * HTML with a plain text alternative, in the language of the visitor (UC-001 BR-079).
 * <p>
 * The e-mails contain nothing the visitor has typed in. Otherwise the forms could be
 * misused to send own texts to other people.
 */
@Component
public class AccountEmail {

	private static final ClassPathResource LOGO = new ClassPathResource("META-INF/resources/icons/logo.png");

	private final JavaMailSender mailSender;

	private final I18NProvider i18n;

	private final String publicAddress;

	private final String template;

	public AccountEmail(JavaMailSender mailSender, I18NProvider i18n,
			@Value("${jtaf.public.address}") String publicAddress) throws IOException {
		this.mailSender = mailSender;
		this.i18n = i18n;
		this.publicAddress = publicAddress;
		this.template = new ClassPathResource("mail/account-email.html").getContentAsString(StandardCharsets.UTF_8);
	}

	public void sendConfirmation(String email, String confirmationId, Locale locale) {
		send("Confirm.Email", email, publicAddress + "/confirm?cf=" + confirmationId, locale);
	}

	public void sendPasswordReset(String email, String token, Locale locale) {
		send("Reset.Email", email, publicAddress + "/reset-password?token=" + token, locale);
	}

	private void send(String keyPrefix, String email, String link, Locale locale) {
		var title = i18n.getTranslation(keyPrefix + ".Title", locale);
		var text = i18n.getTranslation(keyPrefix + ".Text", locale);
		var button = i18n.getTranslation(keyPrefix + ".Button", locale);
		var fallback = i18n.getTranslation(keyPrefix + ".Fallback", locale);
		var ignore = i18n.getTranslation(keyPrefix + ".Ignore", locale);

		var plainText = String.join("\n\n", title, text, button + ":\n" + link, ignore) + "\n";
		var html = fillTemplate(Map.of("language", locale.getLanguage(), "title", title, "text", text, "button", button,
				"fallback", fallback, "ignore", ignore, "link", link));

		mailSender.send(mimeMessage -> {
			var helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
			helper.setFrom("no-reply@jtaf.ch", "JTAF");
			helper.setTo(email);
			helper.setSubject(i18n.getTranslation(keyPrefix + ".Subject", locale));
			helper.setText(plainText, html);
			helper.addInline("logo", LOGO);
		});
	}

	private String fillTemplate(Map<String, String> values) {
		var html = template;
		for (var entry : values.entrySet()) {
			html = html.replace("{{" + entry.getKey() + "}}",
					HtmlUtils.htmlEscape(entry.getValue(), StandardCharsets.UTF_8.name()));
		}
		return html;
	}

}
