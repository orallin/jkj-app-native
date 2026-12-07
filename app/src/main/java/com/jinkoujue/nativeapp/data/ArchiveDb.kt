package com.jinkoujue.nativeapp.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** 档案数据库。存放于 App 私有 databases 目录，可被换机助手/系统备份整体迁移。 */
class ArchiveDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        const val DB_NAME = "jinkoujue.db"
        const val DB_VERSION = 1
        const val TABLE = "archives"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLE (
                id TEXT PRIMARY KEY,
                gid TEXT, gname TEXT, question TEXT, time TEXT, difeng TEXT,
                boundary TEXT, yuejiang TEXT, daynight TEXT, benming TEXT, gender TEXT,
                optsJson TEXT, resultJson TEXT, keText TEXT,
                feedback TEXT, duanke TEXT, created INTEGER
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_archives_created ON $TABLE(created DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    private fun fromCursor(c: Cursor): Archive = Archive(
        id = c.getString(c.getColumnIndexOrThrow("id")),
        gid = c.getString(c.getColumnIndexOrThrow("gid")),
        gname = c.getString(c.getColumnIndexOrThrow("gname")),
        question = c.getString(c.getColumnIndexOrThrow("question")),
        time = c.getString(c.getColumnIndexOrThrow("time")),
        difeng = c.getString(c.getColumnIndexOrThrow("difeng")),
        boundary = c.getString(c.getColumnIndexOrThrow("boundary")),
        yuejiang = c.getString(c.getColumnIndexOrThrow("yuejiang")),
        daynight = c.getString(c.getColumnIndexOrThrow("daynight")),
        benming = c.getString(c.getColumnIndexOrThrow("benming")),
        gender = c.getString(c.getColumnIndexOrThrow("gender")),
        optsJson = c.getString(c.getColumnIndexOrThrow("optsJson")),
        resultJson = c.getString(c.getColumnIndexOrThrow("resultJson")),
        keText = c.getString(c.getColumnIndexOrThrow("keText")),
        feedback = c.getString(c.getColumnIndexOrThrow("feedback")),
        duanke = c.getString(c.getColumnIndexOrThrow("duanke")),
        created = c.getLong(c.getColumnIndexOrThrow("created"))
    )

    private fun values(a: Archive): ContentValues = ContentValues().apply {
        put("id", a.id); put("gid", a.gid); put("gname", a.gname)
        put("question", a.question); put("time", a.time); put("difeng", a.difeng)
        put("boundary", a.boundary); put("yuejiang", a.yuejiang); put("daynight", a.daynight)
        put("benming", a.benming); put("gender", a.gender)
        put("optsJson", a.optsJson); put("resultJson", a.resultJson); put("keText", a.keText)
        put("feedback", a.feedback); put("duanke", a.duanke); put("created", a.created)
    }

    fun insert(a: Archive) { writableDatabase.insert(TABLE, null, values(a)) }

    fun update(a: Archive) { writableDatabase.update(TABLE, values(a), "id=?", arrayOf(a.id)) }

    fun delete(id: String) { writableDatabase.delete(TABLE, "id=?", arrayOf(id)) }

    fun get(id: String): Archive? {
        val c = readableDatabase.query(TABLE, null, "id=?", arrayOf(id), null, null, null)
        return c.use { if (it.moveToFirst()) fromCursor(it) else null }
    }

    fun all(): List<Archive> {
        val c = readableDatabase.query(TABLE, null, null, null, null, null, "created DESC")
        return c.use { val list = mutableListOf<Archive>(); while (it.moveToNext()) list.add(fromCursor(it)); list }
    }

    /** 批量导入：冲突时按 id 替换。返回导入条数。 */
    fun importAll(list: List<Archive>): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            list.forEach { db.insertWithOnConflict(TABLE, null, values(it), SQLiteDatabase.CONFLICT_REPLACE) }
            db.setTransactionSuccessful()
            return list.size
        } finally { db.endTransaction() }
    }

    fun clearAll() { writableDatabase.delete(TABLE, null, null) }
}
