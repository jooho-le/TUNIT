import { ApiError } from "./types";

export function isAbortError(error: unknown) {
  return !!error && typeof error === "object" && "name" in error && error.name === "AbortError";
}
const safeCodes = new Set(["PLAYLIST_FULL", "ASSESSMENT_EMAIL_REQUIRED", "INVALID_INPUT", "INVALID_UUID", "INVALID_TASTE_INPUT", "INVALID_TAG_TYPE", "SELF_REQUEST", "INVALID_CREDENTIALS", "UNAUTHORIZED", "ACCESS_DENIED", "CSRF_INVALID", "RESOURCE_NOT_FOUND", "CATALOG_ITEM_NOT_FOUND", "INVITATION_NOT_FOUND", "METHOD_NOT_ALLOWED", "UNSUPPORTED_MEDIA_TYPE", "EMAIL_ALREADY_EXISTS", "REQUEST_ALREADY_EXISTS", "ALREADY_CONNECTED", "INVALID_STATE", "TASTE_INCOMPLETE", "CANDIDATE_EXPIRED", "IDENTITY_REVIEW_REQUIRED", "CREDITS_REVIEW_REQUIRED", "CONCURRENT_MODIFICATION", "INVITATION_ALREADY_USED"]);
const publicMessages: Record<string, string> = {
  PLAYLIST_FULL: "공동 목록은 최대 100곡까지 담을 수 있습니다.",
  ASSESSMENT_EMAIL_REQUIRED: "채점 환경에서는 @example.test 가상 이메일만 사용할 수 있습니다.",
  INVALID_INPUT: "입력한 내용을 확인해 주세요.", INVALID_UUID: "잘못된 요청입니다.", INVALID_TASTE_INPUT: "선택한 음악 정보를 확인해 주세요.", INVALID_TAG_TYPE: "장르 정보를 확인해 주세요.", SELF_REQUEST: "본인에게는 요청할 수 없습니다.",
  INVALID_CREDENTIALS: "이메일 또는 비밀번호가 올바르지 않습니다.", UNAUTHORIZED: "로그인 후 이용할 수 있습니다.", ACCESS_DENIED: "해당 작업을 수행할 권한이 없습니다.", CSRF_INVALID: "페이지를 새로고침한 후 다시 시도해 주세요.",
  RESOURCE_NOT_FOUND: "요청한 정보를 찾을 수 없습니다.", CATALOG_ITEM_NOT_FOUND: "선택한 음악 정보가 존재하지 않습니다.", INVITATION_NOT_FOUND: "유효한 초대 링크가 아닙니다.", METHOD_NOT_ALLOWED: "허용되지 않은 요청 방식입니다.", UNSUPPORTED_MEDIA_TYPE: "JSON 형식으로 요청해 주세요.",
  EMAIL_ALREADY_EXISTS: "이미 사용 중인 이메일입니다.", REQUEST_ALREADY_EXISTS: "이미 대기 중인 관심 요청이 있습니다.", ALREADY_CONNECTED: "이미 연결된 사용자입니다.", INVALID_STATE: "이미 처리된 요청입니다.", TASTE_INCOMPLETE: "취향 입력을 완료해 주세요.",
  CANDIDATE_EXPIRED: "검색 후보가 만료되었습니다. 다시 검색해 주세요.", IDENTITY_REVIEW_REQUIRED: "음악 원본 정보를 확인할 수 없습니다. 다시 검색해 주세요.", CREDITS_REVIEW_REQUIRED: "참여 아티스트 정보를 확인해야 선택할 수 있습니다.", CONCURRENT_MODIFICATION: "상태가 변경되었습니다. 새로고침해 주세요.", INVITATION_ALREADY_USED: "이미 완료된 초대입니다.",
};
const fields = new Set(["body", "title", "clientMessageId", "trackId", "email", "nickname", "password", "artistIds", "trackIds", "tagIds", "recipientId", "candidateToken", "q", "page", "size", "limit", "artist", "isPublic", "comparisonConsent"]);
export function retrySeconds(value: string | null): number | undefined {
  if (!value) return undefined;
  const seconds = /^\d+$/.test(value) ? Number(value) : Math.ceil((Date.parse(value) - Date.now()) / 1000);
  return Number.isSafeInteger(seconds) && seconds >= 0 && seconds <= 2147483647 ? seconds : undefined;
}
/** Only a dedicated, expiring assessment build may use the approved public HTTP origin. */
export function assessmentHttpEnabled(): boolean { return import.meta.env.VITE_ASSESSMENT_HTTP_ENABLED === "true"; }
export function allowsApiTransport(origin: string): boolean {
  const url = new URL(origin);
  if (url.protocol === "https:" || url.protocol === "http:" && ["localhost", "127.0.0.1", "[::1]"].includes(url.hostname)) return true;
  const expires = Date.parse(import.meta.env.VITE_ASSESSMENT_HTTP_EXPIRES_AT || "");
  return assessmentHttpEnabled() && origin === "http://s.jedutools.io:23107" && Number.isFinite(expires) && Date.now() < expires;
}

