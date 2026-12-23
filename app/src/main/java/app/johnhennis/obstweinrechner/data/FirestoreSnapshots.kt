package app.johnhennis.obstweinrechner.data

import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** The listener forwards snapshots in order. Decoding runs in the flow, off the UI thread. */
internal fun <T> Query.observeSnapshots(decode: (QuerySnapshot?) -> T): Flow<T> =
    callbackFlow<QuerySnapshot?> {
        val listener = addSnapshotListener { snapshot, error ->
            trySend(if (error == null) snapshot else null)
        }
        awaitClose { listener.remove() }
    }.map(decode).flowOn(Dispatchers.Default)
