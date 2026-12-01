package com.hasifofficial.hidayah.core.prayer

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Implemented by the Application, for [PrayerRefreshJob]. */
interface PrayerRefreshing {
    suspend fun refreshPrayerTimes()
}

/**
 * Keeps the timetable, and so the azan notifications and widget, going while the app isn't
 * opened: a timetable only covers a few weeks.
 */
class PrayerRefreshJob : JobService() {
    private val scope: CoroutineScope = MainScope()
    private var job: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as? PrayerRefreshing ?: return false
        job = scope.launch {
            try {
                app.refreshPrayerTimes()
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        job?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Negative, out of the range WorkManager (which Glance brings in) gives its own jobs. */
        private const val JOB_ID = -4201
        private const val PERIOD_MILLIS = 12 * 60 * 60 * 1000L

        /** Runs the job twice a day while [enabled]. */
        fun sync(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val isPending = scheduler.getPendingJob(JOB_ID) != null
            if (!enabled) {
                if (isPending) scheduler.cancel(JOB_ID)
                return
            }
            // Scheduling it again would restart its period.
            if (isPending) return
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, PrayerRefreshJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(PERIOD_MILLIS)
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
