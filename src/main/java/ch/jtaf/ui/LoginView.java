package ch.jtaf.ui;

import ch.jtaf.configuration.security.SecurityContext;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.login.LoginOverlay;
import com.vaadin.flow.router.*;

import java.io.Serial;

/**
 * Realizes UC-003 (Sign in): the login overlay (Steps 1-3), the localized error state for
 * {@code ?error} (A1), the forward of already signed-in visitors (A3) and the link to
 * UC-006 (A4).
 */
@Route
@PageTitle("JTAF - Login")
public class LoginView extends LoginOverlay implements AfterNavigationObserver, BeforeEnterObserver {

	@Serial
	private static final long serialVersionUID = 1L;

	private final transient SecurityContext securityContext;

	public LoginView(SecurityContext securityContext) {
		this.securityContext = securityContext;

		var i18n = new LoginI18n();

		i18n.setHeader(new LoginI18n.Header());
		i18n.getHeader().setTitle("JTAF");
		i18n.getHeader().setDescription("Track and Field");
		i18n.setAdditionalInformation(null);

		i18n.setForm(new LoginI18n.Form());
		i18n.getForm().setSubmit(getTranslation("Sign.in"));
		i18n.getForm().setTitle(getTranslation("Sign.in"));
		i18n.getForm().setUsername(getTranslation("Email"));
		i18n.getForm().setPassword(getTranslation("Password"));
		i18n.getForm().setForgotPassword(getTranslation("Forgot.password"));

		i18n.setErrorMessage(new LoginI18n.ErrorMessage());
		i18n.getErrorMessage().setTitle(getTranslation("Auth.ErrorTitle"));
		i18n.getErrorMessage().setMessage(getTranslation("Auth.ErrorMessage"));

		setI18n(i18n);

		addForgotPasswordListener(_ -> UI.getCurrent().navigate(ForgotPasswordView.class));

		setAction("login");

		UI.getCurrent().getPage().executeJs("document.getElementById('vaadinLoginUsername').focus();");
	}

	@Override
	public void beforeEnter(BeforeEnterEvent event) {
		if (securityContext.isUserLoggedIn()) {
			event.forwardTo(DashboardView.class);
		}
		else {
			setOpened(true);
		}
	}

	@Override
	public void afterNavigation(AfterNavigationEvent event) {
		setError(event.getLocation().getQueryParameters().getParameters().containsKey("error"));
	}

}
