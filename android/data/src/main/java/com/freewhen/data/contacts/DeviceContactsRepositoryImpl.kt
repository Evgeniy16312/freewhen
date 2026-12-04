package com.freewhen.data.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.freewhen.domain.friends.hash.ContactHasher
import com.freewhen.domain.friends.model.ContactSource
import com.freewhen.domain.friends.model.DeviceContact
import com.freewhen.domain.friends.repository.DeviceContactsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceContactsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DeviceContactsRepository {

    override fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED

    override fun hasPhoneNumberPermission(): Boolean {
        val numbers = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_NUMBERS,
        ) == PackageManager.PERMISSION_GRANTED
        val state = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
        return numbers || state
    }

    override fun readContacts(): List<DeviceContact> {
        if (!hasReadPermission()) return emptyList()

        val byKey = linkedMapOf<String, DeviceContact>()
        val accountByContactId = loadAccountLabels()
        val emailsByContactId = loadEmailsByContactId()

        readPhoneBookContacts(byKey, accountByContactId, emailsByContactId)
        readEmailOnlyContacts(byKey, accountByContactId, emailsByContactId)
        readSimViaIcc(byKey)
        readSimViaPhonebookContract(byKey)

        return byKey.values
            .sortedBy { it.displayName.lowercase() }
    }

    override fun readOwnLineNumbers(): List<String> {
        if (!hasPhoneNumberPermission()) return emptyList()
        val found = linkedSetOf<String>()

        val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
        val telephonyManager = context.getSystemService(TelephonyManager::class.java)

        runCatching {
            val infos = subscriptionManager?.activeSubscriptionInfoList.orEmpty()
            for (info in infos) {
                info.number?.trim()?.takeIf { it.isNotBlank() }?.let(found::add)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        subscriptionManager?.getPhoneNumber(info.subscriptionId)
                    }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let(found::add)
                }
                runCatching {
                    telephonyManager?.createForSubscriptionId(info.subscriptionId)?.line1Number
                }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let(found::add)
            }
        }

        runCatching {
            telephonyManager?.line1Number?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()?.let(found::add)

        return found.filter { ContactHasher.normalizePhone(it).length >= 10 }
    }

    private fun loadEmailsByContactId(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val addressIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            if (idIdx < 0 || addressIdx < 0) return@use
            while (cursor.moveToNext()) {
                val contactId = cursor.getString(idIdx) ?: continue
                if (result.containsKey(contactId)) continue
                val email = cursor.getString(addressIdx)?.trim().orEmpty()
                if (email.isBlank() || '@' !in email) continue
                result[contactId] = email
            }
        }
        return result
    }

    private fun loadAccountLabels(): Map<String, Pair<ContactSource, String?>> {
        val result = mutableMapOf<String, Pair<ContactSource, String?>>()
        context.contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(
                ContactsContract.RawContacts.CONTACT_ID,
                ContactsContract.RawContacts.ACCOUNT_TYPE,
                ContactsContract.RawContacts.ACCOUNT_NAME,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.RawContacts.CONTACT_ID)
            val typeIdx = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
            val nameIdx = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
            if (idIdx < 0) return@use
            while (cursor.moveToNext()) {
                val contactId = cursor.getString(idIdx) ?: continue
                if (result.containsKey(contactId)) continue
                val accountType = typeIdx.takeIf { it >= 0 }?.let { cursor.getString(it) }
                val accountName = nameIdx.takeIf { it >= 0 }?.let { cursor.getString(it) }
                result[contactId] = classifyAccount(accountType, accountName)
            }
        }
        return result
    }

    private fun classifyAccount(
        accountType: String?,
        accountName: String?,
    ): Pair<ContactSource, String?> {
        val type = accountType.orEmpty()
        val source = when {
            type.contains("sim", ignoreCase = true) -> ContactSource.SIM
            type.isBlank() ||
                type.equals("com.android.localphone", ignoreCase = true) ||
                type.equals("Phone", ignoreCase = true) ||
                type.equals("Device", ignoreCase = true) -> ContactSource.DEVICE
            else -> ContactSource.ACCOUNT
        }
        val label = when (source) {
            ContactSource.SIM -> "SIM"
            ContactSource.DEVICE -> "телефон"
            ContactSource.ACCOUNT -> accountName?.takeIf { it.isNotBlank() }
                ?: accountType?.substringAfterLast('.')
                ?: "аккаунт"
        }
        return source to label
    }

    private fun readPhoneBookContacts(
        out: MutableMap<String, DeviceContact>,
        accountByContactId: Map<String, Pair<ContactSource, String?>>,
        emailsByContactId: Map<String, String>,
    ) {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            if (numberIdx < 0) return@use
            while (cursor.moveToNext()) {
                val rawNumber = cursor.getString(numberIdx)?.trim().orEmpty()
                if (rawNumber.isEmpty()) continue
                val contactId = idIdx.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                val displayName = nameIdx.takeIf { it >= 0 }
                    ?.let { cursor.getString(it) }
                    ?.trim()
                    .orEmpty()
                    .ifBlank { rawNumber }
                val (source, label) = accountByContactId[contactId]
                    ?: (ContactSource.DEVICE to "телефон")
                putContact(
                    out = out,
                    contactId = contactId.ifBlank { "phone_${ContactHasher.normalizePhone(rawNumber)}" },
                    displayName = displayName,
                    phoneNumber = rawNumber,
                    email = emailsByContactId[contactId],
                    source = source,
                    accountLabel = label,
                )
            }
        }
    }

    private fun readEmailOnlyContacts(
        out: MutableMap<String, DeviceContact>,
        accountByContactId: Map<String, Pair<ContactSource, String?>>,
        emailsByContactId: Map<String, String>,
    ) {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME)
            val addressIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            if (addressIdx < 0) return@use
            while (cursor.moveToNext()) {
                val email = cursor.getString(addressIdx)?.trim().orEmpty()
                if (email.isBlank() || '@' !in email) continue
                val contactId = idIdx.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty()
                val phoneKey = out.keys.firstOrNull { key ->
                    out[key]?.contactId == contactId && key.startsWith("p:")
                }
                if (phoneKey != null) continue
                val already = out["e:${ContactHasher.normalizeEmail(email)}"]
                if (already != null) continue
                val displayName = nameIdx.takeIf { it >= 0 }
                    ?.let { cursor.getString(it) }
                    ?.trim()
                    .orEmpty()
                    .ifBlank { email }
                val (source, label) = accountByContactId[contactId]
                    ?: (ContactSource.ACCOUNT to emailsByContactId[contactId])
                putContact(
                    out = out,
                    contactId = contactId.ifBlank { "email_${ContactHasher.normalizeEmail(email)}" },
                    displayName = displayName,
                    phoneNumber = "",
                    email = email,
                    source = source,
                    accountLabel = label ?: email.substringAfter('@'),
                )
            }
        }
    }

    private fun readSimViaIcc(out: MutableMap<String, DeviceContact>) {
        val uris = buildList {
            add(Uri.parse("content://icc/adn"))
            add(Uri.parse("content://icc2/adn"))
            // Dual-SIM variants used by OEM providers
            add(Uri.parse("content://icc/adn/subId/0"))
            add(Uri.parse("content://icc/adn/subId/1"))
        }
        for (uri in uris) {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.columnNames.indexOfFirst {
                        it.equals("name", ignoreCase = true) ||
                            it.equals("tag", ignoreCase = true)
                    }
                    val numberIdx = cursor.columnNames.indexOfFirst {
                        it.equals("number", ignoreCase = true) ||
                            it.equals("phone", ignoreCase = true)
                    }
                    if (numberIdx < 0) return@use
                    var index = 0
                    while (cursor.moveToNext()) {
                        val rawNumber = cursor.getString(numberIdx)?.trim().orEmpty()
                        if (rawNumber.isEmpty()) continue
                        val displayName = nameIdx.takeIf { it >= 0 }
                            ?.let { cursor.getString(it) }
                            ?.trim()
                            .orEmpty()
                            .ifBlank { rawNumber }
                        putContact(
                            out = out,
                            contactId = "sim_icc_${ContactHasher.normalizePhone(rawNumber)}_$index",
                            displayName = displayName,
                            phoneNumber = rawNumber,
                            email = null,
                            source = ContactSource.SIM,
                            accountLabel = "SIM",
                        )
                        index++
                    }
                }
            }
        }
    }

    private fun readSimViaPhonebookContract(out: MutableMap<String, DeviceContact>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            ?: return
        val subscriptionIds = runCatching {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_PHONE_STATE,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                subscriptionManager.activeSubscriptionInfoList
                    ?.map { it.subscriptionId }
                    .orEmpty()
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())
            .ifEmpty { listOf(SubscriptionManager.DEFAULT_SUBSCRIPTION_ID) }

        for (subId in subscriptionIds) {
            runCatching {
                val uri = android.provider.SimPhonebookContract.SimRecords.getContentUri(
                    subId,
                    android.provider.SimPhonebookContract.ElementaryFiles.EF_ADN,
                )
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        android.provider.SimPhonebookContract.SimRecords.PHONE_NUMBER,
                        android.provider.SimPhonebookContract.SimRecords.NAME,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    val numberIdx = cursor.getColumnIndex(
                        android.provider.SimPhonebookContract.SimRecords.PHONE_NUMBER,
                    )
                    val nameIdx = cursor.getColumnIndex(
                        android.provider.SimPhonebookContract.SimRecords.NAME,
                    )
                    if (numberIdx < 0) return@use
                    var index = 0
                    while (cursor.moveToNext()) {
                        val rawNumber = cursor.getString(numberIdx)?.trim().orEmpty()
                        if (rawNumber.isEmpty()) continue
                        val displayName = nameIdx.takeIf { it >= 0 }
                            ?.let { cursor.getString(it) }
                            ?.trim()
                            .orEmpty()
                            .ifBlank { rawNumber }
                        putContact(
                            out = out,
                            contactId = "sim_pb_${subId}_${ContactHasher.normalizePhone(rawNumber)}_$index",
                            displayName = displayName,
                            phoneNumber = rawNumber,
                            email = null,
                            source = ContactSource.SIM,
                            accountLabel = "SIM",
                        )
                        index++
                    }
                }
            }
        }
    }

    private fun putContact(
        out: MutableMap<String, DeviceContact>,
        contactId: String,
        displayName: String,
        phoneNumber: String,
        email: String?,
        source: ContactSource,
        accountLabel: String?,
    ) {
        val phoneNorm = ContactHasher.normalizePhone(phoneNumber)
        val emailNorm = email?.let(ContactHasher::normalizeEmail)?.takeIf { '@' in it }
        val key = when {
            phoneNorm.length >= 10 -> "p:$phoneNorm"
            emailNorm != null -> "e:$emailNorm"
            else -> return
        }
        val existing = out[key]
        if (existing == null) {
            out[key] = DeviceContact(
                contactId = contactId,
                displayName = displayName,
                phoneNumber = phoneNumber,
                email = emailNorm ?: email,
                source = source,
                accountLabel = accountLabel,
            )
            return
        }
        val preferNewName = existing.displayName == existing.phoneNumber &&
            displayName != phoneNumber &&
            displayName != existing.email
        val preferNewSource = existing.source == ContactSource.SIM &&
            source != ContactSource.SIM
        val mergedEmail = existing.email?.takeIf { it.isNotBlank() } ?: emailNorm ?: email
        if (preferNewName || preferNewSource || (existing.email.isNullOrBlank() && !mergedEmail.isNullOrBlank())) {
            out[key] = DeviceContact(
                contactId = contactId,
                displayName = if (preferNewName) displayName else existing.displayName,
                phoneNumber = if (phoneNumber.isNotBlank()) phoneNumber else existing.phoneNumber,
                email = mergedEmail,
                source = if (preferNewSource) source else existing.source,
                accountLabel = if (preferNewSource) accountLabel else existing.accountLabel,
            )
        }
    }
}
