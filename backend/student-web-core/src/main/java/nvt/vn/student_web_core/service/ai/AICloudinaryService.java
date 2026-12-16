
package nvt.vn.student_web_core.service.ai;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.codelibs.jhighlight.tools.FileUtils.getExtension;

@Service
public class AICloudinaryService {

    private final Cloudinary cloudinary;

    private static final String FOLDER =
            "student-support-system/knowledge-documents";

    private static final long MAX_SIZE = 20L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "docx", "jpg", "jpeg", "png");

    public AICloudinaryService(
            @Qualifier("aiCloudinary") Cloudinary cloudinary
    ) {
        this.cloudinary = cloudinary;
    }

    public record UploadedAIFile(
            String publicId,
            String url,
            String resourceType,
            String format,
            long bytes
    ) {}

    // Kiểm tra file
    public void validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Tài liệu không được để trống"
            );
        }

        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException(
                    "Dung lượng tài liệu không được vượt quá 20 MB"
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException(
                    "Tên tài liệu không hợp lệ"
            );
        }

        String extension = getExtension(originalFilename);

        if (extension == null || extension.isBlank()) {
            throw new IllegalArgumentException(
                    "Không xác định được định dạng tài liệu"
            );
        }

        extension = extension.toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Chỉ hỗ trợ PDF, DOCX, JPG, JPEG và PNG"
            );
        }
    }

    // Upload tài liệu AI
    public UploadedAIFile upload(MultipartFile file) {

        validate(file);

        String extension = getExtension(file.getOriginalFilename())
                .toLowerCase(Locale.ROOT);

        // PDF và ảnh dùng image, DOCX dùng raw
        String resourceType;

        if (extension.equals("docx")) {
            resourceType = "raw";
        } else {
            resourceType = "image";
        }

        String publicId = UUID.randomUUID().toString();

        if ("raw".equals(resourceType)) {
            publicId += "." + extension;
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "resource_type", resourceType,
                            "folder", FOLDER,
                            "public_id", publicId,
                            "use_filename", false,
                            "unique_filename", false,
                            "type", "upload"
                    )
            );

            String actualResourceType =
                    String.valueOf(result.get("resource_type"));

            return new UploadedAIFile(
                    String.valueOf(result.get("public_id")),
                    String.valueOf(result.get("secure_url")),
                    actualResourceType,
                    extension,
                    ((Number) result.get("bytes")).longValue()
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Không thể đọc tài liệu để upload", e
            );
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Không thể upload tài liệu AI lên Cloudinary", e
            );
        }
    }

    // Xóa tài liệu AI
    public void delete(String publicId, String resourceType) {

        if (publicId == null || publicId.isBlank()) {
            return;
        }

        try {
            cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", resourceType
                    )
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Không thể xóa tài liệu AI trên Cloudinary", e
            );
        }
    }
}
