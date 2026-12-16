package com.chillbroz.huskychat;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ChatTextTest {
    @Test public void badgeUsesWordsOrFirstTwoLetters() {
        assertEquals("RK", ChatText.initials("Rahul Kumar"));
        assertEquals("RA", ChatText.initials("rahul"));
        assertEquals("李雷", ChatText.initials("李 雷"));
        assertEquals("AB", ChatText.initials("alpha_beta"));
        assertEquals("?", ChatText.initials("🐺"));
    }
}
