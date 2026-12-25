package nomi.android.traffic

import android.app.Notification
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import nomi.android.traffic.eventfirst.EventFirstEngine
import nomi.android.traffic.api.briefing.StartBriefingShadow
import nomi.android.traffic.api.briefing.StartBriefingShadowDebug
import nomi.android.traffic.api.bustransfer.BusTransferDebug
import nomi.android.traffic.api.bustransfer.BusTransferShadow
import nomi.android.traffic.api.transfer.TransferShadow
import nomi.android.traffic.api.transfer.TransferShadowDebug
import nomi.android.traffic.api.eta.EtaShadow
import nomi.android.traffic.api.fastcar.FastCarDebug
import nomi.android.traffic.api.nexttrain.NextTrainDebug
import nomi.android.traffic.api.bangmyeon.NaverDirectionConfirmShadow
import nomi.android.traffic.api.fastcar.FastCarShadow
import nomi.android.traffic.api.google.GoogleFeed
import nomi.android.traffic.api.naverecho.NaverAlightEchoShadow
import nomi.android.traffic.api.google.read.GoogleStepReader
import nomi.android.traffic.setupnudge.SetupNudgeShadow
import nomi.traffic.MapAppNotifyAccess
import nomi.android.traffic.api.nextbus.NextBusNoInfoDebug
import nomi.android.traffic.api.nextbus.NextBusNoInfoShadow
import nomi.android.traffic.observe.TransitObservation
import nomi.android.traffic.observe.TransitObservationDebug
import nomi.android.traffic.observe.TransitReading
import nomi.android.traffic.scope.CurrentGuidanceScope
import nomi.android.traffic.scope.CurrentGuidanceScopeDebug
import nomi.android.traffic.speech.SpeechLedger
import nomi.android.traffic.track.VehicleTracking
import nomi.android.traffic.track.VehicleTrackingDebug
import nomi.product.nav.NavigationEventType

/**
 * Reads Naver Map transit notifications and hands [NavigationEvent]s to speech.
 * Walk notifications are not watched. Does not click notifications or drive NavigationSession.
 */
