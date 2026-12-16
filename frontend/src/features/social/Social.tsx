import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../../api";
import { useSession } from "../../app/Session";
import { useResource } from "../../hooks/useResource";
import {
  Heading,
  Loading,
  ErrorNotice,
  Empty,
} from "../../components/Feedback";
import { Icon } from "../../components/ui";
import { CopyLink, inviteUrl } from "../invitations/Invitations";

export function Share() {
  const { userId = "" } = useParams(),
    { profile } = useSession(),
    resource = useResource(() => api.match(userId), userId),
    [consent, setConsent] = useState(false),
    [url, setUrl] = useState(""),
    [error, setError] = useState<Error | null>(null),
    [busy, setBusy] = useState(false);
  if (resource.loading) return <Loading />;
  if (resource.error) return <ErrorNotice error={resource.error} />;
  return (
    <>
      <Heading
        id="S18"
        label="A TASTE WORTH SHARING / P1"
        title={
          <>
            우리의 공통점,
            <br />한 장에 담아서.
          </>
        }
        description="공개를 허용한 닉네임·취향만 표시합니다. 링크에는 비공개 취향을 넣지 않습니다."
      />
      {!profile!.taste.public ? (
        <Empty title="공개 범위를 먼저 정해 주세요.">
          <p>내 취향이 비공개인 동안에는 공유 카드를 만들지 않습니다.</p>
          <Link className="text-link" to="/my">
            공개 설정으로
          </Link>
        </Empty>
      ) : (
        <>
          <div className="share-card">
            <span className="eyebrow">TUNIT / OUR FREQUENCY</span>
            <h2>
              {profile!.user.nickname}
              <br />& {resource.data!.user.nickname}
            </h2>
            <strong>
              {resource.data!.score ?? "정보 부족"}
              {resource.data!.score !== null && <span>%</span>}
            </strong>
            <p>
              {resource.data!.commonTracks.length}개의 공통곡 ·{" "}
              {resource.data!.commonArtists.length}명의 공통 아티스트
            </p>
          </div>
          {error && <ErrorNotice error={error} />}
          <label className="consent">
            <input
              type="checkbox"
              checked={consent}
              onChange={(e) => setConsent(e.target.checked)}
            />
            <span>
              위 공개 정보의 공유와 친구 초대용 링크 생성에 동의합니다.
            </span>
          </label>
          <button
            className="button"
            disabled={!consent || busy}
            onClick={async () => {
              setBusy(true);
              setError(null);
              try {
                const invitation = await api.createInvitation(consent);
                setUrl(inviteUrl(invitation.token));
              } catch (e) {
                setError(e as Error);
              } finally {
                setBusy(false);
              }
            }}
          >
            공유·초대 링크 준비
            <Icon name="external" size={16} />
          </button>
          {url && <CopyLink url={url} />}
        </>
      )}
    </>
  );
}
