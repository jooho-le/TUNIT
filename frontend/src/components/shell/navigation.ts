export const appNavigation = [
  { to: "/home", label: "홈", caption: "HOME", icon: "home", paths: ["/home"] },
  { to: "/discover", label: "사람 찾기", caption: "DISCOVER", icon: "discover", paths: ["/discover", "/people", "/matches", "/interest", "/empty"] },
  { to: "/music", label: "음악 발견", caption: "MUSIC", icon: "music", paths: ["/music"] },
  { to: "/connections", label: "내 연결", caption: "CONNECTIONS", icon: "heart", paths: ["/connections", "/interests", "/invite", "/friends", "/chat", "/playlist"] },
  { to: "/my", label: "내 취향", caption: "MY TASTE", icon: "user", paths: ["/my", "/taste", "/solo"] },
] as const;

export function isNavigationActive(pathname: string, paths: readonly string[]) {
  return paths.some((path) => pathname === path || pathname.startsWith(`${path}/`));
}
