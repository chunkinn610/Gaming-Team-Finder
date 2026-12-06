package com.example.gamingteamfinder.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AccountFormRulesTest {

    @Test
    public void passwordChange_validInput_passes() {
        assertNull(AccountFormRules.checkPasswordChange("oldpass", "newpass1", "newpass1"));
    }

    @Test
    public void passwordChange_needsCurrentPassword() {
        assertEquals(AccountFormRules.NEED_CURRENT_PASSWORD,
                AccountFormRules.checkPasswordChange("  ", "newpass1", "newpass1"));
        assertEquals(AccountFormRules.NEED_CURRENT_PASSWORD,
                AccountFormRules.checkPasswordChange(null, "newpass1", "newpass1"));
    }

    @Test
    public void passwordChange_checksLength() {
        assertEquals(AccountFormRules.NEW_PASSWORD_LENGTH,
                AccountFormRules.checkPasswordChange("oldpass", "12345", "12345"));
        String tooLong = new String(new char[129]).replace('\0', 'a');
        assertEquals(AccountFormRules.NEW_PASSWORD_LENGTH,
                AccountFormRules.checkPasswordChange("oldpass", tooLong, tooLong));
        assertEquals(AccountFormRules.NEW_PASSWORD_LENGTH,
                AccountFormRules.checkPasswordChange("oldpass", null, null));
        assertNull(AccountFormRules.checkPasswordChange("oldpass", "123456", "123456"));
    }

    @Test
    public void passwordChange_confirmMustMatch() {
        assertEquals(AccountFormRules.PASSWORDS_DO_NOT_MATCH,
                AccountFormRules.checkPasswordChange("oldpass", "newpass1", "newpass2"));
    }

    @Test
    public void passwordChange_mustDifferFromCurrent() {
        assertEquals(AccountFormRules.SAME_AS_CURRENT_PASSWORD,
                AccountFormRules.checkPasswordChange("samepass", "samepass", "samepass"));
    }

    @Test
    public void emailChange_validInput_passes() {
        assertNull(AccountFormRules.checkEmailChange("old@mail.com", " new@mail.com ", "pw"));
        assertNull(AccountFormRules.checkEmailChange(null, "new@mail.com", "pw"));
    }

    @Test
    public void emailChange_rejectsBadEmail() {
        assertEquals(AccountFormRules.INVALID_EMAIL,
                AccountFormRules.checkEmailChange("old@mail.com", "new@mail", "pw"));
        assertEquals(AccountFormRules.INVALID_EMAIL,
                AccountFormRules.checkEmailChange("old@mail.com", "", "pw"));
        assertEquals(AccountFormRules.INVALID_EMAIL,
                AccountFormRules.checkEmailChange("old@mail.com", null, "pw"));
    }

    @Test
    public void emailChange_rejectsSameEmailIgnoringCase() {
        assertEquals(AccountFormRules.SAME_AS_CURRENT_EMAIL,
                AccountFormRules.checkEmailChange("Old@Mail.com", "old@mail.com", "pw"));
    }

    @Test
    public void emailChange_needsPassword() {
        assertEquals(AccountFormRules.NEED_CURRENT_PASSWORD,
                AccountFormRules.checkEmailChange("old@mail.com", "new@mail.com", " "));
    }

    @Test
    public void fieldOf_mapsEachErrorToItsBox() {
        assertEquals(AccountFormRules.Field.CURRENT_PASSWORD,
                AccountFormRules.fieldOf(AccountFormRules.NEED_CURRENT_PASSWORD));
        assertEquals(AccountFormRules.Field.NEW_PASSWORD,
                AccountFormRules.fieldOf(AccountFormRules.NEW_PASSWORD_LENGTH));
        assertEquals(AccountFormRules.Field.NEW_PASSWORD,
                AccountFormRules.fieldOf(AccountFormRules.SAME_AS_CURRENT_PASSWORD));
        assertEquals(AccountFormRules.Field.CONFIRM_PASSWORD,
                AccountFormRules.fieldOf(AccountFormRules.PASSWORDS_DO_NOT_MATCH));
        assertEquals(AccountFormRules.Field.NEW_EMAIL,
                AccountFormRules.fieldOf(AccountFormRules.INVALID_EMAIL));
        assertEquals(AccountFormRules.Field.NEW_EMAIL,
                AccountFormRules.fieldOf(AccountFormRules.SAME_AS_CURRENT_EMAIL));
        assertNull(AccountFormRules.fieldOf("Something else"));
        assertNull(AccountFormRules.fieldOf(null));
    }
}
