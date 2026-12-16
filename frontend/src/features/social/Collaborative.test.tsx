import { beforeEach,describe,it,expect,vi } from "vitest";
import { render,screen,fireEvent,waitFor } from "@testing-library/react";
import { MemoryRouter,Route,Routes } from "react-router-dom";
import { Chat,Playlist,Feed,Follow } from "./Collaborative";
import { api } from "../../api";
vi.mock("../../api",()=>({api:{social:{messages:vi.fn(),send:vi.fn(),playlist:vi.fn(),feed:vi.fn(),editPost:vi.fn(),createPost:vi.fn(),followState:vi.fn(),follow:vi.fn()},connections:vi.fn(),match:vi.fn(),catalog:vi.fn()},ApiError:class extends Error{}}));
vi.mock("../../app/Session",()=>({useSession:()=>({user:{id:"me"},profile:{taste:{public:true}}})}));
const page=<T,>(items:T[]=[])=>({items,page:0,size:20,totalElements:items.length});
function open(path:string,element:React.ReactNode){render(<MemoryRouter initialEntries={[path]}><Routes><Route path="chat/:connectionId" element={element}/><Route path="playlist/:connectionId" element={element}/><Route path="feed" element={element}/><Route path="follow/:userId" element={element}/></Routes></MemoryRouter>);}
beforeEach(()=>{vi.clearAllMocks();vi.mocked(api.connections).mockResolvedValue([{id:"c",userA:"me",userB:"u",partner:{id:"u",nickname:"친구"}}]);vi.mocked(api.social.messages).mockResolvedValue(page());vi.mocked(api.social.feed).mockResolvedValue(page());vi.mocked(api.catalog).mockResolvedValue({artists:[],tracks:[],genres:[],moods:[]});});
describe("collaborative screens",()=>{
 it("keeps failed message input and retries the same client key",async()=>{
  vi.mocked(api.social.send).mockRejectedValueOnce(new Error("temporary")).mockResolvedValue({} as never);open("/chat/c",<Chat/>);
  const input=await screen.findByLabelText("메시지");fireEvent.change(input,{target:{value:"함께 듣자"}});fireEvent.click(screen.getByRole("button",{name:"메시지 보내기"}));
  await screen.findByText("temporary");expect(input).toHaveValue("함께 듣자");const key=vi.mocked(api.social.send).mock.calls[0][1].clientMessageId;
  fireEvent.click(screen.getByRole("button",{name:"메시지 보내기"}));await waitFor(()=>expect(api.social.send).toHaveBeenCalledTimes(2));expect(vi.mocked(api.social.send).mock.calls[1][1].clientMessageId).toBe(key);await waitFor(()=>expect(input).toHaveValue(""));
 });
 it("never opens a disconnected person's conversation",async()=>{vi.mocked(api.connections).mockResolvedValue([]);open("/chat/old",<Chat/>);await screen.findByText("상호 연결 후에 열리는 화면입니다.");expect(api.social.messages).not.toHaveBeenCalled();});
 it("shows denied playlist access without exposing cached songs",async()=>{vi.mocked(api.social.playlist).mockRejectedValue(new Error("접근 불가"));open("/playlist/c",<Playlist/>);await screen.findByText("접근 불가");expect(screen.queryByText("공동 목록에 곡 추가")).not.toBeInTheDocument();});
 it("writes real feed text and switches the server following filter",async()=>{vi.mocked(api.social.createPost).mockResolvedValue({} as never);open("/feed",<Feed/>);const body=screen.getByLabelText("오늘의 음악 이야기");fireEvent.change(body,{target:{value:"오늘의 한 곡"}});fireEvent.click(screen.getByRole("button",{name:"음악 이야기 올리기"}));await waitFor(()=>expect(api.social.createPost).toHaveBeenCalledWith({body:"오늘의 한 곡",trackId:null}));await waitFor(()=>expect(body).toHaveValue(""));fireEvent.click(screen.getByRole("button",{name:"팔로잉 피드"}));await waitFor(()=>expect(api.social.feed).toHaveBeenLastCalledWith(true,0));});
 it("edits an existing post through an unambiguous named text area",async()=>{
  const post={id:"post",author:{id:"me",nickname:"나"},body:"old",track:null,likeCount:0,commentCount:0,liked:false,createdAt:"2026-12-08T00:00:00Z",updatedAt:"2026-12-08T00:00:00Z"};
  vi.mocked(api.social.feed).mockResolvedValue(page([post]));vi.mocked(api.social.editPost).mockResolvedValue({...post,body:"new"});open("/feed",<Feed/>);
  fireEvent.click(await screen.findByRole("button",{name:"글 수정"}));const input=screen.getByLabelText("글 수정",{exact:true});fireEvent.change(input,{target:{value:"new"}});fireEvent.click(screen.getByRole("button",{name:"글 수정 저장"}));await waitFor(()=>expect(api.social.editPost).toHaveBeenCalledWith("post",{body:"new",trackId:null}));await screen.findByText("new");
 });
 it("persists follow state through the server API",async()=>{vi.mocked(api.match).mockResolvedValue({user:{nickname:"친구"}} as never);vi.mocked(api.social.followState).mockResolvedValue({userId:"u",followed:false});vi.mocked(api.social.follow).mockResolvedValue({userId:"u",followed:true});open("/follow/u",<Follow/>);fireEvent.click(await screen.findByRole("button",{name:"팔로우"}));await waitFor(()=>expect(screen.getByRole("button",{name:"팔로우 해제"})).toHaveAttribute("aria-pressed","true"));expect(api.social.follow).toHaveBeenCalledWith("u",true);});
});
