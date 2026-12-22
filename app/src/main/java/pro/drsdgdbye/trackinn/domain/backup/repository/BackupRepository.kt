package pro.drsdgdbye.trackinn.domain.backup.repository

interface BackupRepository {
    suspend fun exportProductsToJson(): String
    suspend fun exportToJson(): String
    suspend fun importFromJson(json: String): Result<Unit>
    suspend fun importProductsFromJson(json: String): Result<Int>
}
