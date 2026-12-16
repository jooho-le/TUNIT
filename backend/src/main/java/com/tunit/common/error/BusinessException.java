package com.tunit.common.error;

public class BusinessException extends RuntimeException {
    private final ErrorCode code;
    private final Integer retryAfterSeconds;
    public BusinessException(ErrorCode code) { this(code,null); }
    public BusinessException(ErrorCode code,Integer retryAfterSeconds) { super(code.name()); this.code = code; this.retryAfterSeconds=retryAfterSeconds!=null&&retryAfterSeconds>0?retryAfterSeconds:null; }
    public ErrorCode code() { return code; }
    public Integer retryAfterSeconds() { return retryAfterSeconds; }
}
