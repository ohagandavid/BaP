package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class LanguageTest {
    @Test
    void theSignUpOffersFourLanguagesBasicJavaPythonAndLisp() {
        assertEquals(List.of("BASIC", "Java", "Python", "Lisp"), Language.offered().stream().map(Language::label).toList());
    }

    @Test
    void aFormsValueNamesALanguage() {
        assertEquals(Language.LISP, Language.of("LISP"));
        assertThrows(IllegalArgumentException.class, () -> Language.of("COBOL"));
        assertThrows(IllegalArgumentException.class, () -> Language.of(null));
    }
}
