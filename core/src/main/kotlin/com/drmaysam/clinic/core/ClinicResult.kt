package com.drmaysam.clinic.core

sealed class ClinicException(
    val code: String,
    override val message: String,
    val arabicMessage: String,
    cause: Throwable? = null
) : RuntimeException(message, cause) {
    class ValidationError(message: String, arabicMessage: String) :
        ClinicException("VALIDATION_ERROR", message, arabicMessage)

    class ConflictError(message: String, arabicMessage: String) :
        ClinicException("CONFLICT_ERROR", message, arabicMessage)

    class UnauthorizedError(message: String, arabicMessage: String) :
        ClinicException("UNAUTHORIZED", message, arabicMessage)

    class NotFoundError(message: String, arabicMessage: String) :
        ClinicException("NOT_FOUND", message, arabicMessage)

    class DatabaseError(message: String, arabicMessage: String, cause: Throwable? = null) :
        ClinicException("DATABASE_ERROR", message, arabicMessage, cause)

    class SecurityError(message: String, arabicMessage: String, cause: Throwable? = null) :
        ClinicException("SECURITY_ERROR", message, arabicMessage, cause)

    class BackupError(message: String, arabicMessage: String, cause: Throwable? = null) :
        ClinicException("BACKUP_ERROR", message, arabicMessage, cause)

    class ExportError(message: String, arabicMessage: String, cause: Throwable? = null) :
        ClinicException("EXPORT_ERROR", message, arabicMessage, cause)

    class PrintError(message: String, arabicMessage: String, cause: Throwable? = null) :
        ClinicException("PRINT_ERROR", message, arabicMessage, cause)
}

sealed interface ClinicResult<out T> {
    data class Success<T>(val data: T) : ClinicResult<T>
    data class Failure(val error: ClinicException) : ClinicResult<Nothing>
}

inline fun <T> runClinicCatching(
    fallbackArabic: String = "حدث خطأ غير متوقع أثناء تنفيذ العملية",
    block: () -> T
): ClinicResult<T> {
    return try {
        ClinicResult.Success(block())
    } catch (e: ClinicException) {
        ClinicResult.Failure(e)
    } catch (e: Throwable) {
        ClinicResult.Failure(
            ClinicException.DatabaseError(
                message = e.message ?: "Unexpected error",
                arabicMessage = "$fallbackArabic: ${e.message ?: ""}",
                cause = e
            )
        )
    }
}
