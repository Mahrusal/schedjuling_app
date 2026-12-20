package com.example.messaging

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.local.ReminderChannel

object MessagingIntents {

    private const val PKG_WHATSAPP = "com.whatsapp"
    private const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    private const val PKG_TELEGRAM = "org.telegram.messenger"
    private const val PKG_TELEGRAM_WEB = "org.telegram.messenger.web"

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openWhatsApp(
        context: Context,
        phoneRaw: String,
        message: String
    ): DispatchResult {
        val digits = phoneRaw.filter { it.isDigit() }
        if (digits.length < 7) {
            return DispatchResult.Failed("Invalid WhatsApp phone number. Include country code (e.g. +15551234567).")
        }
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$digits?text=$encoded")

        val preferredPackage = when {
            isPackageInstalled(context, PKG_WHATSAPP) -> PKG_WHATSAPP
            isPackageInstalled(context, PKG_WHATSAPP_BUSINESS) -> PKG_WHATSAPP_BUSINESS
            else -> null
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (preferredPackage != null) setPackage(preferredPackage)
        }

        return runCatching {
            context.startActivity(intent)
            DispatchResult.OpenedExternalApp(
                appName = if (preferredPackage == PKG_WHATSAPP_BUSINESS) "WhatsApp Business" else "WhatsApp",
                note = if (preferredPackage == null) "Opened wa.me link in browser. Review and press Send to confirm." else "Review the message and press Send in WhatsApp."
            )
        }.getOrElse {
            // Fallback: generic browser/chooser without package restriction
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(fallbackIntent)
                DispatchResult.OpenedExternalApp(
                    appName = "WhatsApp link",
                    note = "Opened in browser. Confirm sending inside WhatsApp."
                )
            }.getOrElse {
                copyToClipboard(context, "WhatsApp Reminder", message)
                DispatchResult.CopiedFallback(
                    "WhatsApp is not available on this device. Message copied to clipboard."
                )
            }
        }
    }

    fun openTelegram(
        context: Context,
        target: String,
        message: String
    ): DispatchResult {
        val trimmed = target.trim()
        val hasTelegramInstalled = isPackageInstalled(context, PKG_TELEGRAM) || isPackageInstalled(context, PKG_TELEGRAM_WEB)
        val telegramPkg = when {
            isPackageInstalled(context, PKG_TELEGRAM) -> PKG_TELEGRAM
            isPackageInstalled(context, PKG_TELEGRAM_WEB) -> PKG_TELEGRAM_WEB
            else -> null
        }

        val isNumericChatId = trimmed.matches(Regex("^-?\\d+$"))
        val cleanHandle = trimmed.removePrefix("@").removePrefix("ID:").trim()

        // Telegram deep link with username supports pre-filled text on supported clients
        if (!isNumericChatId && !trimmed.startsWith("ID:") && cleanHandle.isNotEmpty()) {
            val encoded = Uri.encode(message)
            val uri = Uri.parse("https://t.me/$cleanHandle?text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (telegramPkg != null) setPackage(telegramPkg)
            }
            return runCatching {
                context.startActivity(intent)
                DispatchResult.OpenedExternalApp(
                    appName = "Telegram",
                    note = if (hasTelegramInstalled) {
                        "Review and press Send in Telegram for @$cleanHandle."
                    } else {
                        "Opened t.me/@$cleanHandle link in browser."
                    }
                )
            }.getOrElse {
                copyToClipboard(context, "Telegram Reminder", message)
                DispatchResult.CopiedFallback(
                    "Could not launch Telegram directly. Message copied to clipboard for @$cleanHandle."
                )
            }
        }

        // For numeric chat IDs, Telegram doesn't support direct unauthenticated DM deep links without Bot API.
        // Copy message & open Telegram share sheet transparently.
        copyToClipboard(context, "Telegram Reminder", message)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (telegramPkg != null) setPackage(telegramPkg)
        }
        val chooser = if (telegramPkg != null) {
            shareIntent
        } else {
            Intent.createChooser(shareIntent, "Share reminder via Telegram").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return runCatching {
            context.startActivity(chooser)
            DispatchResult.OpenedExternalApp(
                appName = "Telegram",
                note = "Direct chat ID messaging requires the Bot API backend. Message copied and share sheet opened for manual selection."
            )
        }.getOrElse {
            DispatchResult.CopiedFallback(
                "Telegram is not installed. Message copied to clipboard (chat ID requires future Bot API relay)."
            )
        }
    }

    fun shareTextReport(context: Context, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun getAvailability(context: Context, channel: ReminderChannel): GatewayAvailability {
        return when (channel) {
            ReminderChannel.PERSONAL_NOTIFICATION -> GatewayAvailability(
                channel = channel,
                isAvailable = LocalNotificationHelper.hasNotificationPermission(context),
                modeLabel = "Local AlarmManager",
                detail = if (LocalNotificationHelper.hasNotificationPermission(context)) {
                    "Ready to alert you on this device."
                } else {
                    "Allow notification permission to receive alerts."
                }
            )
            ReminderChannel.WHATSAPP -> {
                val installed = isPackageInstalled(context, PKG_WHATSAPP) || isPackageInstalled(context, PKG_WHATSAPP_BUSINESS)
                GatewayAvailability(
                    channel = channel,
                    isAvailable = true,
                    modeLabel = if (installed) "WhatsApp Intent Ready" else "wa.me Web Link",
                    detail = if (installed) "Opens WhatsApp with prepared text for manual confirmation." else "WhatsApp app not detected; opens wa.me link or copies text."
                )
            }
            ReminderChannel.TELEGRAM -> {
                val installed = isPackageInstalled(context, PKG_TELEGRAM) || isPackageInstalled(context, PKG_TELEGRAM_WEB)
                GatewayAvailability(
                    channel = channel,
                    isAvailable = true,
                    modeLabel = if (installed) "Telegram Intent Ready" else "t.me Web Link",
                    detail = if (installed) "Opens Telegram with prepared text for manual confirmation." else "Telegram app not detected; opens t.me link or copies text."
                )
            }
        }
    }
}
