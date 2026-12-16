
package nvt.vn.student_web_core.service.ai;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AIChunkingService {

    private static final int CHUNK_SIZE = 1000;
    private static final int CHUNK_OVERLAP = 150;

    /**
     * Chia văn bản thành các đoạn nhỏ có phần nội dung giao nhau.
     */
    public List<String> splitIntoChunks(String content) {

        if (content == null || content.isBlank()) {
            return List.of();
        }

        String text = content.trim();

        List<String> chunks = new ArrayList<>();

        int start = 0;

        while (start < text.length()) {

            int end = Math.min(
                    start + CHUNK_SIZE,
                    text.length()
            );

            // Ưu tiên cắt tại dấu xuống dòng hoặc dấu cách
            if (end < text.length()) {

                int splitPosition = text.lastIndexOf(
                        ' ',
                        end
                );

                if (splitPosition > start) {
                    end = splitPosition;
                }
            }

            String chunk = text.substring(start, end).trim();

            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }

            if (end >= text.length()) {
                break;
            }

            start = end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}
