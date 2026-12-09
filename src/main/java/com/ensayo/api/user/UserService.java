package com.ensayo.api.user;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    static final int MIN_SEARCH_LENGTH = 2;

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public ProfileResponse profile(UUID userId) {
        return ProfileResponse.from(get(userId));
    }

    public ProfileResponse updateProfile(UUID userId, ProfileRequest request) {
        User user = get(userId);
        user.setDisplayName(request.displayName().trim());
        user.replaceInstruments(request.instruments());
        return ProfileResponse.from(user);
    }

    // Con "@" busca el email EXACTO; sin "@" busca por trozo del nombre.
    // Así nadie puede ir probando "gmail" para sacar la lista de correos.
    @Transactional(readOnly = true)
    public List<UserSummary> search(UUID userId, String query) {
        String text = query == null ? "" : query.trim();
        if (text.contains("@")) {
            return users.findByEmail(text.toLowerCase(Locale.ROOT))
                    .filter(user -> !user.getId().equals(userId))
                    .map(UserSummary::from)
                    .stream()
                    .toList();
        }
        if (text.length() < MIN_SEARCH_LENGTH) {
            return List.of();
        }
        return users.findTop10ByDisplayNameContainingIgnoreCaseAndIdNotOrderByDisplayNameAsc(text, userId)
                .stream()
                .map(UserSummary::from)
                .toList();
    }

    private User get(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }
}