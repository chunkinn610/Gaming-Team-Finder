
package com.example.gamingteamfinder;

import com.example.gamingteamfinder.profile.UserProfileInitializer;
import com.example.gamingteamfinder.navigation.SystemBarInsets;
import com.example.gamingteamfinder.settings.ThemeModeStore;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;


import java.util.HashMap;
import java.util.Map;

public class GamingTeamFinderApp extends Application
        implements Application.ActivityLifecycleCallbacks {

    private int startedActivities = 0;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;


    @Override
    public void onCreate() {
        super.onCreate();

        // Light, dark or phone setting, as chosen in Settings > Display
        ThemeModeStore.applySaved(this);

        // Initialize Firebase
        FirebaseApp.initializeApp(this);

        // Initialize Firebase App Check
        AppCheckInitializer.install();

        // Firebase Authentication and Firestore
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Keep Online / Offline tracking
        registerActivityLifecycleCallbacks(this);

        // Keep screens below the status bar and above the navigation bar
        registerActivityLifecycleCallbacks(new SystemBarInsets());
    }


    // Update Online / Offline status
    private void setOnlineStatus(boolean isOnline) {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        // Only update status for verified accounts
        if (currentUser == null || !currentUser.isEmailVerified()) {
            return;
        }

        String uid = currentUser.getUid();

        Map<String, Object> updates = new HashMap<>();

        updates.put("isOnline", isOnline);
        updates.put("lastSeen", FieldValue.serverTimestamp());
        // Remove the email an older app version stored in the public profile
        updates.put("email", FieldValue.delete());

        db.collection("users")
                .document(uid)
                .update(updates);
    }

    @Override
    public void onActivityStarted(Activity activity) {

        startedActivities++;

        if (startedActivities == 1) {
            // Older accounts may still have no profile document
            UserProfileInitializer.ensureProfile(db, mAuth.getCurrentUser());
            setOnlineStatus(true);
        }
    }

    @Override
    public void onActivityStopped(Activity activity) {

        startedActivities--;

        if (startedActivities < 0) {
            startedActivities = 0;
        }

        if (startedActivities == 0) {
            setOnlineStatus(false);
        }
    }

    @Override
    public void onActivityCreated(
            Activity activity,
            Bundle savedInstanceState
    ) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(
            Activity activity,
            Bundle outState
    ) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
    }
}
