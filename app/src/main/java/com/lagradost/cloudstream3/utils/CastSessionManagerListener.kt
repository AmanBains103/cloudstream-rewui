package com.lagradost.cloudstream3.utils

import android.util.Log
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener

class CastSessionManagerListener : SessionManagerListener<CastSession> {
    private val TAG = "CastSessionManager"

    override fun onSessionStarting(session: CastSession) {
        Log.d(TAG, "onSessionStarting: $session")
    }

    override fun onSessionStarted(session: CastSession, sessionId: String) {
        Log.d(TAG, "onSessionStarted: $session, sessionId: $sessionId")
        // TODO: Update ViewModel or global state about casting status
    }

    override fun onSessionStartFailed(session: CastSession, error: Int) {
        Log.e(TAG, "onSessionStartFailed: $session, error: $error")
        // TODO: Update ViewModel or global state
    }

    override fun onSessionSuspended(session: CastSession, reason: Int) {
        Log.d(TAG, "onSessionSuspended: $session, reason: $reason")
        // TODO: Update ViewModel or global state
    }

    override fun onSessionResuming(session: CastSession, sessionId: String) {
        Log.d(TAG, "onSessionResuming: $session, sessionId: $sessionId")
    }

    override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
        Log.d(TAG, "onSessionResumed: $session, wasSuspended: $wasSuspended")
        // TODO: Update ViewModel or global state
    }

    override fun onSessionResumeFailed(session: CastSession, error: Int) {
        Log.e(TAG, "onSessionResumeFailed: $session, error: $error")
        // TODO: Update ViewModel or global state
    }

    override fun onSessionEnding(session: CastSession) {
        Log.d(TAG, "onSessionEnding: $session")
    }

    override fun onSessionEnded(session: CastSession, error: Int) {
        Log.d(TAG, "onSessionEnded: $session, error: $error")
        // TODO: Update ViewModel or global state
    }
}
