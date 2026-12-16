package nvt.vn.student_web_core.service.ai;

import tools.jackson.databind.JsonNode;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.ObjectMapper;

@Service
public class QdrantService {

    private final RestClient restClient;
    private final String collection;
    private final int vectorSize;
    private final ObjectMapper objectMapper;

    public QdrantService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${qdrant.url}") String qdrantUrl,
            @Value("${qdrant.api-key}") String qdrantApiKey,
            @Value("${qdrant.collection}") String collection,
            @Value("${qdrant.vector-size}") int vectorSize) {

        this.restClient = restClientBuilder
                .baseUrl(qdrantUrl)
                .defaultHeader("api-key", qdrantApiKey)
                .build();

        this.objectMapper = objectMapper;
        this.collection = collection;
        this.vectorSize = vectorSize;
    }

    /**
     * Lưu một vector embedding vào Qdrant.
     */
    public void saveVector(
            Long chunkId,
            Long documentId,
            List<Float> vector,
            String category,
            Integer pageNumber) {

        validateVector(vector);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chunk_id", chunkId);
        payload.put("document_id", documentId);
        payload.put("category", category);
        payload.put("page_number", pageNumber);

        Map<String, Object> point = new LinkedHashMap<>();
        point.put("id", chunkId);
        point.put("vector", vector);
        point.put("payload", payload);

        Map<String, Object> requestBody = Map.of(
                "points", List.of(point)
        );

        restClient.put()
                .uri("/collections/{collection}/points?wait=true", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * Tìm kiếm các vector tương đồng trong Qdrant.
     */


    public List<QdrantSearchResult> searchSimilarVectors(
            List<Float> queryVector,
            int limit) {

        validateVector(queryVector);

        if (limit < 1) {
            throw new IllegalArgumentException(
                    "Limit phải lớn hơn 0"
            );
        }

        Map<String, Object> requestBody = Map.of(
                "vector", queryVector,
                "limit", limit,
                "with_payload", true
        );

        // 1. Gửi request và đọc response trực tiếp từ InputStream
        String rawResponse = restClient.post()
                .uri("/collections/{collection}/points/search", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .exchange((request, response) -> {

                    byte[] bytes = response.getBody().readAllBytes();

                    String body = new String(
                            bytes,
                            StandardCharsets.UTF_8
                    );

                    System.out.println("QDRANT STATUS: "
                            + response.getStatusCode());

                    System.out.println("QDRANT BODY LENGTH: "
                            + bytes.length);

                    if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new IllegalStateException(
                                "Qdrant trả về lỗi: " + body
                        );
                    }

                    return body;
                });

        if (rawResponse == null || rawResponse.isBlank()) {
            return List.of();
        }

        System.out.println("RAW RESPONSE LENGTH: "
                + rawResponse.length());

        // 2. Parse JSON
        JsonNode root = objectMapper.readTree(rawResponse);

        JsonNode results = root.path("result");

        if (!results.isArray()) {
            throw new IllegalStateException(
                    "Response Qdrant không chứa result array: "
                            + rawResponse
            );
        }

        // 3. Chuyển JSON thành danh sách kết quả
        List<QdrantSearchResult> searchResults = new ArrayList<>();

        for (JsonNode item : results) {

            JsonNode payload = item.path("payload");

            Long chunkId = getLong(payload, "chunk_id");

            if (chunkId == null) {
                chunkId = getLong(item, "id");
            }

            Long documentId = getLong(payload, "document_id");

            float score = (float) item.path("score").asDouble(0.0);

            String category = payload.path("category").isNull()
                    || payload.path("category").isMissingNode()
                    ? null
                    : payload.path("category").asString();

            Integer pageNumber = payload.path("page_number").isNumber()
                    ? payload.path("page_number").asInt()
                    : null;

            searchResults.add(new QdrantSearchResult(
                    chunkId,
                    documentId,
                    score,
                    category,
                    pageNumber
            ));
        }

        System.out.println("========== QDRANT SEARCH ==========");
        System.out.println("Total results: " + searchResults.size());

        for (QdrantSearchResult result : searchResults) {
            System.out.println(
                    "Chunk ID: " + result.getChunkId()
                            + " | Score: " + result.getScore()
                            + " | Document ID: " + result.getDocumentId()
            );
        }

        System.out.println("===================================");

        return searchResults;
    }

    /**
     * Xóa vector theo chunkId.
     */
    public void deleteVector(Long chunkId) {

        Map<String, Object> requestBody = Map.of(
                "points", List.of(chunkId)
        );

        restClient.post()
                .uri("/collections/{collection}/points/delete?wait=true", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * Kiểm tra vector đầu vào.
     */
    private void validateVector(List<Float> vector) {

        if (vector == null || vector.isEmpty()) {
            throw new IllegalArgumentException(
                    "Vector không được để trống");
        }

        if (vector.size() != vectorSize) {
            throw new IllegalArgumentException(
                    "Vector phải có đúng " + vectorSize + " phần tử");
        }
    }

    private Long getLong(JsonNode node, String field) {
        JsonNode value = node.path(field);

        return value.isMissingNode() || value.isNull()
                ? null
                : value.asLong();
    }

    /**
     * Kết quả tìm kiếm từ Qdrant.
     */
    @Getter
    public static class QdrantSearchResult {

        private final Long chunkId;
        private final Long documentId;
        private final float score;
        private final String category;
        private final Integer pageNumber;

        public QdrantSearchResult(
                Long chunkId,
                Long documentId,
                float score,
                String category,
                Integer pageNumber) {

            this.chunkId = chunkId;
            this.documentId = documentId;
            this.score = score;
            this.category = category;
            this.pageNumber = pageNumber;
        }
    }
}