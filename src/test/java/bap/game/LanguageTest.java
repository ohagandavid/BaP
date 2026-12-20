package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LanguageTest {
    @Test
    void theSignUpOffersFourLanguagesBasicJavaPythonAndLisp() {
        assertEquals(List.of("BASIC", "Java", "Python", "Lisp"), Language.offered().stream().map(Language::label).toList());
    }

    @Test
    void eachLanguagePrintsInItsOwnWay() {
        assertEquals("PRINT \"Hi there\"", Language.BASIC.printExample());
        assertEquals("System.out.println(\"Hi there\");", Language.JAVA.printExample());
        assertEquals("print(\"Hi there\")", Language.PYTHON.printExample());
        assertEquals("(princ \"Hi there\")", Language.LISP.printExample());
    }

    @Test
    void theExamplesNeverGiveAwayTheTasksWords() {
        for (Language l : Language.values()) {
            assertTrue(!l.printExample().contains("Hello"), l + " gives the answer away");
            assertTrue(l.printHow().startsWith("In " + l.label()), l + " explains another language");
        }
    }

    @Test
    void aFormsValueNamesALanguage() {
        assertEquals(Language.LISP, Language.of("LISP"));
        assertThrows(IllegalArgumentException.class, () -> Language.of("COBOL"));
        assertThrows(IllegalArgumentException.class, () -> Language.of(null));
    }
}
