package apimonitor.diff;

import apimonitor.core.ApiEndpoint;

import java.util.*;

public class Differ {

    public static DiffResult diff(List<ApiEndpoint> current, List<ApiEndpoint> previous) {
        Map<String, ApiEndpoint> currentMap = toMap(current);
        Map<String, ApiEndpoint> previousMap = toMap(previous);

        Set<String> added = new HashSet<>(currentMap.keySet());
        added.removeAll(previousMap.keySet());

        Set<String> removed = new HashSet<>(previousMap.keySet());
        removed.removeAll(currentMap.keySet());

        Map<String, FieldDiff> fieldChanges = new LinkedHashMap<>();

        for (String path : currentMap.keySet()) {
            if (!previousMap.containsKey(path)) continue;

            ApiEndpoint cur = currentMap.get(path);
            ApiEndpoint prev = previousMap.get(path);

            Set<String> addedFields = new HashSet<>(cur.getFields());
            addedFields.removeAll(prev.getFields());

            Set<String> removedFields = new HashSet<>(prev.getFields());
            removedFields.removeAll(cur.getFields());

            if (!addedFields.isEmpty() || !removedFields.isEmpty()) {
                fieldChanges.put(path, new FieldDiff(addedFields, removedFields));
            }
        }

        return new DiffResult(added, removed, fieldChanges);
    }

    private static Map<String, ApiEndpoint> toMap(List<ApiEndpoint> list) {
        Map<String, ApiEndpoint> map = new LinkedHashMap<>();
        for (ApiEndpoint ep : list) {
            map.put(ep.getPath(), ep);
        }
        return map;
    }

    public record DiffResult(Set<String> added, Set<String> removed, Map<String, FieldDiff> fieldChanges) {
        public boolean hasChanges() {
            return !added.isEmpty() || !removed.isEmpty() || !fieldChanges.isEmpty();
        }

        @Override
        public String toString() {
            var sb = new StringBuilder();
            if (!added.isEmpty()) {
                sb.append("Added: ").append(added).append("\n");
            }
            if (!removed.isEmpty()) {
                sb.append("Removed: ").append(removed).append("\n");
            }
            if (!fieldChanges.isEmpty()) {
                sb.append("Field changes: ").append(fieldChanges).append("\n");
            }
            if (!hasChanges()) {
                sb.append("No changes.");
            }
            return sb.toString();
        }
    }

    public record FieldDiff(Set<String> added, Set<String> removed) {
        public boolean hasChanges() {
            return !added.isEmpty() || !removed.isEmpty();
        }
    }
}