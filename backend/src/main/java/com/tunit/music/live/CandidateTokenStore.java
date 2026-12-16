package com.tunit.music.live;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Component;
import com.tunit.common.error.*;
import static com.tunit.music.live.LiveCatalogTypes.*;
@Component
public class CandidateTokenStore {
    private record Binding(UUID user,Candidate candidate) {}
    private final SecureRandom random=new SecureRandom();private final BoundedExpiryCache<String,Binding> cache;
    private final LiveCatalogProperties config;
    public CandidateTokenStore(Clock clock,LiveCatalogProperties config){this.config=config;cache=new BoundedExpiryCache<>(clock,config.getTokenCapacity());}
    public String issue(UUID user,Candidate candidate){byte[] bytes=new byte[32];random.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);cache.put(hash(token),new Binding(user,candidate),config.getTokenTtlSeconds()*1000L);return token;}
    public Candidate require(UUID user,Kind kind,String token){
        if(token==null||!token.matches("[A-Za-z0-9_-]{43}"))throw new BusinessException(ErrorCode.CANDIDATE_EXPIRED);
        var binding=cache.get(hash(token));if(binding==null||!binding.user.equals(user)||binding.candidate.kind()!=kind)throw new BusinessException(ErrorCode.CANDIDATE_EXPIRED);
        if(!binding.candidate.selectable())throw new BusinessException(ErrorCode.CREDITS_REVIEW_REQUIRED);
        return binding.candidate;
    }
    static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException impossible){throw new IllegalStateException();}}
    public void clear(){cache.clear();}
}
