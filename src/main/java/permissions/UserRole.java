package permissions;

public enum UserRole {
    NONE(1 << 0),
    ADMINISTRATOR(1 << 1),
    MANAGER(1 << 2),
    MODERATOR(1 << 3);

    private final int mask;

    UserRole(int mask) {
        this.mask = mask;
    }

    public int getMask() {
        return mask;
    }

    public boolean hasRole(int roleFlags) {
        return (roleFlags & this.mask) == this.mask;
    }
}