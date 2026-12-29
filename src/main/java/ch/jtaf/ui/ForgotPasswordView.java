package ch.jtaf.ui;

import ch.jtaf.domain.PasswordResetService;
import ch.jtaf.ui.validator.NotEmptyValidator;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.validator.EmailValidator;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;

/**
 * Realizes UC-006 (Reset password), Steps 1-5.
 */
@AnonymousAllowed
@Route("forgot-password")
public class ForgotPasswordView extends VerticalLayout implements HasDynamicTitle {

	private static final Logger LOGGER = LoggerFactory.getLogger(ForgotPasswordView.class);

	public ForgotPasswordView(PasswordResetService passwordResetService) {
		addClassName("p-xl");
		setMaxWidth("500px");

		var email = new EmailField(getTranslation("Email"));
		email.setRequiredIndicatorVisible(true);
		email.setWidthFull();
		email.focus();

		var binder = new Binder<Request>();
		binder.forField(email)
			.withValidator(new NotEmptyValidator(this))
			.withValidator(new EmailValidator(getTranslation("Invalid.email")))
			.bind(Request::getEmail, Request::setEmail);
		binder.setBean(new Request());

		var send = new Button(getTranslation("Forgot.password.send"));
		send.setDisableOnClick(true);
		send.addClickListener(_ -> {
			if (!binder.validate().isOk()) {
				send.setEnabled(true);
				return;
			}
			try {
				passwordResetService.requestReset(binder.getBean().getEmail(), getLocale());

				removeAll();
				add(new Paragraph(getTranslation("Forgot.password.sent")));
			}
			catch (MailException ex) {
				LOGGER.error("Could not send the password reset email", ex);
				Notification.show(getTranslation("Reset.Email.not.sent"), 5000, Notification.Position.TOP_END);
				send.setEnabled(true);
			}
		});

		add(new Paragraph(getTranslation("Forgot.password.text")), email, send);
	}

	@Override
	public String getPageTitle() {
		return getTranslation("Forgot.password");
	}

	private static class Request {

		private String email = "";

		String getEmail() {
			return email;
		}

		void setEmail(String email) {
			this.email = email;
		}

	}

}
