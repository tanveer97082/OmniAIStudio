package com.omniai.studio.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class UserProfile(
    val displayName: String = "",
    val username: String = "",
    val shortBio: String = "",
    val contactEmail: String = "",
    val avatarPath: String = "",
    val avatarVersion: Long = 0L,
    val aboutMeForAiEnabled: Boolean = false,
    val aboutMeForAi: String = ""
)

class UserProfileRepository(
    context: Context,
    initialDisplayName: String = ""
) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val avatarFile = File(appContext.filesDir, AVATAR_FILENAME)
    private val _profile = MutableStateFlow(readProfile(initialDisplayName))
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    fun save(profile: UserProfile) {
        val normalized = profile.copy(
            displayName = profile.displayName.trim().take(MAX_NAME_LENGTH),
            username = profile.username.trim().removePrefix("@").take(MAX_USERNAME_LENGTH),
            shortBio = profile.shortBio.trim().take(MAX_BIO_LENGTH),
            contactEmail = profile.contactEmail.trim().take(MAX_EMAIL_LENGTH),
            aboutMeForAi = profile.aboutMeForAi.trim().take(MAX_AI_CONTEXT_LENGTH),
            avatarPath = _profile.value.avatarPath,
            avatarVersion = _profile.value.avatarVersion
        )
        writeProfile(normalized)
    }

    fun updateInitialDisplayName(displayName: String) {
        val updated = _profile.value.copy(displayName = displayName.trim().take(MAX_NAME_LENGTH))
        writeProfile(updated)
    }

    suspend fun saveAvatarFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: error("Unable to read selected profile photo.")
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Selected photo could not be decoded." }

            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DECODED_DIMENSION) {
                sampleSize *= 2
            }
            val decoded = appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(
                    input,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            } ?: error("Unable to decode selected profile photo.")

            val bitmaps = linkedSetOf<Bitmap>()
            bitmaps += decoded
            try {
                val side = minOf(decoded.width, decoded.height)
                val cropped = Bitmap.createBitmap(
                    decoded,
                    (decoded.width - side) / 2,
                    (decoded.height - side) / 2,
                    side,
                    side
                )
                bitmaps += cropped
                val square = Bitmap.createScaledBitmap(cropped, AVATAR_SIZE, AVATAR_SIZE, true)
                bitmaps += square

                val temporaryFile = File(appContext.filesDir, "$AVATAR_FILENAME.tmp")
                FileOutputStream(temporaryFile).use { output ->
                    check(square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                        "Could not compress profile photo."
                    }
                    output.flush()
                    output.fd.sync()
                }
                if (avatarFile.exists() && !avatarFile.delete()) {
                    error("Could not replace the existing profile photo.")
                }
                check(temporaryFile.renameTo(avatarFile)) { "Could not save profile photo." }
                val updated = _profile.value.copy(
                    avatarPath = avatarFile.absolutePath,
                    avatarVersion = _profile.value.avatarVersion + 1L
                )
                writeProfile(updated)
                updated.avatarPath
            } finally {
                bitmaps.forEach(Bitmap::recycle)
            }
        }
    }

    fun removeAvatar() {
        val avatarPath = _profile.value.avatarPath
        val expectedParent = appContext.filesDir.canonicalFile
        val savedFile = avatarPath.takeIf(String::isNotBlank)?.let(::File)
        if (savedFile != null && savedFile.canonicalFile.parentFile == expectedParent) {
            check(!savedFile.exists() || savedFile.delete()) { "Could not remove profile photo." }
        }
        writeProfile(
            _profile.value.copy(
                avatarPath = "",
                avatarVersion = _profile.value.avatarVersion + 1L
            )
        )
    }

    private fun readProfile(initialDisplayName: String): UserProfile =
        UserProfile(
            displayName = preferences.getString(KEY_DISPLAY_NAME, initialDisplayName).orEmpty(),
            username = preferences.getString(KEY_USERNAME, "").orEmpty(),
            shortBio = preferences.getString(KEY_SHORT_BIO, "").orEmpty(),
            contactEmail = preferences.getString(KEY_CONTACT_EMAIL, "").orEmpty(),
            avatarPath = avatarFile.takeIf { it.isFile }?.absolutePath.orEmpty(),
            aboutMeForAiEnabled = preferences.getBoolean(KEY_AI_CONTEXT_ENABLED, false),
            aboutMeForAi = preferences.getString(KEY_AI_CONTEXT, "").orEmpty()
        )

    private fun writeProfile(profile: UserProfile) {
        preferences.edit()
            .putString(KEY_DISPLAY_NAME, profile.displayName)
            .putString(KEY_USERNAME, profile.username)
            .putString(KEY_SHORT_BIO, profile.shortBio)
            .putString(KEY_CONTACT_EMAIL, profile.contactEmail)
            .putBoolean(KEY_AI_CONTEXT_ENABLED, profile.aboutMeForAiEnabled)
            .putString(KEY_AI_CONTEXT, profile.aboutMeForAi)
            .apply()
        _profile.value = profile
    }

    private companion object {
        const val PREFERENCES_NAME = "omniai_personal_profile_v1"
        const val AVATAR_FILENAME = "profile_avatar.jpg"
        const val AVATAR_SIZE = 512
        const val MAX_DECODED_DIMENSION = 2048
        const val JPEG_QUALITY = 88
        const val MAX_NAME_LENGTH = 80
        const val MAX_USERNAME_LENGTH = 40
        const val MAX_BIO_LENGTH = 180
        const val MAX_EMAIL_LENGTH = 254
        const val MAX_AI_CONTEXT_LENGTH = 1200
        const val KEY_DISPLAY_NAME = "display_name"
        const val KEY_USERNAME = "username"
        const val KEY_SHORT_BIO = "short_bio"
        const val KEY_CONTACT_EMAIL = "contact_email"
        const val KEY_AI_CONTEXT_ENABLED = "ai_context_enabled"
        const val KEY_AI_CONTEXT = "ai_context"
    }
}
