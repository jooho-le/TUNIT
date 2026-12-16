package com.tunit.music.live;

import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component @Validated @ConfigurationProperties(prefix="app.catalog.live")
public class LiveCatalogProperties {
    private boolean enabled,musicbrainzEnabled,theaudiodbEnabled;
    @Min(2) @Max(100) private int minQueryLength=2;
    @Min(1) @Max(20) private int resultLimit=20;
    @Min(1) @Max(3600) private int cacheTtlSeconds=300;
    @Min(15) @Max(60) private int negativeTtlSeconds=30;
    @Min(1) @Max(600) private int tokenTtlSeconds=600;
    @Min(1) @Max(60) private int perUserRpm=6;
    @Min(1000) @Max(8000) private int requestBudgetMs=6000;
    @Min(1000) @Max(5000) private int providerTimeoutMs=3000;
    @Min(1) @Max(10000) private int cacheCapacity=1000;
    @Min(1) @Max(20000) private int tokenCapacity=10000;
    public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
    public boolean isMusicbrainzEnabled(){return musicbrainzEnabled;} public void setMusicbrainzEnabled(boolean v){musicbrainzEnabled=v;}
    public boolean isTheaudiodbEnabled(){return theaudiodbEnabled;} public void setTheaudiodbEnabled(boolean v){theaudiodbEnabled=v;}
    public int getMinQueryLength(){return minQueryLength;} public void setMinQueryLength(int v){minQueryLength=v;}
    public int getResultLimit(){return resultLimit;} public void setResultLimit(int v){resultLimit=v;}
    public int getCacheTtlSeconds(){return cacheTtlSeconds;} public void setCacheTtlSeconds(int v){cacheTtlSeconds=v;}
    public int getNegativeTtlSeconds(){return negativeTtlSeconds;} public void setNegativeTtlSeconds(int v){negativeTtlSeconds=v;}
    public int getTokenTtlSeconds(){return tokenTtlSeconds;} public void setTokenTtlSeconds(int v){tokenTtlSeconds=v;}
    public int getPerUserRpm(){return perUserRpm;} public void setPerUserRpm(int v){perUserRpm=v;}
    public int getRequestBudgetMs(){return requestBudgetMs;} public void setRequestBudgetMs(int v){requestBudgetMs=v;}
    public int getProviderTimeoutMs(){return providerTimeoutMs;} public void setProviderTimeoutMs(int v){providerTimeoutMs=v;}
    public int getCacheCapacity(){return cacheCapacity;} public void setCacheCapacity(int v){cacheCapacity=v;}
    public int getTokenCapacity(){return tokenCapacity;} public void setTokenCapacity(int v){tokenCapacity=v;}
}
