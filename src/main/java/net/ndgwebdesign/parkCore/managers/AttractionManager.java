package net.ndgwebdesign.parkCore.managers;

import net.ndgwebdesign.parkCore.objects.Attraction;

import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AttractionManager {

    private static final Map<String, Attraction> attractions = new ConcurrentHashMap<>();

    private AttractionManager() {
    }

    public static void addAttraction(Attraction attraction) {
        if (attraction == null || attraction.getName() == null) {
            return;
        }
        attractions.put(attraction.getName().toLowerCase(Locale.ROOT), attraction);
    }

    public static Attraction getAttraction(String name) {
        if (name == null) {
            return null;
        }
        return attractions.get(name.toLowerCase(Locale.ROOT));
    }

    public static boolean exists(String name) {
        if (name == null) {
            return false;
        }
        return attractions.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public static void removeAttraction(String name) {
        if (name == null) {
            return;
        }
        attractions.remove(name.toLowerCase(Locale.ROOT));
    }

    public static Collection<Attraction> getAll() {
        return Collections.unmodifiableCollection(attractions.values());
    }

    public static Collection<Attraction> getAllAttractions() {
        return getAll();
    }

    public static int getAttractionCount() {
        return attractions.size();
    }

    public static void clear() {
        attractions.clear();
    }
}
