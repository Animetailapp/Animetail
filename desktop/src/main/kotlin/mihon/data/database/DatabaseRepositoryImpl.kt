package mihon.data.database

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mihon.domain.database.repository.DatabaseRepository

class DatabaseRepositoryImpl(
    @Suppress("UNUSED_PARAMETER") private val sqlDelight: AndroidSqlDelightStore,
) : DatabaseRepository {
    constructor(database: DesktopDatabase) : this(database.sqlDelight)

    private val _isMigrating = MutableStateFlow(false)
    override val isMigrating: StateFlow<Boolean> = _isMigrating.asStateFlow()

    override suspend fun awaitOpen() {
        // AndroidSqlDelightStore opens and migrates databases synchronously during init.
    }
}
