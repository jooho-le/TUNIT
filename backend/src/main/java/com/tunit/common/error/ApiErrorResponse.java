package com.tunit.common.error;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(String code, String message, List<FieldErrorDetail> fieldErrors, Instant timestamp, String path) {
    public ApiErrorResponse { fieldErrors = List.copyOf(fieldErrors); }
    public static ApiErrorResponse of(ErrorCode code, String path, List<FieldErrorDetail> errors) {
        return new ApiErrorResponse(code.name(), code.message(), errors, Instant.now(), safePath(path));
    }
    public static ApiErrorResponse of(ErrorCode code, String path) { return of(code, path, List.of()); }
    public static String safePath(String path) {
        String withoutQuery = path.split("\\?", 2)[0];
        return withoutQuery.replaceAll("(/invitations/)[^/]+", "$1{token}");
    }
    /** Logs only known route templates; arbitrary URI segments may contain personal data. */
    public static String logPath(String path) {
        String value=safePath(path);
        if(value.matches("/api/v1/auth/(csrf|me|signup|login|logout)") || value.matches("/api/v1/catalog/(artists|tracks|tags|(?:search|resolve)/(?:artists|tracks))") || value.matches("/api/v1/me/(taste|profile|profile/settings)") || value.matches("/api/v1/(matches|interests|connections|discover/tracks|interests/inbox|interests/sent)")) return value;
        if(value.matches("/api/v1/invitations/\\{token}(?:/(?:complete|compare))?")) return value;
        if(value.equals("/api/v1/invitations")) return value;
        if(value.matches("/api/v1/(matches|connections)/[^/]+")) return value.substring(0,value.lastIndexOf('/'))+"/{id}";
        if(value.matches("/api/v1/interests/[^/]+/(accept|reject|cancel)")) return "/api/v1/interests/{id}/"+value.substring(value.lastIndexOf('/')+1);
        return "/api/unmatched";
    }
}
