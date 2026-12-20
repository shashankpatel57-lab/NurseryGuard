# NurseryGuard 4.0
Android two-phone baby monitor. **Not a safety-certified device**; keep a responsible adult nearby and test the locked-screen alarm, audio, camera and disconnect alert each time. Do not place a phone/cable inside the crib.

Pair once via QR or local six-digit code. Use Resume Monitoring after stopping; manually Unpair on both phones to change pair. Pairing remains in app-private storage until unpair, app-data deletion or uninstall. The two phones should use the same app version. Existing debug APKs may have different signing keys and require one reinstall and re-pair.

Version 4: authenticated LAN discovery preferred; automatic fallback to the account's Supabase Realtime service over TLS with random capability-derived topics, HMAC-verified transport, and AES-GCM end-to-end SecureLink authentication/encryption of media and commands. No table writes or stored recordings. The public anon key is intended for client use; cloud availability, quotas and bandwidth are subject to hosting plan. Private TCP relay remains optional. Mobile data required for fallback. Handoff is best effort, not zero downtime; monitor connection loss alerts.

AI and acoustic thresholds share a persistent 1–5 setting with remote acknowledgement, overlapping audio inference and independent loud/noise monitoring. Alerts are retried and deduplicated for up to three minutes in memory. AI may miss or misclassify cries; higher sensitivity may produce more false alarms. Do not leave a baby unattended.

Build: JDK 17, Android SDK 35, Gradle 8.9; run gradle :app:testDebugUnitTest :app:assembleDebug. Set NG_LIVE_CLOUD=1 for optional live encrypted transport test. Actual device testing is still necessary.
