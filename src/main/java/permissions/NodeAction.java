package permissions;

public enum NodeAction {
    ACTIONREAD,
    ACTIONUPDATE,
    ACTIONDELETE,
    ACTIONSHARE,
    ACTIONMANAGE_PERMISSIONS;

    public NodePermissionLevel requiredLevel() {
        return switch (this) {
            case ACTIONREAD -> NodePermissionLevel.PERMREAD;
            case ACTIONUPDATE -> NodePermissionLevel.PERMWRITE;
            case ACTIONDELETE, ACTIONSHARE, ACTIONMANAGE_PERMISSIONS -> NodePermissionLevel.PERMADMIN;
            default -> NodePermissionLevel.PERMOWNER;
        };
    }
}