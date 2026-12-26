package nvt.vn.student_web_core.service.ai;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AITextExtractionServiceTest {
 AITextExtractionService service=new AITextExtractionService();
 @Test void rejectsBlankUrl(){assertThrows(IllegalArgumentException.class,()->service.extractText(" ","PDF"));}
 @Test void rejectsBlankType(){assertThrows(IllegalArgumentException.class,()->service.extractText("https://res.cloudinary.com/demo/a.pdf"," "));}
 @Test void rejectsUnsupportedType(){assertThrows(IllegalArgumentException.class,()->service.extractText("https://res.cloudinary.com/demo/a.exe","EXE"));}
 @Test void rejectsForeignHost(){assertThrows(IllegalArgumentException.class,()->service.extractText("https://example.com/a.pdf","PDF"));}
}
