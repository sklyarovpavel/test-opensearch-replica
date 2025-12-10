package com.example.opensearchdemo.startup;

import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.client.indices.CreateIndexRequest;
import org.opensearch.client.indices.GetIndexRequest;
import org.opensearch.common.settings.Settings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;

@Component
public class IndexInitializer {

    private static final Logger log = LoggerFactory.getLogger(IndexInitializer.class);

    private final RestHighLevelClient client;
    private final String indexName;
    private final int shards;
    private final int replicas;

    public IndexInitializer(RestHighLevelClient client,
                            @Value("${app.index.name:items}") String indexName,
                            @Value("${app.index.shards:1}") int shards,
                            @Value("${app.index.replicas:1}") int replicas) {
        this.client = client;
        this.indexName = indexName;
        this.shards = shards;
        this.replicas = replicas;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() throws IOException, InterruptedException {
        waitForOpenSearch();
        ensureIndex();
    }

    private void waitForOpenSearch() throws InterruptedException {
        int attempts = 0;
        int maxAttempts = 60;
        while (attempts < maxAttempts) {
            try {
                client.ping(RequestOptions.DEFAULT);
                log.info("OpenSearch доступен");
                return;
            } catch (Exception e) {
                attempts++;
                log.info("Ожидание OpenSearch... попытка {} из {}", attempts, maxAttempts);
                Thread.sleep(Duration.ofSeconds(2).toMillis());
            }
        }
        log.warn("Не удалось дождаться OpenSearch, продолжаем инициализацию (может завершиться ошибкой)");
    }

    private void ensureIndex() throws IOException {
        boolean exists = client.indices().exists(new GetIndexRequest(indexName), RequestOptions.DEFAULT);
        if (exists) {
            log.info("Индекс '{}' уже существует", indexName);
            return;
        }
        CreateIndexRequest request = new CreateIndexRequest(indexName);
        request.settings(Settings.builder()
                .put("index.number_of_shards", shards)
                .put("index.number_of_replicas", replicas)
        );

        // Простейшая схема полей
        String mappings = """
            {
              "properties": {
                "id": {"type":"keyword"},
                "title": {"type":"text"},
                "content": {"type":"text"}
              }
            }
            """;
        request.mapping(mappings, org.opensearch.common.xcontent.XContentType.JSON);

        client.indices().create(request, RequestOptions.DEFAULT);
        log.info("Индекс '{}' создан (шардов={}, реплик={})", indexName, shards, replicas);
    }
}


