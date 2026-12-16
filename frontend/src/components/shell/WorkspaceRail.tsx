import { Link, useLocation } from "react-router-dom";
import { ListeningOrbit } from "../ListeningArt";
import { Icon } from "../ui";
import { appNavigation, isNavigationActive } from "./navigation";

export default function WorkspaceRail({ inert }: { inert: boolean }) {
  const { pathname } = useLocation();
  return (
    <aside className="rd-rail" inert={inert || undefined} aria-hidden={inert || undefined}>
      <div className="rd-rail-mark"><ListeningOrbit /></div>
      <nav className="editorial-quick-nav" aria-label="주요 메뉴">
        {appNavigation.map(item => (
          <Link key={item.to} to={item.to} aria-current={isNavigationActive(pathname, item.paths) ? "page" : undefined}>
            <Icon name={item.icon} size={18} />{item.label}
          </Link>
        ))}
      </nav>
      <div className="rd-rail-bottom">
        <p className="eyebrow">TASTE / TUNE</p>
        <p className="sample-note">같은 취향에서,<br />새로운 연결로.</p>
      </div>
    </aside>
  );
}
