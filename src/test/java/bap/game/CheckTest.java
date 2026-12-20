package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CheckTest {
    @Test
    void exactlyHelloWorldFinishesTheFirstTask() {
        assertEquals(Check.DONE, Check.firstTask("Hello, world!\n"));
        assertEquals(Check.DONE, Check.firstTask("\n  Hello, world!  \n\n"));
    }

    @Test
    void theSameLettersWithADifferentCommaCapitalOrSpaceAreClose() {
        assertEquals(Check.CLOSE, Check.firstTask("Hello world"));
        assertEquals(Check.CLOSE, Check.firstTask("hello, world"));
        assertEquals(Check.CLOSE, Check.firstTask("HELLO,WORLD!!"));
    }

    @Test
    void anythingElseIsNotYet() {
        assertEquals(Check.NOT_YET, Check.firstTask("Hi"));
        assertEquals(Check.NOT_YET, Check.firstTask(""));
        assertEquals(Check.NOT_YET, Check.firstTask("Hello, world!\nHello, world!"));
    }
}
