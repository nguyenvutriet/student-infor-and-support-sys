package nvt.vn.student_web_core.service.ai;
import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AICloudinaryServiceTest {
 AICloudinaryService service=new AICloudinaryService(mock(Cloudinary.class));
 @Test void rejectsNullFile(){assertThrows(IllegalArgumentException.class,()->service.validate(null));}
 @Test void rejectsEmptyFile(){MultipartFile f=mock(MultipartFile.class);when(f.isEmpty()).thenReturn(true);assertThrows(IllegalArgumentException.class,()->service.validate(f));}
 @Test void rejectsUnsupportedExtension(){MultipartFile f=mock(MultipartFile.class);when(f.isEmpty()).thenReturn(false);when(f.getSize()).thenReturn(10L);when(f.getOriginalFilename()).thenReturn("payload.exe");assertThrows(IllegalArgumentException.class,()->service.validate(f));}
 @Test void rejectsMissingFilename(){MultipartFile f=mock(MultipartFile.class);when(f.isEmpty()).thenReturn(false);when(f.getSize()).thenReturn(10L);when(f.getOriginalFilename()).thenReturn(" ");assertThrows(IllegalArgumentException.class,()->service.validate(f));}
}
