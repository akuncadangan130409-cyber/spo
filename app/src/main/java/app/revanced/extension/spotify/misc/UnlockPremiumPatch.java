/*
 * Custom changes:
 * Wipe stubbed types: REMOVED_HOME_SECTIONS, createOverriddenAttributesMap, removeHomeSections
 * Non-destructive attribute override: clones AccountAttribute objects instead of mutating in-place
 * */
package app.revanced.extension.spotify.misc;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import app.revanced.extension.shared.Logger;
import de.robv.android.xposed.XposedHelpers;

@SuppressWarnings("unused")
public final class UnlockPremiumPatch {

    private static class OverrideAttribute {
        /**
         * Account attribute key.
         */
        final String key;

        /**
         * Override value.
         */
        final Object overrideValue;

        /**
         * If this attribute is expected to be present in all situations.
         * If false, then no error is raised if the attribute is missing.
         */
        final boolean isExpected;

        OverrideAttribute(String key, Object overrideValue) {
            this(key, overrideValue, true);
        }

        OverrideAttribute(String key, Object overrideValue, boolean isExpected) {
            this.key = Objects.requireNonNull(key);
            this.overrideValue = Objects.requireNonNull(overrideValue);
            this.isExpected = isExpected;
        }
    }

    private static final List<OverrideAttribute> PREMIUM_OVERRIDES = List.of(
            

            // Works along on-demand, allows playing any song without restriction.
            new OverrideAttribute("player-license", "on-demand"),
            // Disables shuffle being initially enabled when first playing a playlist.
            new OverrideAttribute("shuffle", FALSE),
            // Allows playing any song on-demand, without a shuffled order.
            new OverrideAttribute("on-demand", TRUE),
            // Make sure playing songs is not disabled remotely and playlists show up.
            new OverrideAttribute("streaming", TRUE),
            // Allows adding songs to queue and removes the smart shuffle mode restriction,
            // allowing to pick any of the other modes. Flag is not present in legacy app target.
            new OverrideAttribute("pick-and-shuffle", FALSE),
            // Disables shuffle-mode streaming-rule, which forces songs to be played shuffled
            // and breaks the player when other patches are applied.
            new OverrideAttribute("streaming-rules", ""),
            // Enables premium UI in settings and removes the premium button in the nav-bar.
            new OverrideAttribute("nft-disabled", "1"),
            // Enable Spotify Car Thing hardware device.
            // Device is discontinued and no longer works with the latest releases,
            // but it might still work with older app targets.
            new OverrideAttribute("can_use_superbird", TRUE, false),
            // Removes the premium button in the nav-bar for tablet users.
            new OverrideAttribute("tablet-free", FALSE, false)
    );

    /**
     * A list of home sections feature types ids which should be removed. These ids match the ones from the protobuf
     * response which delivers home sections.
     */
    private static final List<Integer> REMOVED_HOME_SECTIONS = List.of(
            com.spotify.home.evopage.homeapi.proto.Section.VIDEO_BRAND_AD_FIELD_NUMBER,
            com.spotify.home.evopage.homeapi.proto.Section.IMAGE_BRAND_AD_FIELD_NUMBER
    );

    /**
     * A list of browse sections feature types ids which should be removed. These ids match the ones from the protobuf
     * response which delivers browse sections.
     */
    private static final List<Integer> REMOVED_BROWSE_SECTIONS = List.of(
            com.spotify.browsita.v1.resolved.Section.BRAND_ADS_FIELD_NUMBER
    );

    /**
     * Injection point. Creates a copy of the attributes map with local override values.
     * Original objects are not mutated, but downstream client and network behavior is not controlled here.
     */
    private static final Map<Class<?>, Optional<Field>> VALUE_FIELD_CACHE = new HashMap<>();

