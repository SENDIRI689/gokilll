package com.rzz.launcher

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors

@Entity(tableName = "home_rows")
data class HomeRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int, val pos: Int, val kind: String, val key: String,
    val name: String = "", val apps: String = ""
)

@Dao
abstract class HomeDao {
    @Query("SELECT * FROM home_rows ORDER BY page, pos") abstract fun all(): List<HomeRow>
    @Query("DELETE FROM home_rows") abstract fun clear()
    @Insert abstract fun insert(rows: List<HomeRow>)
    @Transaction open fun replace(rows: List<HomeRow>) { clear(); insert(rows) }
}

@Database(entities = [HomeRow::class], version = 1, exportSchema = false)
abstract class RzzDb : RoomDatabase() {
    abstract fun home(): HomeDao
    companion object {
        @Volatile private var inst: RzzDb? = null
        fun get(c: Context): RzzDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, RzzDb::class.java, "rzz.db").build().also { inst = it }
        }
    }
}

/** Home layout persistence in Room. Writes are serialized on one thread; reads wait for pending writes. */
class LayoutRepo(ctx: Context, private val prefs: Prefs) {
    private val dao = RzzDb.get(ctx).home()

    fun save(l: HomeLayout) {
        val rows = toRows(l)
        Stores.scope.launch(IO) { dao.replace(rows) }
    }

    fun load(cap: Int): HomeLayout? = runBlocking(IO) { fromRows(dao.all(), cap) }

    /** Loads from Room; if empty, imports the legacy JSON layout that older versions kept in preferences. */
    fun loadOrMigrate(cap: Int): HomeLayout? {
        load(cap)?.let { return it }
        val legacy = prefs.str("layout", "")
        if (legacy.isNotEmpty()) HomeLayout.fromJson(legacy, cap).getOrNull()?.let { save(it); prefs.remove("layout"); return it }
        return null
    }

    fun json(cap: Int): String? = load(cap)?.toJson()
    fun restoreJson(s: String): Result<Unit> = HomeLayout.fromJson(s, 60).map { save(it) }

    private fun toRows(l: HomeLayout): List<HomeRow> {
        val out = mutableListOf<HomeRow>()
        l.pages.forEachIndexed { pi, page ->
            out.add(HomeRow(page = pi, pos = -1, kind = "page", key = ""))
            page.forEachIndexed { i, item ->
                when (item) {
                    is HomeItem.AppRef -> out.add(HomeRow(page = pi, pos = i, kind = "app", key = item.pkg))
                    is HomeItem.Folder -> out.add(HomeRow(page = pi, pos = i, kind = "folder", key = item.id, name = item.name, apps = item.apps.joinToString(",")))
                }
            }
        }
        return out
    }

    private fun fromRows(rows: List<HomeRow>, cap: Int): HomeLayout? {
        if (rows.isEmpty()) return null
        val l = HomeLayout(cap)
        l.pages.clear()
        repeat(rows.maxOf { it.page } + 1) { l.pages.add(mutableListOf()) }
        for (r in rows) when (r.kind) {
            "app" -> l.pages[r.page].add(HomeItem.AppRef(r.key))
            "folder" -> l.pages[r.page].add(HomeItem.Folder(r.key, r.name, r.apps.split(",").filter { it.isNotEmpty() }.toMutableList()))
        }
        return l
    }

    companion object { private val IO = Executors.newSingleThreadExecutor().asCoroutineDispatcher() }
}
