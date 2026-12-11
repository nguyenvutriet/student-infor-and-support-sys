package nvt.vn.student_web_core.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CloudinaryServiceTest {

    @Mock private Cloudinary cloudinary;
    @Mock private Uploader uploader;

    private CloudinaryService createService() {
        return new CloudinaryService(cloudinary);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFiles")
    void testValidate_whenFileIsInvalid_throwsExactError(String scenario,
                                                          MultipartFile file,
                                                          String expectedMessage) {
        CloudinaryService service = createService();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.validate(file));

        assertEquals(expectedMessage, ex.getMessage());
        verify(cloudinary, never()).uploader();
    }

    static Stream<Arguments> invalidFiles() {
        MultipartFile nullFile = null;
        MultipartFile emptyFile = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]);
        MultipartFile oversizedFile = mock(MultipartFile.class);
        when(oversizedFile.isEmpty()).thenReturn(false);
        when(oversizedFile.getSize()).thenReturn(10L * 1024 * 1024 + 1);
        when(oversizedFile.getOriginalFilename()).thenReturn("a.pdf");
        MultipartFile unsupportedFile = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", new byte[]{1});

        return Stream.of(
                Arguments.of("file is null", nullFile, "Tập tin không được để trống"),
                Arguments.of("file is empty", emptyFile, "Tập tin không được để trống"),
                Arguments.of("file exceeds 10 MB", oversizedFile, "Mỗi tập tin không được vượt quá 10 MB"),
                Arguments.of("extension is unsupported", unsupportedFile, "Định dạng tập tin không được hỗ trợ")
        );
    }

    @Test
    void testValidate_whenFileIsExactly10MBAndAllowed_acceptsFile() {
        CloudinaryService service = createService();
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(10L * 1024 * 1024);
        when(file.getOriginalFilename()).thenReturn("document.PDF");

        assertDoesNotThrow(() -> service.validate(file));
    }

    @Test
    void testUpload_whenCloudinaryReturnsResult_returnsCapturedUploadedFile() throws Exception {
        CloudinaryService service = createService();
        when(cloudinary.uploader()).thenReturn(uploader);
        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "application/pdf", new byte[]{1, 2, 3});
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of(
                "public_id", "attachments/document-1",
                "secure_url", "https://cdn.example/document.pdf",
                "bytes", 123L));

        CloudinaryService.UploadedFile result = service.upload(file, "attachments");

        assertEquals("attachments/document-1", result.publicId());
        assertEquals("https://cdn.example/document.pdf", result.url());
        assertEquals("raw", result.resourceType());
        assertEquals("pdf", result.format());
        assertEquals(123L, result.bytes());
        verify(uploader).upload(argThat(bytes -> Arrays.equals(new byte[]{1, 2, 3}, (byte[]) bytes)), argThat(options ->
                "student-hub/attachments".equals(options.get("folder"))
                        && "raw".equals(options.get("resource_type"))));
    }

    @Test
    void testUpload_whenCloudinaryThrowsException_returnsIllegalStateWithExactMessage() throws Exception {
        CloudinaryService service = createService();
        when(cloudinary.uploader()).thenReturn(uploader);
        MockMultipartFile file = new MockMultipartFile(
                "file", "document.pdf", "application/pdf", new byte[]{1});
        when(uploader.upload(any(), anyMap())).thenThrow(new java.io.IOException("network"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.upload(file, "attachments"));

        assertEquals("Không thể tải tập tin lên Cloudinary", ex.getMessage());
        assertInstanceOf(java.io.IOException.class, ex.getCause());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("extensionCases")
    void testExtension_whenNameHasMixedCaseOrNoExtension_normalizesExtension(
            String scenario, String name, String expected) {
        CloudinaryService service = createService();

        assertEquals(expected, service.extension(name));
    }

    static Stream<Arguments> extensionCases() {
        return Stream.of(
                Arguments.of("mixed-case extension", "BAOCAO.PDF", "pdf"),
                Arguments.of("dotless name", "readme", ""),
                Arguments.of("null name", null, "")
        );
    }

    @Test
    void testDelete_whenPublicIdIsNullOrBlank_skipsCloudinary() {
        CloudinaryService service = createService();

        assertDoesNotThrow(() -> service.delete(null, "raw"));
        assertDoesNotThrow(() -> service.delete("  ", "raw"));

        verify(cloudinary, never()).uploader();
    }

    @Test
    void testDelete_whenPublicIdIsValid_callsDestroyWithoutThrowing() throws Exception {
        CloudinaryService service = createService();
        when(cloudinary.uploader()).thenReturn(uploader);

        service.delete("image-1", null);

        verify(uploader).destroy(eq("image-1"), argThat(options ->
                "raw".equals(options.get("resource_type"))));
    }
}
