package com.example.lastmileapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * br_1 〜 br_9 のゼロなし (br_1.jpg) とゼロ埋め (br_01.jpg)、
 * および .png / .jpg / .jpeg / .webp（大文字・小文字）を自動検索して読み込むヘルパー。
 */
fun loadBrainrotBitmap(context: Context, monster: BrainrotMonster): Bitmap? {
    val assetManager = context.assets
    val cleanId = monster.id.trim()
    val paddedId = if (cleanId.startsWith("br_")) {
        val num = cleanId.removePrefix("br_").toIntOrNull()
        if (num != null) "br_${num.toString().padStart(2, '0')}" else cleanId
    } else {
        cleanId
    }

    val baseNames = listOfNotNull(
        monster.image.trim().takeIf { it.isNotEmpty() },
        cleanId,
        paddedId
    ).distinct()

    val extensions = listOf("", ".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".JPEG", ".WEBP")
    val folders = listOf("images/", "")

    // 1. assets/images/ と assets/ から候補パスを順番に検索
    for (folder in folders) {
        for (base in baseNames) {
            for (ext in extensions) {
                val path = if (ext.isEmpty()) "$folder$base" else "$folder${base.substringBeforeLast('.')}$ext"
                runCatching {
                    assetManager.open(path).use { input ->
                        val bmp = BitmapFactory.decodeStream(input)
                        if (bmp != null) return bmp
                    }
                }
            }
        }
    }

    // 2. フォールバック：assets/images 内のファイル一覧から大文字小文字無視・ゼロ埋め対応で検索
    runCatching {
        val files = assetManager.list("images").orEmpty()
        val matched = files.firstOrNull { fileName ->
            val stem = fileName.substringBeforeLast('.').lowercase()
            stem == cleanId.lowercase() || stem == paddedId.lowercase()
        }
        if (matched != null) {
            assetManager.open("images/$matched").use { input ->
                return BitmapFactory.decodeStream(input)
            }
        }
    }

    return null
}
