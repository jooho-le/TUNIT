import { useRef, useState, type FormEvent, type ReactNode } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../../api";
import { useSession } from "../../app/Session";
import { useResource } from "../../hooks/useResource";
import { Empty, ErrorNotice, Heading, Loading } from "../../components/Feedback";
import type * as W from "../../api/generated";
import type { Track } from "../../types";
import "./social.css";

function messageId() {
 const bytes=crypto.getRandomValues(new Uint8Array(16)); bytes[6]=(bytes[6]&15)|64;bytes[8]=(bytes[8]&63)|128;
 const hex=[...bytes].map(b=>b.toString(16).padStart(2,"0")).join("");return `${hex.slice(0,8)}-${hex.slice(8,12)}-${hex.slice(12,16)}-${hex.slice(16,20)}-${hex.slice(20)}`;
}
const timestamp = (value: string) => new Date(value).toLocaleString("ko-KR", { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
function Pager({ page, total, onChange }: {page: number; total: number; onChange: (page: number) => void}) {
 return <nav className="action-row" aria-label="목록 페이지"><button className="text-link" disabled={page === 0} onClick={() => onChange(page-1)}>이전 페이지</button><span>{page+1} / {Math.max(1,Math.ceil(total/20))}</span><button className="text-link" disabled={(page+1)*20 >= total} onClick={() => onChange(page+1)}>다음 페이지</button></nav>;
}
export function Follow() {
 const {userId=""}=useParams();
 const resource=useResource(() => Promise.all([api.match(userId),api.social.followState(userId)]),userId);
 const [state,setState]=useState<W.FollowState|null>(null),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null);
 if(resource.loading)return <Loading/>;
 if(resource.error)return <ErrorNotice error={resource.error} retry={resource.reload}/>;
 const followed=state?.userId===userId?state.followed:resource.data![1].followed;
 return <><Heading id="S17" label="KEEP THIS FREQUENCY CLOSE" title={`${resource.data![0].user.nickname}님의 다음 취향도 궁금하다면.`} description="공개 프로필을 팔로우하고 음악 피드에서 새 글을 만나세요. 관심 요청과 별개로 저장됩니다."/>{error&&<ErrorNotice error={error}/>}<button className="button" aria-pressed={followed} disabled={busy} onClick={async()=>{setBusy(true);setError(null);try{setState(await api.social.follow(userId,!followed));}catch(e){setError(e as Error);}finally{setBusy(false);}}}>{followed?"팔로우 해제":"팔로우"}</button><div className="action-row"><Link className="text-link" to="/feed">음악 피드·팔로우 목록</Link><Link className="text-link" to={`/people/${userId}`}>공개 프로필로</Link></div></>;
}
function ConnectionLinks({id}:{id:string}) {return <nav className="action-row" aria-label="연결된 친구와 활동"><Link className="text-link" to={`/chat/${id}`}>음악 대화</Link><Link className="text-link" to={`/playlist/${id}`}>공동 플레이리스트</Link><Link className="text-link" to="/connections">내 연결</Link></nav>;}
function ConnectionGate({id,children}:{id:string;children:ReactNode}) {
 const resource=useResource(()=>api.connections(),id);
 if(resource.loading)return <Loading/>;
 if(resource.error)return <ErrorNotice error={resource.error} retry={resource.reload}/>;
 if(!resource.data!.some(c=>c.id===id))return <Empty title="상호 연결 후에 열리는 화면입니다."><p>현재 연결된 두 사람만 대화와 공동 목록에 접근할 수 있습니다.</p><Link className="button" to="/connections">내 연결 확인</Link></Empty>;
 return children;
}
export function Chat() { const {connectionId=""}=useParams(); return <ConnectionGate id={connectionId}><ChatView key={connectionId} /></ConnectionGate>; }
function ChatView() {
 const {connectionId=""}=useParams(),{user}=useSession();
 const [page,setPage]=useState(0),[body,setBody]=useState(""),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null);
 // Reuse this ID after an uncertain response. A retry can never duplicate a stored message.
 const pending=useRef<{body:string;id:string}|null>(null);
 const resource=useResource(()=>api.social.messages(connectionId,page),`${connectionId}:${page}`);
 async function send(e:FormEvent){e.preventDefault();if(busy||!body.trim())return;setBusy(true);setError(null);const input=pending.current?.body===body?pending.current:{body,id:messageId()};pending.current=input;
  try{await api.social.send(connectionId,{body,clientMessageId:input.id});pending.current=null;setBody("");if(page===0)resource.reload();else setPage(0);}catch(e){setError(e as Error);}finally{setBusy(false);}}
 return <><Heading id="S21" label="A CONVERSATION IN TUNE" title="음악에서 시작되는 대화." description="연결된 두 사람만 볼 수 있습니다. 새 메시지는 ‘최신 대화 확인’으로 불러오세요. 연결을 해제하면 양쪽 모두 접근할 수 없습니다."/><ConnectionLinks id={connectionId}/>
 {resource.error?<ErrorNotice error={resource.error} retry={resource.reload}/>:<><button className="text-link" disabled={resource.loading} onClick={()=>page===0?resource.reload():setPage(0)}>최신 대화 확인</button>{resource.loading?<Loading/>:<><ol className="social-messages" aria-label="음악 대화 목록">{[...resource.data!.items].reverse().map(m=><li className={m.sender.id===user?.id?"is-own":""} key={m.id}><strong>{m.sender.nickname}</strong><p>{m.body}</p><time dateTime={m.createdAt}>{timestamp(m.createdAt)}</time></li>)}</ol>{!resource.data!.items.length&&<Empty title="첫 인사를 건네보세요."><p>함께 좋아하는 노래 이야기부터 시작해 볼까요?</p></Empty>}<Pager page={page} total={resource.data!.totalElements} onChange={setPage}/></>}
 {error&&<ErrorNotice error={error}/>}<form className="social-form" onSubmit={send}><label htmlFor="chat-body">메시지<textarea id="chat-body" name="body" maxLength={2000} value={body} onChange={e=>setBody(e.target.value)} required/></label><div className="action-row"><span>{body.length} / 2,000</span><button className="button" disabled={busy||!body.trim()}>메시지 보내기</button></div></form></>}
 </>;
}
function TrackPicker({value,onChange,disabled=false}:{value:string;onChange:(id:string)=>void;disabled?:boolean}) {
 const [q,setQ]=useState(""),[query,setQuery]=useState(""),[page,setPage]=useState(0);
 const resource=useResource(async()=>{if(api.catalogPage)return api.catalogPage("tracks",query,page);const c=await api.catalog();const items=c.tracks.filter(t=>`${t.title} ${t.artist}`.toLowerCase().includes(query.toLowerCase()));return {items:items.slice(page*20,page*20+20),totalElements:items.length};},`${query}:${page}`);
 return <div className="social-track-picker"><label>곡 검색<input aria-label="공유할 곡 검색" value={q} maxLength={255} onChange={e=>setQ(e.target.value)}/></label><button type="button" className="text-link" onClick={()=>{setQuery(q);setPage(0);}}>곡 찾기</button>{resource.error?<ErrorNotice error={resource.error} retry={resource.reload}/>:resource.loading?<span role="status">곡 조회 중</span>:<><label>곡 선택<select aria-label="곡 선택" value={value} disabled={disabled} onChange={e=>onChange(e.target.value)}><option value="">곡을 선택하세요</option>{(resource.data!.items as Track[]).map(t=><option key={t.id} value={t.id}>{t.title} · {t.artist}</option>)}</select></label><Pager page={page} total={resource.data!.totalElements} onChange={n=>{setPage(n);onChange("");}}/></>}</div>;
}
export function Playlist() { const {connectionId=""}=useParams(); return <ConnectionGate id={connectionId}><PlaylistView key={connectionId} /></ConnectionGate>; }
function PlaylistView() {
 const {connectionId=""}=useParams();const resource=useResource(()=>api.social.playlist(connectionId),connectionId);
 const [title,setTitle]=useState<string|null>(null),[trackId,setTrackId]=useState(""),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null);
 async function change(action:()=>Promise<unknown>){if(busy)return;setBusy(true);setError(null);try{await action();resource.reload();}catch(e){setError(e as Error);}finally{setBusy(false);}}
 return <><Heading id="S22" label="TWO PEOPLE, ONE PLAYLIST" title="둘이 채워갈 플레이리스트." description="현재 연결된 두 사람이 제목과 곡을 함께 관리합니다. 최대 100곡, 같은 곡은 한 번만 담습니다."/><ConnectionLinks id={connectionId}/>{resource.error?<ErrorNotice error={resource.error} retry={resource.reload}/>:resource.loading?<Loading/>:<>{error&&<ErrorNotice error={error}/>}<form className="social-form" onSubmit={e=>{e.preventDefault();void change(()=>api.social.renamePlaylist(connectionId,title??resource.data!.title));}}><label>목록 제목<input name="title" maxLength={100} required value={title??resource.data!.title} onChange={e=>setTitle(e.target.value)}/></label><button className="button" disabled={busy||!(title??resource.data!.title).trim()}>제목 저장</button></form>
 <section className="social-panel" aria-label="공동 목록의 곡"><h2>{resource.data!.title} <span className="sample-note">{resource.data!.tracks.length} / 100곡</span></h2><ol>{resource.data!.tracks.map(t=><li className="social-playlist-row" key={t.id}><div><strong>{t.track.title}</strong><p>{t.track.artists.map(a=>a.name).join(" · ")}</p><small>{t.addedBy.nickname}님이 추가</small></div><button className="text-link" disabled={busy} aria-label={`${t.track.title} 목록에서 빼기`} onClick={()=>void change(()=>api.social.playlistTrack(connectionId,t.track.id,false))}>목록에서 빼기</button></li>)}</ol>{!resource.data!.tracks.length&&<p>첫 곡을 골라 함께 듣는 목록을 시작하세요.</p>}</section>
 <form className="social-form" onSubmit={e=>{e.preventDefault();void change(async()=>{await api.social.playlistTrack(connectionId,trackId,true);setTrackId("");});}}><TrackPicker value={trackId} onChange={setTrackId} disabled={busy}/><button className="button" disabled={busy||!trackId||resource.data!.tracks.length>=100}>공동 목록에 곡 추가</button></form></>}</>;
}
function Comments({post,onChange}:{post:W.PostSummary;onChange:()=>void}) {
 const {user}=useSession(),[page,setPage]=useState(0),[body,setBody]=useState(""),[editing,setEditing]=useState<string|null>(null),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null);
 const resource=useResource(()=>api.social.comments(post.id,page),`${post.id}:${page}`);
 async function change(action:()=>Promise<unknown>){if(busy)return;setBusy(true);setError(null);try{await action();setBody("");setEditing(null);resource.reload();onChange();}catch(e){setError(e as Error);}finally{setBusy(false);}}
 return <section className="social-comments" aria-label="댓글"><h3>댓글</h3>{resource.error?<ErrorNotice error={resource.error}/>:resource.loading?<Loading/>:<><ul>{resource.data!.items.map(c=><li key={c.id}><strong>{c.author.nickname}</strong><p>{c.body}</p><small>{timestamp(c.updatedAt)}</small>{c.author.id===user?.id&&<div className="action-row"><button className="text-link" disabled={busy} onClick={()=>{setEditing(c.id);setBody(c.body);}}>댓글 수정</button><button className="text-link" disabled={busy} onClick={()=>void change(()=>api.social.deleteComment(post.id,c.id))}>댓글 삭제</button></div>}</li>)}</ul><Pager page={page} total={resource.data!.totalElements} onChange={setPage}/></>}{error&&<ErrorNotice error={error}/>}<form className="social-form" onSubmit={e=>{e.preventDefault();void change(()=>editing?api.social.editComment(post.id,editing,body):api.social.addComment(post.id,body));}}><label>댓글 내용<textarea name="body" maxLength={500} required value={body} onChange={e=>setBody(e.target.value)}/></label><div className="action-row"><button className="button" disabled={busy||!body.trim()}>{editing?"댓글 수정 저장":"댓글 등록"}</button>{editing&&<button type="button" className="text-link" onClick={()=>{setEditing(null);setBody("");}}>수정 취소</button>}</div></form></section>;
}
function FeedPost({post,onChange}:{post:W.PostSummary;onChange:()=>void}) {
 const {user}=useSession(),[editing,setEditing]=useState(false),[body,setBody]=useState(post.body),[confirm,setConfirm]=useState(false),[comments,setComments]=useState(false),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null),[updated,setUpdated]=useState<W.PostSummary|null>(null);
 const value=updated??post;
 async function change(action:()=>Promise<unknown>){if(busy)return;setBusy(true);setError(null);try{await action();}catch(e){setError(e as Error);}finally{setBusy(false);}}
 return <article className="social-panel" data-post-id={value.id}><header><Link className="text-link" to={value.author.id===user?.id?"/my":`/people/${value.author.id}`}>{value.author.nickname}</Link><time dateTime={value.createdAt}>{timestamp(value.createdAt)}</time></header>{editing?<form className="social-form" onSubmit={e=>{e.preventDefault();void change(async()=>{setUpdated(await api.social.editPost(value.id,{body,trackId:value.track?.id??null}));setEditing(false);});}}><label>글 수정<textarea aria-label="글 수정" name="body" required maxLength={1000} value={body} onChange={e=>setBody(e.target.value)}/></label><div className="action-row"><button className="button" disabled={busy||!body.trim()}>글 수정 저장</button><button type="button" className="text-link" onClick={()=>setEditing(false)}>수정 취소</button></div></form>:<p className="social-body">{value.body}</p>}{value.track&&<p className="social-track-note">♪ {value.track.title} · {value.track.artists.map(a=>a.name).join(" · ")}</p>}{error&&<ErrorNotice error={error}/>}<div className="action-row"><button className="text-link" aria-pressed={value.liked} disabled={busy} onClick={()=>void change(async()=>setUpdated(await api.social.like(value.id,!value.liked)))}>좋아요 {value.likeCount}</button><button className="text-link" aria-expanded={comments} onClick={()=>setComments(v=>!v)}>댓글 보기 {value.commentCount}</button>{value.author.id===user?.id&&<><button className="text-link" disabled={busy} onClick={()=>{setBody(value.body);setEditing(true);}}>글 수정</button><button className="text-link" disabled={busy} onClick={()=>setConfirm(true)}>글 삭제</button></>}</div>{confirm&&<div className="flow-notice" role="alertdialog" aria-label="글 삭제 확인"><p>이 글과 댓글·좋아요를 삭제할까요?</p><div className="action-row"><button className="button" disabled={busy} onClick={()=>void change(async()=>{await api.social.deletePost(value.id);onChange();})}>글 삭제 확인</button><button className="text-link" disabled={busy} onClick={()=>setConfirm(false)}>돌아가기</button></div></div>}{comments&&<Comments post={value} onChange={()=>{void api.social.post(value.id).then(setUpdated).catch(e=>setError(e as Error));}}/>}</article>;
}
export function Feed() {
 const {profile}=useSession(),[following,setFollowing]=useState(false),[page,setPage]=useState(0),[body,setBody]=useState(""),[trackId,setTrackId]=useState(""),[addTrack,setAddTrack]=useState(false),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null),[showFollowing,setShowFollowing]=useState(false);
 const resource=useResource(()=>api.social.feed(following,page),`${following}:${page}`);
 return <><Heading id="S23" label="THE MUSIC BETWEEN US" title="누군가의 오늘을 듣다." description="공개 취향의 음악 이야기를 만나세요. 비공개 프로필의 글은 작성자에게만 보이고, 음악은 등록된 곡 중에서 선택합니다."/>
 <form className="social-form" onSubmit={async e=>{e.preventDefault();if(busy||!body.trim())return;setBusy(true);setError(null);try{await api.social.createPost({body,trackId:addTrack&&trackId?trackId:null});setBody("");setTrackId("");setFollowing(false);if(page===0&&!following)resource.reload();else setPage(0);}catch(e){setError(e as Error);}finally{setBusy(false);}}}>
 <label>오늘의 음악 이야기<textarea aria-label="오늘의 음악 이야기" name="body" required maxLength={1000} value={body} onChange={e=>setBody(e.target.value)} placeholder="지금 듣고 있는 음악은 어떤가요?"/></label><span className="sample-note">{body.length} / 1,000 · {profile?.taste.public?"공개 피드에 표시됩니다.":"현재 비공개라 나에게만 표시됩니다."}</span><label className="consent"><input type="checkbox" checked={addTrack} onChange={e=>setAddTrack(e.target.checked)}/>곡 함께 공유하기</label>{addTrack&&<TrackPicker value={trackId} onChange={setTrackId} disabled={busy}/>}<button className="button" disabled={busy||!body.trim()||(addTrack&&!trackId)}>음악 이야기 올리기</button></form>{error&&<ErrorNotice error={error}/>}
 <div className="action-row"><div className="segmented" role="group" aria-label="피드 범위"><button aria-pressed={!following} onClick={()=>{setFollowing(false);setPage(0);}}>전체 공개 피드</button><button aria-pressed={following} onClick={()=>{setFollowing(true);setPage(0);}}>팔로잉 피드</button></div><button className="text-link" onClick={resource.reload}>최신 글 확인</button><button className="text-link" aria-expanded={showFollowing} onClick={()=>setShowFollowing(v=>!v)}>내 팔로우 목록</button></div>{showFollowing&&<Following/>}
 {resource.error?<ErrorNotice error={resource.error} retry={resource.reload}/>:resource.loading?<Loading/>:<><div className="social-feed">{resource.data!.items.map(p=><FeedPost key={p.id} post={p} onChange={resource.reload}/>)}</div>{!resource.data!.items.length&&<Empty title="아직 음악 이야기가 없어요."><p>첫 글을 남기거나 공개 프로필에서 팔로우를 시작해 보세요.</p><Link className="text-link" to="/discover">사람 발견하기</Link></Empty>}<Pager page={page} total={resource.data!.totalElements} onChange={setPage}/></>}</>;
}
function Following() {
 const [page,setPage]=useState(0),[busy,setBusy]=useState(false),[error,setError]=useState<Error|null>(null);const resource=useResource(()=>api.social.following(page),String(page));
 return <section className="social-panel" aria-label="내 팔로우 목록"><h2>내가 팔로우한 취향</h2>{error&&<ErrorNotice error={error}/>} {resource.error?<ErrorNotice error={resource.error}/>:resource.loading?<Loading/>:<><ul>{resource.data!.items.map(f=><li className="social-playlist-row" key={f.id}><Link className="text-link" to={`/people/${f.user.id}`}>{f.user.nickname}</Link><button className="text-link" disabled={busy} onClick={async()=>{setBusy(true);setError(null);try{await api.social.follow(f.user.id,false);resource.reload();}catch(e){setError(e as Error);}finally{setBusy(false);}}}>팔로우 해제</button></li>)}</ul>{!resource.data!.items.length&&<p>현재 공개 상태인 팔로우가 없습니다.</p>}<Pager page={page} total={resource.data!.totalElements} onChange={setPage}/></>}</section>;
}
