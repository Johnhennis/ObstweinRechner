package app.johnhennis.obstweinrechner.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class ShoppingListRepository(private val firestore: FirebaseFirestore) {

    private val collection = firestore.collection("shoppingStatus")

    val allStatus: Flow<Map<String, ShoppingListStatus>> = collection.observeSnapshots { snapshot ->
        snapshot?.documents?.associate { doc ->
            doc.id to (doc.toObject(ShoppingListStatus::class.java) ?: ShoppingListStatus())
        } ?: emptyMap()
    }

    suspend fun setStatus(itemId: String, status: ShoppingListStatus) {
        collection.document(itemId).set(status).await()
    }
}
