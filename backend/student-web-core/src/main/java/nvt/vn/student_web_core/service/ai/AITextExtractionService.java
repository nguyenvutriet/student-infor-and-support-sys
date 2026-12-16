
package nvt.vn.student_web_core.service.ai;

import lombok.extern.slf4j.Slf4j;

import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.ocr.TesseractOCRConfig;
import org.apache.tika.parser.ocr.TesseractOCRParser;
import org.apache.tika.parser.pdf.PDFParser;
import org.apache.tika.parser.pdf.PDFParserConfig;
import org.apache.tika.sax.BodyContentHandler;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import java.util.Map;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;

import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
public class AITextExtractionService {

    private static final int MAX_FILE_SIZE = 20 * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES =
            Set.of("PDF", "DOCX", "JPG", "JPEG", "PNG");

    private static final Set<String> ALLOWED_MIME_TYPES =
            Set.of(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "image/jpeg",
                    "image/png"
            );

    private final Tika tika = new Tika();

    /**
     * Tải file từ Cloudinary và trích xuất nội dung.
     * Hỗ trợ PDF, DOCX, JPG, JPEG, PNG.
     */
    public String extractText(String fileUrl, String fileType) {

        if (fileUrl == null || fileUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Đường dẫn tài liệu không được để trống"
            );
        }

        if (fileType == null || fileType.isBlank()) {
            throw new IllegalArgumentException(
                    "Định dạng tài liệu không được để trống"
            );
        }

