package com.greenconnect.greenconnect_api.elasticsearch.config;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;

import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * Elasticsearch Connection Condition - Kiểm tra kết nối trước khi enable
 */
class ElasticsearchConnectionCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        log.info("🔍 [ES CONDITION] Checking Elasticsearch availability...");
        
        // Kiểm tra property enable
        String enabledProperty = context.getEnvironment().getProperty("spring.elasticsearch.enabled");
        if (!"true".equalsIgnoreCase(enabledProperty)) {
            log.info("❌ [ES CONDITION] Elasticsearch disabled via spring.elasticsearch.enabled=false");
            return false;
        }

        String urisString = context.getEnvironment().getProperty("spring.elasticsearch.uris");
        if (!StringUtils.hasText(urisString)) {
            log.warn("⚠️ [ES CONDITION] spring.elasticsearch.uris not configured");
            return false;
        }

        // Parse URIs
        String[] uris = urisString.split(",");
        HttpHost[] httpHosts = new HttpHost[uris.length];
        try {
            for (int i = 0; i < uris.length; i++) {
                URI uri = new URI(uris[i].trim());
                httpHosts[i] = new HttpHost(uri.getHost(), uri.getPort() == -1 ? (uri.getScheme().equals("https") ? 443 : 9200) : uri.getPort(), uri.getScheme());
            }
        } catch (URISyntaxException e) {
            log.error("❌ [ES CONDITION] Invalid URI format: {}", urisString, e);
            return false;
        }
        
        String username = context.getEnvironment().getProperty("spring.elasticsearch.username");
        String password = context.getEnvironment().getProperty("spring.elasticsearch.password");

        RestClientBuilder builder = RestClient.builder(httpHosts);

        // Add authentication if provided
        if (StringUtils.hasText(username) && StringUtils.hasText(password)) {
            final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
            credentialsProvider.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(username, password));
            builder.setHttpClientConfigCallback(httpClientBuilder -> 
                httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider)
            );
        }
        
        try (RestClient restClient = builder.build()) {
            log.debug("🔌 [ES CONDITION] Testing connection to: {}", urisString);
            Request pingRequest = new Request("GET", "/");
            Response response = restClient.performRequest(pingRequest);
            int statusCode = response.getStatusLine().getStatusCode();
            boolean success = statusCode >= 200 && statusCode < 300;
            
            if (success) {
                log.info("✅ [ES CONDITION] Elasticsearch connection successful (status: {})", statusCode);
                return true;
            } else {
                log.warn("❌ [ES CONDITION] Elasticsearch connection failed (status: {})", statusCode);
                return false;
            }
        } catch (IOException e) {
            log.warn("❌ [ES CONDITION] Elasticsearch unreachable: {}", e.getMessage());
            log.debug("Full stack trace:", e);
            return false;
        } catch (Exception e) {
            log.error("❌ [ES CONDITION] Unexpected error: {}", e.getMessage(), e);
            return false;
        }
    }
    
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ElasticsearchConnectionCondition.class);
}

@Configuration
@EnableElasticsearchRepositories(basePackages = "com.greenconnect.greenconnect_api.elasticsearch.repositories")
@Conditional(ElasticsearchConnectionCondition.class)  // ⭐ CHỈ CHẠY KHI CONNECTION OK
@Slf4j
public class ElasticsearchConfig extends ElasticsearchConfiguration {
    
    @Value("${spring.elasticsearch.uris}")
    private String uris;
    
    @Value("${spring.elasticsearch.username:}")
    private String username;
    
    @Value("${spring.elasticsearch.password:}")
    private String password;
    
    @Value("${spring.elasticsearch.connection-timeout:30s}")
    private String connectionTimeout;
    
    @Value("${spring.elasticsearch.socket-timeout:60s}")
    private String socketTimeout;
    
    @Override
    public ClientConfiguration clientConfiguration() {
        log.info("🔧 [ES CONFIG] Connecting to: {}", uris);
        log.info("🔐 [ES CONFIG] User: {}", username);
        
        String hostPort = parseHostPort(uris);
        log.info("🌐 [ES CONFIG] Host:Port: {}", hostPort);
        
        var builder = ClientConfiguration.builder()
                .connectedTo(hostPort)
                .withConnectTimeout(parseDuration(connectionTimeout))
                .withSocketTimeout(parseDuration(socketTimeout));
        
        // Add authentication
        if (username != null && !username.isEmpty()) {
            builder.withBasicAuth(username, password);
            log.info("🔐 [ES CONFIG] Basic auth enabled");
        }
        
        // Add SSL for HTTPS - simplified approach
        if (uris.startsWith("https://")) {
            log.info("🔒 [ES CONFIG] Using SSL connection");
            // Let Spring handle SSL automatically for HTTPS URLs
        }
        
        ClientConfiguration config = builder.build();
        log.info("✅ [ES CONFIG] Client configuration created");
        return config;
    }
    
    private String parseHostPort(String uri) {
        // Chỉ remove protocol, giữ nguyên host không thêm port
        String clean = uri.replace("https://", "").replace("http://", "");
        
        // Không force thêm port - để Spring Boot tự xử lý
        return clean;
    }
    
    private Duration parseDuration(String durationStr) {
        try {
            if (durationStr.startsWith("PT")) {
                return Duration.parse(durationStr);
            }
            return Duration.parse("PT" + durationStr.toUpperCase());
        } catch (Exception e) {
            log.warn("⚠️ Invalid duration '{}', using 30s", durationStr);
            return Duration.ofSeconds(30);
        }
    }
}