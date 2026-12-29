package ch.jtaf.ui;

import ch.jtaf.domain.PasswordResetService;
import ch.jtaf.ui.validator.NotEmptyValidator;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Realizes UC-006 (Reset password), Steps 6-10.
 * <p>
 * The view does not use the main layout, because its analytics would send the URL with
 * the token to a third party.
 */
@AnonymousAllowed
@Route(value = "reset-password", autoLayout = false)
public class ResetPasswordView extends VerticalLayout implements HasDynamicTitle, BeforeEnterObserver {

	public static final String TOKEN_PARAMETER = "token";

	private final transient PasswordResetService passwordResetService;

	private final VerticalLayout content = new VerticalLayout();

	public ResetPasswordView(PasswordResetService passwordResetService) {
		this.passwordResetService = passwordResetService;

		addClassName("p-xl");
		setMaxWidth("500px");
		content.setPadding(false);

		add(new Image("icons/logo.png", "JTAF"), new H1(getTranslation("Reset.password")), content);
	}

	@Override
	public void beforeEnter(BeforeEnterEvent event) {
		var token = event.getLocation().getQueryParameters().getSingleParameter(TOKEN_PARAMETER).orElse("");

		if (passwordResetService.isValid(token)) {
			showForm(token);
		}
		else {
			showInvalidLink();
		}
	}

	private void showForm(String token) {
		var password = new PasswordField(getTranslation("New.password"));
		password.setRequired(true);
		password.setWidthFull();
		password.focus();

		var passwordConfirmation = new PasswordField(getTranslation("Password.confirm"));
		passwordConfirmation.setRequired(true);
		passwordConfirmation.setWidthFull();

		var binder = new Binder<NewPassword>();
		binder.forField(password)
			.withValidator(new NotEmptyValidator(this))
			.bind(NewPassword::getPassword, NewPassword::setPassword);
		var confirmationBinding = binder.forField(passwordConfirmation)
			.withValidator(new NotEmptyValidator(this))
			.withValidator(value -> value.equals(password.getValue()), getTranslation("Password.mismatch"))
			.bind(NewPassword::getConfirmation, NewPassword::setConfirmation);
		password.addValueChangeListener(_ -> {
			if (!passwordConfirmation.isEmpty()) {
				confirmationBinding.validate();
			}
		});
		binder.setBean(new NewPassword());

		var save = new Button(getTranslation("Reset.password.save"), _ -> {
			if (!binder.validate().isOk()) {
				return;
			}
			if (passwordResetService.resetPassword(token, binder.getBean().getPassword())) {
				Notification.show(getTranslation("Reset.password.success"), 5000, Notification.Position.TOP_END);
				UI.getCurrent().navigate(LoginView.class);
			}
			else {
				showInvalidLink();
			}
		});

		content.removeAll();
		content.add(password, passwordConfirmation, save);
	}

	private void showInvalidLink() {
		content.removeAll();
		content.add(new Paragraph(getTranslation("Reset.password.invalid")),
				new RouterLink(getTranslation("Reset.password.request.new"), ForgotPasswordView.class));
	}

	@Override
	public String getPageTitle() {
		return getTranslation("Reset.password");
	}

	private static class NewPassword {

		private String password = "";

		private String confirmation = "";

		String getPassword() {
			return password;
		}

		void setPassword(String password) {
			this.password = password;
		}

		String getConfirmation() {
			return confirmation;
		}

		void setConfirmation(String confirmation) {
			this.confirmation = confirmation;
		}

	}

}