        String normalizedType = fileType
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!ALLOWED_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException(
                    "Chỉ hỗ trợ PDF, DOCX, JPG, JPEG và PNG"
            );
        }

        // Tải file từ Cloudinary
        byte[] fileBytes = downloadFromCloudinary(fileUrl);

        try {

            // Kiểm tra MIME thực tế
            String detectedType = tika.detect(fileBytes);

            log.info("Detected MIME type: {}", detectedType);

            if (!ALLOWED_MIME_TYPES.contains(detectedType)) {
                throw new IllegalArgumentException(
                        "Định dạng file thực tế không được hỗ trợ: "
                                + detectedType
                );
            }

            // Kiểm tra MIME có khớp với định dạng khai báo không
            String expectedMime = switch (normalizedType) {

                case "PDF" ->
                        "application/pdf";

                case "DOCX" ->
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

                case "JPG", "JPEG" ->
                        "image/jpeg";

                case "PNG" ->
                        "image/png";

                default ->
                        throw new IllegalArgumentException(
                                "Định dạng không được hỗ trợ"
                        );
            };

            if (!expectedMime.equals(detectedType)) {
                throw new IllegalArgumentException(
                        "Nội dung file không đúng định dạng "
                                + normalizedType
                );
            }

            String content;

            // Phân loại và trích xuất
            switch (normalizedType) {

                case "PDF" ->
                        content = extractPdfWithOCR(fileBytes);

                case "DOCX" ->
                        content = tika.parseToString(
                                new ByteArrayInputStream(fileBytes)
                        );

                case "JPG", "JPEG", "PNG" ->
                        content = extractImageWithOCR(fileBytes);

                default ->
                        throw new IllegalArgumentException(
                                "Định dạng tài liệu không được hỗ trợ"
                        );
            }

            if (content == null || content.isBlank()) {
                throw new IllegalStateException(
                        "Không trích xuất được nội dung từ tài liệu"
                );
            }

            log.info(
                    "Document extraction completed. Type: {}, Characters: {}",
                    normalizedType,
                    content.length()
            );

            return content.trim();

        } catch (IOException | TikaException e) {

            log.error("DOCUMENT EXTRACTION ERROR", e);

            throw new IllegalStateException(
                    "Lỗi khi trích xuất nội dung tài liệu",
                    e
            );
        }
    }

    /**
     * Tạo cấu hình Tesseract từ biến môi trường.
     *
     * TESSDATA_PREFIX:
     * Đường dẫn đến thư mục chứa dữ liệu ngôn ngữ OCR.
     *
     * Tesseract executable được tìm kiếm thông qua PATH
     * của tiến trình Java.
     */
    private TesseractOCRConfig createTesseractConfig() {

        TesseractOCRConfig config = new TesseractOCRConfig();

        // Ngôn ngữ OCR: tiếng Việt và tiếng Anh
        config.setLanguage("vie+eng");

        // Timeout OCR: 180 giây
        config.setTimeoutSeconds(180);

        // Giữ khoảng cách giữa các từ
        config.setPreserveInterwordSpacing(true);

        log.info("========== TESSERACT CONFIGURATION ==========");

        log.info("Java PATH: {}", System.getenv("PATH"));

        log.info(
                "TESSDATA_PREFIX: {}",
                System.getenv("TESSDATA_PREFIX")
        );

        log.info("OCR language: {}", config.getLanguage());

        log.info("OCR timeout: {}", config.getTimeoutSeconds());

        return config;
    }

    /**
     * Trích xuất PDF bằng OCR.
     * Hỗ trợ PDF scan dạng ảnh và PDF có văn bản.
     */
    private String extractPdfWithOCR(byte[] fileBytes) {

        try {

            PDFParser parser = new PDFParser();

            BodyContentHandler handler =
                    new BodyContentHandler(-1);

            Metadata metadata = new Metadata();

            ParseContext context = new ParseContext();

            // Cấu hình PDF
            PDFParserConfig pdfConfig = new PDFParserConfig();

            pdfConfig.setOcrStrategy(
                    PDFParserConfig.OCR_STRATEGY.OCR_ONLY
            );

            pdfConfig.setOcrDPI(300);

            context.set(
                    PDFParserConfig.class,
                    pdfConfig
            );

            // Cấu hình Tesseract OCR
            TesseractOCRConfig ocrConfig =
                    createTesseractConfig();

            context.set(
                    TesseractOCRConfig.class,
                    ocrConfig
            );

            // Kiểm tra khả năng nhận diện Tesseract
            TesseractOCRParser diagnosticParser =
                    new TesseractOCRParser();

            log.info("========== PDF OCR DIAGNOSTIC ==========");

            // Kiểm tra executable Tesseract
            boolean hasTesseract =
                    diagnosticParser.hasTesseract();

            log.info(
                    "Tesseract detected: {}",
                    hasTesseract
            );

            // Kiểm tra biến môi trường
            log.info(
                    "Java PATH: {}",
                    System.getenv("PATH")
            );

            log.info(
                    "TESSDATA_PREFIX: {}",
                    System.getenv("TESSDATA_PREFIX")
            );

            // Kiểm tra các định dạng OCR được hỗ trợ
            log.info(
                    "OCR supported types: {}",
                    diagnosticParser.getSupportedTypes(context)
            );

            // Chỉ dừng nếu thực sự không tìm thấy Tesseract
            if (!hasTesseract) {
                throw new IllegalStateException(
                        "Tika không tìm thấy chương trình Tesseract. "
                                + "Kiểm tra PATH của tiến trình Java."
                );
            }

            // Tiến hành trích xuất PDF
            parser.parse(
                    new ByteArrayInputStream(fileBytes),
                    handler,
                    metadata,
                    context
            );

            String content = handler.toString().trim();

            log.info("PDF metadata: {}", metadata);

            log.info(
                    "Extracted characters: {}",
                    content.length()
            );

            if (content.isBlank()) {
                throw new IllegalStateException(
                        "OCR không trả về nội dung PDF"
                );
            }

            log.info("========== PDF OCR SUCCESS ==========");

            return content;

        } catch (IOException | TikaException | SAXException e) {

            log.error("PDF OCR ERROR", e);

            throw new IllegalStateException(
                    "Lỗi khi trích xuất PDF bằng Tika OCR",
                    e
            );
        }
    }

    /**
     * OCR trực tiếp hình ảnh JPG, JPEG, PNG.
     */

    /**
     * OCR trực tiếp hình ảnh JPG, JPEG, PNG bằng Tesseract CLI.
     * Không sử dụng TesseractOCRParser của Tika cho nhánh xử lý ảnh.
     */
    private String extractImageWithOCR(byte[] fileBytes) {

        Path tempDirectory = null;

        try {
            if (fileBytes == null || fileBytes.length == 0) {
                throw new IllegalArgumentException("Dữ liệu ảnh rỗng");
            }

            // Xác định định dạng ảnh thực tế
            String mimeType = tika.detect(fileBytes);

            String extension;

            if ("image/jpeg".equals(mimeType)) {
                extension = ".jpg";
            } else if ("image/png".equals(mimeType)) {
                extension = ".png";
            } else {
                throw new IllegalArgumentException(
                        "Định dạng ảnh không được hỗ trợ: " + mimeType
                );
            }

            // Đường dẫn Tesseract
            // Đường dẫn cố định đến Tesseract
            String tesseractPath = System.getenv()
                    .getOrDefault("TESSERACT_CMD", "tesseract");

            log.info("Tesseract executable: {}", tesseractPath);

            log.info("========== IMAGE OCR START ==========");
            log.info("Image MIME: {}", mimeType);
            log.info("Image size: {} bytes", fileBytes.length);
            log.info("Tesseract executable: {}", tesseractPath);

            // Tạo thư mục tạm
            tempDirectory = Files.createTempDirectory("ai-image-ocr-");

            Path imageFile = tempDirectory.resolve(
                    "input" + extension
            );

            Path outputBase = tempDirectory.resolve("ocr-result");

            Path outputFile = tempDirectory.resolve(
                    "ocr-result.txt"
            );

            Path errorFile = tempDirectory.resolve(
                    "tesseract-error.log"
            );

            // Ghi dữ liệu ảnh xuống file tạm
            Files.write(imageFile, fileBytes);

            // Gọi Tesseract trực tiếp
            ProcessBuilder processBuilder = new ProcessBuilder(
                    tesseractPath,
                    imageFile.toAbsolutePath().toString(),
                    outputBase.toAbsolutePath().toString(),
                    "-l", "vie+eng",
                    "--psm", "3"
            );

            // Ghi lỗi riêng để tránh trộn với nội dung OCR
            processBuilder.redirectError(errorFile.toFile());

            // Giữ nguyên môi trường PATH và TESSDATA_PREFIX
            Map<String, String> environment =
                    processBuilder.environment();

            String tessdataPrefix = environment.get("TESSDATA_PREFIX");

            if (tessdataPrefix != null && !tessdataPrefix.isBlank()) {
                log.info("TESSDATA_PREFIX: {}", tessdataPrefix);
            }

            log.info("TESSDATA_PREFIX: {}", tessdataPrefix);

            log.info("TESSDATA_PREFIX: {}",
                    environment.get("TESSDATA_PREFIX"));

            Process process = processBuilder.start();

            // Chờ tối đa 180 giây
            boolean completed = process.waitFor(
                    180,
                    TimeUnit.SECONDS
            );

            if (!completed) {
                process.destroyForcibly();

                throw new IllegalStateException(
                        "Tesseract OCR vượt quá thời gian 180 giây"
                );
            }

            int exitCode = process.exitValue();

            String errorMessage = Files.exists(errorFile)
                    ? Files.readString(errorFile, StandardCharsets.UTF_8)
                    : "";

            log.info("Tesseract exit code: {}", exitCode);

            if (exitCode != 0) {
                log.error("Tesseract error: {}", errorMessage);

                throw new IllegalStateException(
                        "Tesseract xử lý ảnh thất bại: " + errorMessage
                );
            }

            // Đọc kết quả OCR
            if (!Files.exists(outputFile)) {
                throw new IllegalStateException(
                        "Tesseract không tạo được file kết quả OCR"
                );
            }

            String content = Files.readString(
                    outputFile,
                    StandardCharsets.UTF_8
            ).trim();

            log.info("OCR result length: {}", content.length());
            log.info("OCR result: {}", content);

            if (content.isBlank()) {
                throw new IllegalStateException(
                        "OCR không nhận diện được nội dung trong ảnh"
                );
            }

            log.info("========== IMAGE OCR SUCCESS ==========");

            return content;

        } catch (IOException e) {

            log.error("IMAGE OCR IO ERROR", e);

            throw new IllegalStateException(
                    "Không thể thực thi Tesseract OCR",
                    e
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            log.error("IMAGE OCR INTERRUPTED", e);

            throw new IllegalStateException(
                    "Quá trình OCR bị gián đoạn",
                    e
            );

        } finally {

            // Xóa các file tạm
            if (tempDirectory != null) {
                try (var files = Files.list(tempDirectory)) {
                    files.forEach(file -> {
                        try {
                            Files.deleteIfExists(file);
                        } catch (IOException e) {
                            log.warn("Không thể xóa file tạm: {}", file);
                        }
                    });
                } catch (IOException e) {
                    log.warn("Không thể đọc thư mục tạm: {}", tempDirectory);
                }

                try {
                    Files.deleteIfExists(tempDirectory);
                } catch (IOException e) {
                    log.warn("Không thể xóa thư mục tạm: {}", tempDirectory);
                }
            }
        }
    }


    /**
     * Tải file từ Cloudinary.
     *
     * Các biện pháp bảo vệ:
     * - Chỉ chấp nhận HTTPS.
     * - Chỉ chấp nhận host res.cloudinary.com.
     * - Không cho phép redirect.
     * - Connect timeout: 10 giây.
     * - Read timeout: 30 giây.
     * - Giới hạn kích thước file: 20 MB.
     * - Kiểm tra Content-Length và kích thước thực tế.
     */
    private byte[] downloadFromCloudinary(String fileUrl) {

        HttpURLConnection connection = null;

        try {

            URI uri = URI.create(fileUrl);

            // Kiểm tra URL an toàn
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"res.cloudinary.com".equalsIgnoreCase(uri.getHost())
                    || uri.getUserInfo() != null) {

                throw new IllegalArgumentException(
                        "URL tài liệu không hợp lệ hoặc không thuộc Cloudinary"
                );
            }

            URL url = uri.toURL();

            connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");

            connection.setConnectTimeout(10000);

            connection.setReadTimeout(30000);

            connection.setInstanceFollowRedirects(false);

            int statusCode = connection.getResponseCode();

            if (statusCode != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException(
                        "Không thể tải tài liệu từ Cloudinary. HTTP: "
                                + statusCode
                );
            }

            // Kiểm tra kích thước từ header
            int contentLength = connection.getContentLength();

            if (contentLength > MAX_FILE_SIZE) {
                throw new IllegalArgumentException(
                        "Tài liệu vượt quá giới hạn 20 MB"
                );
            }

            try (
                    InputStream input = connection.getInputStream();

                    ByteArrayOutputStream output =
                            new ByteArrayOutputStream()
            ) {

                byte[] buffer = new byte[8192];

                int bytesRead;

                int totalBytes = 0;

                // Kiểm tra kích thước thực tế khi tải
                while ((bytesRead = input.read(buffer)) != -1) {

                    totalBytes += bytesRead;

                    if (totalBytes > MAX_FILE_SIZE) {
                        throw new IllegalArgumentException(
                                "Tài liệu vượt quá giới hạn 20 MB"
                        );
                    }

                    output.write(buffer, 0, bytesRead);
                }

                if (totalBytes == 0) {
                    throw new IllegalStateException(
                            "File tải về không có dữ liệu"
                    );
                }

                log.info(
                        "Downloaded file from Cloudinary. Size: {} bytes",
                        totalBytes
                );

                return output.toByteArray();
            }

        } catch (IOException e) {

            log.error("CLOUDINARY DOWNLOAD ERROR", e);

            throw new IllegalStateException(
                    "Lỗi khi tải tài liệu từ Cloudinary",
                    e
            );

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
