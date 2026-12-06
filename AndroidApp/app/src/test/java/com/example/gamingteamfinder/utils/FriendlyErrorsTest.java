package com.example.gamingteamfinder.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FriendlyErrorsTest {

    @Test
    public void connectionProblemsAskToCheckTheInternet() {
        assertEquals(FriendlyErrors.NO_CONNECTION, FriendlyErrors.reasonForCode("UNAVAILABLE"));
        assertEquals(FriendlyErrors.NO_CONNECTION, FriendlyErrors.reasonForCode("DEADLINE_EXCEEDED"));
    }

    @Test
    public void permissionAndMissingDocuments() {
        assertEquals(FriendlyErrors.NO_PERMISSION, FriendlyErrors.reasonForCode("PERMISSION_DENIED"));
        assertEquals(FriendlyErrors.NO_PERMISSION, FriendlyErrors.reasonForCode("UNAUTHENTICATED"));
        assertEquals(FriendlyErrors.GONE, FriendlyErrors.reasonForCode("NOT_FOUND"));
    }

    @Test
    public void anythingElseAsksToTryAgain() {
        assertEquals(FriendlyErrors.TRY_AGAIN, FriendlyErrors.reasonForCode("INTERNAL"));
        assertEquals(FriendlyErrors.TRY_AGAIN, FriendlyErrors.reasonForCode(null));
        assertEquals(FriendlyErrors.TRY_AGAIN, FriendlyErrors.reason(new RuntimeException("raw")));
        assertEquals(FriendlyErrors.TRY_AGAIN, FriendlyErrors.reason(null));
    }

    @Test
    public void ownPlainMessagesAreKept() {
        assertEquals("The owner cannot leave. Delete the team instead.",
                FriendlyErrors.reason(new IllegalStateException("The owner cannot leave. Delete the team instead.")));
        assertEquals("This player is not in the team.",
                FriendlyErrors.reason(new IllegalStateException("This player is not in the team")));
    }

    @Test
    public void messageStartsWithWhatFailed() {
        assertEquals("Couldn't leave the team. " + FriendlyErrors.TRY_AGAIN,
                FriendlyErrors.message("Couldn't leave the team.", new RuntimeException()));
    }
}
