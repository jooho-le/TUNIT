package com.tunit.music.live;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Component;
/** Bounded sliding-minute + two-token burst. Cached queries do not consume external-call budget. */
@Component
public class UserSearchBudget {
    private static final class Window {final ArrayDeque<Long> calls=new ArrayDeque<>();double tokens=2;long updated;Window(long now){updated=now;}}
    private final Map<UUID,Window> windows=new HashMap<>();private final Clock clock;private final LiveCatalogProperties config;
    public UserSearchBudget(Clock clock,LiveCatalogProperties config){this.clock=clock;this.config=config;}
    public record Permit(boolean allowed,int retryAfterSeconds) {}
    public synchronized boolean take(UUID user){ return acquire(user).allowed(); }
    public synchronized Permit acquire(UUID user){
        long now=clock.millis();windows.entrySet().removeIf(e->now-e.getValue().updated>=60_000);
        Window w=windows.get(user);if(w==null){if(windows.size()>=config.getCacheCapacity())return new Permit(false,60);w=new Window(now);windows.put(user,w);}
        while(!w.calls.isEmpty()&&w.calls.peekFirst()<=now-60_000)w.calls.removeFirst();
        w.tokens=Math.min(2,w.tokens+Math.max(0,now-w.updated)*config.getPerUserRpm()/60_000d);w.updated=now;
        if(w.tokens<1||w.calls.size()>=config.getPerUserRpm()){
            long tokenWait=w.tokens>=1?0:(long)Math.ceil((1-w.tokens)*60_000/config.getPerUserRpm());
            long windowWait=w.calls.size()<config.getPerUserRpm()?0:Math.max(0,w.calls.peekFirst()+60_000-now);
            return new Permit(false,(int)Math.max(1,(Math.max(tokenWait,windowWait)+999)/1000));
        }
        w.tokens-=1;w.calls.addLast(now);return new Permit(true,0);
    }
}
