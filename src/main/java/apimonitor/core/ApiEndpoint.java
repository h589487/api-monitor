package apimonitor.core;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class ApiEndpoint {
    private final String path;
    private final String method;
    private final Set<String> fields;

    public ApiEndpoint(String path, String method, Set<String> fields) {
        this.path = path;
        this.method = method == null ? "GET" : method;
        this.fields = new LinkedHashSet<>(fields);
    }

    public ApiEndpoint(String path) {
        this(path, "GET", new LinkedHashSet<>());
    }

    public String getPath() { return path; }
    public String getMethod() { return method; }
    public Set<String> getFields() { return new LinkedHashSet<>(fields); }

    public ApiEndpoint withField(String field) {
        Set<String> newFields = new LinkedHashSet<>(this.fields);
        newFields.add(field);
        return new ApiEndpoint(this.path, this.method, newFields);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ApiEndpoint)) return false;
        ApiEndpoint that = (ApiEndpoint) o;
        return path.equals(that.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path);
    }

    @Override
    public String toString() {
        return path + " (" + method + ") fields=" + fields;
    }
}