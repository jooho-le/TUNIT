export function safeReturn(value: string | null) {
  const destinations = ["/home", "/discover", "/music", "/invite", "/solo", "/connections", "/my"];
  return value && (destinations.includes(value) || /^\/invite\/[A-Za-z0-9_-]+$/.test(value)) ? value : "/home";
}
