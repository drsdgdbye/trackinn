package pro.drsdgdbye.trackinn.domain.backup.usecase

import pro.drsdgdbye.trackinn.domain.backup.repository.BackupRepository

class ExportProductsUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke() = repository.exportProductsToJson()
}

class ExportBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(): String =
        repository.exportToJson()
}

class RestoreBackupUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(json: String): Result<Unit> =
        repository.importFromJson(json)
}

class ImportProductsUseCase(private val repository: BackupRepository) {
    suspend operator fun invoke(json: String): Result<Int> =
        repository.importProductsFromJson(json)
}
