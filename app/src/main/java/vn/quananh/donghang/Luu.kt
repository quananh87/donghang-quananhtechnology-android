package vn.quananh.donghang

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** Lưu / tìm video trong Movies/VideoDongHang (hiện trong Thư viện ảnh và Quản lý tệp). */
object Luu {
    data class Item(val uri: Uri, val ten: String, val dungLuong: Long, val ngay: Long)

    fun luuVaoMovies(ctx: Context, nguon: File, tenFile: String): Uri? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, tenFile)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/" + THU_MUC_LUU)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val cr = ctx.contentResolver
            val uri = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            cr.openOutputStream(uri)?.use { out ->
                nguon.inputStream().use { it.copyTo(out) }
            }
            val xong = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            cr.update(uri, xong, null, null)
            uri
        } catch (e: Exception) {
            null
        }
    }

    fun tim(ctx: Context, tuKhoa: String): List<Item> {
        val kw = lamSach(tuKhoa)
        val ds = mutableListOf<Item>()
        val proj = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        val sel = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%${Environment.DIRECTORY_MOVIES}/$THU_MUC_LUU%", "%$kw%")
        try {
            ctx.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, proj, sel, args,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { c ->
                while (c.moveToNext() && ds.size < 300) {
                    val id = c.getLong(0)
                    ds += Item(
                        ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        c.getString(1) ?: "?", c.getLong(2), c.getLong(3)
                    )
                }
            }
        } catch (e: Exception) {
        }
        return ds
    }
}
