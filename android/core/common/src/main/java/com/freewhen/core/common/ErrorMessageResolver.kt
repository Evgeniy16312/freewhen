package com.freewhen.core.common

import android.content.Context
import androidx.annotation.StringRes
import com.freewhen.core.either.BaseError
import com.freewhen.core.either.ErrorCodes
import com.freewhen.core.either.MessageError
import com.freewhen.core.either.ThrowableError

/**
 * Переводит [ErrorCodes] / известные API-detail в локализованный текст.
 * Неизвестные человекочитаемые сообщения с сервера показываем как есть.
 */
class ErrorMessageResolver(
    private val context: Context,
) {
    fun resolve(error: BaseError, @StringRes fallbackRes: Int): String =
        when (error) {
            is MessageError -> resolveRaw(error.message, fallbackRes)
            is ThrowableError ->
                error.throwable.message
                    ?.takeIf { it.isNotBlank() }
                    ?.let { resolveRaw(it, fallbackRes) }
                    ?: context.getString(fallbackRes)
            else -> context.getString(fallbackRes)
        }

    fun resolveRaw(messageOrCode: String, @StringRes fallbackRes: Int): String {
        val trimmed = messageOrCode.trim()
        if (trimmed.isEmpty()) return context.getString(fallbackRes)

        CODE_TO_RES[trimmed]?.let { res ->
            return formatCode(trimmed, res)
        }
        API_DETAIL_TO_RES[trimmed]?.let { res ->
            return context.getString(res)
        }

        // Стабильный UPPER_SNAKE код без перевода — fallback.
        if (CODE_PATTERN.matches(trimmed)) {
            return context.getString(fallbackRes)
        }
        return trimmed
    }

    fun resolveCode(code: String): String =
        resolveRaw(code, R.string.error_generic)

    private fun formatCode(code: String, @StringRes res: Int): String =
        when (code) {
            ErrorCodes.PASSWORD_TOO_SHORT ->
                context.getString(res, PASSWORD_MIN)
            ErrorCodes.PASSWORD_TOO_LONG ->
                context.getString(res, PASSWORD_MAX)
            else -> context.getString(res)
        }

    private companion object {
        const val PASSWORD_MIN = 8
        const val PASSWORD_MAX = 72
        val CODE_PATTERN = Regex("^[A-Z][A-Z0-9_]*$")

        val CODE_TO_RES = mapOf(
            ErrorCodes.AUTH_REQUIRED to R.string.error_auth_required,
            ErrorCodes.NO_SESSION to R.string.error_no_session,
            ErrorCodes.GOOGLE_DATA_MISSING to R.string.error_google_data_missing,
            ErrorCodes.GOOGLE_SIGN_IN_FAILED to R.string.error_google_sign_in_failed,
            ErrorCodes.GOOGLE_CLIENT_ID_MISSING to R.string.error_google_client_id_missing,
            ErrorCodes.GOOGLE_NO_ACCOUNT to R.string.error_google_no_account,
            ErrorCodes.GOOGLE_TOKEN_PARSE to R.string.error_google_token_parse,
            ErrorCodes.GOOGLE_UNSUPPORTED_CREDENTIAL to R.string.error_google_unsupported_credential,
            ErrorCodes.GOOGLE_EMAIL_MISSING to R.string.error_google_email_missing,
            ErrorCodes.GOOGLE_ACTIVITY_MISSING to R.string.error_google_activity_missing,
            ErrorCodes.REGISTER_FAILED to R.string.error_register_failed,
            ErrorCodes.LOGIN_FAILED to R.string.error_login_failed,
            ErrorCodes.DEV_AUTH_DISABLED to R.string.error_dev_auth_disabled,
            ErrorCodes.SKIP_AUTH_DISABLED to R.string.error_skip_auth_disabled,
            ErrorCodes.EMAIL_INVALID to R.string.error_email_invalid,
            ErrorCodes.PASSWORD_REQUIRED to R.string.error_password_required,
            ErrorCodes.PASSWORD_HAS_SPACES to R.string.error_password_has_spaces,
            ErrorCodes.PASSWORD_TOO_SHORT to R.string.error_password_too_short,
            ErrorCodes.PASSWORD_TOO_LONG to R.string.error_password_too_long,
            ErrorCodes.PASSWORD_NEED_LETTER to R.string.error_password_need_letter,
            ErrorCodes.PASSWORD_NEED_DIGIT to R.string.error_password_need_digit,
            ErrorCodes.DISPLAY_NAME_REQUIRED to R.string.error_display_name_required,
            ErrorCodes.DISPLAY_NAME_SAVE_FAILED to R.string.error_display_name_save_failed,
            ErrorCodes.PHONE_INVALID to R.string.error_phone_invalid,
            ErrorCodes.PHONE_INVALID_OR_EMPTY to R.string.error_phone_invalid_or_empty,
            ErrorCodes.PHONE_SAVE_FAILED to R.string.error_phone_save_failed,
            ErrorCodes.PHONE_ALREADY_TAKEN to R.string.error_phone_already_taken,
            ErrorCodes.AVATAR_NOT_SELECTED to R.string.error_avatar_not_selected,
            ErrorCodes.AVATAR_SAVE_FAILED to R.string.error_avatar_save_failed,
            ErrorCodes.NOTE_SAVE_FAILED to R.string.error_note_save_failed,
            ErrorCodes.EVENT_CREATE_FAILED to R.string.error_event_create_failed,
            ErrorCodes.EVENT_UPDATE_FAILED to R.string.error_event_update_failed,
            ErrorCodes.EVENT_DELETE_FAILED to R.string.error_event_delete_failed,
            ErrorCodes.EVENT_END_BEFORE_START to R.string.error_event_end_before_start,
            ErrorCodes.EVENT_TIME_INVALID to R.string.error_event_time_invalid,
            ErrorCodes.MEETING_VIA_PROPOSAL_ONLY to R.string.error_meeting_via_proposal_only,
            ErrorCodes.COMMENT_EMPTY to R.string.error_comment_empty,
            ErrorCodes.COMMENT_SEND_FAILED to R.string.error_comment_send_failed,
            ErrorCodes.PROPOSAL_CONFIRM_FAILED to R.string.error_proposal_confirm_failed,
            ErrorCodes.PROPOSAL_DECLINE_FAILED to R.string.error_proposal_decline_failed,
            ErrorCodes.MEETING_JOIN_FAILED to R.string.error_meeting_join_failed,
            ErrorCodes.NOTIFICATION_READ_FAILED to R.string.error_notification_read_failed,
            ErrorCodes.CONTACTS_PERMISSION_REQUIRED to R.string.error_contacts_permission_required,
            ErrorCodes.GENERIC to R.string.error_generic,
            // Legacy SyncContactsUseCase constant (same value).
            "CONTACTS_PERMISSION_REQUIRED" to R.string.error_contacts_permission_required,
        )

        val API_DETAIL_TO_RES = mapOf(
            "phone_hash already taken" to R.string.error_phone_already_taken,
            "Этот телефон уже привязан к другому аккаунту" to R.string.error_phone_already_taken,
            "Imported busy is read-only" to R.string.error_imported_busy_readonly,
            "Host has busy time in this window" to R.string.error_host_has_busy,
            "Unsupported source" to R.string.error_unsupported_source,
            "Range too long (max 31 days)" to R.string.error_range_too_long,
        )
    }
}
