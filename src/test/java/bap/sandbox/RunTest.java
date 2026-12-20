package bap.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RunTest {
    @Test
    void aRunHoldsWhatItPrintedWhatWentWrongAndHowItEnded() {
        Run run = new Run("Hi\n", "", 0);
        assertEquals("Hi\n", run.output());
        assertEquals("", run.errors());
        assertEquals(0, run.exitCode());
    }
}
