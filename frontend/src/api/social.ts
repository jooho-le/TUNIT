import type * as W from "./generated";
import { ApiError } from "./types";
export interface SocialApi {
 following(page?: number): Promise<W.PageFollowSummary>;
 followState(userId: string): Promise<W.FollowState>;
 follow(userId: string, value: boolean): Promise<W.FollowState>;
 messages(id: string, page?: number): Promise<W.PageMessageSummary>;
 send(id: string, input: W.MessageInput): Promise<W.MessageSummary>;
 playlist(id: string): Promise<W.PlaylistSummary>;
 renamePlaylist(id: string, title: string): Promise<W.PlaylistSummary>;
 playlistTrack(id: string, trackId: string, add: boolean): Promise<W.PlaylistSummary>;
 feed(following?: boolean, page?: number): Promise<W.PagePostSummary>;
 post(id: string): Promise<W.PostSummary>;
 createPost(input: W.PostInput): Promise<W.PostSummary>;
 editPost(id: string, input: W.PostInput): Promise<W.PostSummary>;
 deletePost(id: string): Promise<void>;
 like(id: string, value: boolean): Promise<W.PostSummary>;
 comments(id: string, page?: number): Promise<W.PageCommentSummary>;
 addComment(id: string, body: string): Promise<W.CommentSummary>;
 editComment(id: string, commentId: string, body: string): Promise<W.CommentSummary>;
 deleteComment(id: string, commentId: string): Promise<void>;
}
type Request = <T>(path: string, options?: RequestInit) => Promise<T>;
export function createSocialApi(request: Request): SocialApi {
 const id = encodeURIComponent;
 const change = <T>(path: string, method: string, body?: unknown) => request<T>(path, {method, ...(body === undefined ? {} : {body: JSON.stringify(body)})});
 return {
  following: (page=0) => request(`/follows?page=${page}&size=20`),
  followState: u => request(`/follows/${id(u)}`),
  follow: (u,value) => change(`/follows/${id(u)}`,value ? "PUT" : "DELETE"),
  messages: (c,page=0) => request(`/connections/${id(c)}/messages?page=${page}&size=20`),
  send: (c,input) => change(`/connections/${id(c)}/messages`,"POST",input),
  playlist: c => request(`/connections/${id(c)}/playlist`),
  renamePlaylist: (c,title) => change(`/connections/${id(c)}/playlist`,"PATCH",{title}),
  playlistTrack: (c,t,add) => change(`/connections/${id(c)}/playlist/tracks/${id(t)}`,add ? "PUT" : "DELETE"),
  feed: (following=false,page=0) => request(`/posts?following=${following}&page=${page}&size=20`),
  post: p => request(`/posts/${id(p)}`),
  createPost: input => change("/posts","POST",input),
  editPost: (p,input) => change(`/posts/${id(p)}`,"PATCH",input),
  deletePost: p => change(`/posts/${id(p)}`,"DELETE"),
  like: (p,value) => change(`/posts/${id(p)}/likes`,value ? "PUT" : "DELETE"),
  comments: (p,page=0) => request(`/posts/${id(p)}/comments?page=${page}&size=20`),
  addComment: (p,body) => change(`/posts/${id(p)}/comments`,"POST",{body}),
  editComment: (p,c,body) => change(`/posts/${id(p)}/comments/${id(c)}`,"PATCH",{body}),
  deleteComment: (p,c) => change(`/posts/${id(p)}/comments/${id(c)}`,"DELETE"),
 };
}
/** Extensions use real session-backed APIs. Mock mode never claims to persist social data on a server. */
export const unavailableSocial = createSocialApi(async () => { throw new ApiError(503,"팔로우·대화·공동 목록·피드는 HTTP 서버 모드에서 이용할 수 있습니다.","HTTP_MODE_REQUIRED"); });
