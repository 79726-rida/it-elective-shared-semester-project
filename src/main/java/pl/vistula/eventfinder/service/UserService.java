package pl.vistula.eventfinder.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.eventfinder.domain.AppUser;
import pl.vistula.eventfinder.exception.UsernameTakenException;
import pl.vistula.eventfinder.repository.AppUserRepository;

import java.util.Locale;

@Service
public class UserService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AppUser register(String username, String password) {
        String normalized = normalize(username);
        if (userRepository.existsByUsername(normalized)) {
            throw new UsernameTakenException(normalized);
        }
        return userRepository.save(new AppUser(normalized, passwordEncoder.encode(password)));
    }

    public static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
