package com.example.opensearchdemo.service;

import com.example.opensearchdemo.model.Item;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.opensearch.action.bulk.BulkRequest;
import org.opensearch.action.bulk.BulkResponse;
import org.opensearch.action.get.GetRequest;
import org.opensearch.action.get.GetResponse;
import org.opensearch.action.index.IndexRequest;
import org.opensearch.action.index.IndexResponse;
import org.opensearch.action.search.SearchRequest;
import org.opensearch.action.search.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.index.query.MultiMatchQueryBuilder;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.search.SearchHit;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OpenSearchService {

    private final RestHighLevelClient client;
    private final ObjectMapper objectMapper;
    private final String indexName;

    public OpenSearchService(RestHighLevelClient client,
                             ObjectMapper objectMapper,
                             @Value("${app.index.name:items}") String indexName) {
        this.client = client;
        this.objectMapper = objectMapper;
        this.indexName = indexName;
    }

    public String indexItem(Item item) throws IOException {
        String id = item.getId() != null && !item.getId().isBlank() ? item.getId() : UUID.randomUUID().toString();
        Map<String, Object> source = objectMapper.convertValue(item, Map.class);
        source.put("id", id);

        IndexRequest request = new IndexRequest(indexName).id(id).source(source);
        IndexResponse response = client.index(request, RequestOptions.DEFAULT);
        return response.getId();
    }

    public Item getItem(String id) throws IOException {
        GetRequest request = new GetRequest(indexName, id);
        GetResponse response = client.get(request, RequestOptions.DEFAULT);
        if (!response.isExists()) {
            return null;
        }
        Map<String, Object> source = response.getSourceAsMap();
        return objectMapper.convertValue(source, Item.class);
    }

    public List<Item> search(String query) throws IOException {
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                .query(QueryBuilders.multiMatchQuery(query, "title", "content")
                        .type(MultiMatchQueryBuilder.Type.BEST_FIELDS))
                .size(50);
        SearchRequest request = new SearchRequest(indexName).source(sourceBuilder);
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        return List.of(response.getHits().getHits()).stream()
                .map(SearchHit::getSourceAsMap)
                .map(map -> objectMapper.convertValue(map, Item.class))
                .collect(Collectors.toList());
    }

    public int bulkIndexItems(List<Item> items) throws IOException {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        BulkRequest bulk = new BulkRequest();
        for (Item item : items) {
            String id = item.getId() != null && !item.getId().isBlank()
                    ? item.getId()
                    : UUID.randomUUID().toString();
            Map<String, Object> source = objectMapper.convertValue(item, Map.class);
            source.put("id", id);
            bulk.add(new IndexRequest(indexName).id(id).source(source));
        }
        BulkResponse resp = client.bulk(bulk, RequestOptions.DEFAULT);
        if (resp.hasFailures()) {
            // Возвращаем число успешно проиндексированных элементов
            long failed = Arrays.stream(resp.getItems()).filter(i -> i.isFailed()).count();
            return (int) (items.size() - failed);
        }
        return items.size();
    }

    public List<Item> generateItems(int count) {
        List<Item> items = new ArrayList<>(count);
        long now = Instant.now().toEpochMilli();
        for (int i = 1; i <= count; i++) {
            String idx = String.valueOf(i);
            items.add(Item.builder()
                    .title("Пример " + idx)
                    .content("Тестовое содержимое #" + idx + " (" + now + ")")
                    .build());
        }
        return items;
    }
}


