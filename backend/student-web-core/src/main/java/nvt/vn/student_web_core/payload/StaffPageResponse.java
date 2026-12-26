package nvt.vn.student_web_core.payload;

import java.util.List;

/**
 * Page metadata for staff list endpoints; pageNumber is 1-based.
 */
public record StaffPageResponse<T>(
        List<T> content,
        int pageNumber,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean lastPage) {
}
