package com.fortune.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
/**
 * 🔑 JWT 토큰 유틸리티 클래스
 * 
 * <p>JWT 토큰 생성, 검증, 정보 추출을 담당합니다.</p>
 *  
 * @author 하진영
 * @version 2.5.0
 * @since 2025-06-24
 */
@Slf4j
@Component
public class JwtTokenUtil {
    /**
     * JWT 시크릿 키
     * - 환경 변수에서 주입됩니다.
     * 
     */
    @Value("${JWT_SECRET:}")
    private String jwtSecret;

    @Value("${app.fortune.security.enabled:false}")
    private boolean securityEnabled;

    @PostConstruct
    void validateSecretConfiguration() {
        if (securityEnabled && (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32)) {
            throw new IllegalStateException("JWT signing key must be provided by the secret store");
        }
    }
    /**
     * JWT 토큰 만료 시간
     * - 환경 변수에서 주입됩니다.
     * 
     */
    @Value("${jwt.expiration:86400}") // 24시간 (초 단위)
    private int jwtExpirationInSeconds;
    /**
     * 리프레시 토큰 만료 시간
     * - 환경 변수에서 주입됩니다.
     * 
     */
    @Value("${jwt.refresh-expiration:604800}") // 7일 (초 단위)
    private int jwtRefreshExpirationInSeconds;
    /**
     * JWT 토큰에서 사용자명 추출
     * @param token JWT 토큰
     * @return 사용자명
     */
    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }
    /**
     * JWT 토큰에서 만료일 추출
     * 
     * @param token JWT 토큰
     * @return 만료일
     */
    public Date getExpirationDateFromToken(String token) {
        return getClaimFromToken(token, Claims::getExpiration);
    }
    /**
     * JWT 토큰에서 권한 목록 추출
     * 
     * @param token JWT 토큰
     * @return 권한 목록
     */
    @SuppressWarnings("unchecked")
    public Collection<String> getAuthoritiesFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        List<String> authorities = (List<String>) claims.get("authorities");
        return authorities != null ? authorities : Collections.emptyList();
    }
    /**
     * JWT 토큰에서 특정 클레임 추출
     * 
     * @param token JWT 토큰
     * @param claimsResolver 클레임 추출 함수
     * @return 클레임
     */
    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = getAllClaimsFromToken(token);
        return claimsResolver.apply(claims);
    }
    /**
     * JWT 토큰에서 모든 클레임 추출
     * 
     * @param token JWT 토큰
     * @return 모든 클레임
     */
    private Claims getAllClaimsFromToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (JwtException e) {
            log.error("❌ JWT 토큰 파싱 오류: cause={}", e.getClass().getSimpleName());
            throw e;
        }
    }
    /**
     * JWT 토큰 만료 여부 확인
     * 
     * @param token JWT 토큰
     * @return 만료 여부
     */
    private Boolean isTokenExpired(String token) {
        final Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }
    /**
     * 사용자 정보로 JWT 토큰 생성
     * 
     * @param userDetails 사용자 정보
     * @return JWT 토큰
     */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        // 권한 정보를 토큰에 포함
        Collection<String> authorities = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
        claims.put("authorities", authorities);
        return createToken(claims, userDetails.getUsername(), jwtExpirationInSeconds);
    }
    /**
     * 리프레시 토큰 생성
     * 
     * @param userDetails 사용자 정보
     * @return 리프레시 토큰
     */
    public String generateRefreshToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        return createToken(claims, userDetails.getUsername(), jwtRefreshExpirationInSeconds);
    }
    /**
     * JWT 토큰 생성 (내부 메서드)
     * 
     * @param claims 클레임
     * @param subject 주제
     * @param expirationSeconds 만료 시간
     * @return JWT 토큰
     */
    private String createToken(Map<String, Object> claims, String subject, int expirationSeconds) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationSeconds * 1000L);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)
                .compact();
    }
    /**
     * JWT 토큰 유효성 검증
     * 
     * @param token JWT 토큰
     * @param userDetails 사용자 정보
     * @return 유효성 여부
     */
    public Boolean validateToken(String token, UserDetails userDetails) {
        try {
            final String username = getUsernameFromToken(token);
            return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
        } catch (JwtException e) {
            log.error("❌ JWT 토큰 검증 실패: cause={}", e.getClass().getSimpleName());
            return false;
        }
    }
    /**
     * 리프레시 토큰 유효성 검증
     * 
     * @param token 리프레시 토큰
     * @return 유효성 여부
     */
    public Boolean validateRefreshToken(String token) {
        try {
            Claims claims = getAllClaimsFromToken(token);
            String tokenType = (String) claims.get("type");
            return "refresh".equals(tokenType) && !isTokenExpired(token);
        } catch (JwtException e) {
            log.error("❌ 리프레시 토큰 검증 실패: cause={}", e.getClass().getSimpleName());
            return false;
        }
    }
    /**
     * 토큰에서 남은 만료 시간 반환 (밀리초)
     * 
     * @param token JWT 토큰
     * @return 남은 만료 시간 (밀리초)
     */
    public Long getExpirationTime(String token) {
        Date expiration = getExpirationDateFromToken(token);
        return expiration.getTime() - System.currentTimeMillis();
    }
    /**
     * 서명 키 생성
     * 
     * @return 서명 키
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes();
        return Keys.hmacShaKeyFor(keyBytes);
    }
    /**
     * 토큰이 곧 만료되는지 확인 (30분 이내)
     * 
     * @param token JWT 토큰
     * @return 만료 여부
     */
    public Boolean isTokenNearExpiry(String token) {
        try {
            Long remainingTime = getExpirationTime(token);
            return remainingTime < 30 * 60 * 1000; // 30분
        } catch (Exception e) {
            return true;
        }
    }
}
