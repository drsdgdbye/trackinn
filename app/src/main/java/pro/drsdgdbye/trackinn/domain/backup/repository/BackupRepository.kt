package pro.drsdgdbye.trackinn.domain.backup.repository

data class CatalogImport(val added: Int, val rejected: Int, val warnings: Int)

interface BackupRepository {
    suspend fun exportProductsToJson(): String
    suspend fun exportToJson(): String
    suspend fun importFromJson(json: String): Result<Unit>
    suspend fun importProductsFromJson(json: String): Result<CatalogImport>
}
