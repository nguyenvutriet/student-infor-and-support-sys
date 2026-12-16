
package nvt.vn.student_web_core.payload.ai;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AISourceDTO {

    private Long documentId;

    private String documentTitle;

    private String category;

    private Integer pageNumber;

    private Double relevanceScore;

    private Integer sourceOrder;
}
