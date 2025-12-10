package com.example.opensearchdemo.config;

import org.apache.http.HttpHost;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class OpenSearchConfig {

    @Value("${opensearch.host:opensearch-node1}")
    private String host;

    @Value("${opensearch.port:9200}")
    private int port;

    // Приоритетнее, если задано. Формат: host:port,host:port
    @Value("${opensearch.hosts:}")
    private String hostsCsv;

    @Bean(destroyMethod = "close")
    public RestHighLevelClient openSearchClient() {
        HttpHost[] hosts = buildHosts();
        return new RestHighLevelClient(RestClient.builder(hosts));
    }

    private HttpHost[] buildHosts() {
        List<HttpHost> result = new ArrayList<>();
        if (hostsCsv != null && !hostsCsv.isBlank()) {
            String[] parts = hostsCsv.split(",");
            for (String p : parts) {
                String trimmed = p.trim();
                if (trimmed.isEmpty()) continue;
                String[] hp = trimmed.split(":");
                String h = hp[0];
                int prt = hp.length > 1 ? Integer.parseInt(hp[1]) : port;
                result.add(new HttpHost(h, prt, "http"));
            }
        }
        if (result.isEmpty()) {
            // Фолбэк на одиночный хост
            result.add(new HttpHost(host, port, "http"));
        }
        return result.toArray(new HttpHost[0]);
    }
}


