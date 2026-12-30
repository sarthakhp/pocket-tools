package com.sarthakhp.pockettools.videoshrink.run

import android.content.Context
import com.sarthakhp.pockettools.core.AppLog
import com.sarthakhp.pockettools.videoshrink.data.JobStore
import com.sarthakhp.pockettools.videoshrink.data.Media3Encoder
import com.sarthakhp.pockettools.videoshrink.data.MediaLibrary
import com.sarthakhp.pockettools.videoshrink.data.Observer
import com.sarthakhp.pockettools.videoshrink.data.Placer
import com.sarthakhp.pockettools.videoshrink.data.Settings
import com.sarthakhp.pockettools.videoshrink.data.ShareResolver

/** Everything the tool needs, built once per process. */
class Graph private constructor(context: Context) {
    val log = AppLog(context)
    private val notices = Notices(context)
    val library = MediaLibrary(context)
    val store = JobStore()
    val settings = Settings(context)
    val repository = Repository(store, log)
    val encoder = Media3Encoder(context)
    val engine = Engine(context, repository, store, encoder, log)
    val reconciler = Reconciler(repository, Observer(library, store), Placer(context, store), library, log) { job ->
        notices.tell(
            DONE_ID,
            "Replaced. Now check the backup",
            "Keep the trash until ${job.source.name} shows Backed up in Google Photos.",
        )
    }
    val shares = ShareResolver(context, library)

    companion object {
        @Volatile
        private var instance: Graph? = null

        fun of(context: Context): Graph = instance ?: synchronized(this) {
            instance ?: Graph(context.applicationContext).also {
                it.repository.reload()
                instance = it
            }
        }
    }
}
