import { ChapterGraphic } from "../../components/ListeningArt";
import { stories, scrollToLandingSection } from "./content";

const chapters = [
  ["취향을 기록하다", "TASTE PROFILE"],
  ["닮은 사람을 발견하다", "MUSIC TWIN"],
  ["다음 노래를 만나다", "MUSIC DISCOVERY"],
  ["친구를 새롭게 알다", "FRIEND CONNECTION"],
] as const;

export default function ChapterDeck() {
  return (
    <section className="rd-chapter-deck" aria-label="TUNIT 둘러보기">
      {stories.map((story, index) => (
        <a key={story.id} href={`#landing-${story.id}`} className="rd-chapter" onClick={event => {
          event.preventDefault();
          scrollToLandingSection(`landing-${story.id}`);
        }}>
          <span className="eyebrow">{story.number} / {chapters[index][1]}</span>
          <div className="rd-chapter-graphic"><ChapterGraphic index={index} /></div>
          <h3>{chapters[index][0]}</h3>
          <span className="landing-text-link">자세히 보기 ↗</span>
        </a>
      ))}
    </section>
  );
}
