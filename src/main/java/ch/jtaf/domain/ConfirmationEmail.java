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
 * Realizes UC-001 (Register account), Step 7: the confirmation e-mail as HTML with a
 * plain text alternative, in the language of the visitor (BR-079).
 * <p>
 * The e-mail contains nothing the visitor has typed in. Otherwise the registration could
 * be misused to send own texts to other people.
 */
@Component
public class ConfirmationEmail {

	private static final ClassPathResource LOGO = new ClassPathResource("META-INF/resources/icons/logo.png");

	private final JavaMailSender mailSender;

	private final I18NProvider i18n;

	private final String publicAddress;

	private final String template;

	public ConfirmationEmail(JavaMailSender mailSender, I18NProvider i18n,
			@Value("${jtaf.public.address}") String publicAddress) throws IOException {
		this.mailSender = mailSender;
		this.i18n = i18n;
		this.publicAddress = publicAddress;
		this.template = new ClassPathResource("mail/confirm-email.html").getContentAsString(StandardCharsets.UTF_8);
	}

	public void send(String email, String confirmationId, Locale locale) {
		var link = publicAddress + "/confirm?cf=" + confirmationId;
		var title = i18n.getTranslation("Confirm.Email.Title", locale);
		var text = i18n.getTranslation("Confirm.Email.Text", locale);
		var button = i18n.getTranslation("Confirm.Email.Button", locale);
		var fallback = i18n.getTranslation("Confirm.Email.Fallback", locale);
		var ignore = i18n.getTranslation("Confirm.Email.Ignore", locale);

		var plainText = String.join("\n\n", title, text, button + ":\n" + link, ignore) + "\n";
		var html = fillTemplate(Map.of("language", locale.getLanguage(), "title", title, "text", text, "button", button,
				"fallback", fallback, "ignore", ignore, "link", link));

		mailSender.send(mimeMessage -> {
			var helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
			helper.setFrom("no-reply@jtaf.ch", "JTAF");
			helper.setTo(email);
			helper.setSubject(i18n.getTranslation("Confirm.Email.Subject", locale));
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