class NaverNavigationNotificationListenerService : NotificationListenerService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onListenerConnected() {
        Log.i(NaverMapNotification.TAG, "listener connected")
        NaverRideObservationLog.attach(filesDir)
        GoogleRideObservationLog.attach(filesDir)
        try { GoogleFeed.attach(filesDir) } catch (_: Throwable) {}
        EventFirstEngine.attach(filesDir)
        NavigationEventVoice.prepare(this)
        CurrentGuidanceScopeDebug.emit("feed_attached notification")
        TransitObservationDebug.emit("feed_attached notification")
        VehicleTrackingDebug.emit("feed_attached notification")
        StartBriefingShadowDebug.emit("feed_attached notification")
        TransferShadowDebug.attach(filesDir)
        TransferShadowDebug.emit("feed_attached notification")
        NextBusNoInfoDebug.attach(filesDir)
        NextBusNoInfoDebug.emit("feed_attached notification")
        FastCarDebug.attach(filesDir)
        FastCarDebug.emit("feed_attached notification")
        NextTrainDebug.attach(filesDir)
        NextTrainDebug.emit("feed_attached notification")
        BusTransferDebug.attach(filesDir)
        BusTransferDebug.emit("feed_attached notification")
        NaverAlightEchoShadow.attach(filesDir)
        NaverTripStartDebug.attach(filesDir)
        activeNotifications.orEmpty().forEach { onNotificationPosted(it) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            noteMapNotifySeen(sbn.packageName)
        } catch (_: Throwable) {
        }
        if (sbn.packageName == GoogleMapsTransit.PACKAGE) {
            recordGoogleNotification(sbn)
            try {
                if (sbn.isOngoing) {
                    if (GoogleGuidanceRemoved.onPosted()) {
                        Log.i(GoogleMapsTransit.TAG, "[GOOGLE_TRIP] guidance card re-posted, guidance continues")
                    }
                    val extras = sbn.notification.extras
                    GoogleFeed.onPosted(
                        extraText(extras, Notification.EXTRA_TITLE),
                        extraText(extras, Notification.EXTRA_TEXT),
                        extraText(extras, Notification.EXTRA_SUB_TEXT),
                    )
                }
            } catch (_: Throwable) {
            }
            try {
                if (sbn.isOngoing && isGoogleGuidance(sbn)) SetupNudgeShadow.onGoogleGuidance(this)
            } catch (_: Throwable) {
            }
            return
        }
        if (sbn.packageName != NaverMapNotification.PACKAGE) return
        NavigationEventVoice.tickStartBrief()
        val channel = sbn.notification.channelId
        if (!NaverMapNotification.isWatchedChannel(channel)) return
        val postedTitle = extraText(sbn.notification.extras, Notification.EXTRA_TITLE)
        if (NaverGuidanceRemoved.onPosted(channel, postedTitle)) {
            NaverTripStartDebug.note("card_reposted_keep title=[${postedTitle.orEmpty().take(40)}]")
            Log.i(NaverMapNotification.TAG, "[NAVER_TRIP] guidance card re-posted, guidance continues")
        }
        try {
            SetupNudgeShadow.onNaverGuidance(this)
        } catch (_: Throwable) {
        }
        try {
            val extras = sbn.notification.extras
            NaverDirectionConfirmShadow.onNotification(
                listOfNotNull(
                    postedTitle,
                    extraText(extras, Notification.EXTRA_TEXT),
                    extraText(extras, Notification.EXTRA_BIG_TEXT),
                ),
            )
        } catch (_: Throwable) {
        }
        if (channel == NaverMapNotification.CHANNEL_WALK) {
            recordRideObservation(sbn, channel)
            noteNearBoard(sbn)
            return
        }
        logPosted(sbn, channel)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == GoogleMapsTransit.PACKAGE) {
            try {
                GoogleRideObservationLog.recordNotificationRemoved(
                    System.currentTimeMillis(),
                    sbn.id,
                    sbn.notification.channelId,
                )
            } catch (_: Throwable) {
            }
            try {
                if (sbn.isOngoing) {
                    // Do not end on the remove itself: Google rebuilds the card.
                    // Field 2026-11-01 ride reset then spoke again in 4 ms.
                    GoogleGuidanceRemoved.hold(System.currentTimeMillis()) {
                        GoogleFeed.onEnded()
                        Log.i(GoogleMapsTransit.TAG, "[GOOGLE_TRIP] guidance card removed, guidance ended")
                    }
                    mainHandler.postDelayed(
                        { GoogleGuidanceRemoved.expire(System.currentTimeMillis()) },
                        GoogleGuidanceRemoved.REPOST_GRACE_MS + 100L,
                    )
                }
            } catch (_: Throwable) {
            }
            return
        }
        if (sbn.packageName != NaverMapNotification.PACKAGE) return
        val channel = sbn.notification.channelId
        if (!NaverMapNotification.isWatchedChannel(channel)) return
        Log.i(
            NaverMapNotification.TAG,
            "[NAVER_REMOVED] id=${sbn.id} channel=$channel",
        )
        NaverRideObservationLog.recordNotificationRemoved(
            ts = System.currentTimeMillis(),
            pkg = sbn.packageName,
            interactive = getSystemService(PowerManager::class.java)?.isInteractive != false,
            id = sbn.id,
            channel = channel,
        )
        RouteCardAccess.naverIntake(this).onNotificationRemoved(sbn.id)
        val title = sbn.notification.extras
            ?.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()
        if (NaverGuidanceRemoved.endsGuidance(channel, title)) {
            NaverTripStartDebug.note("card_removed_hold title=[${title.orEmpty().take(40)}]")
            NaverGuidanceRemoved.hold(System.currentTimeMillis()) {
                RouteCardAccess.naverIntake(this).onGuidanceEnded()
                NaverTripStartSession.reset()
                NaverTripStartCache.clear()
                NavigationEventVoice.onNaverGuidanceEnded()
                NaverTripStartDebug.note("card_removed_end title=[${title.orEmpty().take(40)}]")
                Log.i(NaverMapNotification.TAG, "[NAVER_TRIP] guidance card removed, guidance ended title=$title")
            }
            mainHandler.postDelayed(
                { NaverGuidanceRemoved.expire(System.currentTimeMillis()) },
                NaverGuidanceRemoved.REPOST_GRACE_MS + 100L,
            )
        }
    }

    private fun logPosted(sbn: StatusBarNotification, channel: String) {
        NaverTripStartSession.confirm(System.currentTimeMillis())
        val extras = sbn.notification.extras
        val title = extraText(extras, Notification.EXTRA_TITLE)
        val text = extraText(extras, Notification.EXTRA_TEXT)
        try {
            CurrentGuidanceScope.onNotification(title, text)
        } catch (_: Throwable) {
        }
        val bigText = extraText(extras, Notification.EXTRA_BIG_TEXT)
        val nowbarPrimary = extraText(extras, NaverMapNotification.EXTRA_NOWBAR_PRIMARY)
        val chip = extraText(extras, NaverMapNotification.EXTRA_CHIP)
        val secondary = extraText(extras, NaverMapNotification.EXTRA_SECONDARY)
        val nowbarSecondary = extraText(extras, NaverMapNotification.EXTRA_NOWBAR_SECONDARY)
        val primary = extraText(extras, NaverMapNotification.EXTRA_PRIMARY)
        val chipExpandedText = chip
        var transferReading: TransitReading? = null
        try {
            val reading = TransitObservation.fromNotification(
                NaverNotificationParser.Snapshot(
                    packageName = sbn.packageName,
                    notificationId = sbn.id,
                    channel = channel,
                    title = title,
                    text = text,
                    action = nowbarPrimary,
                    chip = chip,
                    secondary = secondary,
                    nowbarSecondary = nowbarSecondary,
                    bigText = bigText,
                    timestampMillis = System.currentTimeMillis(),
                ),
            )
            transferReading = reading
            TransitObservationDebug.emit(reading)
            val nowMs = System.currentTimeMillis()
            val scope = CurrentGuidanceScope.snapshot()
            val vehicle = VehicleTracking.observe(scope, reading)
            VehicleTrackingDebug.emit(vehicle)
            EtaShadow.tick(
                vehicle,
                NavigationEventVoice.speechLedger() ?: SpeechLedger(),
                nowMs,
            )
        } catch (_: Throwable) {
        }
        try {
            TransferShadow.tick(listOfNotNull(title, text, bigText), transferReading)
        } catch (_: Throwable) {
        }
        try {
            BusTransferShadow.tick(listOfNotNull(title, text, bigText), transferReading)
        } catch (_: Throwable) {
        }
        try {
            val scope = CurrentGuidanceScope.snapshot()
            StartBriefingShadow.tick(scope, transferReading)
        } catch (_: Throwable) {
        }
        try {
            NextBusNoInfoShadow.tickCues(
                listOfNotNull(title, text, bigText),
                System.currentTimeMillis(),
            )
        } catch (_: Throwable) {
        }
        try {
            FastCarShadow.tick(title, listOfNotNull(text, bigText))
        } catch (_: Throwable) {
        }
        try {
            NaverAlightEchoShadow.tick(title, text, bigText, nowbarPrimary, nowbarSecondary)
        } catch (_: Throwable) {
        }
        NaverRideObservationLog.recordNotification(
            ts = System.currentTimeMillis(),
            pkg = sbn.packageName,
            interactive = getSystemService(PowerManager::class.java)?.isInteractive != false,
            id = sbn.id,
            channel = channel,
            title = title,
            text = text,
            bigText = bigText,
            nowbarPrimary = nowbarPrimary,
            nowbarSecondary = nowbarSecondary,
            chip = chip,
            primary = primary,
            secondary = secondary,
            progress = extraProgress(extras),
            chipExpandedText = chipExpandedText,
        )
        Log.i(
            NaverMapNotification.TAG,
            NaverMapNotification.transitLog(
                id = sbn.id,
                channel = channel,
                title = title,
                text = text,
                nowbarPrimary = nowbarPrimary,
                chip = chip,
                extrasNote = transitExtrasNote(extras, text),
            ),
        )
        Log.i(
            NaverMapNotification.TAG,
            "[NAVER_EXTRAS] id=${sbn.id} channel=$channel " +
                "contentTitle=${title.orEmpty()} android.text=${text.orEmpty()} " +
                NaverMapNotification.extrasDump(flattenExtras(extras)),
        )
        // Event-First judges the same 302 from title/text alone. It claims speech
        // only once its flag is on, and then the legacy path must stay quiet for
        // this notification — never two judges on one event.
        val eventFirstOwnsSpeech = EventFirstEngine.onTransitNotification(
            context = this,
            title = title,
            text = text,
            nowMs = System.currentTimeMillis(),
        )
        val event = NaverNotificationParser.parse(
            NaverNotificationParser.Snapshot(
                packageName = sbn.packageName,
                notificationId = sbn.id,
                channel = channel,
                title = title,
                text = text,
                action = nowbarPrimary,
                chip = chip,
                secondary = secondary,
                nowbarSecondary = nowbarSecondary,
                bigText = bigText,
                timestampMillis = System.currentTimeMillis(),
            ),
        )
        if (event != null && event.type == NavigationEventType.TRANSIT) {
            Log.i(
                NaverMapNotification.TAG,
                "[NAV_EVENT] source=${event.source} type=${event.type} " +
                    "id=${event.notificationId} " +
                    "action=${event.action} " +
                    "raw=${event.rawText}",
            )
            // Riding latch is not speech: sheet wait boards still arrive via a11y
            // while Event-First owns 302 judging, so this must always run.
            NavigationEventVoice.noteNaverBusRiding(title)
            if (eventFirstOwnsSpeech) {
                Log.i(NaverMapNotification.TAG, "[EVENT_FIRST] legacy 302 judging skipped")
            } else {
                listOf(title, text, nowbarPrimary, chip, secondary, nowbarSecondary, event.action)
                    .forEach {
                        NavigationEventVoice.noteNaverNearBoard(it)
                        NavigationEventVoice.noteNaverPrepareAlight(it)
                        NavigationEventVoice.noteNaverAlightStop(it)
                    }
                NavigationEventVoice.noteNaverBusAlight(title)
                NavigationEventVoice.noteNaverSubwayTransfer(title)
                val startHint = listOf(title, text, nowbarPrimary, chip)
                    .any { NaverTripStartParser.isStartPhrase(it) }
                if (startHint) {
                    NavigationEventVoice.armNaverTripStart()
                    NavigationEventVoice.pinNaverFromTripCache()
                    Log.i(NaverMapNotification.TAG, "[NAVER_TRIP] notification start phrase")
                }
                NaverFirstLeg.fromWalkTitle(title)?.let { leg ->
                    if (NaverTripStartSession.noteFirstLeg(leg, System.currentTimeMillis())) {
                        Log.i(NaverMapNotification.TAG, "[NAVER_TRIP] first leg ${leg.label()} from 302")
                    }
                }
                // Do not re-arm trip start on every 302 ETA update — that only belongs
                // on the first live edge / start phrase.
                NavigationEventVoice.offer(this, event)
            }
        }
        RouteCardAccess.naverIntake(this).onNotificationPosted(
            notificationId = sbn.id,
            atMillis = System.currentTimeMillis(),
            destinationBlobs = listOf(
                title,
                text,
                bigText,
                nowbarPrimary,
                event?.action,
                event?.rawText,
            ),
        )
    }

    private fun flattenExtras(extras: Bundle): List<Pair<String, String>> {
        val keys = extras.keySet().orEmpty().sorted()
        return keys.mapNotNull { key ->
            val rendered = renderExtra(extras, key) ?: return@mapNotNull null
            key to rendered
        }
    }

    private fun renderExtra(extras: Bundle, key: String): String? {
        val value = extras.get(key) ?: return "null"
        return when (value) {
            is CharSequence -> value.toString()
            is Number, is Boolean -> value.toString()
            else -> value.javaClass.simpleName
        }
    }

    private fun transitExtrasNote(extras: Bundle, text: String?): String {
        val secondary = extraText(extras, NaverMapNotification.EXTRA_SECONDARY)
        val nowbarSecondary = extraText(extras, NaverMapNotification.EXTRA_NOWBAR_SECONDARY)
        val primary = extraText(extras, NaverMapNotification.EXTRA_PRIMARY)
        val bus = text ?: secondary ?: nowbarSecondary
        return "busArrival=${bus.orEmpty()} primary=${primary.orEmpty()} " +
            "secondary=${secondary.orEmpty()} nowbarSecondary=${nowbarSecondary.orEmpty()}"
    }

    private fun recordGoogleNotification(sbn: StatusBarNotification) {
        try {
            val extras = sbn.notification.extras
            val fields = LinkedHashMap<String, String?>()
            for (key in extras.keySet()) {
                val value = extras.get(key)
                if (value is CharSequence) fields[key] = value.toString()
            }
            GoogleRideObservationLog.recordNotification(
                System.currentTimeMillis(),
                sbn.id,
                sbn.notification.channelId,
                fields,
            )
        } catch (_: Throwable) {
        }
    }

    /** A notification from the map app arrived: its notification switch is on. */
    private fun noteMapNotifySeen(pkg: String) {
        if (pkg != MapAppNotifyAccess.GOOGLE_MAPS && pkg != MapAppNotifyAccess.NAVER_MAP) return
        if (MapAppNotifyAccess.isConfirmed(this, pkg)) return
        MapAppNotifyAccess.markConfirmed(this, pkg)
    }

    private fun isGoogleGuidance(sbn: StatusBarNotification): Boolean {
        val extras = sbn.notification.extras
        return GoogleStepReader.read(
            extraText(extras, Notification.EXTRA_TITLE),
            extraText(extras, Notification.EXTRA_TEXT),
            extraText(extras, Notification.EXTRA_SUB_TEXT),
        ) != null
    }

    private fun extraText(extras: Bundle, key: String): String? {
        val value = extras.getCharSequence(key) ?: extras.getString(key) ?: return null
        val text = value.toString()
        return text.ifBlank { null }
    }

    private fun recordRideObservation(sbn: StatusBarNotification, channel: String) {
        val extras = sbn.notification.extras
        val chip = extraText(extras, NaverMapNotification.EXTRA_CHIP)
        NaverRideObservationLog.recordNotification(
            ts = System.currentTimeMillis(),
            pkg = sbn.packageName,
            interactive = getSystemService(PowerManager::class.java)?.isInteractive != false,
            id = sbn.id,
            channel = channel,
            title = extraText(extras, Notification.EXTRA_TITLE),
            text = extraText(extras, Notification.EXTRA_TEXT),
            bigText = extraText(extras, Notification.EXTRA_BIG_TEXT),
            nowbarPrimary = extraText(extras, NaverMapNotification.EXTRA_NOWBAR_PRIMARY),
            nowbarSecondary = extraText(extras, NaverMapNotification.EXTRA_NOWBAR_SECONDARY),
            chip = chip,
            primary = extraText(extras, NaverMapNotification.EXTRA_PRIMARY),
            secondary = extraText(extras, NaverMapNotification.EXTRA_SECONDARY),
            progress = extraProgress(extras),
            chipExpandedText = chip,
        )
    }

    private fun extraProgress(extras: Bundle): Int? {
        if (extras.containsKey("android.ongoingActivityNoti.progress")) {
            return extras.getInt("android.ongoingActivityNoti.progress")
        }
        if (!extras.containsKey(Notification.EXTRA_PROGRESS)) return null
        return extras.getInt(Notification.EXTRA_PROGRESS)
    }

    private fun noteNearBoard(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        listOf(
            extraText(extras, Notification.EXTRA_TITLE),
            extraText(extras, Notification.EXTRA_TEXT),
            extraText(extras, Notification.EXTRA_BIG_TEXT),
            extraText(extras, NaverMapNotification.EXTRA_NOWBAR_PRIMARY),
            extraText(extras, NaverMapNotification.EXTRA_CHIP),
            extraText(extras, NaverMapNotification.EXTRA_PRIMARY),
            extraText(extras, NaverMapNotification.EXTRA_SECONDARY),
            extraText(extras, NaverMapNotification.EXTRA_NOWBAR_SECONDARY),
        ).forEach {
            NavigationEventVoice.noteNaverNearBoard(it)
            NavigationEventVoice.noteNaverPrepareAlight(it)
        }
    }
}
