package security; // or org.alexandriebackendjava.security

public record Actor(
        Long userId,
        Integer role, // bitmask using UserRole (NONE, ADMINISTRATOR, MANAGER, MODERATOR)
        Integer type  // user_type if your permission/user rules check it
) {}