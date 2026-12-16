
package nvt.vn.student_web_core.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import nvt.vn.student_web_core.model.User;
import nvt.vn.student_web_core.payload.ai.AIFeedbackAdminDTO;
import nvt.vn.student_web_core.payload.ai.AIFeedbackReviewRequest;
import nvt.vn.student_web_core.service.ai.AIFeedbackService;

// Thay import AuthUtil theo package thực tế của dự án.
import nvt.vn.student_web_core.util.AuthUtil;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai-feedbacks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AIFeedbackController {

    private final AIFeedbackService feedbackService;

    private final AuthUtil authUtil;

    // GET /admin/ai-feedbacks
    @GetMapping
    public ResponseEntity<List<AIFeedbackAdminDTO>> getAllFeedbacks() {

        List<AIFeedbackAdminDTO> result =
                feedbackService.getAllFeedbacks();

        return ResponseEntity.ok(result);
    }

    // PATCH /admin/ai-feedbacks/{id}/review
    @PatchMapping("/{id}/review")
    public ResponseEntity<AIFeedbackAdminDTO> reviewFeedback(
            @PathVariable Long id,
            @Valid @RequestBody AIFeedbackReviewRequest request
    ) {
        User admin = authUtil.loggedInUser();

        AIFeedbackAdminDTO result =
                feedbackService.reviewFeedback(
                        id,
                        request.getReviewStatus(),
                        admin
                );

        return ResponseEntity.ok(result);
    }
}
