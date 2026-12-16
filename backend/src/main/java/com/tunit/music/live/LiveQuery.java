package com.tunit.music.live;
import java.text.Normalizer;
import java.util.Locale;
import com.tunit.common.error.*;
public final class LiveQuery {
    private LiveQuery() {}
    public static String normalize(String value,int minimum) {
        if(value==null || value.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT))throw new BusinessException(ErrorCode.INVALID_INPUT);
        String result=Normalizer.normalize(value,Normalizer.Form.NFKC).strip().replaceAll("[\\s\\p{Z}]+"," ").toLowerCase(Locale.ROOT);
        int count=result.codePointCount(0,result.length());
        if(count<minimum||count>100)throw new BusinessException(ErrorCode.INVALID_INPUT);
        return result;
    }
}
