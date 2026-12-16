import type {
  Artist,
  Catalog,
  Connection,
  Interest,
  Invitation,
  Match,
  Profile,
  Taste,
  Track,
  User,
} from "../types";

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
    public code = "REQUEST_FAILED",
    public fieldErrors: { field: string; message: string }[] = [],
    public requestId?: string,
    public retryAfterSeconds?: number,
  ) {
    super(message);
    this.name = "ApiError";
  }
}
export interface TunitApi {
  social: import("./social").SocialApi;
  me(): Promise<User | null>;
  signup(input: {
    email: string;
    nickname: string;
    password: string;
  }): Promise<User>;
  login(input: { email: string; password: string }): Promise<User>;
  logout(): Promise<void>;
  profile(): Promise<Profile>;
  saveTaste(taste: Taste): Promise<Profile>;
  deleteTaste(): Promise<void>;
  updateSettings(settings: { isPublic?: boolean; comparisonConsent?: boolean }): Promise<void>;
  updateNickname(nickname: string): Promise<User>;
  catalog(): Promise<Catalog>;
  catalogPage?(kind: "artists" | "tracks", query: string, page: number, signal?: AbortSignal): Promise<CatalogPage>;
  searchExternal?(kind: "artists" | "tracks", query: string, signal?: AbortSignal, artist?: string): Promise<import("./generated").UnifiedCatalogSearchResponse>;
  resolveCatalog?(kind: "artists" | "tracks", candidateToken: string): Promise<Artist | Track>;
  addArtist(name: string): Promise<Artist>;
  addTrack(title: string, artist: string): Promise<Track>;
  matches(): Promise<Match[]>;
  match(userId: string): Promise<Match>;
  discovery(): Promise<Track[]>;
  createInvitation(consent: boolean): Promise<Invitation>;
  invitation(token: string): Promise<Invitation>;
  acceptInvitation(token: string, consent: boolean): Promise<Invitation>;
  compareInvitation(token: string): Promise<Match>;
  sendInterest(userId: string, note: string): Promise<Interest>;
  interests(kind: "inbox" | "sent"): Promise<Interest[]>;
  actOnInterest(
    id: string,
    action: "accept" | "reject" | "cancel",
  ): Promise<Pick<Interest, "id" | "status">>;
  connections(): Promise<Connection[]>;
  disconnect(connectionId: string): Promise<void>;
}
export interface CatalogPage { items: (Artist | Track)[]; page: number; size: number; totalElements: number; }
export type {
  Artist,
  Catalog,
  Connection,
  Interest,
  Invitation,
  Match,
  Profile,
  Taste,
  Track,
  User,
};
