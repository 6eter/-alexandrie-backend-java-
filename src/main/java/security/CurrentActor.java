package security;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentActor {

    private CurrentActor() {}

    public static Actor get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof Actor actor)) {
            throw new AuthenticationCredentialsNotFoundException("Unauthorized");
        }
        if (actor.userId() == null || actor.userId() == 0L) {
            throw new AuthenticationCredentialsNotFoundException("Unauthorized");
        }
        return actor;
    }
}