export function createHttpClient(base = import.meta.env.VITE_API_BASE_URL || "/api/v1") {
  if (!/^\/api(?:\/[a-zA-Z0-9_-]+)+$/.test(base))
    throw new Error("API 주소는 같은 출처의 /api/ 경로를 사용해야 합니다.");
  let csrf: { token: string; headerName: string } | null = null;
  let csrfPending: Promise<void> | null = null;
  const networkError = () => new ApiError(0, "연결을 확인한 뒤 다시 시도해 주세요. 입력 내용은 유지됩니다.", "NETWORK_ERROR");
  const token = async () => {
    let response: Response;
    try { response = await fetch(`${base}/auth/csrf`, { credentials: "include", cache: "no-store" }); }
    catch { throw networkError(); }
    if (!response.ok) throw new ApiError(response.status, "보안 토큰을 가져오지 못했습니다. 다시 로그인해 주세요.", "CSRF_UNAVAILABLE");
    const data = await response.json().catch(() => null);
    if (!data || typeof data.token !== "string" || !data.token || !["X-XSRF-TOKEN", "X-CSRF-TOKEN"].includes(data.headerName))
      throw new ApiError(403, "서버의 보안 토큰 형식을 확인할 수 없습니다.", "INVALID_CSRF");
    csrf = data;
  };
  async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
    if (typeof window !== "undefined" && !allowsApiTransport(window.location.origin))
      throw new ApiError(403, "공개 HTTP 화면에서는 개인 API를 전송하지 않습니다. 로그인은 HTTPS 연결에서 이용해 주세요.", "HTTPS_REQUIRED");
    const method = (options.method || "GET").toUpperCase();
    const headers = new Headers(options.headers);
    if (options.body) headers.set("Content-Type", "application/json");
    if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
      if (!csrf) {
        csrfPending ??= token().finally(() => { csrfPending = null; });
        await csrfPending;
      }
      headers.set(csrf!.headerName, csrf!.token);
    }
    let response: Response;
    try { response = await fetch(`${base}${path}`, { ...options, headers, credentials: "include", cache: "no-store" }); }
    catch (error) {
      if (options.signal?.aborted || isAbortError(error)) throw error;
      throw networkError();
    }
    if (!response.ok) {
      if (response.status === 401 || response.status === 403) csrf = null;
      const raw = await response.json().catch(() => null);
      const body = raw && typeof raw === "object" ? raw : {};
      const known = response.status < 500 && safeCodes.has(body.code);
      const message = known ? publicMessages[body.code]
        : response.status === 401 ? "로그인이 필요합니다."
          : response.status === 403 ? "이 작업을 수행할 권한이 없거나 보안 토큰이 만료되었습니다."
            : response.status === 404 ? "찾을 수 없거나 접근할 수 없는 대상입니다."
              : response.status === 409 ? "상태가 변경되었거나 중복된 요청입니다. 현재 상태를 다시 확인해 주세요."
                : response.status === 429 ? "요청이 많습니다. 잠시 후 다시 시도해 주세요."
                  : "일시적인 오류입니다. 잠시 후 다시 시도해 주세요.";
      const details = known && response.status === 400 && Array.isArray(body.fieldErrors) ? body.fieldErrors.filter((e: unknown): e is { field: string; message: string } =>
        !!e && typeof e === "object" && "field" in e && typeof e.field === "string" && fields.has(e.field) && "message" in e && typeof e.message === "string" && e.message.length <= 300 && !/[\r\n]/.test(e.message)) : [];
      const id = response.headers.get("X-Request-Id") ?? undefined;
      throw new ApiError(response.status, message, typeof body.code === "string" && /^[A-Z_]{1,64}$/.test(body.code) ? body.code : "REQUEST_FAILED", details,
        id && /^[a-zA-Z0-9-]{1,128}$/.test(id) ? id : undefined, retrySeconds(response.headers.get("Retry-After")));
    }
    if (response.status === 204) return undefined as T;
    try { return await response.json(); }
    catch { throw new ApiError(502, "서버 응답을 확인하지 못했습니다. 현재 상태를 다시 조회해 주세요.", "INVALID_RESPONSE"); }
  }
  return { request, resetCsrf: () => { csrf = null; } };
}
