package com.example.gamingteamfinder.settings;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EmailMaskTest {

    @Test
    public void keepsFirstThreeLettersAndDomain() {
        assertEquals("kie•••@gmail.com", EmailMask.mask("kienpham@gmail.com"));
    }

    @Test
    public void shortNamesStillHideSomething() {
        assertEquals("a•••@x.com", EmailMask.mask("ab@x.com"));
        assertEquals("a•••@x.com", EmailMask.mask("a@x.com"));
    }

    @Test
    public void emptyOrOddValues() {
        assertEquals("", EmailMask.mask(null));
        assertEquals("", EmailMask.mask("  "));
        assertEquals("no-at-sign", EmailMask.mask("no-at-sign"));
    }
}
