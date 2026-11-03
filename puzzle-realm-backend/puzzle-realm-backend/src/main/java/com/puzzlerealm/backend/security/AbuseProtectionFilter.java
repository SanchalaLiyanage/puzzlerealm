package com.puzzlerealm.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Small in-process guard for public authentication and state-changing API calls. */
@Component
public class AbuseProtectionFilter extends OncePerRequestFilter {
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int authLimit;
    private final int mutationLimit;
    public AbuseProtectionFilter(@Value("${app.security.rate-limit.authentication-per-minute:10}") int authLimit,
            @Value("${app.security.rate-limit.mutation-per-minute:60}") int mutationLimit) {
        this.authLimit = Math.max(1, authLimit); this.mutationLimit = Math.max(1, mutationLimit);
    }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true;
        String path=request.getServletPath();
        boolean auth=path.equals("/api/v1/auth/login")||path.equals("/api/v1/auth/register");
        boolean mutation=HttpMethod.POST.matches(request.getMethod())||HttpMethod.PUT.matches(request.getMethod())||HttpMethod.PATCH.matches(request.getMethod())||HttpMethod.DELETE.matches(request.getMethod());
        return !auth && !mutation;
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String path=request.getServletPath(); boolean auth=path.equals("/api/v1/auth/login")||path.equals("/api/v1/auth/register");
        int limit=auth?authLimit:mutationLimit;
        String key=(auth?"auth:":"mutation:")+request.getRemoteAddr();
        if (!acquire(key,limit)) { response.setStatus(429); response.setContentType("application/problem+json"); response.getWriter().write("{\"code\":\"RATE_LIMITED\",\"detail\":\"Too many requests\"}"); return; }
        chain.doFilter(request,response);
    }
    private boolean acquire(String key,int limit) {
        long minute=Instant.now().getEpochSecond()/60;
        Window window=windows.compute(key,(ignored,current)->current==null||current.minute!=minute?new Window(minute,1):new Window(minute,current.count+1));
        return window.count<=limit;
    }
    private record Window(long minute,int count) { }
}
