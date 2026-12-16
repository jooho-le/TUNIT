package com.tunit.social;

import com.tunit.auth.*;
import com.tunit.common.api.*;
import com.tunit.common.error.*;
import com.tunit.common.persistence.UserPairLocks;
import com.tunit.connection.*;
import com.tunit.music.*;
import com.tunit.taste.TasteProfile;
import com.tunit.user.TunitUser;
import jakarta.persistence.*;
import java.time.Clock;
import java.util.*;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.tunit.social.SocialDtos.*;

@Service
@Transactional(isolation=Isolation.READ_COMMITTED)
public class SocialService {
    @PersistenceContext private EntityManager em;
    private final CurrentUser current;
    private final UserPairLocks pairs;
    private final ConnectionRepository connections;
    private final CatalogMapper catalog;
    private final Clock clock;
    public SocialService(CurrentUser current,UserPairLocks pairs,ConnectionRepository connections,CatalogMapper catalog,Clock clock) {
        this.current=current;this.pairs=pairs;this.connections=connections;this.catalog=catalog;this.clock=clock;
    }
    private BusinessException missing() { return new BusinessException(ErrorCode.RESOURCE_NOT_FOUND); }
    private <T> T required(Class<T> type,UUID id) { var value=em.find(type,id); if(value==null)throw missing(); return value; }
    private TunitUser active(UUID id) { var u=required(TunitUser.class,id);if(u.getDeletedAt()!=null)throw missing();return u; }
    private Person person(UUID id) { var u=required(TunitUser.class,id);return new Person(u.getId(),u.getNickname()); }
    private boolean publicProfile(UUID id) {var p=em.find(TasteProfile.class,id);return p!=null&&p.isPublic();}
    private void visible(UUID actor,UUID author) {active(author);if(!actor.equals(author)&&!publicProfile(author))throw missing();}
    private String text(String input,int max) {
        if(input==null||input.isBlank()||input.length()>max||input.indexOf('\0')>=0)throw new BusinessException(ErrorCode.INVALID_INPUT);
        return input.strip();
    }
    private <T> TypedQuery<T> query(Class<T> type,String hql,Map<String,?> args) {
        var q=em.createQuery(hql,type);args.forEach(q::setParameter);return q;
    }
    private long count(String entity,String where,Map<String,?> args) {return query(Long.class,"select count(x) from "+entity+" x where "+where,args).getSingleResult();}
    private <T> Optional<T> first(Class<T> type,String where,Map<String,?> args) {
        return query(type,"from "+type.getSimpleName()+" x where "+where,args).setMaxResults(1).getResultStream().findFirst();
    }
    private <T,R> PageResponse<R> page(Class<T> type,String where,Map<String,?> args,int page,int size,String order,Function<T,R> mapper) {
        var bounds=QueryBounds.page(page,size,org.springframework.data.domain.Sort.unsorted());
        var rows=query(type,"from "+type.getSimpleName()+" x where "+where+" order by "+order,args)
            .setFirstResult((int)bounds.getOffset()).setMaxResults(size).getResultList().stream().map(mapper).toList();
        return new PageResponse<>(rows,page,size,count(type.getSimpleName(),where,args));
    }
    @Transactional(readOnly=true)
    public FollowState followState(TunitPrincipal p,UUID target) {
        var actor=current.read(p);visible(actor.getId(),target);
        return new FollowState(target,count("Follow","x.followerId=:a and x.followedId=:b",Map.of("a",actor.getId(),"b",target))>0);
    }
    public FollowState follow(TunitPrincipal p,UUID target,boolean value) {
        var actor=current.read(p);if(actor.getId().equals(target))throw new BusinessException(ErrorCode.SELF_REQUEST);
        pairs.lock(actor.getId(),target);
        if(value&&!publicProfile(target))throw missing();
        var row=first(Follow.class,"x.followerId=:a and x.followedId=:b",Map.of("a",actor.getId(),"b",target));
        if(value&&row.isEmpty())em.persist(new Follow(UUID.randomUUID(),actor.getId(),target,clock.instant()));
        if(!value)row.ifPresent(em::remove);
        return new FollowState(target,value);
    }
    @Transactional(readOnly=true)
    public PageResponse<FollowSummary> following(TunitPrincipal p,int page,int size) {
        UUID a=current.read(p).getId();
        return page(Follow.class,"x.followerId=:a and exists (select u.id from TunitUser u where u.id=x.followedId and u.deletedAt is null) and exists(select t.userId from TasteProfile t where t.userId=x.followedId and t.isPublic=true)",Map.of("a",a),page,size,"x.createdAt desc,x.id desc",x->new FollowSummary(x.getId(),person(x.getFollowedId()),x.getCreatedAt()));
    }
    /** User pair locks precede resource access, matching ConnectionService.delete. No archived room is an authorization grant. */
    private Connection connection(TunitPrincipal p,UUID id,boolean write) {
        UUID actor=current.read(p).getId();
        var party=connections.parties(id).orElseThrow(this::missing);
        if(!actor.equals(party.getUserA())&&!actor.equals(party.getUserB()))throw new BusinessException(ErrorCode.ACCESS_DENIED);
        if(write)pairs.lock(party.getUserA(),party.getUserB());
        var result=connections.findById(id).orElseThrow(this::missing);
        active(result.getUserA().getId());active(result.getUserB().getId());return result;
    }
    private Optional<ChatRoom> room(UUID connectionId) {return first(ChatRoom.class,"x.connectionKey=:c",Map.of("c",connectionId));}
    private MessageSummary message(ChatMessage m,UUID connectionId) {
        return new MessageSummary(m.getId(),connectionId,person(m.getSenderId()),m.getClientMessageId(),m.getBody(),m.getCreatedAt());
    }
    @Transactional(readOnly=true)
    public PageResponse<MessageSummary> messages(TunitPrincipal p,UUID id,int page,int size) {
        connection(p,id,false);QueryBounds.page(page,size,org.springframework.data.domain.Sort.unsorted());
        var room=room(id);if(room.isEmpty())return new PageResponse<>(List.of(),page,size,0);
        return page(ChatMessage.class,"x.roomId=:r",Map.of("r",room.get().getId()),page,size,"x.createdAt desc,x.id desc",m->message(m,id));
    }
    public MessageSummary send(TunitPrincipal p,UUID id,MessageInput input) {
        connection(p,id,true);UUID actor=current.read(p).getId();String body=text(input.body(),2000);
        var room=room(id).orElseGet(()->{var value=new ChatRoom(UUID.randomUUID(),id,required(Connection.class,id).getUserA().getId(),required(Connection.class,id).getUserB().getId(),clock.instant());em.persist(value);return value;});
        var previous=first(ChatMessage.class,"x.roomId=:r and x.senderId=:u and x.clientMessageId=:c",Map.of("r",room.getId(),"u",actor,"c",input.clientMessageId()));
        if(previous.isPresent()) {
            if(!previous.get().getBody().equals(body))throw new BusinessException(ErrorCode.INVALID_STATE);
            return message(previous.get(),id);
        }
        var row=new ChatMessage(UUID.randomUUID(),room.getId(),actor,input.clientMessageId(),body,clock.instant());em.persist(row);
        return message(row,id);
    }
    private Optional<SharedPlaylist> playlist(UUID id) {return first(SharedPlaylist.class,"x.connectionKey=:c",Map.of("c",id));}
    private SharedPlaylist createPlaylist(UUID id) {
        return playlist(id).orElseGet(()->{var now=clock.instant();var row=new SharedPlaylist(UUID.randomUUID(),id,required(Connection.class,id).getUserA().getId(),required(Connection.class,id).getUserB().getId(),"우리의 플레이리스트",now,now);em.persist(row);return row;});
    }
    private PlaylistSummary playlistView(UUID id,Optional<SharedPlaylist> value) {
        if(value.isEmpty())return new PlaylistSummary(id,"우리의 플레이리스트",List.of());
        var list=value.get();var rows=query(PlaylistTrack.class,"from PlaylistTrack x where x.playlistId=:p order by x.createdAt,x.id",Map.of("p",list.getId())).getResultList();
        return new PlaylistSummary(id,list.getTitle(),rows.stream().map(x->new PlaylistEntry(x.getId(),catalog.track(required(Track.class,x.getTrackId())),person(x.getAddedBy()),x.getCreatedAt())).toList());
    }
    @Transactional(readOnly=true)
    public PlaylistSummary getPlaylist(TunitPrincipal p,UUID id) {connection(p,id,false);return playlistView(id,playlist(id));}
    public PlaylistSummary renamePlaylist(TunitPrincipal p,UUID id,PlaylistTitle input) {
        connection(p,id,true);var value=createPlaylist(id);value.rename(text(input.title(),100),clock.instant());return playlistView(id,Optional.of(value));
    }
    public PlaylistSummary playlistTrack(TunitPrincipal p,UUID id,UUID trackId,boolean add) {
        connection(p,id,true);required(Track.class,trackId);var list=createPlaylist(id);
        var row=first(PlaylistTrack.class,"x.playlistId=:p and x.trackId=:t",Map.of("p",list.getId(),"t",trackId));
        if(add&&row.isEmpty()) {
            if(count("PlaylistTrack","x.playlistId=:p",Map.of("p",list.getId()))>=100)throw new BusinessException(ErrorCode.PLAYLIST_FULL);
            em.persist(new PlaylistTrack(UUID.randomUUID(),list.getId(),trackId,current.read(p).getId(),clock.instant()));
        }
        if(!add)row.ifPresent(em::remove);
        em.flush();return playlistView(id,Optional.of(list));
    }
    private FeedPost post(UUID actor,UUID id,boolean write) {
        var value=required(FeedPost.class,id);
        if(write){pairs.lock(actor,value.getAuthorId());try { em.refresh(value,LockModeType.PESSIMISTIC_WRITE); } catch(EntityNotFoundException gone) { throw missing(); }}
        visible(actor,value.getAuthorId());return value;
    }
    private void owner(UUID actor,UUID author) {if(!actor.equals(author))throw new BusinessException(ErrorCode.ACCESS_DENIED);}
    private PostSummary postView(FeedPost x,UUID actor) {
        var params=Map.of("p",x.getId());
        return new PostSummary(x.getId(),person(x.getAuthorId()),x.getBody(),x.getTrackId()==null?null:catalog.track(required(Track.class,x.getTrackId())),
            count("PostLike","x.postId=:p",params),count("PostComment","x.postId=:p",params),count("PostLike","x.postId=:p and x.userId=:u",Map.of("p",x.getId(),"u",actor))>0,x.getCreatedAt(),x.getUpdatedAt());
    }
    @Transactional(readOnly=true)
    public PageResponse<PostSummary> feed(TunitPrincipal p,boolean following,int page,int size) {
        UUID actor=current.read(p).getId();
        String where="exists(select u.id from TunitUser u where u.id=x.authorId and u.deletedAt is null) and (x.authorId=:a or exists(select t.userId from TasteProfile t where t.userId=x.authorId and t.isPublic=true))";
        if(following)where+=" and exists(select f.id from Follow f where f.followerId=:a and f.followedId=x.authorId)";
        return page(FeedPost.class,where,Map.of("a",actor),page,size,"x.createdAt desc,x.id desc",x->postView(x,actor));
    }
    @Transactional(readOnly=true)
    public PostSummary getPost(TunitPrincipal p,UUID id) {UUID actor=current.read(p).getId();return postView(post(actor,id,false),actor);}
    public PostSummary createPost(TunitPrincipal p,PostInput input) {
        UUID actor=current.lock(p).getId();String body=text(input.body(),1000);if(input.trackId()!=null)required(Track.class,input.trackId());
        var now=clock.instant();var value=new FeedPost(UUID.randomUUID(),actor,body,input.trackId(),now,now);em.persist(value);return postView(value,actor);
    }
    public PostSummary editPost(TunitPrincipal p,UUID id,PostInput input) {
        UUID actor=current.read(p).getId();var value=post(actor,id,true);owner(actor,value.getAuthorId());
        if(input.trackId()!=null)required(Track.class,input.trackId());value.edit(text(input.body(),1000),input.trackId(),clock.instant());return postView(value,actor);
    }
    public void deletePost(TunitPrincipal p,UUID id) {UUID actor=current.read(p).getId();var value=post(actor,id,true);owner(actor,value.getAuthorId());em.remove(value);em.flush();}
    public PostSummary like(TunitPrincipal p,UUID id,boolean value) {
        UUID actor=current.read(p).getId();var post=post(actor,id,true);
        var row=first(PostLike.class,"x.postId=:p and x.userId=:u",Map.of("p",id,"u",actor));
        if(value&&row.isEmpty())em.persist(new PostLike(UUID.randomUUID(),id,actor,clock.instant()));
        if(!value)row.ifPresent(em::remove);em.flush();return postView(post,actor);
    }
    @Transactional(readOnly=true)
    public PageResponse<CommentSummary> comments(TunitPrincipal p,UUID id,int page,int size) {
        post(current.read(p).getId(),id,false);
        return page(PostComment.class,"x.postId=:p and exists(select u.id from TunitUser u where u.id=x.authorId and u.deletedAt is null)",Map.of("p",id),page,size,"x.createdAt,x.id",this::comment);
    }
    private CommentSummary comment(PostComment x) {return new CommentSummary(x.getId(),x.getPostId(),person(x.getAuthorId()),x.getBody(),x.getCreatedAt(),x.getUpdatedAt());}
    public CommentSummary addComment(TunitPrincipal p,UUID id,CommentInput input) {
        UUID actor=current.read(p).getId();post(actor,id,true);var now=clock.instant();var value=new PostComment(UUID.randomUUID(),id,actor,text(input.body(),500),now,now);em.persist(value);return comment(value);
    }
    public CommentSummary editComment(TunitPrincipal p,UUID id,UUID commentId,CommentInput input) {
        UUID actor=current.read(p).getId();post(actor,id,true);var value=required(PostComment.class,commentId);
        if(!value.getPostId().equals(id))throw missing();owner(actor,value.getAuthorId());value.edit(text(input.body(),500),clock.instant());return comment(value);
    }
    public void deleteComment(TunitPrincipal p,UUID id,UUID commentId) {
        UUID actor=current.read(p).getId();post(actor,id,true);var value=required(PostComment.class,commentId);
        if(!value.getPostId().equals(id))throw missing();owner(actor,value.getAuthorId());em.remove(value);
    }
}
