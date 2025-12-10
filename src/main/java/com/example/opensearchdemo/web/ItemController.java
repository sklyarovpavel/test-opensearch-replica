package com.example.opensearchdemo.web;

import com.example.opensearchdemo.model.Item;
import com.example.opensearchdemo.service.OpenSearchService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final OpenSearchService service;

    public ItemController(OpenSearchService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody Item item) throws IOException {
        String id = service.indexItem(item);
        return ResponseEntity.ok(Map.of("id", id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Item> get(@PathVariable String id) throws IOException {
        Item item = service.getItem(id);
        if (item == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(item);
    }

    @GetMapping("/search")
    public ResponseEntity<List<Item>> search(@RequestParam("q") String q) throws IOException {
        return ResponseEntity.ok(service.search(q));
    }

    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> bulkGenerateAndIndex(@RequestParam(name = "count", defaultValue = "100") int count) throws IOException {
        if (count <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "count must be > 0"));
        }
        if (count > 10000) {
            return ResponseEntity.badRequest().body(Map.of("error", "count too large (max 10000)"));
        }
        List<Item> items = service.generateItems(count);
        int indexed = service.bulkIndexItems(items);
        return ResponseEntity.ok(Map.of(
                "requested", count,
                "indexed", indexed
        ));
    }
}


