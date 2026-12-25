package pl.vistula.eventfinder.security;

import org.springframework.security.core.userdetails.User;
import pl.vistula.eventfinder.domain.AppUser;

import java.util.List;

public class AppUserPrincipal extends User {

    private final Long id;

    public AppUserPrincipal(AppUser user) {
        super(user.getUsername(), user.getPasswordHash(), List.of());
        this.id = user.getId();
    }

    public Long getId() {
        return id;
    }
}
