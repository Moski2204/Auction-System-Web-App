package ca.yorku.itec4020.gateway.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Lightweight JWT-aware filter for /api/** routes. If a Bearer token is present and valid,
 * it forwards username/role as headers. It does not block unauthenticated requests yet,
 * keeping behavior identical while we stand up the gateway.
 */
@Component
@RequiredArgsConstructor
public class JwtEdgeFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(JwtEdgeFilter.class);

    @Value("${security.jwt.secret:dev-super-secret-change-me-please-32chars-min}")
    private String secret;

    @Value("${gateway.jwt.enforce:true}")
    private boolean enforce;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // Bypass non-API paths entirely
        if (!path.startsWith("/api/")) {
            return chain.filter(exchange);
        }

        // Allow unauthenticated access to auth and health endpoints
        if (path.startsWith("/api/auth/") || "/api/health".equals(path)) {
            return chain.filter(exchange);
        }

        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = auth.substring(7).trim();
            try {
                DecodedJWT jwt = JWT.require(Algorithm.HMAC256(secret)).build().verify(token);
                String user = jwt.getSubject();
                String role = jwt.getClaim("role").asString();

                ServerHttpRequest mutated = exchange.getRequest().mutate()
                        .header("X-Auth-User", user != null ? user : "")
                        .header("X-Auth-Role", role != null ? role : "")
                        .build();
                return chain.filter(exchange.mutate().request(mutated).build());
            } catch (Exception e) {
                log.debug("JWT verification failed: {}", e.getMessage());
                if (!enforce) return chain.filter(exchange); // allow through when enforcement disabled
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
        }

        // No token case
        if (!enforce) return chain.filter(exchange);
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() { return -10; }
}
