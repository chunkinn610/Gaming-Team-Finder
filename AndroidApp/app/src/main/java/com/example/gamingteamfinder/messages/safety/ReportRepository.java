package com.example.gamingteamfinder.messages.safety;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Saves player reports.
 *
 * Document: reports/{reporterUid}_{reportedUid}
 *  - reporterUid, reportedUid, reportedName, reason, details,
 *    source ("profile" or "conversation"), status ("open"), createdAt
 *
 * One report per player pair. Players cannot read other people's
 * reports; the owner reviews them in the Firebase console.
 */
public final class ReportRepository {

    public static final String COLLECTION = "reports";
    public static final int MAX_DETAILS_LENGTH = 500;

    public static final String SOURCE_PROFILE = "profile";
    public static final String SOURCE_CONVERSATION = "conversation";

    public interface SubmitCallback {
        void onSubmitted();

        void onAlreadyReported();

        void onFailure(@NonNull Exception e);
    }

    private ReportRepository() {
    }

    public static String reportId(String reporterUid, String reportedUid) {
        return reporterUid + "_" + reportedUid;
    }

    public static void submit(
            @NonNull FirebaseFirestore db,
            @NonNull String reporterUid,
            @NonNull String reportedUid,
            @Nullable String reportedName,
            @NonNull ReportReason reason,
            @Nullable String details,
            @NonNull String source,
            @NonNull SubmitCallback callback
    ) {

        if (reporterUid.equals(reportedUid)) {
            callback.onFailure(new IllegalArgumentException("You cannot report yourself."));
            return;
        }

        DocumentReference reportRef = db.collection(COLLECTION)
                .document(reportId(reporterUid, reportedUid));

        String safeDetails = details == null ? "" : details.trim();

        if (safeDetails.length() > MAX_DETAILS_LENGTH) {
            safeDetails = safeDetails.substring(0, MAX_DETAILS_LENGTH);
        }

        String finalDetails = safeDetails;

        reportRef.get()
                .addOnSuccessListener(existing -> {

                    if (existing.exists()) {
                        callback.onAlreadyReported();
                        return;
                    }

                    Map<String, Object> report = new HashMap<>();
                    report.put("reporterUid", reporterUid);
                    report.put("reportedUid", reportedUid);
                    report.put("reportedName", reportedName == null ? "Player" : reportedName);
                    report.put("reason", reason.id);
                    report.put("details", finalDetails);
                    report.put("source", source);
                    report.put("status", "open");
                    report.put("createdAt", FieldValue.serverTimestamp());

                    reportRef.set(report)
                            .addOnSuccessListener(unused -> callback.onSubmitted())
                            .addOnFailureListener(callback::onFailure);
                })
                .addOnFailureListener(callback::onFailure);
    }
}
