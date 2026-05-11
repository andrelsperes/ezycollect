package com.andre.ezycollect.common.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LuhnCheckValidatorTest {
    private final LuhnCheckValidator v = new LuhnCheckValidator();

    @Test void nullPasses()        { assertTrue(v.isValid(null, null)); }
    @Test void blankPasses()       { assertTrue(v.isValid("",   null)); }
    @Test void validVisa()         { assertTrue(v.isValid("4111111111111111", null)); }
    @Test void validAmex()         { assertTrue(v.isValid("378282246310005",  null)); }
    @Test void invalidChecksum()   { assertFalse(v.isValid("4111111111111112", null)); }
    @Test void nonDigitFails()     { assertFalse(v.isValid("4111-1111-1111-1111", null)); }
    @Test void allZerosFails()     { assertFalse(v.isValid("0000000000000000", null)); }
}
