package net.ndgwebdesign.parkCore.objects;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Rank {

    private final String name;
    private String displayName = "";
    private String prefix = "";
    private String suffix = "";
    private final Set<String> permissions = new LinkedHashSet<>();
    private final Set<String> inheritance = new LinkedHashSet<>();

    public Rank(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPrefix() {
        return prefix;
    }

    public String getSuffix() {
        return suffix;
    }

    public Set<String> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }

    public Set<String> getInheritance() {
        return Collections.unmodifiableSet(inheritance);
    }

    public boolean hasDirectPermission(String permission) {
        return permissions.contains(permission);
    }

    public boolean addPermissionDirect(String permission) {
        return permissions.add(permission);
    }

    public boolean removePermissionDirect(String permission) {
        return permissions.remove(permission);
    }

    public void clearPermissions() {
        permissions.clear();
    }

    public boolean addInheritance(String parentRank) {
        return inheritance.add(parentRank);
    }

    public boolean removeInheritance(String parentRank) {
        return inheritance.remove(parentRank);
    }

    public void clearInheritance() {
        inheritance.clear();
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null ? "" : displayName;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix == null ? "" : prefix;
    }

    public void setSuffix(String suffix) {
        this.suffix = suffix == null ? "" : suffix;
    }
}