    /**
     * Finds the protobuf value field ("value_") for an account attribute class.
     * Returns empty when the map entry does not hold a wrapped attribute (some app
     * targets store plain String/Boolean values instead).
     */
    private static Optional<Field> findValueField(Class<?> clazz) {
        Optional<Field> cached = VALUE_FIELD_CACHE.get(clazz);
        if (cached != null) {
            return cached;
        }

        Optional<Field> found = Optional.empty();
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField("value_");
                field.setAccessible(true);
                found = Optional.of(field);
                break;
            } catch (NoSuchFieldException ignored) {
                // Keep walking up the class hierarchy.
            }
        }

        VALUE_FIELD_CACHE.put(clazz, found);
        return found;
    }

    /**
     * Injection point. Creates a copy of the attributes map with local override values.
     * Original objects are not mutated, but downstream client and network behavior is not controlled here.
     *
     * Every attribute is handled in isolation. An unexpected entry shape - or an Error such as
     * NoSuchFieldError, which is not an Exception and previously escaped the old catch block -
     * now skips only that one attribute instead of aborting the whole override.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, ?> createOverriddenAttributesMap(Map<String, ?> originalMap) {
        if (originalMap == null) {
            return null;
        }

        final Map<String, Object> result;
        try {
            result = new LinkedHashMap<>((Map<String, Object>) originalMap);
        } catch (Throwable ex) {
            Logger.printException(() -> "createOverriddenAttributesMap: cannot copy attributes map", ex);
            return originalMap;
        }

        for (OverrideAttribute override : PREMIUM_OVERRIDES) {
            try {
                if (!result.containsKey(override.key)) {
                    if (override.isExpected) {
                        Logger.printDebug(() -> "Attribute " + override.key + " not present, skipping");
                    }
                    continue;
                }

                Object attribute = result.get(override.key);
                Optional<Field> valueField = attribute == null
                        ? Optional.empty()
                        : findValueField(attribute.getClass());

                if (!valueField.isPresent()) {
                    // Some app targets store the value directly instead of wrapping it in an
                    // AccountAttribute. Only swap it when the types line up.
                    if (attribute != null
                            && override.overrideValue.getClass() == attribute.getClass()
                            && !override.overrideValue.equals(attribute)) {
                        Logger.printDebug(() -> "Overriding raw product attribute " + override.key);
                        result.put(override.key, override.overrideValue);
                    }
                    continue;
                }

                Field field = valueField.get();
                Object originalValue = field.get(attribute);

                if (override.overrideValue.equals(originalValue)) {
                    continue;
                }

                Logger.printDebug(() -> "Overriding local product attribute " + override.key);

                // Clone the object so this hook does not mutate the map's existing value.
                Object clonedAttribute = shallowCloneObject(attribute);
                field.set(clonedAttribute, override.overrideValue);
                result.put(override.key, clonedAttribute);
            } catch (Throwable ex) {
                // Never let one attribute (or an Error) take down the whole override.
                Logger.printException(() -> "Skipping product attribute " + override.key, ex);
            }
        }

        return result;
    }

    /**
     * Creates a shallow clone of an object by allocating a new instance via Unsafe
     * (without calling any constructor) and copying all instance fields from the hierarchy.
     * Unsafe is accessed entirely via reflection to avoid compile-time dependency on sun.misc.
     */
    private static volatile Object unsafeInstance;
    private static volatile java.lang.reflect.Method allocateInstanceMethod;

    private static Object shallowCloneObject(Object original) {
        try {
            if (unsafeInstance == null) {
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field unsafeField = unsafeClass.getDeclaredField("theUnsafe");
                unsafeField.setAccessible(true);
                unsafeInstance = unsafeField.get(null);
                allocateInstanceMethod = unsafeClass.getMethod("allocateInstance", Class.class);
            }

            Class<?> clazz = original.getClass();
            Object clone = allocateInstanceMethod.invoke(unsafeInstance, clazz);

            // Copy all instance fields including those from superclasses.
            Class<?> current = clazz;
            while (current != null && current != Object.class) {
                for (Field f : current.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    f.set(clone, f.get(original));
                }
                current = current.getSuperclass();
            }

            return clone;
        } catch (Exception e) {
            throw new RuntimeException("Failed to clone " + original.getClass().getName(), e);
        }
    }

    /**
     * Injection point. Remove station data from Google Assistant URI.
     */
    public static String removeStationString(String spotifyUriOrUrl) {
        try {
            Logger.printDebug(() -> "Removing station string from a Spotify URI");
            return spotifyUriOrUrl.replace("spotify:station:", "spotify:");
        } catch (Exception ex) {
            Logger.printException(() -> "removeStationString failed", ex);
            return spotifyUriOrUrl;
        }
    }

    private interface FeatureTypeIdProvider<T> {
        int getFeatureTypeId(T section);
    }

    /**
     * Returns a new filtered list with ad sections removed.
     * Does not mutate the original list; downstream client behavior is outside this hook.
     */
    private static <T> List<T> filterSections(
            List<T> sections,
            FeatureTypeIdProvider<T> featureTypeExtractor,
            List<Integer> idsToRemove
    ) {
        try {
            List<T> filtered = new java.util.ArrayList<>(sections.size());
            for (T section : sections) {
                int featureTypeId = featureTypeExtractor.getFeatureTypeId(section);
                if (idsToRemove.contains(featureTypeId)) {
                    Logger.printInfo(() -> "Filtering section with feature type id " + featureTypeId);
                } else {
                    filtered.add(section);
                }
            }
            return filtered;
        } catch (Exception ex) {
            Logger.printException(() -> "filterSections failure", ex);
            return sections;
        }
    }

    /**
     * Injection point. Returns a new list with ads sections filtered from home.
     * Original protobuf list is not modified.
     */
    public static List<?> filterHomeSections(List<?> sections) {
        Logger.printInfo(() -> "Filtering ads sections from home");
        return filterSections(
                sections,
                section -> XposedHelpers.getIntField(section, "featureTypeCase_"),
                REMOVED_HOME_SECTIONS
        );
    }

    /**
     * Injection point. Returns a new list with ads sections filtered from browse.
     * Original protobuf list is not modified.
     */
    public static List<?> filterBrowseSections(List<?> sections) {
        Logger.printInfo(() -> "Filtering ads sections from browse");
        return filterSections(
                sections,
                section -> XposedHelpers.getIntField(section, "sectionTypeCase_"),
                REMOVED_BROWSE_SECTIONS
        );
    }
}
