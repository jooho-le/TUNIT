import { Link } from "react-router-dom";
import { useSession } from "../app/Session";
import { api } from "../api";
import { useResource } from "../hooks/useResource";
import { Heading, Loading, ErrorNotice } from "../components/Feedback";
import { ListeningOrbit } from "../components/ListeningArt";
import { Art, Icon, Tag, Vinyl } from "../components/ui";

export default function Home() {
  const { profile } = useSession();
  const catalog = useResource(() => api.catalog(), "catalog");
  const data = useResource(
    () => Promise.all([api.matches(), api.interests("inbox"), api.connections()]),
    "home",
  );
  if (data.loading) return <Loading />;
  if (data.error) return <ErrorNotice error={data.error} retry={data.reload} />;
  const [matches, inbox, connections] = data.data!;
  const pending = inbox.filter((r) => r.status === "PENDING");
  const taste = profile!.taste;
  const selectedTracks = taste.tracks.flatMap(id => {
    const track = catalog.data?.tracks.find(track => track.id === id);
    return track ? [track] : [];
  }).slice(0, 3);
  const hasMatches = matches.length > 0;
  return (
    <div className="home-workspace">
      <Heading
        id="S09"
        label="YOUR LISTENING ROOM"
        title={<>{profile!.user.nickname}님의 지금<span className="yellow">.</span></>}
        description="오늘은 어떤 음악으로 연결될까요?"
      />
      {pending.length > 0 && (
        <Link className="home-inbox-alert" to="/interests/inbox">
          <Icon name="heart" />
          <span><strong>새로운 관심 요청 {pending.length}개</strong> 나에게 관심을 보낸 사람을 확인해 보세요.</span>
          <span className="home-inline-action">요청 확인 <Icon name="arrow" size={18} /></span>
        </Link>
      )}
      <div className="home-overview">
        <section className="home-spotlight" aria-labelledby="home-next-title">
          <div className="home-spotlight-top">
            <span className="home-kicker">여기서 시작해 보세요</span>
            <Icon name={hasMatches ? "headphones" : "music"} size={28} />
          </div>
          <h2 id="home-next-title">
            {hasMatches ? <>같은 노래를 좋아하는<br />누군가를 만나보세요.</> : <>먼저, 나를 위한<br />새로운 한 곡부터.</>}
          </h2>
          <p>{hasMatches ? `나와 비교할 수 있는 공개 취향 ${matches.length}개가 있어요. 프로필을 보고 공통곡을 찾아보세요.` : "아직 추천할 사람이 없어요. 음악을 발견하거나 아래에서 친구를 초대해 보세요."}</p>
          <Link className="button" to={hasMatches ? "/discover" : "/music"}>
            {hasMatches ? "취향이 맞는 사람 찾기" : "새로운 음악 둘러보기"}<Icon name="arrow" />
          </Link>
          <div className="rd-spotlight-orbit"><ListeningOrbit /></div>
        </section>
        <section className="home-taste-summary" aria-labelledby="home-taste-title">
          <div className="home-taste-top"><span className="home-kicker">MY TASTE ID</span><span className="home-visibility">{taste.public ? "공개 중" : "비공개"}</span></div>
          <div className="home-taste-visual"><Vinyl small /></div>
          <h2 id="home-taste-title">나를 이루는 음악</h2>
          <p>아티스트 {taste.artists.length}명 · 좋아하는 곡 {taste.tracks.length}개</p>
          <div className="tag-row">{[...taste.genres, ...taste.moods.slice(0, 1)].map((tag) => <Tag key={tag}>{tag}</Tag>)}</div>
          <Link className="home-summary-link" to="/my">{taste.public ? "취향·공개 설정 관리" : "비공개 취향·공개 설정 관리"}<Icon name="arrow" size={18} /></Link>
        </section>
      </div>
      <section className="home-explore" aria-labelledby="home-explore-title">
        <div className="home-section-heading"><h2 id="home-explore-title">다른 방식으로 즐겨보세요</h2><span>지금 끌리는 것부터.</span></div>
        <div className="home-action-grid">
          <Link className="home-action-card is-purple" to="/invite">
            <span className="home-action-icon"><Icon name="heart" size={24} /></span>
            <h3>친구와 음악 궁합</h3><p>초대 링크를 보내고 서로의 취향을 비교해요.</p>
            <strong>친구 초대하기 <Icon name="arrow" size={18} /></strong>
          </Link>
          <Link className="home-action-card" to={hasMatches ? "/music" : "/discover"}>
            <span className="home-action-icon"><Icon name={hasMatches ? "music" : "discover"} size={24} /></span>
            <h3>{hasMatches ? "다음으로 좋아할 음악" : "나와 닮은 사람"}</h3><p>{hasMatches ? "익숙한 플레이리스트 밖의 음악을 발견해요." : "공개된 프로필에서 공통 취향을 찾아요."}</p>
            <strong>{hasMatches ? "음악 발견하기" : "사람 찾아보기"} <Icon name="arrow" size={18} /></strong>
          </Link>
          <Link className="home-action-card" to="/solo">
            <span className="home-action-icon"><Icon name="spark" size={24} /></span>
            <h3>내 취향 더 알아보기</h3><p>내가 고른 음악과 취향 키워드를 한눈에 봐요.</p>
            <strong>내 취향 분석 보기 <Icon name="arrow" size={18} /></strong>
          </Link>
        </div>
      </section>
      <section className="rd-home-records" aria-labelledby="home-records-title">
        <div className="home-section-heading"><div><p className="eyebrow">IN YOUR ROTATION</p><h2 id="home-records-title">지금, 당신의 플레이리스트.</h2></div><Link className="text-link" to="/music">음악 더 발견하기 <Icon name="arrow" size={17} /></Link></div>
        {catalog.loading ? <p role="status" className="sample-note">저장한 음악을 불러오고 있어요.</p> : catalog.error ? <p className="sample-note">저장한 음악을 불러오지 못했어요. <button className="text-link" onClick={catalog.reload}>다시 불러오기</button></p> : selectedTracks.length ? (
          <div className="rd-record-shelf">
            {selectedTracks.map(track => <Link className="rd-record-card" key={track.id} to="/my">
              <Art art={track.art} artworkUrl={track.artworkUrl} label={`${track.title} 앨범 표지`} />
              <span className="track-info"><strong>{track.title}</strong><span>{track.artist}</span></span>
            </Link>)}
          </div>
        ) : <p className="sample-note">저장한 곡이 없어요. <Link className="text-link" to="/my">내 취향 채우기 ↗</Link></p>}
      </section>
      <section className="home-activity" aria-labelledby="home-activity-title">
        <div className="home-section-heading"><h2 id="home-activity-title">이어지는 연결</h2><Link className="text-link" to="/connections">모두 보기 <Icon name="arrow" size={17} /></Link></div>
        <div className="home-shortcuts">
          <Link to="/interests/inbox"><span><strong>받은 관심 요청</strong><small>{pending.length ? "새로운 인사를 확인해 보세요" : "새 요청이 오면 여기에 표시해요"}</small></span><b>{pending.length}</b><Icon name="arrow" size={18} /></Link>
          <Link to="/connections"><span><strong>함께 듣는 사람들</strong><small>{connections.length}명과 연결되어 있어요</small></span><Icon name="arrow" size={18} /></Link>
          <Link to="/interests/sent"><span><strong>보낸 관심</strong><small>응답을 기다리는 요청 확인</small></span><Icon name="arrow" size={18} /></Link>
        </div>
      </section>
    </div>
  );
}
